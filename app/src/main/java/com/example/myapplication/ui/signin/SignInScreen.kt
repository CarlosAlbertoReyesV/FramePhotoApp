package com.example.myapplication.ui.signin

import android.accounts.AccountManager
import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.FilterBAndW
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.myapplication.ui.theme.AuraFrameTheme

@Composable
fun SignInScreen(
    onGoogleSignInSuccess: (String) -> Unit,
    onDemoSignIn: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var helperNotice by remember { mutableStateOf<String?>(null) }

    val accountChooserLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val email = result.data?.getStringExtra(AccountManager.KEY_ACCOUNT_NAME)
            if (!email.isNullOrBlank()) {
                onGoogleSignInSuccess(email)
            } else {
                helperNotice = "No account email returned. You can retry or continue in Demo Mode."
            }
        } else {
            helperNotice = "Account selection canceled. Sign in with Google or try Demo Mode."
        }
    }

    val launchGoogleAccountPicker: () -> Unit = {
        @Suppress("DEPRECATION")
        val intent = AccountManager.newChooseAccountIntent(
            null,
            null,
            arrayOf("com.google"),
            null,
            null,
            null,
            null,
        )
        try {
            accountChooserLauncher.launch(intent)
        } catch (_: Exception) {
            helperNotice = "Google Account picker is unavailable on this device. Use Demo Mode below."
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF0B0D12),
                        Color(0xFF151B28),
                        Color(0xFF1E1924),
                    ),
                ),
            )
            .systemBarsPadding()
            .padding(28.dp),
        contentAlignment = Alignment.Center,
    ) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            val isWideTablet = maxWidth >= 800.dp
            if (isWideTablet) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 1120.dp),
                    horizontalArrangement = Arrangement.spacedBy(36.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    HeroSummaryPanel(modifier = Modifier.weight(1.1f))
                    SignInActionCard(
                        helperNotice = helperNotice,
                        onGoogleClick = { launchGoogleAccountPicker() },
                        onDemoClick = onDemoSignIn,
                        modifier = Modifier.weight(0.9f),
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 580.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(24.dp),
                ) {
                    HeroSummaryPanel(modifier = Modifier.fillMaxWidth())
                    SignInActionCard(
                        helperNotice = helperNotice,
                        onGoogleClick = { launchGoogleAccountPicker() },
                        onDemoClick = onDemoSignIn,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroSummaryPanel(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            shape = RoundedCornerShape(14.dp),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Default.PhotoLibrary,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "AURA FRAME • TABLET EDITION",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        }

        Text(
            text = "Your Google Photos, framed like a living gallery.",
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.onBackground,
        )

        Text(
            text = "Designed for Android tablets with instant GPU monochrome & vintage filters, smooth cinema transitions, and background YouTube Music controls.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(Modifier.height(4.dp))
        FeatureRow(
            icon = Icons.Default.FilterBAndW,
            title = "Live Monochrome & Archival Filters",
            subtitle = "Switch between Original, Black & White, Sepia, Noir, Vintage Warm, and Cool Mist in real time.",
        )
        FeatureRow(
            icon = Icons.Default.AutoAwesome,
            title = "Cinema Transitions & Ken Burns Motion",
            subtitle = "Crossfade, Horizontal Slide, Optical Zoom, and Depth Scale with subtle ambient pan.",
        )
        FeatureRow(
            icon = Icons.Default.MusicNote,
            title = "YouTube Music Background Companion",
            subtitle = "Launch YouTube Music and control tracks & volume straight from the photo frame HUD.",
        )
    }
}

@Composable
private fun FeatureRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.size(40.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SignInActionCard(
    helperNotice: String?,
    onGoogleClick: () -> Unit,
    onDemoClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
    ) {
        Column(
            modifier = Modifier.padding(28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = "Welcome",
                style = MaterialTheme.typography.headlineSmall,
            )
            Text(
                text = "Sign in with the Google account configured on this tablet to personalize your frame and pick albums or photos from Google Photos.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Button(
                onClick = onGoogleClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("btn_google_signin"),
                shape = RoundedCornerShape(14.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.AccountCircle,
                    contentDescription = null,
                )
                Spacer(Modifier.width(10.dp))
                Text(text = "Sign in with Google Account")
            }

            OutlinedButton(
                onClick = onDemoClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("btn_demo_signin"),
                shape = RoundedCornerShape(14.dp),
            ) {
                Text(text = "Continue in Demo Mode")
            }

            if (!helperNotice.isNullOrBlank()) {
                Text(
                    text = helperNotice,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Preview(name = "Tablet Sign-In", device = Devices.TABLET)
@Composable
private fun SignInScreenPreview() {
    AuraFrameTheme {
        SignInScreen(
            onGoogleSignInSuccess = {},
            onDemoSignIn = {},
        )
    }
}
