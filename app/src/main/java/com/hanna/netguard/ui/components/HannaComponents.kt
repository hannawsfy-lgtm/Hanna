package com.hanna.netguard.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.DevicesOther
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.TabletMac
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.hanna.netguard.R
import com.hanna.netguard.data.model.DeviceType
import com.hanna.netguard.data.model.RootStatus
import com.hanna.netguard.ui.theme.HannaIndigo
import com.hanna.netguard.ui.theme.HannaTeal
import com.hanna.netguard.ui.theme.HannaTealLight
import com.hanna.netguard.ui.theme.StatusOnline
import com.hanna.netguard.ui.theme.StatusWarning

/**
 * Custom Hanna shield-radar "H" vector logo drawn with Compose Canvas.
 */
@Composable
fun HannaLogoMark(size: Dp = 64.dp, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        // Rounded squircle base with Midnight Indigo gradient
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFF1E2B52), HannaIndigo)
            ),
            cornerRadius = CornerRadius(w * 0.24f, h * 0.24f),
            size = Size(w, h)
        )

        // Shield outline
        val shield = Path().apply {
            moveTo(w * 0.50f, h * 0.16f)
            lineTo(w * 0.78f, h * 0.27f)
            lineTo(w * 0.78f, h * 0.52f)
            cubicTo(w * 0.78f, h * 0.71f, w * 0.65f, h * 0.83f, w * 0.50f, h * 0.88f)
            cubicTo(w * 0.35f, h * 0.83f, w * 0.22f, h * 0.71f, w * 0.22f, h * 0.52f)
            lineTo(w * 0.22f, h * 0.27f)
            close()
        }
        drawPath(
            path = shield,
            color = HannaTeal,
            style = Stroke(width = w * 0.055f, join = StrokeJoin.Round)
        )

        // Radar / Wi-Fi arc
        val arc = Path().apply {
            moveTo(w * 0.36f, h * 0.40f)
            cubicTo(w * 0.44f, h * 0.33f, w * 0.56f, h * 0.33f, w * 0.64f, h * 0.40f)
        }
        drawPath(
            path = arc,
            color = HannaTealLight,
            style = Stroke(width = w * 0.042f, cap = StrokeCap.Round)
        )

        // Stylized "H"
        val strokeH = w * 0.075f
        drawLine(Color.White, Offset(w * 0.39f, h * 0.47f), Offset(w * 0.39f, h * 0.72f), strokeH, StrokeCap.Round)
        drawLine(Color.White, Offset(w * 0.61f, h * 0.47f), Offset(w * 0.61f, h * 0.72f), strokeH, StrokeCap.Round)
        drawLine(Color.White, Offset(w * 0.39f, h * 0.595f), Offset(w * 0.61f, h * 0.595f), strokeH * 0.85f, StrokeCap.Round)

        // Signal beacon dot
        drawCircle(HannaTeal, radius = w * 0.036f, center = Offset(w * 0.50f, h * 0.295f))
    }
}

fun deviceTypeIcon(type: DeviceType): ImageVector = when (type) {
    DeviceType.SMARTPHONE -> Icons.Rounded.Smartphone
    DeviceType.LAPTOP -> Icons.Rounded.Computer
    DeviceType.SMART_TV -> Icons.Rounded.Tv
    DeviceType.CAMERA -> Icons.Rounded.Videocam
    DeviceType.ROUTER -> Icons.Rounded.Router
    DeviceType.TABLET -> Icons.Rounded.TabletMac
    DeviceType.GAMING_CONSOLE -> Icons.Rounded.SportsEsports
    DeviceType.PRINTER -> Icons.Rounded.Print
    DeviceType.IOT -> Icons.Rounded.Sensors
    DeviceType.UNKNOWN -> Icons.Rounded.DevicesOther
}

@Composable
fun deviceTypeLabel(type: DeviceType): String = when (type) {
    DeviceType.SMARTPHONE -> stringResource(R.string.type_smartphone)
    DeviceType.LAPTOP -> stringResource(R.string.type_laptop)
    DeviceType.SMART_TV -> stringResource(R.string.type_smart_tv)
    DeviceType.CAMERA -> stringResource(R.string.type_camera)
    DeviceType.ROUTER -> stringResource(R.string.type_router)
    DeviceType.TABLET -> stringResource(R.string.type_tablet)
    DeviceType.GAMING_CONSOLE -> stringResource(R.string.type_gaming)
    DeviceType.PRINTER -> stringResource(R.string.type_printer)
    DeviceType.IOT -> stringResource(R.string.type_iot)
    DeviceType.UNKNOWN -> stringResource(R.string.type_unknown)
}

@Composable
fun DeviceIconAvatar(
    type: DeviceType,
    accentColor: Color,
    isOnline: Boolean,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(46.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(accentColor.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = deviceTypeIcon(type),
            contentDescription = deviceTypeLabel(type),
            tint = accentColor,
            modifier = Modifier.size(24.dp)
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(3.dp)
                .size(10.dp)
                .clip(CircleShape)
                .background(if (isOnline) StatusOnline else Color.Gray)
        )
    }
}

@Composable
fun StatusPill(
    label: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = color.copy(alpha = 0.14f)
    ) {
        Text(
            text = label,
            color = color,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun RootTransparencyBanner(
    rootStatus: RootStatus,
    modifier: Modifier = Modifier
) {
    val isRooted = rootStatus == RootStatus.ROOTED
    val tint = if (isRooted) StatusOnline else StatusWarning
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = tint.copy(alpha = 0.12f)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Start
        ) {
            Icon(
                imageVector = if (isRooted) Icons.Rounded.AdminPanelSettings else Icons.Rounded.Info,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(
                        if (isRooted) R.string.root_active_title else R.string.root_missing_title
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(
                        if (isRooted) R.string.root_active_desc else R.string.root_missing_desc
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

fun formatBytes(bytes: Long): String {
    if (bytes < 1024) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024) return String.format("%.1f KB", kb)
    val mb = kb / 1024.0
    if (mb < 1024) return String.format("%.1f MB", mb)
    val gb = mb / 1024.0
    return String.format("%.2f GB", gb)
}

fun formatKbps(kbps: Int): String {
    if (kbps <= 0) return "∞"
    return if (kbps >= 1024) {
        String.format("%.1f Mbps", kbps / 1024.0)
    } else {
        "$kbps Kbps"
    }
}
