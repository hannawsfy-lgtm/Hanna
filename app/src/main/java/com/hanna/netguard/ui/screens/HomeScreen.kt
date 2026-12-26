package com.hanna.netguard.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hanna.netguard.R
import com.hanna.netguard.data.local.entity.DeviceEntity
import com.hanna.netguard.data.model.DeviceType
import com.hanna.netguard.ui.components.DeviceIconAvatar
import com.hanna.netguard.ui.components.HannaLogoMark
import com.hanna.netguard.ui.components.RootTransparencyBanner
import com.hanna.netguard.ui.components.StatusPill
import com.hanna.netguard.ui.components.formatKbps
import com.hanna.netguard.ui.theme.HannaIndigo
import com.hanna.netguard.ui.theme.HannaTeal
import com.hanna.netguard.ui.theme.StatusBlocked
import com.hanna.netguard.ui.theme.StatusGuest
import com.hanna.netguard.ui.theme.StatusOnline
import com.hanna.netguard.ui.theme.StatusThrottled
import com.hanna.netguard.ui.theme.StatusWarning
import com.hanna.netguard.ui.viewmodel.DeviceFilter
import com.hanna.netguard.ui.viewmodel.HomeUiState

@Composable
fun HomeScreen(
    uiState: HomeUiState,
    onScanClick: () -> Unit,
    onSearchChange: (String) -> Unit,
    onFilterChange: (DeviceFilter) -> Unit,
    onToggleGuestMode: (Boolean) -> Unit,
    onToggleBlock: (DeviceEntity) -> Unit,
    onDeviceClick: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Brand Header + Scan button
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    HannaLogoMark(size = 40.dp)
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = stringResource(R.string.app_tagline),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Button(
                    onClick = onScanClick,
                    enabled = !uiState.isScanning,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Rounded.Radar, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.btn_scan_now))
                }
            }
        }

        // Network Summary Hero Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = HannaIndigo
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Wifi,
                                contentDescription = null,
                                tint = HannaTeal,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = uiState.routerInfo.ssid,
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        StatusPill(
                            label = uiState.routerInfo.bandLabel,
                            color = HannaTeal
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        MetricColumn(
                            label = stringResource(R.string.label_online),
                            value = stringResource(
                                R.string.label_connected_limit,
                                uiState.onlineCount,
                                uiState.settings.maxAllowedDevices
                            ),
                            valueColor = if (uiState.onlineCount > uiState.settings.maxAllowedDevices) StatusWarning else Color.White
                        )
                        MetricColumn(
                            label = stringResource(R.string.label_blocked),
                            value = uiState.blockedCount.toString(),
                            valueColor = if (uiState.blockedCount > 0) StatusBlocked else Color.White
                        )
                        MetricColumn(
                            label = stringResource(R.string.router_signal),
                            value = "${uiState.routerInfo.signalPercent}%",
                            valueColor = HannaTeal
                        )
                    }

                    if (uiState.isScanning) {
                        Spacer(modifier = Modifier.height(12.dp))
                        LinearProgressIndicator(
                            progress = { uiState.scanProgress },
                            modifier = Modifier.fillMaxWidth(),
                            color = HannaTeal,
                            trackColor = Color.White.copy(alpha = 0.2f)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${stringResource(R.string.status_scanning)} ${(uiState.scanProgress * 100).toInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    }
                }
            }
        }

        // Root transparency banner
        item {
            RootTransparencyBanner(rootStatus = uiState.rootStatus)
        }

        // Guest Mode Quick Toggle Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = Icons.Rounded.NightsStay,
                            contentDescription = null,
                            tint = StatusGuest,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = stringResource(R.string.guest_mode_banner),
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = stringResource(
                                    R.string.guest_mode_desc,
                                    uiState.settings.guestStartHour,
                                    uiState.settings.guestEndHour
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = uiState.settings.guestModeEnabled,
                        onCheckedChange = onToggleGuestMode
                    )
                }
            }
        }

        // Search input
        item {
            OutlinedTextField(
                value = uiState.searchQuery,
                onValueChange = onSearchChange,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                placeholder = { Text(stringResource(R.string.search_devices_hint)) }
            )
        }

        // Filter Chips
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = uiState.activeFilter == DeviceFilter.ALL,
                    onClick = { onFilterChange(DeviceFilter.ALL) },
                    label = { Text(stringResource(R.string.filter_all)) }
                )
                FilterChip(
                    selected = uiState.activeFilter == DeviceFilter.ONLINE,
                    onClick = { onFilterChange(DeviceFilter.ONLINE) },
                    label = { Text(stringResource(R.string.filter_online)) }
                )
                FilterChip(
                    selected = uiState.activeFilter == DeviceFilter.BLOCKED,
                    onClick = { onFilterChange(DeviceFilter.BLOCKED) },
                    label = { Text(stringResource(R.string.filter_blocked)) }
                )
                FilterChip(
                    selected = uiState.activeFilter == DeviceFilter.GUESTS,
                    onClick = { onFilterChange(DeviceFilter.GUESTS) },
                    label = { Text(stringResource(R.string.filter_guests)) }
                )
                FilterChip(
                    selected = uiState.activeFilter == DeviceFilter.UNKNOWN,
                    onClick = { onFilterChange(DeviceFilter.UNKNOWN) },
                    label = { Text(stringResource(R.string.filter_unknown)) }
                )
            }
        }

        if (uiState.filteredDevices.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Text(
                        text = stringResource(R.string.empty_devices),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(24.dp)
                    )
                }
            }
        } else {
            items(uiState.filteredDevices, key = { it.macAddress }) { device ->
                DeviceListCard(
                    device = device,
                    onClick = { onDeviceClick(device.macAddress) },
                    onToggleBlock = { onToggleBlock(device) }
                )
            }
        }
    }
}

@Composable
private fun MetricColumn(label: String, value: String, valueColor: Color) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = Color.White.copy(alpha = 0.72f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            color = valueColor,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun DeviceListCard(
    device: DeviceEntity,
    onClick: () -> Unit,
    onToggleBlock: () -> Unit
) {
    val type = DeviceType.fromKey(device.deviceType)
    val accent = when {
        device.isBlocked -> StatusBlocked
        device.isRouter -> HannaIndigo
        device.isGuest -> StatusGuest
        device.throttleLimitKbps > 0 -> StatusThrottled
        !device.isTrusted && !device.isSelf -> StatusWarning
        else -> MaterialTheme.colorScheme.primary
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DeviceIconAvatar(
                    type = type,
                    accentColor = accent,
                    isOnline = device.isOnline && !device.isBlocked
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = device.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${device.ipAddress} • ${device.vendor}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = device.macAddress,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (!device.isRouter && !device.isSelf) {
                    if (device.isBlocked) {
                        OutlinedButton(
                            onClick = onToggleBlock,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(R.string.btn_unblock), style = MaterialTheme.typography.labelMedium)
                        }
                    } else {
                        Button(
                            onClick = onToggleBlock,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = StatusBlocked),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Icon(Icons.Rounded.Block, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(R.string.btn_block), style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                when {
                    device.isBlocked -> StatusPill(stringResource(R.string.label_blocked), StatusBlocked)
                    device.isOnline -> StatusPill(stringResource(R.string.label_online), StatusOnline)
                    else -> StatusPill(stringResource(R.string.label_offline), Color.Gray)
                }
                if (device.isRouter) StatusPill(stringResource(R.string.label_router), HannaIndigo)
                if (device.isSelf) StatusPill(stringResource(R.string.label_this_device), HannaTeal)
                if (device.isGuest) StatusPill(stringResource(R.string.label_guest), StatusGuest)
                if (device.throttleLimitKbps > 0) {
                    StatusPill(formatKbps(device.throttleLimitKbps), StatusThrottled)
                }
                if (!device.isTrusted && !device.isRouter && !device.isSelf) {
                    StatusPill(stringResource(R.string.label_unknown), StatusWarning)
                }
            }
        }
    }
}
