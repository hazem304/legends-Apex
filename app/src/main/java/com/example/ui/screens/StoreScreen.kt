package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Token
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.models.PlayerProfile
import com.example.ui.theme.CairoFontFamily
import com.example.ui.theme.GlassCardBg
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NitroAmber
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.OrbitronFontFamily
import com.example.ui.theme.ShockMagenta
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VictoryGold
import com.example.ui.theme.parseHexColorSafe
import com.example.ui.viewmodel.CrateReward
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun StoreScreen(
    profile: PlayerProfile,
    lastReward: CrateReward?,
    onOpenCrate: (costTokens: Long, tier: String) -> Unit,
    onDismissReward: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var openingShake by remember { mutableStateOf(false) }

    val inf = rememberInfiniteTransition(label = "crate_shake")
    val shakeDeg by inf.animateFloat(
        initialValue = -6f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(tween(90, easing = LinearEasing), RepeatMode.Reverse),
        label = "shake"
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("المتجر والصناديق", fontFamily = CairoFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp, color = Color.White)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CurrencyChip(Icons.Filled.MonetizationOn, "%,d".format(profile.coins), VictoryGold)
                    CurrencyChip(Icons.Filled.Token, profile.tokens.toString(), NeonCyan)
                }
            }
        }

        item {
            CrateBundleCard(
                title = "صندوق النخبة الأسطوري",
                subtitle = "فرصة عالية لفتح سيارة خارقة فئة S/A + 35,000 عملة + 50 توكن",
                costLabel = "90 توكن",
                accent = VictoryGold,
                shaking = openingShake,
                shakeDeg = shakeDeg,
                testTag = "open_legendary_crate",
                onOpen = {
                    scope.launch {
                        openingShake = true
                        delay(850)
                        openingShake = false
                        onOpenCrate(90L, "LEGENDARY")
                    }
                }
            )
        }

        item {
            CrateBundleCard(
                title = "صندوق الشوارع النادر",
                subtitle = "يحتوي على عملات ترقية + فرصة سيارة سريعة فئة B/C",
                costLabel = "40 توكن",
                accent = NeonCyan,
                shaking = openingShake,
                shakeDeg = shakeDeg,
                testTag = "open_rare_crate",
                onOpen = {
                    scope.launch {
                        openingShake = true
                        delay(700)
                        openingShake = false
                        onOpenCrate(40L, "RARE")
                    }
                }
            )
        }
    }

    if (lastReward != null) {
        val rarityColor = parseHexColorSafe(lastReward.rarityColorHex, VictoryGold)
        AlertDialog(
            onDismissRequest = onDismissReward,
            containerColor = Color(0xFF0E1526),
            title = {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.Star, contentDescription = null, tint = rarityColor, modifier = Modifier.size(44.dp))
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "مكافأة ${lastReward.rarity}!",
                        fontFamily = CairoFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 20.sp,
                        color = rarityColor
                    )
                }
            },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = lastReward.title,
                        fontFamily = CairoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "+%,d عملة   •   +${lastReward.tokensBonus} توكن".format(lastReward.coinsBonus),
                        fontFamily = OrbitronFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = NeonCyan
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = onDismissReward) {
                    Text("استلام", fontFamily = CairoFontFamily, fontWeight = FontWeight.ExtraBold, color = rarityColor)
                }
            }
        )
    }
}

@Composable
private fun CrateBundleCard(
    title: String,
    subtitle: String,
    costLabel: String,
    accent: Color,
    shaking: Boolean,
    shakeDeg: Float,
    testTag: String,
    onOpen: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Brush.linearGradient(listOf(accent.copy(alpha = 0.16f), GlassCardBg)))
            .border(1.5.dp, accent.copy(alpha = 0.65f), RoundedCornerShape(22.dp))
            .padding(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(84.dp)
                .rotate(if (shaking) shakeDeg else 0f)
                .clip(RoundedCornerShape(22.dp))
                .background(accent.copy(alpha = 0.22f))
                .border(2.dp, accent, RoundedCornerShape(22.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (accent == VictoryGold) Icons.Filled.Diamond else Icons.Filled.CardGiftcard,
                contentDescription = title,
                tint = accent,
                modifier = Modifier.size(44.dp)
            )
        }
        Spacer(Modifier.height(12.dp))
        Text(title, fontFamily = CairoFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = Color.White)
        Spacer(Modifier.height(4.dp))
        Text(subtitle, fontFamily = CairoFontFamily, fontSize = 12.sp, color = TextSecondary, textAlign = TextAlign.Center)
        Spacer(Modifier.height(14.dp))
        Button(
            onClick = onOpen,
            enabled = !shaking,
            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = ObsidianBg),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().height(50.dp).testTag(testTag)
        ) {
            Text(
                text = if (shaking) "جارٍ الفتح..." else "افتح الآن • $costLabel",
                fontFamily = CairoFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 14.sp
            )
        }
    }
}
