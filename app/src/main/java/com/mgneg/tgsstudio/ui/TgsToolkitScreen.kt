package com.mgneg.tgsstudio.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.airbnb.lottie.compose.*
import com.mgneg.tgsstudio.engine.TgradishNativeBridge
import com.mgneg.tgsstudio.engine.TgsColorFilter

private val CardDark = Color(0xFF1F1F2B)
private val AcidLime = Color(0xFFBAFA2E)
private val AcidLimeInk = Color(0xFF121218)
private val RoyalPurple = Color(0xFF6C47FF)
private val RoyalPurpleSoft = Color(0xFF7F5EFF)
private val MintAccent = Color(0xFF66F0E3)
private val MutedText = Color(0xFF9E9EB5)

/**
 * TGS Toolkit Screen (inspired by lottie-tgs-toolkit & Telegram bodymovin spec):
 * Open any existing .tgs or Lottie .json sticker, inspect Telegram rules,
 * recolor its extracted palette, apply 16 PicsArt filters, hide/delete layers,
 * adjust speed, and re-export directly to Download/Tgs Telegram.
 */
@Composable
fun TgsToolkitScreen(
    state: EditorUiState,
    vm: TgsEditorViewModel,
    onPickTgsFile: () -> Unit,
    onPickMediaToConvert: () -> Unit,
    onSaveEdited: () -> Unit
) {
    var selectedPaletteColor by remember { mutableStateOf<Long?>(null) }
    val doc = state.importedDoc
    val previewJson = state.importedPreviewJson

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("محرر وفاحص TGS الجاهز", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp)
                Text("افتح أي .tgs أو .json وعدّل ألوانه وطبقاته وفلاتره", color = MutedText, fontSize = 12.sp)
            }
            Surface(
                shape = CircleShape,
                color = AcidLime,
                modifier = Modifier.clickable { onPickTgsFile() }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(Icons.Default.FolderOpen, null, tint = AcidLimeInk, modifier = Modifier.size(18.dp))
                    Text("فتح ملف", color = AcidLimeInk, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }

        state.statusBanner?.let { msg ->
            Surface(shape = RoundedCornerShape(14.dp), color = CardDark, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(msg, color = AcidLime, fontSize = 12.sp, modifier = Modifier.weight(1f))
                    IconButton(onClick = { vm.clearBanner() }, modifier = Modifier.size(24.dp)) {
                        Icon(Icons.Default.Close, null, tint = Color.White, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }


        // Rust tgradish-tgs Media-to-TGS Converter Bar
        Surface(shape = RoundedCornerShape(20.dp), color = CardDark, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("محوّل الصور و Pixel Art إلى TGS", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text(
                        text = if (TgradishNativeBridge.isRustLoaded) "محرك Rust Zopfli (tgradish-tgs) مفعّل" else "محرك Kotlin الفوري مفعّل (جاهز لـ Rust JNI)",
                        color = MintAccent,
                        fontSize = 11.sp
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = RoyalPurple,
                    modifier = Modifier.clickable { onPickMediaToConvert() }
                ) {
                    Text("تحويل صورة", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
                }
            }
        }

        if (doc == null || previewJson.isNullOrBlank()) {
            // Empty State Callout
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = CardDark,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onPickTgsFile() }
            ) {
                Column(
                    modifier = Modifier.padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(RoyalPurple),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.UploadFile, null, tint = Color.White, modifier = Modifier.size(32.dp))
                    }
                    Text("اختر ملف .tgs أو Lottie .json من جهازك", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text(
                        "هيتفك ضغطه تلقائياً، وتقدر تغير ألوانه، تطبق عليه 16 فلتر PicsArt، تخفي أو تحذف أي طبقة، وتفحصه قبل الحفظ.",
                        color = MutedText,
                        fontSize = 12.sp
                    )
                }
            }
        } else {
            // Live Preview Box
            Box(
                modifier = Modifier
                    .size(220.dp)
                    .align(Alignment.CenterHorizontally)
                    .clip(RoundedCornerShape(26.dp))
                    .background(Color(0xFF0E0E15))
                    .border(1.5.dp, AcidLime.copy(alpha = 0.45f), RoundedCornerShape(26.dp)),
                contentAlignment = Alignment.Center
            ) {
                val comp by rememberLottieComposition(
                    LottieCompositionSpec.JsonString(previewJson),
                    cacheKey = previewJson.hashCode().toString()
                )
                val progress by animateLottieCompositionAsState(
                    composition = comp,
                    isPlaying = state.isPlaying,
                    iterations = LottieConstants.IterateForever
                )
                LottieAnimation(composition = comp, progress = { progress }, modifier = Modifier.fillMaxSize())
            }

            // Acid-Lime Inspector & Export Card
            val v = doc.validation
            Surface(shape = RoundedCornerShape(24.dp), color = AcidLime, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text(
                                text = if (v.isTelegramValid) "فحص تليجرام: سليم 100%" else "تنبيهات توافق تليجرام",
                                color = AcidLimeInk.copy(alpha = 0.75f),
                                fontSize = 11.sp
                            )
                            Text(
                                text = "${String.format("%.1f", v.compressedBytes / 1024.0)} / 64 KB",
                                color = AcidLimeInk,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 24.sp
                            )
                            Text(
                                text = "${v.width}×${v.height} · ${v.fps} fps · ${v.frames} فريم",
                                color = AcidLimeInk,
                                fontSize = 12.sp
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(AcidLimeInk)
                                .clickable { onSaveEdited() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Download,
                                contentDescription = "حفظ المعدّل",
                                tint = AcidLime,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                    if (v.issues.isNotEmpty()) {
                        v.issues.forEach { issue ->
                            Text("• $issue", color = Color(0xFFB71C1C), fontWeight = FontWeight.SemiBold, fontSize = 11.sp)
                        }
                    }
                }
            }

            // Royal Purple Toolkit Controls Panel
            Surface(shape = RoundedCornerShape(26.dp), color = RoyalPurple, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    // 1. PicsArt Filters
                    Text("فلاتر ألوان PicsArt (16 فلتر)", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(TgsColorFilter.entries) { f ->
                            FilterChip(
                                selected = doc.colorFilter == f,
                                onClick = { vm.setImportedFilter(f) },
                                label = { Text(f.labelAr) }
                            )
                        }
                    }

                    // 2. Extracted Palette Live Recolor
                    if (doc.paletteArgb.isNotEmpty()) {
                        Text("تغيير أي لون داخل الملصق (اضغط على لون لاستبداله)", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(doc.paletteArgb) { argb ->
                                val picked = selectedPaletteColor == argb
                                Box(
                                    modifier = Modifier
                                        .size(if (picked) 38.dp else 30.dp)
                                        .clip(CircleShape)
                                        .background(Color(argb))
                                        .border(if (picked) 3.dp else 1.dp, if (picked) AcidLime else Color.White, CircleShape)
                                        .clickable { selectedPaletteColor = argb }
                                )
                            }
                        }
                        selectedPaletteColor?.let { oldColor ->
                            Surface(shape = RoundedCornerShape(16.dp), color = CardDark, modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    ColorSwatchRow(
                                        label = "اختر اللون البديل:",
                                        selectedArgb = oldColor,
                                        onSelect = { newColor ->
                                            vm.recolorImportedDoc(oldColor, newColor)
                                            selectedPaletteColor = newColor
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // 3. Playback Speed
                    Text("سرعة الحركة: ${String.format("%.1fx", doc.speedMultiplier)}", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    Slider(
                        value = doc.speedMultiplier,
                        onValueChange = { vm.setImportedSpeed(it) },
                        valueRange = 0.5f..1.5f
                    )

                    // 4. Imported Layers Toggle / Delete
                    Text("طبقات الملف (${doc.layers.size})", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        doc.layers.forEach { layer ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = RoyalPurpleSoft,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = layer.name,
                                        color = if (!layer.hidden) Color.White else Color.White.copy(alpha = 0.4f),
                                        fontSize = 13.sp,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Row {
                                        IconButton(onClick = { vm.toggleImportedLayer(layer.index) }, modifier = Modifier.size(32.dp)) {
                                            Icon(
                                                if (!layer.hidden) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                                null,
                                                tint = MintAccent,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        IconButton(onClick = { vm.deleteImportedLayer(layer.index) }, modifier = Modifier.size(32.dp)) {
                                            Icon(Icons.Default.DeleteOutline, null, tint = Color(0xFFFFB3B3), modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(96.dp))
    }
}
