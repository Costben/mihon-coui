package eu.kanade.tachiyomi.ui.browse.source.local

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import logcat.LogPriority
import tachiyomi.core.common.util.system.logcat
import tachiyomi.source.local.io.RemoteComicProtocol

const val PERMISSION_ACCESS_LOCAL_NETWORK = "android.permission.ACCESS_LOCAL_NETWORK"

fun Context.isLocalNetworkPermissionSupported(): Boolean =
    Build.VERSION.SDK_INT >= 37 ||
        runCatching { packageManager.getPermissionInfo(PERMISSION_ACCESS_LOCAL_NETWORK, 0) }.isSuccess

fun Context.hasLocalNetworkPermission(): Boolean {
    if (!isLocalNetworkPermissionSupported()) return true
    return ContextCompat.checkSelfPermission(this, PERMISSION_ACCESS_LOCAL_NETWORK) ==
        PackageManager.PERMISSION_GRANTED
}

fun Context.openAppPermissionSettings() {
    runCatching {
        startActivity(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package:$packageName".toUri()).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            },
        )
    }
}

@Immutable
data class DiscoveredLanServer(
    val name: String,
    val url: String,
    val serviceType: String,
)

@Immutable
data class LanDiscoveryState(
    val scanning: Boolean = false,
    val servers: List<DiscoveredLanServer> = emptyList(),
)

@Suppress("DEPRECATION")
@Composable
fun rememberDiscoveredLanServers(
    protocol: RemoteComicProtocol,
    enabled: Boolean,
    scanKey: Int,
): LanDiscoveryState {
    val context = LocalContext.current
    var state by remember(protocol, scanKey) { mutableStateOf(LanDiscoveryState()) }

    DisposableEffect(context, protocol, enabled, scanKey) {
        if (!enabled) {
            state = LanDiscoveryState(scanning = false, servers = emptyList())
            return@DisposableEffect onDispose {}
        }

        val nsdManager = context.getSystemService(Context.NSD_SERVICE) as? NsdManager
        if (nsdManager == null) {
            state = LanDiscoveryState(scanning = false, servers = emptyList())
            return@DisposableEffect onDispose {}
        }

        val mainHandler = Handler(Looper.getMainLooper())
        val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
        val multicastLock = runCatching {
            wifiManager?.createMulticastLock("mihon-lan-discovery")?.apply {
                setReferenceCounted(false)
                acquire()
            }
        }.getOrNull()

        val serviceTypes = when (protocol) {
            RemoteComicProtocol.Smb -> listOf("_smb._tcp.")
            RemoteComicProtocol.WebDav -> listOf("_webdav._tcp.", "_webdavs._tcp.")
        }

        var disposed = false
        val pendingResolve = ArrayDeque<NsdServiceInfo>()
        var resolving = false
        val discoveredMap = LinkedHashMap<String, DiscoveredLanServer>()
        val activeListeners = mutableListOf<NsdManager.DiscoveryListener>()

        fun publishServers(scanning: Boolean) {
            val sorted = discoveredMap.values.sortedBy { it.name.lowercase() }
            mainHandler.post {
                if (!disposed) {
                    state = state.copy(scanning = scanning, servers = sorted)
                }
            }
        }

        fun resolveNext() {
            if (disposed || resolving) return
            val next = pendingResolve.removeFirstOrNull() ?: return
            resolving = true
            runCatching {
                nsdManager.resolveService(
                    next,
                    object : NsdManager.ResolveListener {
                        override fun onResolveFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {
                            resolving = false
                            mainHandler.post { resolveNext() }
                        }

                        override fun onServiceResolved(serviceInfo: NsdServiceInfo) {
                            resolving = false
                            val host = serviceInfo.host?.hostAddress
                            if (!host.isNullOrBlank()) {
                                val formattedHost = if (':' in host) "[$host]" else host
                                val url = when (protocol) {
                                    RemoteComicProtocol.Smb -> {
                                        val portSuffix = if (serviceInfo.port > 0 && serviceInfo.port != 445) {
                                            ":${serviceInfo.port}"
                                        } else {
                                            ""
                                        }
                                        "smb://$formattedHost$portSuffix/"
                                    }
                                    RemoteComicProtocol.WebDav -> {
                                        val https = serviceInfo.serviceType.contains("webdavs", ignoreCase = true)
                                        val scheme = if (https) "https" else "http"
                                        val defaultPort = if (https) 443 else 80
                                        val portSuffix = if (serviceInfo.port > 0 && serviceInfo.port != defaultPort) {
                                            ":${serviceInfo.port}"
                                        } else {
                                            ""
                                        }
                                        val txtPath = serviceInfo.attributes["path"]
                                            ?.decodeToString()
                                            ?.trim()
                                            ?.takeIf { it.isNotEmpty() }
                                            ?.let { if (it.startsWith('/')) it else "/$it" }
                                            ?: "/"
                                        "$scheme://$formattedHost$portSuffix$txtPath"
                                    }
                                }
                                discoveredMap[url] = DiscoveredLanServer(
                                    name = serviceInfo.serviceName.ifBlank { formattedHost },
                                    url = url,
                                    serviceType = serviceInfo.serviceType,
                                )
                                publishServers(scanning = activeListeners.isNotEmpty())
                            }
                            mainHandler.post { resolveNext() }
                        }
                    },
                )
            }.onFailure {
                resolving = false
                mainHandler.post { resolveNext() }
            }
        }

        state = LanDiscoveryState(scanning = true, servers = emptyList())

        serviceTypes.forEach { serviceType ->
            val listener = object : NsdManager.DiscoveryListener {
                override fun onDiscoveryStarted(regType: String) {}

                override fun onServiceFound(serviceInfo: NsdServiceInfo) {
                    if (disposed) return
                    mainHandler.post {
                        if (!disposed) {
                            pendingResolve.addLast(serviceInfo)
                            resolveNext()
                        }
                    }
                }

                override fun onServiceLost(serviceInfo: NsdServiceInfo) {}

                override fun onDiscoveryStopped(serviceType: String) {}

                override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {
                    logcat(LogPriority.WARN) { "NSD start discovery failed for $serviceType: $errorCode" }
                    runCatching { nsdManager.stopServiceDiscovery(this) }
                }

                override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {
                    runCatching { nsdManager.stopServiceDiscovery(this) }
                }
            }
            runCatching {
                nsdManager.discoverServices(serviceType, NsdManager.PROTOCOL_DNS_SD, listener)
                activeListeners.add(listener)
            }.onFailure { error ->
                logcat(LogPriority.WARN, error) { "Unable to start NSD discovery for $serviceType" }
            }
        }

        val stopRunnable = Runnable {
            activeListeners.forEach { runCatching { nsdManager.stopServiceDiscovery(it) } }
            activeListeners.clear()
            publishServers(scanning = false)
        }
        mainHandler.postDelayed(stopRunnable, 12_000L)

        onDispose {
            disposed = true
            mainHandler.removeCallbacksAndMessages(null)
            activeListeners.forEach { runCatching { nsdManager.stopServiceDiscovery(it) } }
            activeListeners.clear()
            runCatching {
                if (multicastLock?.isHeld == true) multicastLock.release()
            }
        }
    }

    return state
}
