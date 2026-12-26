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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hanna.netguard.R
import com.hanna.netguard.data.model.RouterInfo
import com.hanna.netguard.ui.components.StatusPill
import com.hanna.netguard.ui.components.formatBytes
import com.hanna.netguard.ui.theme.HannaIndigo
import com.hanna.netguard.ui.theme.HannaTeal
import com.hanna.netguard.ui.theme.StatusOnline
import com.hanna.netguard.ui.theme.StatusWarning

@Composable
fun RouterScreen(
    routerInfo: RouterInfo,
    isProbingUpnp: Boolean,
    onProbeUpnp: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = stringResource(R.string.router_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        // Router Signal Hero Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = HannaIndigo
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = HannaTeal.copy(alpha = 0.2f),
                            modifier = Modifier.size(50.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Router,
                                contentDescription = null,
                                tint = HannaTeal,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = routerInfo.ssid,
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White
                            )
                            Text(
                                text = "${routerInfo.gatewayIp} • ${routerInfo.bandLabel}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.78f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.router_signal),
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.8f)
                        )
                        Text(
                            text = "${routerInfo.signalPercent}% (${routerInfo.rssiDbm} dBm)",
                            style = MaterialTheme.typography.labelMedium,
                            color = HannaTeal
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { routerInfo.signalPercent / 100f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp),
                        color = HannaTeal,
                        trackColor = Color.White.copy(alpha = 0.2f)
                    )
                }
            }
        }

        // Core Wi-Fi Metrics
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    RouterRow(stringResource(R.string.router_connected), routerInfo.connectedCount.toString())
                    RouterRow(stringResource(R.string.router_band), routerInfo.bandLabel)
                    RouterRow(stringResource(R.string.router_speed), "${routerInfo.linkSpeedMbps} Mbps")
                    RouterRow(stringResource(R.string.router_gateway), routerInfo.gatewayIp)
                    RouterRow(stringResource(R.string.router_local_ip), routerInfo.localIp)
                    RouterRow(stringResource(R.string.router_subnet), routerInfo.subnetMask)
                    RouterRow(stringResource(R.string.router_dns), routerInfo.dnsPrimary)
                    RouterRow(stringResource(R.string.router_bssid), routerInfo.bssid)
                }
            }
        }

        // Optional UPnP / TR-064 Card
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
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.Wifi, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.router_upnp_title),
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        if (routerInfo.upnpLastCheckedMs > 0L) {
                            StatusPill(
                                label = stringResource(
                                    if (routerInfo.upnpSupported || routerInfo.tr064Supported) R.string.router_upnp_supported
                                    else R.string.router_upnp_not_supported
                                ),
                                color = if (routerInfo.upnpSupported || routerInfo.tr064Supported) StatusOnline else StatusWarning
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.router_upnp_disclaimer),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (routerInfo.upnpSupported || routerInfo.tr064Supported) {
                        Spacer(modifier = Modifier.height(10.dp))
                        routerInfo.upnpModelName?.let {
                            RouterRow(stringResource(R.string.router_model), "${routerInfo.upnpManufacturer.orEmpty()} $it".trim())
                        }
                        routerInfo.upnpWanStatus?.let {
                            RouterRow(stringResource(R.string.router_wan_status), it)
                        }
                        routerInfo.upnpDownstreamBytes?.let {
                            RouterRow(stringResource(R.string.detail_download), formatBytes(it))
                        }
                        routerInfo.upnpUpstreamBytes?.let {
                            RouterRow(stringResource(R.string.detail_upload), formatBytes(it))
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = onProbeUpnp,
                        enabled = !isProbingUpnp,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        if (isProbingUpnp) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.router_upnp_probe))
                    }
                }
            }
        }
    }
}

@Composable
private fun RouterRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
