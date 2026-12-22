package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.models.AiTuningNote
import com.example.data.models.HypercarSpec
import com.example.data.models.TrackSpec
import com.example.data.repository.ConceptResolution
import com.example.ui.theme.CairoFontFamily
import com.example.ui.theme.GlassCardBg
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NitroAmber
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.RaceCrimson
import com.example.ui.theme.ShockMagenta
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.AiImageState
import com.example.ui.viewmodel.AiTextState

@Composable
fun AiStudioScreen(
    activeCar: HypercarSpec,
    activeTrack: TrackSpec,
    aiTextState: AiTextState,
    aiImageState: AiImageState,
    savedNotes: List<AiTuningNote>,
    onAskEngineer: (prompt: String, deepThinking: Boolean, saveToCloud: Boolean, carId: String?) -> Unit,
    onGenerateConcept: (prompt: String, resolution: ConceptResolution) -> Unit,
    onDeleteNote: (String) -> Unit
) {
    var engineerPrompt by remember {
        mutableStateOf("ما هو أفضل ضبط وتكتيك دريفت ونيترو لسيارة ${activeCar.name} على حلبة ${activeTrack.arabicName}؟")
    }
    var deepThinking by remember { mutableStateOf(true) }
    var conceptPrompt by remember {
        mutableStateOf("Widebody carbon fiber ${activeCar.name} parked in rainy neon Tokyo street, glowing cyan underglow and molten amber brake calipers")
    }
    var selectedRes by remember { mutableStateOf(ConceptResolution.RES_1K) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 94.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "استوديو الذكاء الاصطناعي",
                fontFamily = CairoFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 22.sp,
                color = Color.White
            )
            Text(
                text = "مهندس سباقات بالتفكير العميق ومصمم سيارات خارقة بدقة 1K / 2K / 4K",
                fontFamily = CairoFontFamily,
                fontSize = 12.sp,
                color = TextSecondary
            )
        }

        // 1. Deep Thinking Race Engineer Card
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(GlassCardBg)
                    .border(1.dp, NeonCyan.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Psychology, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("مهندس السباق الذكي", fontFamily = CairoFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = Color.White)
                }

                OutlinedTextField(
                    value = engineerPrompt,
                    onValueChange = { engineerPrompt = it },
                    label = { Text("اسأل عن إعدادات السيارة أو التكتيكات", fontFamily = CairoFontFamily, fontSize = 12.sp) },
                    modifier = Modifier.fillMaxWidth().testTag("ai_engineer_input"),
                    maxLines = 3
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("التفكير العميق (Thinking HIGH)", fontFamily = CairoFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color.White)
                        Text("لتحليل أعمق لمضامير المطر والجليد والمنعطفات", fontFamily = CairoFontFamily, fontSize = 10.sp, color = TextSecondary)
                    }
                    Switch(checked = deepThinking, onCheckedChange = { deepThinking = it })
                }

                Button(
                    onClick = { onAskEngineer(engineerPrompt, deepThinking, true, activeCar.id) },
                    enabled = engineerPrompt.isNotBlank() && aiTextState !is AiTextState.Loading && aiTextState !is AiTextState.Streaming,
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = ObsidianBg),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("ask_engineer_button")
                ) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("تحليل وإعداد التقرير", fontFamily = CairoFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                }

                when (aiTextState) {
                    AiTextState.Idle -> Unit
                    AiTextState.Loading -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = NeonCyan, strokeWidth = 2.dp)
                            Spacer(Modifier.width(10.dp))
                            Text("جارٍ تحليل بيانات الحلبة والسيارة...", fontFamily = CairoFontFamily, fontSize = 12.sp, color = NeonCyan)
                        }
                    }
                    is AiTextState.Streaming -> {
                        AiOutputBox(aiTextState.text, NeonCyan)
                    }
                    is AiTextState.Success -> {
                        AiOutputBox(aiTextState.text, Color(0xFF00E676))
                    }
                    is AiTextState.Error -> {
                        AiOutputBox("خطأ: ${aiTextState.message}", RaceCrimson)
                    }
                }
            }
        }

        // 2. Hypercar Concept Image Generator (1K / 2K / 4K)
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(GlassCardBg)
                    .border(1.dp, ShockMagenta.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Image, contentDescription = null, tint = ShockMagenta, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("مصمم السيارات الخارقة (Nano Banana)", fontFamily = CairoFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = Color.White)
                }

                OutlinedTextField(
                    value = conceptPrompt,
                    onValueChange = { conceptPrompt = it },
                    label = { Text("وصف السيارة والأجواء بالإنجليزية أو العربية", fontFamily = CairoFontFamily, fontSize = 12.sp) },
                    modifier = Modifier.fillMaxWidth().testTag("ai_image_prompt_input"),
                    maxLines = 3
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ConceptResolution.entries.forEach { res ->
                        FilterChip(
                            selected = selectedRes == res,
                            onClick = { selectedRes = res },
                            label = { Text("دقة ${res.label}", fontFamily = CairoFontFamily, fontSize = 11.sp) }
                        )
                    }
                }

                Button(
                    onClick = { onGenerateConcept(conceptPrompt, selectedRes) },
                    enabled = conceptPrompt.isNotBlank() && aiImageState !is AiImageState.Loading,
                    colors = ButtonDefaults.buttonColors(containerColor = NitroAmber, contentColor = ObsidianBg),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("generate_concept_button")
                ) {
                    Text("توليد تصميم (${selectedRes.label})", fontFamily = CairoFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                }

                when (aiImageState) {
                    AiImageState.Idle -> Unit
                    AiImageState.Loading -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFF0A0F1D)),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator(color = NitroAmber)
                                Spacer(Modifier.height(8.dp))
                                Text("جارٍ رسم السيارة بدقة ${selectedRes.label} (30–60 ثانية)...", fontFamily = CairoFontFamily, fontSize = 11.sp, color = TextSecondary)
                            }
                        }
                    }
                    is AiImageState.Success -> {
                        Image(
                            bitmap = aiImageState.bitmap.asImageBitmap(),
                            contentDescription = "تصميم سيارة خارقة مولّد",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .border(1.dp, NeonCyan.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                        )
                    }
                    is AiImageState.Error -> {
                        Text(
                            text = "خطأ: ${aiImageState.message}",
                            fontFamily = CairoFontFamily,
                            fontSize = 12.sp,
                            color = RaceCrimson
                        )
                    }
                }
            }
        }

        // 3. Saved Cloud AI Tuning Reports
        if (savedNotes.isNotEmpty()) {
            item {
                Text("التقارير المحفوظة سحابياً", fontFamily = CairoFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = Color.White)
            }
            items(savedNotes, key = { it.id }) { note ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(GlassCardBg)
                        .border(1.dp, Color(0x28FFFFFF), RoundedCornerShape(14.dp))
                        .padding(12.dp)
                ) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(note.title, fontFamily = CairoFontFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = NeonCyan, modifier = Modifier.weight(1f))
                        IconButton(onClick = { onDeleteNote(note.id) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "حذف التقرير", tint = TextSecondary, modifier = Modifier.size(18.dp))
                        }
                    }
                    Text(note.body, fontFamily = CairoFontFamily, fontSize = 12.sp, color = Color(0xFFE2E8F0), maxLines = 4)
                }
            }
        }
    }
}

@Composable
private fun AiOutputBox(text: String, borderColor: Color) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xDD080D18))
            .border(1.dp, borderColor.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
            .padding(12.dp)
    ) {
        Text(
            text = text,
            fontFamily = CairoFontFamily,
            fontSize = 12.sp,
            color = Color.White
        )
    }
}
