package com.hanna.netguard.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.hanna.netguard.R
import com.hanna.netguard.data.model.AppSettings
import com.hanna.netguard.data.model.RootStatus
import com.hanna.netguard.ui.components.RootTransparencyBanner

@Composable
fun SettingsScreen(
    settings: AppSettings,
    rootStatus: RootStatus,
    onMaxDevicesChange: (Int) -> Unit,
    onAutoBlockChange: (Boolean) -> Unit,
    onUnknownAlertsChange: (Boolean) -> Unit,
    onScanIntervalChange: (Int) -> Unit,
    onGuestModeChange: (Boolean) -> Unit,
    onGuestWindowChange: (Int, Int) -> Unit,
    onLanguageChange: (String) -> Unit,
    onRecheckRoot: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        // Network Limits Section
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(stringResource(R.string.settings_limit_section), style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(stringResource(R.string.settings_max_devices), style = MaterialTheme.typography.bodyLarge)
                        Text(
                            text = "${settings.maxAllowedDevices}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = settings.maxAllowedDevices.toFloat(),
                        onValueChange = { onMaxDevicesChange(it.toInt()) },
                        valueRange = 2f..32f,
                        steps = 29
                    )

                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.settings_auto_block), style = MaterialTheme.typography.bodyLarge)
                            Text(
                                stringResource(R.string.settings_auto_block_desc),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = settings.autoBlockOverLimit,
                            onCheckedChange = onAutoBlockChange
                        )
                    }
                }
            }
        }

        // Alerts & Background Scan Section
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(stringResource(R.string.settings_alerts_section), style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.settings_unknown_alerts), style = MaterialTheme.typography.bodyLarge)
                            Text(
                                stringResource(R.string.settings_unknown_alerts_desc),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = settings.unknownDeviceAlerts,
                            onCheckedChange = onUnknownAlertsChange
                        )
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))

                    Text(stringResource(R.string.settings_scan_interval), style = MaterialTheme.typography.bodyLarge)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(15, 30, 60).forEach { minutes ->
                            FilterChip(
                                selected = settings.backgroundScanMinutes == minutes,
                                onClick = { onScanIntervalChange(minutes) },
                                label = { Text(stringResource(R.string.settings_scan_every_min, minutes)) }
                            )
                        }
                    }
                }
            }
        }

        // Guest Mode Section
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(stringResource(R.string.settings_guest_section), style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(stringResource(R.string.settings_guest_enable), style = MaterialTheme.typography.bodyLarge)
                        Switch(
                            checked = settings.guestModeEnabled,
                            onCheckedChange = onGuestModeChange
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(stringResource(R.string.settings_guest_start), style = MaterialTheme.typography.bodyMedium)
                        Text("${settings.guestStartHour.toString().padStart(2, '0')}:00", style = MaterialTheme.typography.labelMedium)
                    }
                    Slider(
                        value = settings.guestStartHour.toFloat(),
                        onValueChange = { onGuestWindowChange(it.toInt(), settings.guestEndHour) },
                        valueRange = 0f..23f,
                        steps = 22
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(stringResource(R.string.settings_guest_end), style = MaterialTheme.typography.bodyMedium)
                        Text("${settings.guestEndHour.toString().padStart(2, '0')}:00", style = MaterialTheme.typography.labelMedium)
                    }
                    Slider(
                        value = settings.guestEndHour.toFloat(),
                        onValueChange = { onGuestWindowChange(settings.guestStartHour, it.toInt()) },
                        valueRange = 0f..23f,
                        steps = 22
                    )
                }
            }
        }

        // Language Section (AR / EN)
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(stringResource(R.string.settings_language_section), style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FilterChip(
                            selected = settings.languageTag == "ar",
                            onClick = { onLanguageChange("ar") },
                            label = { Text(stringResource(R.string.settings_lang_ar)) }
                        )
                        FilterChip(
                            selected = settings.languageTag == "en",
                            onClick = { onLanguageChange("en") },
                            label = { Text(stringResource(R.string.settings_lang_en)) }
                        )
                    }
                }
            }
        }

        // Root & Diagnostics
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(stringResource(R.string.settings_root_section), style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(10.dp))
                    RootTransparencyBanner(rootStatus = rootStatus)
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onRecheckRoot,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(stringResource(R.string.settings_recheck_root))
                    }
                }
            }
        }
    }
}
