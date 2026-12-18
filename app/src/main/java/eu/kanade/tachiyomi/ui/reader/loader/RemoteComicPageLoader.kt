package eu.kanade.tachiyomi.ui.reader.loader

import android.content.Context
import com.hippo.unifile.UniFile
import eu.kanade.tachiyomi.source.model.Page
import eu.kanade.tachiyomi.ui.reader.model.ReaderPage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.launch
import kotlinx.coroutines.runInterruptible
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import logcat.LogPriority
import mihon.core.archive.ArchiveReader
import mihon.core.archive.EpubReader
import mihon.core.archive.archiveReader
import mihon.core.archive.epubReader
import mihon.data.cache.ChapterCache
import tachiyomi.core.common.util.system.logcat
import tachiyomi.source.local.io.RemoteComicBook
import tachiyomi.source.local.io.RemoteRangeUnsupportedException
import java.io.Closeable
import java.util.UUID
import kotlin.coroutines.coroutineContext

internal class RemoteComicPageLoader(
    private val context: Context,
    private val book: RemoteComicBook,
    private val appScope: CoroutineScope,
    private val chapterCache: ChapterCache,
    private val canLoadAhead: () -> Boolean = { true },
) : PageLoader() {
    override var isLocal: Boolean = true
    private val loadMutex = Mutex()
    private var opened: OpenArchive? = null
    private var archivePages: List<ReaderPage>? = null

    private data class Selection(val index: Int, val direction: Int)
    private val selection = MutableStateFlow<Selection?>(null)
    private var prefetchJob: Job? = null

    override suspend fun getPages(): List<ReaderPage> = loadMutex.withLock {
        synchronized(this) {
            check(!isRecycled)
            archivePages?.let { return@withLock it }
        }
        if (book.directory) {
            val pages = book.images().mapIndexed { index, image ->
                ReaderPage(index, stream = {
                    check(!isRecycled)
                    book.openImage(image.name)
                }).apply { status = Page.State.Ready }
            }
            synchronized(this) {
                check(!isRecycled)
                startReadAhead(pages)
                archivePages = pages
            }
            return@withLock pages
        }

        val archive = when (val extension = book.archiveExtension) {
            "cbz", "zip", "epub", "tar", "cbt" -> try {
                openStreamingArchive(extension)
            } catch (_: RemoteRangeUnsupportedException) {
                openDownloadedArchive()
            }
            else -> openDownloadedArchive()
        }
        try {
            val pages = archive.loader.getPages()
            coroutineContext.ensureActive()
            synchronized(this) {
                check(!isRecycled)
                if (archive.streaming) startReadAhead(pages)
                opened = archive
                archivePages = pages
            }
            pages
        } catch (error: Throwable) {
            runCatching(archive::close).exceptionOrNull()?.let(error::addSuppressed)
            throw error
        }
    }

    private suspend fun openStreamingArchive(extension: String): OpenArchive {
        val source = BufferedRemoteArchive(book.openArchive())
        return openWith(source) {
            when (extension) {
                "epub" -> {
                    val reader = ArchiveReader(source.size, ArchiveReader.StreamFormat.Zip, source::read)
                    try {
                        EpubPageLoader(EpubReader(reader))
                    } catch (error: Throwable) {
                        runCatching(reader::close).exceptionOrNull()?.let(error::addSuppressed)
                        throw error
                    }
                }
                "tar", "cbt" -> ArchivePageLoader(
                    ArchiveReader(source.size, ArchiveReader.StreamFormat.Tar, source::read),
                )
                else -> ArchivePageLoader(ArchiveReader(source.size, ArchiveReader.StreamFormat.Zip, source::read))
            }
        }
    }

    private suspend fun openDownloadedArchive(): OpenArchive {
        val file = book.downloadArchive()
        return openWith(Closeable { file.delete() }, streaming = false) {
            val local = checkNotNull(UniFile.fromFile(file))
            if (book.archiveExtension == "epub") {
                EpubPageLoader(local.epubReader(context))
            } else {
                ArchivePageLoader(local.archiveReader(context))
            }
        }
    }

    private inline fun openWith(resource: Closeable, streaming: Boolean = true, createLoader: () -> PageLoader): OpenArchive = try {
        OpenArchive(createLoader(), resource, streaming)
    } catch (error: Throwable) {
        runCatching(resource::close).exceptionOrNull()?.let(error::addSuppressed)
        throw error
    }

    private fun startReadAhead(pages: List<ReaderPage>) {
        val session = UUID.randomUUID()
        val sessionKeys = mutableSetOf<String>()
        val preload = pages.map { page ->
            val open = checkNotNull(page.stream)
            val key = "remote-page|$session|${page.index}"
            val lock = Any()
            page.stream = { synchronized(lock) { chapterCache.openCachedImage(key) ?: open() } }
            val warm: () -> Unit = {
                sessionKeys.add(key)
                synchronized(lock) { chapterCache.prefetchImage(key, open) }
            }
            warm
        }
        prefetchJob = appScope.launch(Dispatchers.IO) {
            val warmed = mutableSetOf<Int>()
            var lastDirection = 0
            selection.filterNotNull().onCompletion { sessionKeys.forEach(chapterCache::removeCachedImage) }.collect { anchor ->
                if (anchor.direction != lastDirection) warmed.clear()
                lastDirection = anchor.direction
                val ahead = if (canLoadAhead()) PAGES_AHEAD else LIMITED_PAGES_AHEAD
                val window = (1..ahead).map { anchor.index + it * anchor.direction }.filter { it in pages.indices }
                warmed.retainAll(window.toSet())
                for (index in window) {
                    if (selection.value != anchor) break
                    if (index in warmed) continue
                    try {
                        runInterruptible { preload[index]() }
                        warmed.add(index)
                    } catch (error: CancellationException) {
                        throw error
                    } catch (error: Exception) {
                        logcat(LogPriority.WARN, error) { "Failed to prefetch remote page ${index + 1}" }
                    }
                }
            }
        }
    }

    override fun onPageSelected(page: ReaderPage) {
        val loader = synchronized(this) { opened?.loader }
        loader?.onPageSelected(page)
        val last = selection.value
        if (last?.index != page.index) {
            selection.value = Selection(page.index, if (last != null && page.index < last.index) -1 else 1)
        }
    }

    override fun recycle() {
        val archive = synchronized(this) {
            super.recycle()
            prefetchJob?.cancel()
            archivePages = null
            opened.also { opened = null }
        } ?: return
        appScope.launch(Dispatchers.IO) {
            prefetchJob?.join()
            runCatching(archive::close).onFailure { error ->
                logcat(LogPriority.WARN, error) { "Failed to close remote comic" }
            }
        }
    }

    private class OpenArchive(val loader: PageLoader, private val resource: Closeable, val streaming: Boolean) : Closeable {
        override fun close() {
            try {
                loader.recycle()
            } finally {
                resource.close()
            }
        }
    }

    private companion object {
        const val PAGES_AHEAD = 8
        const val LIMITED_PAGES_AHEAD = 4
    }
}
