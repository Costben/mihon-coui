package eu.kanade.tachiyomi.ui.browse.source.local

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import eu.kanade.presentation.components.AppBar
import io.github.suqi8.coui.kmp.basic.Button
import io.github.suqi8.coui.kmp.basic.ButtonDefaults
import io.github.suqi8.coui.kmp.basic.Card
import io.github.suqi8.coui.kmp.basic.CircularProgressIndicator
import io.github.suqi8.coui.kmp.basic.InputView
import io.github.suqi8.coui.kmp.basic.TagView
import io.github.suqi8.coui.kmp.basic.TagViewDefaults
import io.github.suqi8.coui.kmp.basic.Text
import io.github.suqi8.coui.kmp.squircle.SquircleShape
import io.github.suqi8.coui.kmp.theme.COUITheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import mihon.app.di.appGraph
import mihon.core.navigation.LocalNavigator
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.CouiFilterPill
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.source.local.io.RemoteComicConnection
import tachiyomi.source.local.io.RemoteComicProtocol

@Composable
fun RemoteComicConnectionScreen(protocol: RemoteComicProtocol) {
    val navigator = LocalNavigator.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val library = remember { context.appGraph.remoteComicLibrary }
    val original = remember { library.connection(protocol) }
    val scope = rememberCoroutineScope()
    var address by remember { mutableStateOf(original?.address.orEmpty()) }
    var username by remember { mutableStateOf(original?.username.orEmpty()) }
    var password by remember { mutableStateOf(original?.password.orEmpty()) }
    var domain by remember { mutableStateOf(original?.domain.orEmpty()) }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf(false) }

    var hasLanPermission by remember { mutableStateOf(context.hasLocalNetworkPermission()) }
    var pendingSaveAfterGrant by remember { mutableStateOf(false) }
    var scanKey by remember { mutableIntStateOf(0) }

    val smb = protocol == RemoteComicProtocol.Smb
    val connection = remember(address, username, password, domain) {
        RemoteComicConnection.create(protocol, address, username, password, domain)
    }
    val canSubmit = connection != null && !saving

    fun testAndSave(candidate: RemoteComicConnection) {
        saving = true
        error = false
        scope.launch {
            try {
                library.list(candidate, emptyList())
                library.save(candidate)
                navigator.pop()
            } catch (exception: CancellationException) {
                throw exception
            } catch (_: Exception) {
                error = true
            } finally {
                saving = false
            }
        }
    }

    val lanPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasLanPermission = granted || context.hasLocalNetworkPermission()
        if (hasLanPermission) {
            scanKey++
            val pending = connection
            if (pendingSaveAfterGrant && pending != null) {
                pendingSaveAfterGrant = false
                testAndSave(pending)
                return@rememberLauncherForActivityResult
            }
        }
        pendingSaveAfterGrant = false
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val nowGranted = context.hasLocalNetworkPermission()
                if (nowGranted && !hasLanPermission) {
                    scanKey++
                }
                hasLanPermission = nowGranted
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val discovery = rememberDiscoveredLanServers(
        protocol = protocol,
        enabled = hasLanPermission,
        scanKey = scanKey,
    )

    Scaffold(
        topBar = { scrollBehavior ->
            AppBar(
                title = stringResource(
                    if (smb) {
                        MR.strings.local_browser_smb_connection
                    } else {
                        MR.strings.local_browser_webdav_connection
                    },
                ),
                navigateUp = navigator::pop,
                scrollBehavior = scrollBehavior,
            )
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState()),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 580.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (!hasLanPermission) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        insideMargin = PaddingValues(16.dp),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = stringResource(MR.strings.local_browser_local_network_title),
                                    color = COUITheme.colorScheme.onSurface,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                TagView(
                                    text = "Android 17",
                                    colors = TagViewDefaults.tagViewColors(
                                        containerColor = COUITheme.colorScheme.primary.copy(alpha = 0.16f),
                                        contentColor = COUITheme.colorScheme.primary,
                                        strokeColor = Color.Transparent,
                                    ),
                                    strokeWidth = 0.dp,
                                )
                            }
                            Text(
                                text = stringResource(MR.strings.local_browser_local_network_summary),
                                color = COUITheme.colorScheme.onSurfaceVariantSummary,
                                fontSize = 13.sp,
                                lineHeight = 18.sp,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Button(
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.buttonColorsPrimary(),
                                    onClick = {
                                        pendingSaveAfterGrant = false
                                        lanPermissionLauncher.launch(PERMISSION_ACCESS_LOCAL_NETWORK)
                                    },
                                ) {
                                    Text(
                                        text = stringResource(MR.strings.local_browser_local_network_grant),
                                        color = COUITheme.colorScheme.onPrimary,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                                Button(
                                    colors = ButtonDefaults.buttonColors(),
                                    onClick = context::openAppPermissionSettings,
                                ) {
                                    Text(
                                        text = stringResource(MR.strings.local_browser_open_settings),
                                        color = COUITheme.colorScheme.onSurface,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        insideMargin = PaddingValues(14.dp),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = stringResource(MR.strings.local_browser_lan_devices),
                                        color = COUITheme.colorScheme.onSurface,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    if (discovery.scanning) {
                                        CircularProgressIndicator(size = 14.dp)
                                    }
                                }
                                Text(
                                    text = stringResource(MR.strings.local_browser_lan_rescan),
                                    color = COUITheme.colorScheme.primary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier
                                        .clip(SquircleShape(10.dp))
                                        .clickable { scanKey++ }
                                        .padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                            if (discovery.servers.isEmpty()) {
                                Text(
                                    text = if (discovery.scanning) {
                                        stringResource(MR.strings.local_browser_lan_scanning)
                                    } else if (smb) {
                                        "smb://server/share"
                                    } else {
                                        "https://server/comics/"
                                    },
                                    color = COUITheme.colorScheme.onSurfaceVariantSummary,
                                    fontSize = 12.sp,
                                )
                            } else {
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    discovery.servers.forEach { server ->
                                        val selected = address == server.url
                                        Row(
                                            modifier = Modifier
                                                .clip(SquircleShape(18.dp))
                                                .background(
                                                    if (selected) {
                                                        COUITheme.colorScheme.primary.copy(alpha = 0.2f)
                                                    } else {
                                                        COUITheme.colorScheme.surfaceContainerHighest
                                                    },
                                                )
                                                .clickable {
                                                    address = server.url
                                                    error = false
                                                }
                                                .padding(horizontal = 12.dp, vertical = 7.dp),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(6.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(0xFF30D158)),
                                            )
                                            Text(
                                                text = server.name,
                                                color = if (selected) {
                                                    COUITheme.colorScheme.primary
                                                } else {
                                                    COUITheme.colorScheme.onSurface
                                                },
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.Medium,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                InputView(
                    value = address,
                    onValueChange = {
                        address = it
                        error = false
                    },
                    title = stringResource(MR.strings.local_browser_remote_address),
                    label = if (smb) "smb://server/share" else "https://server/comics/",
                    enabled = !saving,
                    showClearButton = !saving,
                    errorMessage = if (address.isNotBlank() && connection == null) {
                        stringResource(MR.strings.local_browser_remote_invalid_url)
                    } else {
                        ""
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    modifier = Modifier.fillMaxWidth(),
                )
                InputView(
                    value = username,
                    onValueChange = {
                        username = it
                        error = false
                    },
                    title = stringResource(MR.strings.username),
                    label = stringResource(MR.strings.username),
                    enabled = !saving,
                    showClearButton = !saving,
                    modifier = Modifier.fillMaxWidth(),
                )
                InputView(
                    value = password,
                    onValueChange = {
                        password = it
                        error = false
                    },
                    title = stringResource(MR.strings.password),
                    label = stringResource(MR.strings.password),
                    enabled = !saving,
                    showPasswordToggle = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (smb) {
                    InputView(
                        value = domain,
                        onValueChange = {
                            domain = it
                            error = false
                        },
                        title = stringResource(MR.strings.local_browser_smb_domain),
                        label = stringResource(MR.strings.local_browser_smb_domain),
                        enabled = !saving,
                        showClearButton = !saving,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                if (error) {
                    Text(
                        text = stringResource(MR.strings.local_browser_remote_connection_error),
                        color = COUITheme.colorScheme.error,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (original != null) {
                        Button(
                            enabled = !saving,
                            colors = ButtonDefaults.buttonColors(),
                            onClick = {
                                library.remove(protocol)
                                navigator.pop()
                            },
                        ) {
                            Text(
                                text = stringResource(MR.strings.action_remove),
                                color = COUITheme.colorScheme.error,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                    Button(
                        enabled = canSubmit,
                        modifier = if (original == null) Modifier.fillMaxWidth() else Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColorsPrimary(
                            disabledColor = COUITheme.colorScheme.surfaceContainerHighest,
                            disabledContentColor = COUITheme.colorScheme.onSurfaceVariantSummary,
                        ),
                        onClick = {
                            val candidate = connection ?: return@Button
                            if (!context.hasLocalNetworkPermission()) {
                                pendingSaveAfterGrant = true
                                lanPermissionLauncher.launch(PERMISSION_ACCESS_LOCAL_NETWORK)
                                return@Button
                            }
                            testAndSave(candidate)
                        },
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (saving) {
                                CircularProgressIndicator(size = 18.dp)
                            }
                            Text(
                                text = stringResource(MR.strings.local_browser_remote_test_save),
                                color = if (canSubmit) {
                                    COUITheme.colorScheme.onPrimary
                                } else {
                                    COUITheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.78f)
                                },
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }
        }
    }
}
