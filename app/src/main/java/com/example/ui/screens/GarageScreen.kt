package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.unit.sp
import com.example.core.SoundEngine
import com.example.data.models.CarClass
import com.example.data.models.ExhaustTone
import com.example.data.models.FinishType
import com.example.data.models.HypercarCatalog
import com.example.data.models.HypercarSpec
import com.example.data.models.OwnedCar
import com.example.data.models.PlayerProfile
import com.example.data.models.RimStyle
import com.example.ui.components.GarageFocus
import com.example.ui.components.GarageStudioView
import com.example.ui.theme.CairoFontFamily
import com.example.ui.theme.GlassCardBg
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NitroAmber
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.OrbitronFontFamily
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VictoryGold
import com.example.ui.theme.parseHexColorSafe
import kotlinx.coroutines.delay

@Composable
fun GarageScreen(
    profile: PlayerProfile,
    ownedCars: Map<String, OwnedCar>,
    soundEngine: SoundEngine,
    onSelectCar: (String) -> Unit,
    onBuyCar: (HypercarSpec) -> Unit,
    onUpgrade: (HypercarSpec, String) -> Unit,
    onCustomize: (
        spec: HypercarSpec,
        paintHex: String?,
        finishType: FinishType?,
        underglowHex: String?,
        underglowEnabled: Boolean?,
        rimStyle: RimStyle?,
        caliperHex: String?,
        gtWingEnabled: Boolean?,
        widebodyEnabled: Boolean?,
        exhaustTone: ExhaustTone?
    ) -> Unit
) {
    var selectedClass by remember { mutableStateOf<CarClass?>(null) }
    var viewingCarId by remember(profile.selectedCarId) { mutableStateOf(profile.selectedCarId) }
    var focus by remember { mutableStateOf(GarageFocus.OVERVIEW) }
    var exhaustFlash by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(exhaustFlash) {
        if (exhaustFlash > 0f) {
            delay(16L)
            exhaustFlash = (exhaustFlash - 0.05f).coerceAtLeast(0f)
        }
    }

    val filteredCars = remember(selectedClass) {
        if (selectedClass == null) HypercarCatalog.allCars
        else HypercarCatalog.allCars.filter { it.carClass == selectedClass }
    }
    val spec = HypercarCatalog.byId(viewingCarId)
    val owned = ownedCars[spec.id]
    val unlocked = owned?.unlocked == true

    val paintPalette = listOf("#E4ECF5", "#0D2B52", "#C60C28", "#FF5722", "#101824", "#004D40", "#FFD600", "#6A1B9A")
    val glowPalette = listOf("#00E5FF", "#FF1744", "#76FF03", "#E040FB", "#FFD600", "#FF6D00")

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 94.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Studio 3D Showcase
        item {
            GarageStudioView(
                spec = spec,
                ownedCar = owned,
                focus = focus,
                exhaustTestFlash = exhaustFlash
            )
        }

        // 2. Class Filters
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedClass == null,
                        onClick = { selectedClass = null },
                        label = { Text("الكل (${HypercarCatalog.allCars.size})", fontFamily = CairoFontFamily, fontSize = 11.sp) }
                    )
                }
                items(CarClass.entries) { cc ->
                    FilterChip(
                        selected = selectedClass == cc,
                        onClick = { selectedClass = cc },
                        label = { Text("فئة ${cc.label}", fontFamily = CairoFontFamily, fontSize = 11.sp) }
                    )
                }
            }
        }

        // 3. Horizontal Hypercar Selector Strip
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(filteredCars, key = { it.id }) { car ->
                    val isOwned = ownedCars[car.id]?.unlocked == true
                    val isViewing = car.id == spec.id
                    val cColor = parseHexColorSafe(car.carClass.badgeHex)
                    Column(
                        modifier = Modifier
                            .width(146.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (isViewing) cColor.copy(alpha = 0.2f) else GlassCardBg)
                            .border(if (isViewing) 2.dp else 1.dp, if (isViewing) cColor else Color(0x28FFFFFF), RoundedCornerShape(14.dp))
                            .clickable {
                                viewingCarId = car.id
                                focus = GarageFocus.OVERVIEW
                                if (isOwned) onSelectCar(car.id)
                            }
                            .padding(10.dp)
                            .testTag("car_card_${car.id}")
                    ) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(car.carClass.label, fontFamily = OrbitronFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, color = cColor)
                            Icon(
                                imageVector = if (isOwned) Icons.Filled.Check else Icons.Filled.Lock,
                                contentDescription = null,
                                tint = if (isOwned) Color(0xFF00E676) else Color(0xFF94A3B8),
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(car.name, fontFamily = OrbitronFontFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = Color.White, maxLines = 1)
                        Text(
                            text = if (isOwned) "${car.effectiveTopSpeed(ownedCars[car.id])} KM/H" else "%,d عملة".format(car.priceCoins),
                            fontFamily = CairoFontFamily,
                            fontSize = 10.sp,
                            color = if (isOwned) NeonCyan else VictoryGold
                        )
                    }
                }
            }
        }

        // 4. Buy or Select Action Banner
        item {
            if (!unlocked) {
                Button(
                    onClick = { onBuyCar(spec) },
                    colors = ButtonDefaults.buttonColors(containerColor = VictoryGold, contentColor = ObsidianBg),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("buy_car_button")
                ) {
                    Text(
                        text = "شراء ${spec.name} • %,d عملة".format(spec.priceCoins),
                        fontFamily = CairoFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp
                    )
                }
            } else {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            onSelectCar(spec.id)
                            focus = GarageFocus.EXHAUST
                            exhaustFlash = 1f
                            soundEngine.previewExhaust(owned?.parsedExhaustTone() ?: spec.defaultExhaust)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = ObsidianBg),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Filled.GraphicEq, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("اختبر صوت العادم واللهب", fontFamily = CairoFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
        }

        // 5. Performance Upgrades with Auto-Camera Zoom Focus
        if (unlocked && owned != null) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(GlassCardBg)
                        .border(1.dp, NeonCyan.copy(alpha = 0.25f), RoundedCornerShape(18.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Build, contentDescription = null, tint = NitroAmber, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("الترقيات الهندسية", fontFamily = CairoFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = Color.White)
                    }
                    UpgradeBarRow("السرعة القصوى", "${spec.effectiveTopSpeed(owned)} KM/H", owned.topSpeedLvl.toInt(), GarageFocus.ENGINE) {
                        focus = GarageFocus.ENGINE
                        onUpgrade(spec, "topSpeed")
                    }
                    UpgradeBarRow("التسارع", "${spec.effectiveAccelScore(owned)} / 100", owned.accelLvl.toInt(), GarageFocus.ENGINE) {
                        focus = GarageFocus.ENGINE
                        onUpgrade(spec, "accel")
                    }
                    UpgradeBarRow("التحكم والمكابح", "${spec.effectiveHandling(owned)} / 100", owned.handlingLvl.toInt(), GarageFocus.WHEELS) {
                        focus = GarageFocus.WHEELS
                        onUpgrade(spec, "handling")
                    }
                    UpgradeBarRow("النيترو والعادم", "${spec.effectiveNitro(owned)} / 100", owned.nitroLvl.toInt(), GarageFocus.EXHAUST) {
                        focus = GarageFocus.EXHAUST
                        exhaustFlash = 1f
                        soundEngine.triggerBackfire()
                        onUpgrade(spec, "nitro")
                    }
                }
            }

            // 6. Visual Customization (Paint, Finish, Underglow, Rims, Widebody, GT Wing, Exhaust)
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(GlassCardBg)
                        .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(18.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Palette, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("التعديل الخارجي والنيون", fontFamily = CairoFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = Color.White)
                    }

                    // Paint colors
                    Text("لون الطلاء", fontFamily = CairoFontFamily, fontSize = 12.sp, color = TextSecondary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(paintPalette) { hex ->
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(parseHexColorSafe(hex))
                                    .border(if (owned.paintHex.equals(hex, true)) 2.5.dp else 1.dp, Color.White, CircleShape)
                                    .clickable {
                                        onCustomize(spec, hex, null, null, null, null, null, null, null, null)
                                    }
                            )
                        }
                    }

                    // Finish type
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FinishType.entries.forEach { fin ->
                            FilterChip(
                                selected = owned.finishType == fin.name,
                                onClick = { onCustomize(spec, null, fin, null, null, null, null, null, null, null) },
                                label = { Text(fin.arabicLabel, fontFamily = CairoFontFamily, fontSize = 11.sp) }
                            )
                        }
                    }

                    // Underglow Neon
                    Text("النيون السفلي", fontFamily = CairoFontFamily, fontSize = 12.sp, color = TextSecondary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(glowPalette) { hex ->
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(parseHexColorSafe(hex))
                                    .border(if (owned.underglowHex.equals(hex, true)) 2.5.dp else 1.dp, Color.White, CircleShape)
                                    .clickable {
                                        onCustomize(spec, null, null, hex, true, null, hex, null, null, null)
                                    }
                            )
                        }
                    }

                    // Rims & Exhaust Tone
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(RimStyle.entries) { rim ->
                            FilterChip(
                                selected = owned.rimStyle == rim.name,
                                onClick = {
                                    focus = GarageFocus.WHEELS
                                    onCustomize(spec, null, null, null, null, rim, null, null, null, null)
                                },
                                label = { Text(rim.arabicLabel, fontFamily = CairoFontFamily, fontSize = 10.sp) }
                            )
                        }
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(ExhaustTone.entries) { ex ->
                            FilterChip(
                                selected = owned.exhaustTone == ex.name,
                                onClick = {
                                    focus = GarageFocus.EXHAUST
                                    exhaustFlash = 0.9f
                                    soundEngine.previewExhaust(ex)
                                    onCustomize(spec, null, null, null, null, null, null, null, null, ex)
                                },
                                label = { Text(ex.arabicLabel, fontFamily = CairoFontFamily, fontSize = 10.sp) }
                            )
                        }
                    }

                    // Widebody + GT Wing switches
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("جناح خلفي نشط (GT Wing)", fontFamily = CairoFontFamily, fontSize = 12.sp, color = Color.White)
                        Switch(
                            checked = owned.gtWingEnabled,
                            onCheckedChange = { onCustomize(spec, null, null, null, null, null, null, it, null, null) }
                        )
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("رفارف عريضة (Widebody)", fontFamily = CairoFontFamily, fontSize = 12.sp, color = Color.White)
                        Switch(
                            checked = owned.widebodyEnabled,
                            onCheckedChange = { onCustomize(spec, null, null, null, null, null, null, null, it, null) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UpgradeBarRow(
    label: String,
    valueText: String,
    level: Int,
    targetFocus: GarageFocus,
    onClick: () -> Unit
) {
    val cost = level * 4500
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(label, fontFamily = CairoFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color.White)
                Text("$valueText (م$level/10)", fontFamily = OrbitronFontFamily, fontSize = 10.sp, color = NeonCyan)
            }
            Spacer(Modifier.height(4.dp))
            LinearProgressIndicator(
                progress = { level / 10f },
                color = if (targetFocus == GarageFocus.EXHAUST) NitroAmber else NeonCyan,
                trackColor = Color(0x33FFFFFF),
                modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp))
            )
        }
        Spacer(Modifier.width(10.dp))
        Button(
            onClick = onClick,
            enabled = level < 10,
            colors = ButtonDefaults.buttonColors(containerColor = NitroAmber, contentColor = ObsidianBg),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.height(48.dp)
        ) {
            Text(
                text = if (level >= 10) "MAX" else "+ %,d".format(cost),
                fontFamily = OrbitronFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp
            )
        }
    }
}
