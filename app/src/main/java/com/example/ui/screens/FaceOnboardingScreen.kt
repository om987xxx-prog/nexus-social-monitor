package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.FaceScannerView
import com.example.ui.components.NexusHeader
import com.example.ui.theme.SparkSurfaceWhite

@Composable
fun FaceOnboardingScreen(
    isOnline: Boolean,
    isBusy: Boolean,
    errorMessage: String?,
    onCaptureBitmap: (Bitmap) -> Unit,
    onSignOutClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SparkSurfaceWhite)
            .navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        NexusHeader(isOnline = isOnline)

        Column(
            modifier = Modifier
                .weight(1f)
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Step 1 of 1 · First-Time Setup",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = onSignOutClick, enabled = !isBusy) {
                    Text("Switch account")
                }
            }

            Spacer(Modifier.height(6.dp))

            FaceScannerView(
                title = "Quick Face Scan Login",
                subtitle = "Under 16 logs you in as a Child. Age 16 or above logs you in as a Parent. This happens only once.",
                scanButtonLabel = "Scan Face & Continue",
                isBusy = isBusy,
                errorMessage = errorMessage,
                onBitmapCaptured = onCaptureBitmap
            )
        }
    }
}
