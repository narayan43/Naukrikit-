package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppSettings
import com.example.model.AppThemeMode
import com.example.model.ReadingFontSize
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.viewmodel.NaukriKitUiState
import com.example.viewmodel.NavRoute

@Composable
fun ProfileScreen(
    state: NaukriKitUiState,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onResetProgress: () -> Unit,
    onNavigate: (NavRoute) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val nk = LocalNkColors.current
    var showConfirmReset by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(nk.bg)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Header Card
        NkCard(modifier = Modifier.fillMaxWidth(), elevated = true) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(OrangeGradient),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Person, contentDescription = "Aspirant Avatar", tint = Color.White, modifier = Modifier.size(30.dp))
                }
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("NaukriKit Aspirant", color = nk.textPrimary, fontFamily = InterFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                    Text("Local-First Practice & CBT Profile", color = nk.textMuted, fontFamily = InterFontFamily, fontSize = 12.sp)
                }
            }
        }

        // 3 Quick Stat Cards
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            CompactStatTile("Questions", "${state.totalAttempted}", Modifier.weight(1f))
            CompactStatTile("Accuracy", "${state.overallAccuracy}%", Modifier.weight(1f))
            CompactStatTile("Avg Time", "${state.avgTimeSeconds}s", Modifier.weight(1f))
        }

        // App Settings Card
        NkCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Text("App Settings", color = nk.textPrimary, fontFamily = InterFontFamily, fontWeight = FontWeight.Bold, fontSize = 16.sp)

                // 1. Theme Mode
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Theme Mode", color = nk.textSecondary, fontFamily = InterFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            AppThemeMode.DARK to "Dark Navy",
                            AppThemeMode.LIGHT to "Light"
                        ).forEach { (mode, label) ->
                            val active = state.settings.theme == mode
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (active) NkOrangeStart else nk.recessed)
                                    .border(1.dp, if (active) NkOrangeStart else nk.border, RoundedCornerShape(10.dp))
                                    .clickable { onUpdateSettings { it.copy(theme = mode) } }
                                    .padding(vertical = 11.dp)
                                    .testTag("theme_${mode.raw}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(label, color = if (active) Color.White else nk.textPrimary, fontFamily = InterFontFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }
                    }
                }

                // 2. Hindi / LaTeX Font Size
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Hindi / LaTeX Font Size", color = nk.textSecondary, fontFamily = InterFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ReadingFontSize.entries.forEach { sz ->
                            val active = state.settings.fontSize == sz
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (active) NkBlueStart else nk.recessed)
                                    .border(1.dp, if (active) NkBlueStart else nk.border, RoundedCornerShape(10.dp))
                                    .clickable { onUpdateSettings { it.copy(fontSize = sz) } }
                                    .padding(vertical = 11.dp)
                                    .testTag("font_size_${sz.raw}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(sz.label, color = if (active) Color.White else nk.textPrimary, fontFamily = InterFontFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }
                    }
                }

                // 3. Sound & Haptic Feedback
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Sound & Haptic Feedback", color = nk.textPrimary, fontFamily = InterFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        Text("Instant chime and vibration during drills & practice", color = nk.textMuted, fontFamily = InterFontFamily, fontSize = 12.sp)
                    }
                    Switch(
                        checked = state.settings.soundFeedback,
                        onCheckedChange = { enabled -> onUpdateSettings { it.copy(soundFeedback = enabled) } },
                        colors = SwitchDefaults.colors(checkedTrackColor = NkOrangeStart),
                        modifier = Modifier.testTag("sound_feedback_toggle")
                    )
                }

                HorizontalDivider(color = nk.border)

                // 4. Manage Selected Exams
                BlueGradientButton(
                    text = "Manage Selected Exams (${state.myExams.size})",
                    onClick = { onNavigate(NavRoute.ExamSelect) },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "profile_manage_exams_btn"
                )

                // 5. Reset Local Progress with inline confirmation
                if (!showConfirmReset) {
                    OutlinedButton(
                        onClick = { showConfirmReset = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("reset_progress_btn"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.2.dp, NkRose)
                    ) {
                        Text("Reset Local Progress", color = NkRose, fontFamily = InterFontFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(NkRose.copy(alpha = 0.12f))
                            .border(1.dp, NkRose, RoundedCornerShape(12.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Clear all attempts, test logs, saved bookmarks & active test caches?",
                            color = nk.textPrimary,
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = {
                                    onResetProgress()
                                    showConfirmReset = false
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = NkRose),
                                modifier = Modifier.weight(1f).testTag("confirm_reset_btn")
                            ) {
                                Text("Confirm Reset", color = Color.White, fontFamily = InterFontFamily, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { showConfirmReset = false },
                                modifier = Modifier.weight(1f),
                                border = BorderStroke(1.dp, nk.border)
                            ) {
                                Text("Cancel", color = nk.textPrimary, fontFamily = InterFontFamily, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}
