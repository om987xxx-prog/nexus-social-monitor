package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.SparkHeaderBlue
import com.example.ui.theme.SparkHeaderNavy
import com.example.ui.theme.SparkInk
import com.example.ui.theme.SparkNavActivePill
import com.example.ui.theme.SparkNavBarBg
import com.example.ui.theme.SparkNavText
import com.example.ui.theme.SparkPrivacyBlue
import com.example.ui.theme.SparkPrivacyLightBlue
import com.example.viewmodel.NexusTab

@Composable
fun NexusHeader(
    isOnline: Boolean,
    modifier: Modifier = Modifier,
    roleActionLabel: String? = null,
    onRoleActionClick: (() -> Unit)? = null
) {
    Surface(
        color = SparkHeaderBlue,
        shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                NexusEmblem(modifier = Modifier.size(40.dp))
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "NEXUS",
                        style = MaterialTheme.typography.headlineLarge.copy(
                            color = SparkHeaderNavy,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 27.sp
                        )
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!isOnline) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color.White.copy(alpha = 0.85f))
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CloudOff,
                            contentDescription = "Offline mode",
                            tint = SparkHeaderNavy,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Offline",
                            style = MaterialTheme.typography.labelMedium.copy(color = SparkHeaderNavy)
                        )
                    }
                }

                if (!roleActionLabel.isNullOrBlank() && onRoleActionClick != null) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color.White.copy(alpha = 0.9f))
                            .clickable(onClick = onRoleActionClick)
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .testTag("header_role_action_button"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = roleActionLabel,
                            style = MaterialTheme.typography.labelLarge.copy(
                                color = SparkHeaderNavy,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun NexusEmblem(modifier: Modifier = Modifier) {
    Canvas(
        modifier = modifier.semantics {
            contentDescription = "NEXUS glowing star shield emblem"
        }
    ) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f

        val outerPath = Path().apply {
            moveTo(cx, h * 0.04f)
            lineTo(w * 0.85f, h * 0.22f)
            lineTo(w * 0.96f, cy)
            lineTo(w * 0.85f, h * 0.78f)
            lineTo(cx, h * 0.96f)
            lineTo(w * 0.15f, h * 0.78f)
            lineTo(w * 0.04f, cy)
            lineTo(w * 0.15f, h * 0.22f)
            close()
        }
        drawPath(
            path = outerPath,
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFF1E3A8A), Color(0xFF06B6D4), Color(0xFF312E81)),
                start = Offset.Zero,
                end = Offset(w, h)
            )
        )
        drawPath(
            path = outerPath,
            color = Color(0xFF67E8F9),
            style = Stroke(width = w * 0.06f)
        )

        val starPath = Path().apply {
            moveTo(cx, h * 0.18f)
            lineTo(cx + w * 0.10f, cy - h * 0.10f)
            lineTo(w * 0.82f, cy)
            lineTo(cx + w * 0.10f, cy + h * 0.10f)
            lineTo(cx, h * 0.82f)
            lineTo(cx - w * 0.10f, cy + h * 0.10f)
            lineTo(w * 0.18f, cy)
            lineTo(cx - w * 0.10f, cy - h * 0.10f)
            close()
        }
        drawPath(
            path = starPath,
            brush = Brush.radialGradient(
                colors = listOf(Color.White, Color(0xFF67E8F9)),
                center = Offset(cx, cy),
                radius = w * 0.38f
            )
        )
    }
}

@Composable
fun NexusTopNavBar(
    currentTab: NexusTab,
    onTabSelected: (NexusTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .clip(RoundedCornerShape(50))
            .background(SparkNavBarBg)
            .padding(horizontal = 6.dp, vertical = 5.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            NexusTab.entries.forEach { tab ->
                val selected = tab == currentTab
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clip(RoundedCornerShape(50))
                        .background(if (selected) SparkNavActivePill else Color.Transparent)
                        .clickable(
                            role = Role.Tab,
                            onClick = { onTabSelected(tab) }
                        )
                        .testTag("tab_${tab.name.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = tab.label,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 15.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                            color = if (selected) SparkHeaderNavy else SparkNavText
                        )
                    )
                }
            }
        }
    }
}

@Composable
fun NexusPrivacyBanner(
    currentTab: NexusTab,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isBrightVariant = currentTab == NexusTab.SUPPORT || currentTab == NexusTab.LEARN
    val bgColor = if (isBrightVariant) SparkPrivacyBlue else SparkPrivacyLightBlue
    val contentColor = if (isBrightVariant) Color.White else SparkInk

    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 18.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(50))
                .background(bgColor)
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp)
                .testTag("privacy_banner_button"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Filled.Lock,
                contentDescription = "Privacy settings and session clear",
                tint = if (isBrightVariant) Color.White else SparkHeaderNavy,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Not saved on device · Tap for AI privacy & clear",
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = contentColor
                )
            )
        }
    }
}
