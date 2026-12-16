package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FamilyRestroom
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.BehaviorRiskLevel
import com.example.data.ChildProfile
import com.example.data.DailyUsageReport
import com.example.data.ReportCodec
import com.example.ui.theme.SparkAquaCard
import com.example.ui.theme.SparkBadgePeach
import com.example.ui.theme.SparkMintCard
import com.example.ui.theme.SparkNavBarBg
import com.example.ui.theme.SparkTealPrimary
import com.example.ui.theme.SparkYellowCard
import com.example.viewmodel.ParentalUiState

@Composable
fun ParentDashboardScreen(
    parentName: String,
    state: ParentalUiState,
    onLinkCodeChange: (String) -> Unit,
    onLinkChildClick: () -> Unit,
    onSelectChild: (String) -> Unit,
    onUnlinkChild: (String) -> Unit,
    onRefreshInsights: () -> Unit,
    onSignOut: () -> Unit
) {
    var showAddForm by remember(state.linkedChildren.size) {
        mutableStateOf(state.linkedChildren.isEmpty())
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Parental Controls",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF143554)
                    )
                    Text(
                        text = "Signed in as $parentName · ${state.linkedChildren.size} linked child(ren)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(
                    onClick = { showAddForm = !showAddForm },
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(
                        imageVector = if (showAddForm) Icons.Rounded.Close else Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(if (showAddForm) "Hide" else "Add Child")
                }
                IconButton(onClick = onSignOut) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = "Sign out"
                    )
                }
            }
        }

        if (showAddForm) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = SparkNavBarBg.copy(alpha = 0.55f)),
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Link a Child by Unique ID",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF143554)
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "On your child's device, open Child Protection and scan a parent face to reveal their unique ID (e.g., AS-482917). You can add as many children as needed.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF234766)
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = state.linkCodeInput,
                                onValueChange = onLinkCodeChange,
                                label = { Text("Child ID") },
                                placeholder = { Text("AS-482917") },
                                singleLine = true,
                                enabled = !state.linkingBusy,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("parent_link_child_input")
                            )
                            Button(
                                onClick = onLinkChildClick,
                                enabled = !state.linkingBusy && state.linkCodeInput.isNotBlank(),
                                colors = ButtonDefaults.buttonColors(containerColor = SparkTealPrimary),
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier
                                    .height(54.dp)
                                    .testTag("link_child_button")
                            ) {
                                if (state.linkingBusy) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        color = Color.White,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Text("Link")
                                }
                            }
                        }

                        if (!state.linkError.isNullOrBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = state.linkError,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFB3261E)
                            )
                        }
                        if (!state.linkSuccessMessage.isNullOrBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = state.linkSuccessMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = SparkTealPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        if (state.linkedChildren.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = SparkYellowCard.copy(alpha = 0.65f)),
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FamilyRestroom,
                            contentDescription = null,
                            tint = Color(0xFF4A3500),
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "No Children Linked Yet",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Enter a Child ID above to start receiving real social media usage, watched content, search activity, and behavioral reports.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF4A3500)
                        )
                    }
                }
            }
        } else {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(state.linkedChildren, key = { it.childCode }) { childRef ->
                        val selected = childRef.childCode == state.selectedChildCode
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectChild(childRef.childCode) },
                            label = {
                                Text(
                                    text = "${childRef.childName} (${childRef.childCode})",
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = SparkTealPrimary,
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier.height(48.dp)
                        )
                    }
                }
            }

            val profile = state.selectedChildProfile
            if (profile != null) {
                item {
                    BehaviorInsightCard(
                        profile = profile,
                        refreshBusy = state.reportRefreshBusy,
                        refreshError = state.reportRefreshError,
                        onRefreshInsights = onRefreshInsights,
                        onUnlink = { onUnlinkChild(profile.childCode) }
                    )
                }

                item {
                    ScreenTimeBreakdownCard(profile = profile)
                }

                item {
                    AppsUsedCard(profile = profile)
                }

                item {
                    WatchedContentCard(profile = profile)
                }

                item {
                    SearchHistoryCard(profile = profile)
                }

                if (state.selectedChildReports.isNotEmpty()) {
                    item {
                        DailyHistoryCard(reports = state.selectedChildReports)
                    }
                }
            } else {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = SparkTealPrimary)
                    }
                }
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
private fun BehaviorInsightCard(
    profile: ChildProfile,
    refreshBusy: Boolean,
    refreshError: String?,
    onRefreshInsights: () -> Unit,
    onUnlink: () -> Unit
) {
    val risk = BehaviorRiskLevel.fromWire(profile.behaviorRiskLevel)
    val badgeColor = when (risk) {
        BehaviorRiskLevel.LOW -> SparkMintCard
        BehaviorRiskLevel.MODERATE -> SparkYellowCard
        BehaviorRiskLevel.ELEVATED -> SparkBadgePeach
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = SparkAquaCard.copy(alpha = 0.25f)),
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(SparkTealPrimary),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = profile.initials,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = profile.childName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "ID: ${profile.childCode}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(color = badgeColor, shape = RoundedCornerShape(12.dp)) {
                    Text(
                        text = risk.label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Psychology, contentDescription = null, tint = SparkTealPrimary, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Behavioral & Emotional Insights",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = profile.behaviorSummary.ifBlank { "No behavior summary generated yet." },
                style = MaterialTheme.typography.bodyMedium
            )

            if (profile.behaviorSignals.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Text("Observed Patterns:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                profile.behaviorSignals.forEach { signal ->
                    Text("• $signal", style = MaterialTheme.typography.bodySmall)
                }
            }

            if (profile.parentTips.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Text("Helpful Conversation Starters:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                profile.parentTips.forEach { tip ->
                    Text("• $tip", style = MaterialTheme.typography.bodySmall)
                }
            }

            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    color = if (profile.usageAccessEnabled) SparkMintCard.copy(alpha = 0.7f) else SparkYellowCard,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = if (profile.usageAccessEnabled) "Usage Access: Active" else "Usage Access: Off on child",
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Surface(
                    color = if (profile.contentMonitorEnabled) SparkMintCard.copy(alpha = 0.7f) else SparkYellowCard,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = if (profile.contentMonitorEnabled) "Watch/Search: Active" else "Watch/Search: Off on child",
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            if (!refreshError.isNullOrBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(refreshError, style = MaterialTheme.typography.bodySmall, color = Color(0xFFB3261E))
            }

            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onRefreshInsights,
                    enabled = !refreshBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = SparkTealPrimary),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    if (refreshBusy) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Color.White, strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("Analyzing...")
                    } else {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Refresh AI Insight")
                    }
                }
                TextButton(onClick = onUnlink, modifier = Modifier.height(48.dp)) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Unlink")
                }
            }
        }
    }
}

@Composable
private fun ScreenTimeBreakdownCard(profile: ChildProfile) {
    val total = profile.totalScreenMinutesToday.coerceAtLeast(1L).toFloat()
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF6FAFD)),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Smartphone, contentDescription = null, tint = SparkTealPrimary)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Today's Digital Activity (${profile.totalScreenMinutesToday}m total)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.height(12.dp))
            CategoryBarRow("Social Media", profile.socialMediaMinutesToday, total, Color(0xFF0E6BA8))
            Spacer(Modifier.height(8.dp))
            CategoryBarRow("Video & Streaming", profile.videoMinutesToday, total, Color(0xFF228B7A))
            Spacer(Modifier.height(8.dp))
            CategoryBarRow("Search & Browsers", profile.searchBrowserMinutesToday, total, Color(0xFFD97706))
        }
    }
}

@Composable
private fun CategoryBarRow(label: String, minutes: Long, total: Float, barColor: Color) {
    val fraction = if (minutes <= 0L) 0f else (minutes / total).coerceIn(0.03f, 1f)
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
            Text("${minutes}m", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { fraction },
            color = barColor,
            trackColor = barColor.copy(alpha = 0.16f),
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(6.dp))
        )
    }
}

@Composable
private fun AppsUsedCard(profile: ChildProfile) {
    val decodedApps = remember(profile.topAppsSummary) {
        profile.topAppsSummary.mapNotNull { ReportCodec.decodeAppUsage(it) }
    }
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF6FAFD)),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Shield, contentDescription = null, tint = SparkTealPrimary)
                Spacer(Modifier.width(8.dp))
                Text("Monitored Apps Used Today", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(8.dp))
            if (decodedApps.isEmpty()) {
                Text(
                    text = if (profile.usageAccessEnabled) {
                        "No foreground app activity recorded yet today."
                    } else {
                        "Waiting for Usage Access to be enabled on ${profile.childName}'s device."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                decodedApps.take(12).forEach { app ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 5.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(app.appName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = "${app.category.displayName} · ${app.launchCount} opens",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(color = SparkNavBarBg, shape = RoundedCornerShape(10.dp)) {
                            Text(
                                text = "${app.minutesUsed}m",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WatchedContentCard(profile: ChildProfile) {
    val items = remember(profile.recentWatchedItems) {
        profile.recentWatchedItems.mapNotNull { ReportCodec.decodeContentEvent(it, "WATCHED") }
    }
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF6FAFD)),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.PlayCircleOutline, contentDescription = null, tint = SparkTealPrimary)
                Spacer(Modifier.width(8.dp))
                Text("What ${profile.childName} Watched", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(8.dp))
            if (items.isEmpty()) {
                Text(
                    text = if (profile.contentMonitorEnabled) {
                        "No video or social feed titles captured yet today."
                    } else {
                        "Enable Watched Content & Search Monitor in Accessibility Settings on ${profile.childName}'s device to capture watched titles."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                items.take(15).forEach { ev ->
                    Row(modifier = Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.Top) {
                        Surface(color = SparkMintCard, shape = RoundedCornerShape(8.dp)) {
                            Text(
                                text = ev.appName,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(ev.content, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchHistoryCard(profile: ChildProfile) {
    val items = remember(profile.recentSearchQueries) {
        profile.recentSearchQueries.mapNotNull { ReportCodec.decodeContentEvent(it, "SEARCH") }
    }
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF6FAFD)),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Search, contentDescription = null, tint = SparkTealPrimary)
                Spacer(Modifier.width(8.dp))
                Text("Search Engine & In-App Searches", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(8.dp))
            if (items.isEmpty()) {
                Text(
                    text = "No search queries captured yet today.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                items.take(15).forEach { ev ->
                    Row(modifier = Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.Top) {
                        Surface(color = SparkYellowCard, shape = RoundedCornerShape(8.dp)) {
                            Text(
                                text = ev.appName,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(ev.content, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyHistoryCard(reports: List<DailyUsageReport>) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF6FAFD)),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Daily Report History", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            reports.take(7).forEach { rep ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(rep.reportDate, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                    Text(
                        text = "${rep.totalScreenMinutes}m total · ${rep.socialMediaMinutes}m social · ${BehaviorRiskLevel.fromWire(rep.behaviorRiskLevel).label}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
