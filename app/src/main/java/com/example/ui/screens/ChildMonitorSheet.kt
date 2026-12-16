package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.components.FaceScannerView
import com.example.ui.theme.SparkAquaCard
import com.example.ui.theme.SparkMintCard
import com.example.ui.theme.SparkNavBarBg
import com.example.ui.theme.SparkTealPrimary
import com.example.ui.theme.SparkYellowCard
import com.example.viewmodel.ParentalUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChildMonitorSheet(
    childName: String,
    linkedParentCount: Int,
    state: ParentalUiState,
    onDismiss: () -> Unit,
    onOpenRevealScanner: () -> Unit,
    onDismissRevealScanner: () -> Unit,
    onVerifyParentFaceBitmap: (android.graphics.Bitmap) -> Unit,
    onHideRevealedId: () -> Unit,
    onSyncNow: () -> Unit,
    onRefreshPermissions: () -> Unit,
    onSignOut: () -> Unit,
    usageAccessIntent: () -> android.content.Intent,
    accessibilityIntent: () -> android.content.Intent
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    if (state.showRevealIdScanner) {
        Dialog(
            onDismissRequest = onDismissRevealScanner,
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Box(modifier = Modifier.padding(20.dp)) {
                    FaceScannerView(
                        title = "Parent Face Verification",
                        subtitle = "Only a verified parent (16+) can reveal this Child ID.",
                        scanButtonLabel = "Verify Parent Face",
                        isBusy = state.revealScanBusy,
                        errorMessage = state.revealScanError,
                        onBitmapCaptured = onVerifyParentFaceBitmap,
                        secondaryButtonLabel = "Cancel",
                        onSecondaryClick = onDismissRevealScanner
                    )
                }
            }
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Shield,
                    contentDescription = null,
                    tint = SparkTealPrimary,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "$childName · Child Protection",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (linkedParentCount > 0) {
                            "Linked with $linkedParentCount parent account(s)"
                        } else {
                            "Not linked to a parent yet"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            // Protected Child ID Card (hidden unless Parent completes live face scan)
            Card(
                colors = CardDefaults.cardColors(containerColor = SparkNavBarBg.copy(alpha = 0.55f)),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, tint = Color(0xFF143554))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Protected Child ID",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF143554)
                        )
                    }
                    Spacer(Modifier.height(6.dp))

                    val revealed = state.revealedChildId
                    if (revealed != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color.White, RoundedCornerShape(14.dp))
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = revealed,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = SparkTealPrimary,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("revealed_child_id_text")
                            )
                            IconButton(
                                onClick = { clipboard.setText(AnnotatedString(revealed)) }
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy Child ID")
                            }
                            IconButton(onClick = onHideRevealedId) {
                                Icon(Icons.Rounded.VisibilityOff, contentDescription = "Hide Child ID")
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Enter this ID on the Parent device under Parental Controls to link reports.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF234766)
                        )
                    } else {
                        Text(
                            text = "ID Hidden: ••-••••••",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1D466E)
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "For safety, the Child ID stays hidden unless a parent scans their face.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF234766)
                        )
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = onOpenRevealScanner,
                            colors = ButtonDefaults.buttonColors(containerColor = SparkTealPrimary),
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("reveal_child_id_button")
                        ) {
                            Icon(Icons.Rounded.Face, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Parent: Scan Face to Reveal ID")
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            Text(
                text = "Social Media & Behavior Monitoring",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(8.dp))

            PermissionStatusCard(
                title = "1. App Usage Access",
                description = "Measures time spent in social media, video, search engines, and browsers.",
                enabled = state.usageAccessEnabled,
                onEnableClick = { context.startActivity(usageAccessIntent()) }
            )

            Spacer(Modifier.height(10.dp))

            PermissionStatusCard(
                title = "2. Watched Content & Search Monitor",
                description = "Captures visible video titles and search queries in social & browser apps so parents get behavioral insights. Password fields are always skipped.",
                enabled = state.contentMonitorEnabled,
                onEnableClick = { context.startActivity(accessibilityIntent()) }
            )

            Spacer(Modifier.height(12.dp))

            Surface(
                color = SparkAquaCard.copy(alpha = 0.25f),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Today's Device Telemetry",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF123656)
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "${state.localApps.size} monitored apps · ${state.localWatchedEvents.size} watched titles · ${state.localSearchEvents.size} search queries",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF1E4466)
                    )
                    if (!state.syncStatusMessage.isNullOrBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = state.syncStatusMessage,
                            style = MaterialTheme.typography.labelMedium,
                            color = SparkTealPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onRefreshPermissions,
                    enabled = !state.syncBusy,
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text("Check Status")
                }

                Button(
                    onClick = onSyncNow,
                    enabled = !state.syncBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = SparkTealPrimary),
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier
                        .weight(1.2f)
                        .height(48.dp)
                        .testTag("sync_child_report_button")
                ) {
                    if (state.syncBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Syncing...")
                    } else {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Sync Report")
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            TextButton(
                onClick = onSignOut,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Sign out (${childName})")
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun PermissionStatusCard(
    title: String,
    description: String,
    enabled: Boolean,
    onEnableClick: () -> Unit
) {
    Surface(
        color = if (enabled) SparkMintCard.copy(alpha = 0.5f) else SparkYellowCard.copy(alpha = 0.7f),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (enabled) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = "Active",
                            tint = SparkTealPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.width(10.dp))
            OutlinedButton(
                onClick = onEnableClick,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.height(48.dp)
            ) {
                Text(if (enabled) "Active" else "Enable")
            }
        }
    }
}
