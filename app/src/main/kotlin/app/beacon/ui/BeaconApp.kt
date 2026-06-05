package app.beacon.ui

import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import androidx.compose.foundation.Image
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.PowerSettingsNew
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DividerDefaults
import androidx.compose.material3.ElevatedButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.core.graphics.drawable.toBitmap
import app.beacon.MainViewModel
import app.beacon.core.geo.CountryDetector
import app.beacon.core.model.DnsMode
import app.beacon.core.model.ProfileKind
import app.beacon.core.model.ProxyProfile
import app.beacon.core.model.RoutingMode
import app.beacon.core.model.RoutingSettings
import app.beacon.core.model.Subscription
import app.beacon.vpn.VpnStatus

@Composable
fun BeaconApp(
    viewModel: MainViewModel,
    onConnectRequested: () -> Unit,
    onExportJournalRequested: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    BeaconTheme {
        BeaconScreen(
            state = state,
            onConnectRequested = onConnectRequested,
            onDisconnect = viewModel::disconnect,
            onTabSelected = viewModel::selectTab,
            onDraftChanged = viewModel::setDraftKey,
            onSaveDraft = viewModel::saveDraftProfile,
            onSelectProfile = viewModel::selectProfile,
            onDeleteProfile = viewModel::deleteProfile,
            onSaveDnsSettings = viewModel::saveDnsSettings,
            onIpv6Changed = viewModel::setIpv6Enabled,
            onAddSubscription = viewModel::addSubscription,
            onRefreshSubscription = viewModel::refreshSubscription,
            onDeleteSubscription = viewModel::deleteSubscription,
            onPingSubscription = viewModel::pingSubscription,
            onPingServer = viewModel::pingServer,
            onSaveRouting = viewModel::saveRoutingSettings,
            onExportJournal = onExportJournalRequested,
            onJournalEnabledChanged = viewModel::setJournalEnabled
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BeaconScreen(
    state: BeaconUiState,
    onConnectRequested: () -> Unit,
    onDisconnect: () -> Unit,
    onTabSelected: (BeaconTab) -> Unit,
    onDraftChanged: (String) -> Unit,
    onSaveDraft: () -> Unit,
    onSelectProfile: (String) -> Unit,
    onDeleteProfile: (String) -> Unit,
    onSaveDnsSettings: (DnsMode, String, Boolean) -> Unit,
    onIpv6Changed: (Boolean) -> Unit,
    onAddSubscription: (String) -> Unit,
    onRefreshSubscription: (Subscription) -> Unit,
    onDeleteSubscription: (String) -> Unit,
    onPingSubscription: (Subscription) -> Unit,
    onPingServer: (ProxyProfile) -> Unit,
    onSaveRouting: (RoutingSettings) -> Unit,
    onExportJournal: () -> Unit,
    onJournalEnabledChanged: (Boolean) -> Unit
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            LargeTopAppBar(
                colors = TopAppBarDefaults.largeTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                ),
                title = {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Beacon", fontWeight = FontWeight.Bold)
                        Text(
                            text = state.statusText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            )
        },
        bottomBar = {
            BeaconBottomBar(
                selectedTab = state.selectedTab,
                onTabSelected = onTabSelected
            )
        }
    ) { padding ->
        when (state.selectedTab) {
            BeaconTab.Home -> HomeTab(
                state = state,
                padding = padding,
                onConnectRequested = onConnectRequested,
                onDisconnect = onDisconnect,
                onAddProfile = { onTabSelected(BeaconTab.Profiles) }
            )
            BeaconTab.Profiles -> ProfilesTab(
                state = state,
                padding = padding,
                onDraftChanged = onDraftChanged,
                onSaveDraft = onSaveDraft,
                onSelectProfile = onSelectProfile,
                onDeleteProfile = onDeleteProfile
            )
            BeaconTab.Subscriptions -> SubscriptionsTab(
                state = state,
                padding = padding,
                onAddSubscription = onAddSubscription,
                onRefreshSubscription = onRefreshSubscription,
                onDeleteSubscription = onDeleteSubscription,
                onPingSubscription = onPingSubscription,
                onPingServer = onPingServer,
                onSelectProfile = onSelectProfile
            )
            BeaconTab.Journal -> JournalTab(
                state = state,
                padding = padding,
                onExportJournal = onExportJournal,
                onJournalEnabledChanged = onJournalEnabledChanged
            )
            BeaconTab.Settings -> SettingsTab(
                state = state,
                padding = padding,
                onSaveDnsSettings = onSaveDnsSettings,
                onIpv6Changed = onIpv6Changed,
                onSaveRouting = onSaveRouting
            )
        }
    }
}

@Composable
private fun HomeTab(
    state: BeaconUiState,
    padding: PaddingValues,
    onConnectRequested: () -> Unit,
    onDisconnect: () -> Unit,
    onAddProfile: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding)
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                ActiveProfileCard(profile = state.activeProfile)
            }
            item {
                ConnectionOverviewCard(state = state)
            }
            state.lastError?.let { error ->
                item {
                    ErrorCard(error)
                }
            }
        }
        ConnectionPanel(
            state = state,
            onConnectRequested = onConnectRequested,
            onDisconnect = onDisconnect,
            onAddProfile = onAddProfile
        )
    }
}

@Composable
private fun ConnectionOverviewCard(state: BeaconUiState) {
    val accentColor = when (state.status) {
        VpnStatus.Connected -> MaterialTheme.colorScheme.tertiary
        VpnStatus.Connecting -> MaterialTheme.colorScheme.secondary
        VpnStatus.Disconnecting -> MaterialTheme.colorScheme.primary
        VpnStatus.Disconnected -> MaterialTheme.colorScheme.outline
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = MaterialTheme.shapes.large
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Secure status", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                        text = if (state.activeProfile == null) "Добавь ключ, чтобы включить защищённый туннель" else "Текущий режим: ${state.statusText}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AssistChip(onClick = {}, label = { Text("IPv6 ${if (state.settings.ipv6Enabled) "on" else "off"}") })
                AssistChip(onClick = {}, label = { Text(if (state.settings.journalEnabled) "Journal on" else "Journal off") })
            }
        }
    }
}

@Composable
private fun ConnectionPanel(
    state: BeaconUiState,
    onConnectRequested: () -> Unit,
    onDisconnect: () -> Unit,
    onAddProfile: () -> Unit
) {
    val targetContainerColor = when {
        state.activeProfile == null -> MaterialTheme.colorScheme.primaryContainer
        state.status == VpnStatus.Connected -> MaterialTheme.colorScheme.tertiary
        state.status == VpnStatus.Connecting -> MaterialTheme.colorScheme.secondary
        state.status == VpnStatus.Disconnecting -> MaterialTheme.colorScheme.surfaceVariant
        else -> MaterialTheme.colorScheme.primary
    }
    val targetContentColor = when {
        state.activeProfile == null -> MaterialTheme.colorScheme.onPrimaryContainer
        state.status == VpnStatus.Connected -> MaterialTheme.colorScheme.onTertiary
        state.status == VpnStatus.Connecting -> MaterialTheme.colorScheme.onSecondary
        state.status == VpnStatus.Disconnecting -> MaterialTheme.colorScheme.onSurfaceVariant
        else -> MaterialTheme.colorScheme.onPrimary
    }
    val buttonColor = animateColorAsState(targetValue = targetContainerColor, animationSpec = tween(450), label = "connect_button_bg")
    val textColor = animateColorAsState(targetValue = targetContentColor, animationSpec = tween(450), label = "connect_button_fg")

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.extraLarge
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = if (state.activeProfile == null) "Private access" else (if (state.status == VpnStatus.Connected) "Protected" else "Ready to connect"),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(6.dp))
            StatusChip(state.statusText)
            if (state.status == VpnStatus.Connected) {
                Spacer(Modifier.height(16.dp))
                TrafficStatsCard(
                    downBytesPerSec = state.trafficDownBytesPerSec,
                    upBytesPerSec = state.trafficUpBytesPerSec,
                    connected = true
                )
            }
            Spacer(Modifier.height(18.dp))
            ElevatedButton(
                onClick = {
                    if (state.activeProfile == null) {
                        onAddProfile()
                    } else if (state.status == VpnStatus.Connected) {
                        onDisconnect()
                    } else {
                        onConnectRequested()
                    }
                },
                enabled = !state.isBusy && state.status != VpnStatus.Connecting && state.status != VpnStatus.Disconnecting,
                elevation = ButtonDefaults.elevatedButtonElevation(defaultElevation = 8.dp),
                modifier = Modifier.fillMaxWidth(0.82f),
                shape = CircleShape,
                colors = ButtonDefaults.elevatedButtonColors(
                    containerColor = buttonColor.value,
                    contentColor = textColor.value
                ),
                contentPadding = PaddingValues(horizontal = 22.dp, vertical = 20.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.PowerSettingsNew,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = if (state.activeProfile == null) "Добавить ключ" else primaryActionText(state.status),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun StatusChip(text: String) {
    AssistChip(
        onClick = {},
        colors = androidx.compose.material3.AssistChipDefaults.assistChipColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            labelColor = MaterialTheme.colorScheme.onPrimaryContainer,
            leadingIconContentColor = MaterialTheme.colorScheme.secondary
        ),
        border = null,
        label = { Text(text) },
        leadingIcon = {
            Icon(
                imageVector = Icons.Outlined.Dns,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
        }
    )
}

@Composable
private fun ActiveProfileCard(profile: ProxyProfile?) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.extraLarge
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    brush = Brush.linearGradient(
                        listOf(
                            MaterialTheme.colorScheme.primaryContainer,
                            MaterialTheme.colorScheme.surface
                        )
                    )
                )
                .padding(20.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Текущий профиль",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.secondary
                )
                Text(
                    text = profile?.name ?: "Нет ключа",
                    style = MaterialTheme.typography.headlineSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = profile?.let { "${it.host}:${it.port}" } ?: "Добавь VLESS Reality ключ",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ErrorCard(error: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
        shape = MaterialTheme.shapes.large
    ) {
        Text(
            text = error,
            modifier = Modifier.padding(16.dp),
            color = MaterialTheme.colorScheme.onErrorContainer,
            style = MaterialTheme.typography.bodyMedium
        )
    }
}


@Composable
private fun JournalTab(
    state: BeaconUiState,
    padding: PaddingValues,
    onExportJournal: () -> Unit,
    onJournalEnabledChanged: (Boolean) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Card(shape = MaterialTheme.shapes.large) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Журнал", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                            Text(
                                if (state.journal.enabled) "Приложение пишет runtime- и VPN-логи" else "Логирование полностью выключено",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        Switch(
                            checked = state.journal.enabled,
                            onCheckedChange = onJournalEnabledChanged
                        )
                    }
                    OutlinedButton(onClick = onExportJournal, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Outlined.CloudDownload, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Скачать лог файлом")
                    }
                    state.journal.exportedPath?.let { path ->
                        Text(
                            "Файл сохранён: $path",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }
        item {
            Card(shape = MaterialTheme.shapes.large) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text("Последние записи", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(12.dp))
                    val journalScroll = rememberScrollState()
                    Text(
                        text = state.journal.text.ifBlank { "Лог пока пуст" },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(420.dp)
                            .verticalScroll(journalScroll)
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfilesTab(
    state: BeaconUiState,
    padding: PaddingValues,
    onDraftChanged: (String) -> Unit,
    onSaveDraft: () -> Unit,
    onSelectProfile: (String) -> Unit,
    onDeleteProfile: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            AddProfileCard(
                value = state.draftKey,
                onValueChanged = onDraftChanged,
                onSave = onSaveDraft,
                enabled = !state.isBusy
            )
        }
        items(state.profiles, key = { it.id }) { profile ->
            ProfileRow(
                profile = profile,
                selected = profile.id == state.activeProfile?.id,
                onSelect = { onSelectProfile(profile.id) },
                onDelete = { onDeleteProfile(profile.id) }
            )
        }
    }
}

@Composable
private fun AddProfileCard(
    value: String,
    onValueChanged: (String) -> Unit,
    onSave: () -> Unit,
    enabled: Boolean
) {
    Card(shape = MaterialTheme.shapes.medium) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = value,
                onValueChange = onValueChanged,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Ключ") },
                minLines = 4,
                maxLines = 8
            )
            Button(
                onClick = onSave,
                enabled = enabled && value.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Outlined.Key, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Сохранить")
            }
        }
    }
}

@Composable
private fun ProfileRow(
    profile: ProxyProfile,
    selected: Boolean,
    onSelect: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        onClick = onSelect,
        border = if (selected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
        shape = MaterialTheme.shapes.medium
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = profile.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = profile.kind.label() + " · " + profile.hostPort(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Outlined.Delete, contentDescription = "Удалить")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsTab(
    state: BeaconUiState,
    padding: PaddingValues,
    onSaveDnsSettings: (DnsMode, String, Boolean) -> Unit,
    onIpv6Changed: (Boolean) -> Unit,
    onSaveRouting: (RoutingSettings) -> Unit
) {
    var selectedDnsMode by remember(state.settings.dnsMode) {
        mutableStateOf(state.settings.dnsMode)
    }
    var useCustomDns by remember(state.settings.customDnsServers) {
        mutableStateOf(state.settings.customDnsServers.isNotEmpty())
    }
    var customDnsText by remember(state.settings.customDnsServers) {
        mutableStateOf(state.settings.customDnsServers.joinToString(", "))
    }
    var routingMode by remember(state.settings.routing.mode) {
        mutableStateOf(state.settings.routing.mode)
    }
    var proxyDomains by remember(state.settings.routing.mode, state.settings.routing.exceptionDomains) {
        mutableStateOf(
            if (state.settings.routing.mode == RoutingMode.ProxyAllExcept) {
                RoutingSettings.toMultiline(state.settings.routing.exceptionDomains)
            } else {
                RoutingSettings.toMultiline(RoutingSettings.defaultProxyBypassDomains())
            }
        )
    }
    var proxyCidrs by remember(state.settings.routing.mode, state.settings.routing.exceptionCidrs) {
        mutableStateOf(
            if (state.settings.routing.mode == RoutingMode.ProxyAllExcept) {
                RoutingSettings.toMultiline(state.settings.routing.exceptionCidrs)
            } else {
                ""
            }
        )
    }
    var directDomains by remember(state.settings.routing.mode, state.settings.routing.exceptionDomains) {
        mutableStateOf(
            if (state.settings.routing.mode == RoutingMode.DirectAllExcept) {
                RoutingSettings.toMultiline(state.settings.routing.exceptionDomains)
            } else {
                ""
            }
        )
    }
    var directCidrs by remember(state.settings.routing.mode, state.settings.routing.exceptionCidrs) {
        mutableStateOf(
            if (state.settings.routing.mode == RoutingMode.DirectAllExcept) {
                RoutingSettings.toMultiline(state.settings.routing.exceptionCidrs)
            } else {
                ""
            }
        )
    }
    var proxyPackages by remember(state.settings.routing.mode, state.settings.routing.androidPackages) {
        mutableStateOf(
            if (state.settings.routing.mode == RoutingMode.ProxyAllExcept) state.settings.routing.androidPackages else emptyList()
        )
    }
    var directPackages by remember(state.settings.routing.mode, state.settings.routing.androidPackages) {
        mutableStateOf(
            if (state.settings.routing.mode == RoutingMode.DirectAllExcept) state.settings.routing.androidPackages else emptyList()
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Card(shape = MaterialTheme.shapes.medium) {
                Column(Modifier.padding(16.dp)) {
                    Text("DNS", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(12.dp))
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                        DnsMode.entries.forEachIndexed { index, mode ->
                            SegmentedButton(
                                selected = !useCustomDns && selectedDnsMode == mode,
                                onClick = {
                                    selectedDnsMode = mode
                                    useCustomDns = false
                                },
                                shape = SegmentedButtonDefaults.itemShape(
                                    index = index,
                                    count = DnsMode.entries.size
                                )
                            ) {
                                Text(mode.title)
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = { useCustomDns = true },
                        modifier = Modifier.fillMaxWidth(),
                        border = if (useCustomDns) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null
                    ) {
                        Text("Свои DNS")
                    }
                    if (useCustomDns) {
                        Spacer(Modifier.height(12.dp))
                        OutlinedTextField(
                            value = customDnsText,
                            onValueChange = { customDnsText = it },
                            label = { Text("DNS через запятую") },
                            placeholder = { Text("1.1.1.1, 8.8.8.8") },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 2
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = { onSaveDnsSettings(selectedDnsMode, customDnsText, useCustomDns) },
                        enabled = !state.isBusy,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Сохранить DNS")
                    }
                }
            }
        }
        item {
            Card(shape = MaterialTheme.shapes.medium) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("IPv6", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = if (state.settings.ipv6Enabled) "Включён" else "Выключен",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = state.settings.ipv6Enabled,
                        onCheckedChange = onIpv6Changed
                    )
                }
            }
        }
        item {
            Card(shape = MaterialTheme.shapes.medium) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Маршруты", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Выбери режим и укажи исключения. По одному значению на строку.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall
                    )
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                        listOf(
                            RoutingMode.ProxyAllExcept to "Проксировать всё, кроме…",
                            RoutingMode.DirectAllExcept to "Напрямую всё, кроме…"
                        ).forEachIndexed { index, (mode, label) ->
                            SegmentedButton(
                                selected = routingMode == mode,
                                onClick = { routingMode = mode },
                                shape = SegmentedButtonDefaults.itemShape(index = index, count = 2)
                            ) {
                                Text(label)
                            }
                        }
                    }
                    Text(
                        text = if (routingMode == RoutingMode.ProxyAllExcept) {
                            "По умолчанию весь трафик идёт через TUN/proxy. Домены, IP и приложения ниже идут напрямую. Локальные сети всегда обходят proxy, а local-домены добавляются автоматически."
                        } else {
                            "По умолчанию весь трафик идёт напрямую. Домены, IP и приложения ниже идут через TUN/proxy."
                        },
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall
                    )
                    RoutingTextField(
                        "Домены-исключения",
                        if (routingMode == RoutingMode.ProxyAllExcept) proxyDomains else directDomains
                    ) {
                        if (routingMode == RoutingMode.ProxyAllExcept) proxyDomains = it else directDomains = it
                    }
                    RoutingTextField(
                        "IP/CIDR-исключения",
                        if (routingMode == RoutingMode.ProxyAllExcept) proxyCidrs else directCidrs
                    ) {
                        if (routingMode == RoutingMode.ProxyAllExcept) proxyCidrs = it else directCidrs = it
                    }
                    AndroidPackagePickerField(
                        selectedPackages = if (routingMode == RoutingMode.ProxyAllExcept) proxyPackages else directPackages,
                        onSelectionChange = {
                            if (routingMode == RoutingMode.ProxyAllExcept) proxyPackages = it else directPackages = it
                        }
                    )
                    Text(
                        "Маршрутизация по приложениям надёжнее всего работает в TUN-режиме.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall
                    )
                    Button(
                        onClick = {
                            onSaveRouting(
                                RoutingSettings(
                                    mode = routingMode,
                                    exceptionDomains = RoutingSettings.parseMultiline(
                                        if (routingMode == RoutingMode.ProxyAllExcept) proxyDomains else directDomains,
                                        lowercase = true
                                    ),
                                    exceptionCidrs = RoutingSettings.parseMultiline(
                                        if (routingMode == RoutingMode.ProxyAllExcept) proxyCidrs else directCidrs
                                    ),
                                    warpDomains = emptyList(),
                                    warpCidrs = emptyList(),
                                    androidPackages = if (routingMode == RoutingMode.ProxyAllExcept) proxyPackages else directPackages
                                )
                            )
                        },
                        enabled = !state.isBusy,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Сохранить маршруты")
                    }
                }
            }
        }
    }
}

@Composable
private fun TrafficStatsCard(
    downBytesPerSec: Long,
    upBytesPerSec: Long,
    connected: Boolean
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        shape = MaterialTheme.shapes.large
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Входящий", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
                Spacer(Modifier.height(6.dp))
                Text(
                    if (connected) formatBytesPerSec(downBytesPerSec) else "—",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Исходящий", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
                Spacer(Modifier.height(6.dp))
                Text(
                    if (connected) formatBytesPerSec(upBytesPerSec) else "—",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun AndroidPackagePickerField(
    selectedPackages: List<String>,
    onSelectionChange: (List<String>) -> Unit
) {
    val context = LocalContext.current
    val installedApps = remember { loadInstalledApps(context.packageManager) }
    var dialogOpen by remember { mutableStateOf(false) }
    var query by remember(dialogOpen) { mutableStateOf("") }
    var draftSelection by remember(dialogOpen, selectedPackages) { mutableStateOf(selectedPackages.toSet()) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Приложения-исключения", style = MaterialTheme.typography.titleSmall)
        OutlinedButton(
            onClick = {
                draftSelection = selectedPackages.toSet()
                dialogOpen = true
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (selectedPackages.isEmpty()) "Выбрать приложения" else "Выбрано: ${selectedPackages.size}")
        }
        Text(
            text = if (selectedPackages.isEmpty()) {
                "Приложения не выбраны"
            } else {
                selectedPackages.joinToString(limit = 4, truncated = "…")
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }

    if (dialogOpen) {
        val filtered = remember(installedApps, query, draftSelection) {
            val q = query.trim().lowercase()
            val base = if (q.isEmpty()) {
                installedApps
            } else {
                installedApps.filter {
                    it.label.lowercase().contains(q) || it.packageName.lowercase().contains(q)
                }
            }
            base.sortedWith(
                compareByDescending<InstalledAppOption> { it.packageName in draftSelection }
                    .thenBy(String.CASE_INSENSITIVE_ORDER) { it.label }
            )
        }
        AlertDialog(
            onDismissRequest = { dialogOpen = false },
            title = { Text("Выбор приложений") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Поиск") },
                        singleLine = true
                    )
                    LazyColumn(modifier = Modifier.fillMaxWidth().height(320.dp)) {
                        items(filtered, key = { it.packageName }) { app ->
                            val checked = app.packageName in draftSelection
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        draftSelection = if (checked) draftSelection - app.packageName else draftSelection + app.packageName
                                    }
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = {
                                        draftSelection = if (checked) draftSelection - app.packageName else draftSelection + app.packageName
                                    }
                                )
                                Spacer(Modifier.width(4.dp))
                                Image(
                                    bitmap = remember(app.packageName) { app.icon.toBitmap(48, 48).asImageBitmap() },
                                    contentDescription = null,
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(MaterialTheme.shapes.small)
                                )
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text(app.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        app.packageName,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onSelectionChange(draftSelection.sorted())
                    dialogOpen = false
                }) {
                    Text("Готово")
                }
            },
            dismissButton = {
                TextButton(onClick = { dialogOpen = false }) {
                    Text("Отмена")
                }
            }
        )
    }
}

private data class InstalledAppOption(
    val label: String,
    val packageName: String,
    val icon: Drawable
)

private fun loadInstalledApps(packageManager: PackageManager): List<InstalledAppOption> {
    return packageManager.getInstalledApplications(PackageManager.GET_META_DATA)
        .asSequence()
        .filter { packageManager.getLaunchIntentForPackage(it.packageName) != null }
        .map {
            InstalledAppOption(
                label = packageManager.getApplicationLabel(it).toString().ifBlank { it.packageName },
                packageName = it.packageName,
                icon = packageManager.getApplicationIcon(it.packageName)
            )
        }
        .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.label })
        .toList()
}

private fun formatBytesPerSec(bytes: Long): String = when {
    bytes < 1024 -> "$bytes B/s"
    bytes < 1024 * 1024 -> "%.1f KB/s".format(bytes / 1024.0)
    bytes < 1024L * 1024 * 1024 -> "%.1f MB/s".format(bytes / (1024.0 * 1024))
    else -> "%.2f GB/s".format(bytes / (1024.0 * 1024 * 1024))
}

@Composable
private fun RoutingTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth(),
        label = { Text(label) },
        minLines = 2,
        maxLines = 6
    )
}

@Composable
private fun BeaconBottomBar(
    selectedTab: BeaconTab,
    onTabSelected: (BeaconTab) -> Unit
) {
    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp
    ) {
        BeaconTab.entries.forEach { tab ->
            NavigationBarItem(
                selected = selectedTab == tab,
                onClick = { onTabSelected(tab) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.secondary,
                    selectedTextColor = MaterialTheme.colorScheme.onSurface,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                icon = { Icon(tab.icon(), contentDescription = null) },
                label = { Text(tab.title) }
            )
        }
    }
}

private fun primaryActionText(status: VpnStatus): String {
    return when (status) {
        VpnStatus.Connected -> "Отключить"
        VpnStatus.Connecting -> "Подключение"
        VpnStatus.Disconnecting -> "Отключение"
        VpnStatus.Disconnected -> "Подключить"
    }
}

private fun ProfileKind.label(): String {
    return when (this) {
        ProfileKind.VlessReality -> "VLESS Reality"
    }
}

private fun ProxyProfile.hostPort(): String {
    return if (port > 0) "$host:$port" else host
}

private fun BeaconTab.icon(): ImageVector {
    return when (this) {
        BeaconTab.Home -> Icons.Outlined.Home
        BeaconTab.Profiles -> Icons.Outlined.Key
        BeaconTab.Subscriptions -> Icons.Outlined.Public
        BeaconTab.Journal -> Icons.Outlined.Description
        BeaconTab.Settings -> Icons.Outlined.Settings
    }
}

private fun flagEmoji(code: String?): String {
    if (code == null || code.length != 2) return "🌐"
    val upper = code.uppercase()
    if (upper.any { it !in 'A'..'Z' }) return "🌐"
    val builder = StringBuilder()
    upper.forEach { builder.appendCodePoint(0x1F1E6 + (it - 'A')) }
    return builder.toString()
}

@Composable
private fun SubscriptionsTab(
    state: BeaconUiState,
    padding: PaddingValues,
    onAddSubscription: (String) -> Unit,
    onRefreshSubscription: (Subscription) -> Unit,
    onDeleteSubscription: (String) -> Unit,
    onPingSubscription: (Subscription) -> Unit,
    onPingServer: (ProxyProfile) -> Unit,
    onSelectProfile: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            AddSubscriptionCard(
                onAdd = onAddSubscription,
                enabled = !state.isBusy
            )
        }
        state.lastError?.let { error ->
            item { ErrorCard(error) }
        }
        if (state.subscriptions.isEmpty()) {
            item {
                Text(
                    text = "Подписок пока нет. Вставь ссылку подписки выше — она развернётся в список серверов.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        items(state.subscriptions, key = { it.id }) { subscription ->
            SubscriptionCard(
                subscription = subscription,
                activeProfileId = state.activeProfile?.id,
                pingResults = state.pingResults,
                pingingIds = state.pingingIds,
                busy = state.isBusy,
                onRefresh = { onRefreshSubscription(subscription) },
                onDelete = { onDeleteSubscription(subscription.id) },
                onPingAll = { onPingSubscription(subscription) },
                onPingServer = onPingServer,
                onSelectServer = { onSelectProfile(it.id) }
            )
        }
    }
}

@Composable
private fun AddSubscriptionCard(
    onAdd: (String) -> Unit,
    enabled: Boolean
) {
    var url by remember { mutableStateOf("") }
    Card(shape = MaterialTheme.shapes.medium) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = url,
                onValueChange = { url = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Ссылка подписки") },
                placeholder = { Text("https://...") },
                singleLine = true
            )
            Button(
                onClick = {
                    onAdd(url)
                    url = ""
                },
                enabled = enabled && url.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Outlined.CloudDownload, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Добавить подписку")
            }
        }
    }
}

@Composable
private fun SubscriptionCard(
    subscription: Subscription,
    activeProfileId: String?,
    pingResults: Map<String, Long?>,
    pingingIds: Set<String>,
    busy: Boolean,
    onRefresh: () -> Unit,
    onDelete: () -> Unit,
    onPingAll: () -> Unit,
    onPingServer: (ProxyProfile) -> Unit,
    onSelectServer: (ProxyProfile) -> Unit
) {
    Card(shape = MaterialTheme.shapes.medium) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = subscription.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${subscription.profiles.size} серверов",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onPingAll, enabled = !busy) {
                    Icon(Icons.Outlined.Bolt, contentDescription = "Пинг всех")
                }
                IconButton(onClick = onRefresh, enabled = !busy) {
                    Icon(Icons.Outlined.Refresh, contentDescription = "Обновить")
                }
                IconButton(onClick = onDelete, enabled = !busy) {
                    Icon(Icons.Outlined.Delete, contentDescription = "Удалить")
                }
            }
            if (subscription.profiles.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                HorizontalDivider()
            }
            subscription.profiles.forEach { server ->
                ServerRow(
                    server = server,
                    selected = server.id == activeProfileId,
                    pinging = server.id in pingingIds,
                    hasPing = pingResults.containsKey(server.id),
                    pingMs = pingResults[server.id],
                    onSelect = { onSelectServer(server) },
                    onPing = { onPingServer(server) }
                )
            }
        }
    }
}

@Composable
private fun ServerRow(
    server: ProxyProfile,
    selected: Boolean,
    pinging: Boolean,
    hasPing: Boolean,
    pingMs: Long?,
    onSelect: () -> Unit,
    onPing: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = flagEmoji(CountryDetector.detect(server.name)),
            style = MaterialTheme.typography.titleMedium
        )
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = server.name,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                color = if (selected) MaterialTheme.colorScheme.secondary
                else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${server.host}:${server.port}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        TextButton(onClick = onPing) {
            Text(pingText(pinging, hasPing, pingMs))
        }
        if (selected) {
            AssistChip(onClick = onSelect, label = { Text("активен") })
        } else {
            OutlinedButton(onClick = onSelect) {
                Text("выбрать")
            }
        }
    }
}

private fun pingText(pinging: Boolean, hasPing: Boolean, pingMs: Long?): String = when {
    pinging -> "…"
    !hasPing -> "пинг"
    pingMs == null -> "—"
    else -> "$pingMs ms"
}
