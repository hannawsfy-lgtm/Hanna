package com.hanna.netguard.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hanna.netguard.R
import com.hanna.netguard.data.local.entity.ConnectionLogEntity
import com.hanna.netguard.data.local.entity.DeviceEntity
import com.hanna.netguard.data.local.entity.TrafficSampleEntity
import com.hanna.netguard.data.model.AppSettings
import com.hanna.netguard.data.model.DeviceType
import com.hanna.netguard.ui.components.DeviceIconAvatar
import com.hanna.netguard.ui.components.deviceTypeIcon
import com.hanna.netguard.ui.components.deviceTypeLabel
import com.hanna.netguard.ui.components.formatBytes
import com.hanna.netguard.ui.components.formatKbps
import com.hanna.netguard.ui.theme.HannaIndigo
import com.hanna.netguard.ui.theme.HannaTeal
import com.hanna.netguard.ui.theme.StatusBlocked
import com.hanna.netguard.ui.theme.StatusGuest
import com.hanna.netguard.ui.theme.StatusOnline
import com.hanna.netguard.ui.theme.StatusThrottled
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeviceDetailScreen(
    device: DeviceEntity?,
    logs: List<ConnectionLogEntity>,
    trafficSamples: List<TrafficSampleEntity>,
    settings: AppSettings,
    onBack: () -> Unit,
    onToggleBlock: (DeviceEntity) -> Unit,
    onSetThrottle: (Int) -> Unit,
    onUpdateIdentity: (String, DeviceType) -> Unit,
    onSetGuestPolicy: (Boolean, Int?, Int?) -> Unit,
    onSetTrusted: (Boolean) -> Unit
) {
    if (device == null) {
        Column(modifier = Modifier.fillMaxSize()) {
            TopAppBar(
                title = { Text(stringResource(R.string.detail_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
                    }
                }
            )
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Device not found")
            }
        }
        return
    }

    var aliasInput by remember(device.macAddress) { mutableStateOf(device.customAlias ?: device.hostname ?: "") }
    var selectedType by remember(device.macAddress, device.deviceType) {
        mutableStateOf(DeviceType.fromKey(device.deviceType))
    }
    var throttleSlider by remember(device.macAddress, device.throttleLimitKbps) {
        mutableFloatStateOf(device.throttleLimitKbps.toFloat())
    }

    LaunchedEffect(device.customAlias) {
        if (device.customAlias != null && aliasInput.isBlank()) {
            aliasInput = device.customAlias
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(device.displayName, maxLines = 1) },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Identity Header
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            DeviceIconAvatar(
                                type = selectedType,
                                accentColor = if (device.isBlocked) StatusBlocked else MaterialTheme.colorScheme.primary,
                                isOnline = device.isOnline && !device.isBlocked
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(device.displayName, style = MaterialTheme.typography.titleLarge)
                                Text(
                                    text = "${device.vendor} • ${device.ipAddress}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = aliasInput,
                                onValueChange = { aliasInput = it },
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                                label = { Text(stringResource(R.string.detail_edit_name)) }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = { onUpdateIdentity(aliasInput, selectedType) },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(stringResource(R.string.detail_save_name))
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = stringResource(R.string.detail_device_type),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            DeviceType.entries.forEach { type ->
                                FilterChip(
                                    selected = selectedType == type,
                                    onClick = {
                                        selectedType = type
                                        onUpdateIdentity(aliasInput, type)
                                    },
                                    leadingIcon = {
                                        Icon(
                                            deviceTypeIcon(type),
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    label = { Text(deviceTypeLabel(type)) }
                                )
                            }
                        }
                    }
                }
            }

            // Block / Unblock Control Card
            if (!device.isRouter && !device.isSelf) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = stringResource(R.string.detail_block_title),
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.detail_block_desc),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            if (device.isBlocked) {
                                OutlinedButton(
                                    onClick = { onToggleBlock(device) },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(stringResource(R.string.btn_unblock))
                                }
                            } else {
                                Button(
                                    onClick = { onToggleBlock(device) },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = StatusBlocked)
                                ) {
                                    Icon(Icons.Rounded.Block, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(stringResource(R.string.btn_block))
                                }
                            }
                        }
                    }
                }

                // Bandwidth Throttling Card
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Speed, contentDescription = null, tint = StatusThrottled)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = stringResource(R.string.detail_throttle_title),
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                }
                                Text(
                                    text = if (throttleSlider.toInt() <= 0) {
                                        stringResource(R.string.detail_throttle_unlimited)
                                    } else {
                                        formatKbps(throttleSlider.toInt())
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = StatusThrottled
                                )
                            }

                            Spacer(modifier = Modifier.height(6.dp))
                            Slider(
                                value = throttleSlider,
                                onValueChange = { throttleSlider = it },
                                onValueChangeFinished = { onSetThrottle(throttleSlider.toInt()) },
                                valueRange = 0f..10240f,
                                steps = 19
                            )

                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(0, 256, 512, 1024, 2048, 5120).forEach { preset ->
                                    FilterChip(
                                        selected = device.throttleLimitKbps == preset,
                                        onClick = {
                                            throttleSlider = preset.toFloat()
                                            onSetThrottle(preset)
                                        },
                                        label = {
                                            Text(
                                                if (preset == 0) stringResource(R.string.detail_throttle_unlimited)
                                                else formatKbps(preset)
                                            )
                                        }
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = stringResource(R.string.detail_throttle_note),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Guest Mode & Trusted toggles
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(stringResource(R.string.detail_guest_title), style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = stringResource(
                                            R.string.detail_guest_window,
                                            device.guestAllowedStartHour ?: settings.guestStartHour,
                                            device.guestAllowedEndHour ?: settings.guestEndHour
                                        ),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = StatusGuest
                                    )
                                }
                                Switch(
                                    checked = device.isGuest,
                                    onCheckedChange = { enabled ->
                                        onSetGuestPolicy(enabled, settings.guestStartHour, settings.guestEndHour)
                                    }
                                )
                            }

                            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(stringResource(R.string.detail_trusted), style = MaterialTheme.typography.titleMedium)
                                Switch(
                                    checked = device.isTrusted,
                                    onCheckedChange = onSetTrusted
                                )
                            }
                        }
                    }
                }
            }

            // Network Details Card
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(stringResource(R.string.detail_network_info), style = MaterialTheme.typography.titleMedium)
                        InfoLine(stringResource(R.string.detail_ip), device.ipAddress)
                        InfoLine(stringResource(R.string.detail_mac), device.macAddress)
                        InfoLine(stringResource(R.string.detail_vendor), device.vendor)
                        InfoLine(stringResource(R.string.detail_source), device.discoverySource)
                    }
                }
            }

            // Data Usage Card
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(stringResource(R.string.detail_usage_title), style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(stringResource(R.string.detail_download), style = MaterialTheme.typography.labelMedium, color = HannaTeal)
                                Text(formatBytes(device.totalRxBytes), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(stringResource(R.string.detail_upload), style = MaterialTheme.typography.labelMedium, color = HannaIndigo)
                                Text(formatBytes(device.totalTxBytes), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            }
                        }

                        if (trafficSamples.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(12.dp))
                            val maxVal = trafficSamples.maxOf { it.rxBytesDelta + it.txBytesDelta }.coerceAtLeast(1L)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.Bottom
                            ) {
                                trafficSamples.take(16).reversed().forEach { sample ->
                                    val fraction = ((sample.rxBytesDelta + sample.txBytesDelta).toFloat() / maxVal).coerceIn(0.08f, 1f)
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height((54 * fraction).dp)
                                            .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                            .background(HannaTeal)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Connection History
            item {
                Text(
                    text = stringResource(R.string.detail_history_title),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            if (logs.isEmpty()) {
                item {
                    Text(
                        text = stringResource(R.string.detail_no_history),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(logs.take(15), key = { it.id }) { log ->
                    val timeFmt = remember { SimpleDateFormat("dd MMM HH:mm", Locale.getDefault()) }
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(log.eventType, style = MaterialTheme.typography.labelMedium, color = StatusOnline)
                                if (log.detail.isNotBlank()) {
                                    Text(
                                        log.detail,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Text(
                                text = timeFmt.format(Date(log.timestampMs)),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
