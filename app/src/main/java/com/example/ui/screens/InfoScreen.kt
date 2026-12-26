package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.UiLanguage
import com.example.ui.components.FilterChipPill
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.CharcoalBorder
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.FireOrange
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.OnOrange
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary

@Composable
fun InfoScreen(
    language: UiLanguage,
    userEmail: String,
    isOwnerAdmin: Boolean,
    onSelectLanguage: (UiLanguage) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .widthIn(max = 620.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = CharcoalElevated,
            border = BorderStroke(1.dp, FireOrange.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Brush.linearGradient(listOf(FireOrange, AmberGlow))),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "RY",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = OnOrange
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = strings.brandTitle,
                    style = MaterialTheme.typography.headlineMedium.copy(letterSpacing = 1.sp),
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = strings.tagline,
                    style = MaterialTheme.typography.labelLarge,
                    color = FireOrange
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "${strings.publishedByLabel} ${strings.publisherName}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                Text(
                    text = "v1.0 • Firebase Cloud Connected",
                    style = MaterialTheme.typography.labelSmall,
                    color = SuccessGreen
                )
            }
        }

        // Account Card
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = CharcoalElevated,
            border = BorderStroke(1.dp, CharcoalBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.CloudDone, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(20.dp))
                    Text(
                        text = if (isOwnerAdmin) strings.ownerBadge else if (language == UiLanguage.HI) "सत्यापित सदस्य" else "Signed in with Google",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = userEmail.ifBlank { "Google Account" },
                    style = MaterialTheme.typography.bodySmall,
                    color = AmberGlow
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedButton(
                    onClick = onSignOut,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, CharcoalBorder),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary),
                    contentPadding = PaddingValues(vertical = 10.dp, horizontal = 16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("info_sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (language == UiLanguage.HI) "लॉगआउट करें" else "Sign Out")
                }
            }
        }

        // Language Switcher Card
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = CharcoalElevated,
            border = BorderStroke(1.dp, CharcoalBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.Translate, contentDescription = null, tint = FireOrange)
                    Text(
                        text = strings.languageSectionTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FilterChipPill(
                        label = "English",
                        selected = language == UiLanguage.EN,
                        onClick = { onSelectLanguage(UiLanguage.EN) },
                        testTag = "info_lang_en",
                        modifier = Modifier.weight(1f)
                    )
                    FilterChipPill(
                        label = "हिन्दी (Hindi)",
                        selected = language == UiLanguage.HI,
                        onClick = { onSelectLanguage(UiLanguage.HI) },
                        testTag = "info_lang_hi",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        InfoDetailCard(
            icon = Icons.Filled.Security,
            title = strings.publicAccessTitle,
            body = strings.publicAccessBody
        )

        InfoDetailCard(
            icon = Icons.Filled.Info,
            title = strings.freeTierTitle,
            body = strings.freeTierBody
        )

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun InfoDetailCard(
    icon: ImageVector,
    title: String,
    body: String
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = CharcoalElevated,
        border = BorderStroke(1.dp, CharcoalBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(icon, contentDescription = null, tint = FireOrange, modifier = Modifier.size(20.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = AmberGlow
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        }
    }
}
