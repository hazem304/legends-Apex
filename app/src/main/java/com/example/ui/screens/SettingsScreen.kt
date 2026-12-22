package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.models.ControlMode
import com.example.data.models.PlayerProfile
import com.example.ui.theme.CairoFontFamily
import com.example.ui.theme.GlassCardBg
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NitroAmber
import com.example.ui.theme.RaceCrimson
import com.example.ui.theme.TextSecondary

@Composable
fun SettingsScreen(
    profile: PlayerProfile,
    userEmail: String?,
    onUpdateControlMode: (ControlMode) -> Unit,
    onUpdateScale: (Double) -> Unit,
    onUpdateOpacity: (Double) -> Unit,
    onToggleSound: (Boolean) -> Unit,
    onToggleMusic: (Boolean) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onToggleFullscreen: () -> Unit,
    onSignOut: () -> Unit
) {
    val currentMode = profile.parsedControlMode()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 94.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("الإعدادات والتحكم", fontFamily = CairoFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp, color = Color.White)
        }

        // Control Mode Picker
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(GlassCardBg)
                    .border(1.dp, NeonCyan.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("أنماط التحكم (Asphalt 8 & 9)", fontFamily = CairoFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = Color.White)
                ControlMode.entries.forEach { mode ->
                    val selected = mode == currentMode
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) NeonCyan.copy(alpha = 0.16f) else Color(0x55080D18))
                            .border(1.dp, if (selected) NeonCyan else Color(0x22FFFFFF), RoundedCornerShape(12.dp))
                            .clickable { onUpdateControlMode(mode) }
                            .padding(12.dp)
                            .testTag("control_mode_${mode.name.lowercase()}"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (selected) Icons.Filled.RadioButtonChecked else Icons.Filled.RadioButtonUnchecked,
                            contentDescription = null,
                            tint = if (selected) NeonCyan else TextSecondary
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(mode.arabicLabel, fontFamily = CairoFontFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color.White)
                            Text(mode.subtitle, fontFamily = CairoFontFamily, fontSize = 11.sp, color = TextSecondary)
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))
                Text("حجم الأزرار: ${(profile.controlScale * 100).toInt()}%", fontFamily = CairoFontFamily, fontSize = 12.sp, color = Color.White)
                Slider(
                    value = profile.controlScale.toFloat().coerceIn(0.65f, 1.35f),
                    onValueChange = { onUpdateScale(it.toDouble()) },
                    valueRange = 0.65f..1.35f
                )

                Text("شفافية الأزرار: ${(profile.controlOpacity * 100).toInt()}%", fontFamily = CairoFontFamily, fontSize = 12.sp, color = Color.White)
                Slider(
                    value = profile.controlOpacity.toFloat().coerceIn(0.35f, 1.0f),
                    onValueChange = { onUpdateOpacity(it.toDouble()) },
                    valueRange = 0.35f..1.0f
                )
            }
        }

        // Audio, Music, Haptics & Fullscreen
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(GlassCardBg)
                    .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(18.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ToggleRow("أصوات المحرك والمؤثرات + التعليق العربي", Icons.Filled.VolumeUp, profile.soundEnabled, onToggleSound)
                ToggleRow("الموسيقى الإلكترونية الحماسية", Icons.Filled.MusicNote, profile.musicEnabled, onToggleMusic)
                ToggleRow("الاهتزاز الملموس (Haptics)", Icons.Filled.Vibration, profile.hapticsEnabled, onToggleHaptics)
                Button(
                    onClick = onToggleFullscreen,
                    colors = ButtonDefaults.buttonColors(containerColor = NitroAmber.copy(alpha = 0.22f), contentColor = NitroAmber),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Filled.Fullscreen, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("تبديل وضع ملء الشاشة (Fullscreen)", fontFamily = CairoFontFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        }

        // Account & Sign Out
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(GlassCardBg)
                    .border(1.dp, RaceCrimson.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
                    .padding(14.dp)
            ) {
                Text("حساب السحابة (Google)", fontFamily = CairoFontFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color.White)
                Text(userEmail ?: profile.displayName, fontFamily = CairoFontFamily, fontSize = 12.sp, color = TextSecondary)
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = onSignOut,
                    colors = ButtonDefaults.buttonColors(containerColor = RaceCrimson.copy(alpha = 0.85f), contentColor = Color.White),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("sign_out_button")
                ) {
                    Icon(Icons.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("تسجيل الخروج", fontFamily = CairoFontFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        }
    }
}

@Composable
private fun ToggleRow(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Icon(icon, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
            Text(label, fontFamily = CairoFontFamily, fontSize = 13.sp, color = Color.White)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
