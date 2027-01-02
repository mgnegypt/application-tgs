package com.mgneg.tgsstudio.ui

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.airbnb.lottie.compose.*
import com.mgneg.tgsstudio.engine.StudioModulesAndUpdatesManager
import com.mgneg.tgsstudio.engine.TgradishNativeBridge
import com.mgneg.tgsstudio.engine.TgsColorFilter
import java.util.Locale

/**
 * TGS Toolkit Screen:
 * Open any existing .tgs or Lottie .json sticker, inspect Telegram rules,
 * auto-fix 512x512 / 64KB compliance in 1 tap, recolor extracted palette,
 * apply 20 filters (16 built-in + 4 HDR LUT), hide/delete layers, share, and re-export.
 */
@Composable
fun TgsToolkitScreen(
    state: EditorUiState,
    vm: TgsEditorViewModel,
    onPickTgsFile: () -> Unit,
    onPickMediaToConvert: () -> Unit,
    onSaveEdited: () -> Unit
) {
    val context = LocalContext.current
    val palette = LocalStudioPalette.current
    val isAr = state.isArabic
    var selectedPaletteColor by remember { mutableStateOf<Long?>(null) }
    val doc = state.importedDoc
    val previewJson = state.importedPreviewJson
    val hdrUnlocked = state.isModuleActive(StudioModulesAndUpdatesManager.MODULE_HDR_FILTERS)
    val hdGifUnlocked = state.isModuleActive(StudioModulesAndUpdatesManager.MODULE_MULTIFRAME_GIF)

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
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tr("محرر وفاحص TGS الجاهز", "TGS Inspector & Toolkit"),
                    color = palette.textPrimary,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 21.sp
                )
                Text(
                    text = tr("افتح أي .tgs أو .json وعدّل ألوانه وطبقاته وفلاتره", "Inspect, recolor, fix & export any .tgs or Lottie .json"),
                    color = palette.textMuted,
                    fontSize = 12.sp
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = CircleShape,
                    color = palette.acidLime,
                    modifier = Modifier.clickable { onPickTgsFile() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(Icons.Default.FolderOpen, null, tint = palette.acidLimeInk, modifier = Modifier.size(18.dp))
                        Text(tr("فتح ملف", "Open File"), color = palette.acidLimeInk, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(palette.card)
                        .border(1.dp, palette.glassBorder, CircleShape)
                        .clickable { vm.navigateTo(StudioDestination.SETTINGS) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Settings, contentDescription = tr("الإعدادات", "Settings"), tint = palette.textPrimary, modifier = Modifier.size(19.dp))
                }
            }
        }

        state.statusBanner?.let { msg ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = palette.cardElevated,
                border = BorderStroke(1.dp, palette.glassBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(msg, color = palette.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, modifier = Modifier.weight(1f))
                    IconButton(onClick = { vm.clearBanner() }, modifier = Modifier.size(24.dp)) {
                        Icon(Icons.Default.Close, null, tint = palette.textMuted, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        // Rust JNI Media / Animated GIF to TGS Converter Card
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = palette.card,
            border = BorderStroke(1.dp, palette.glassBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tr("محوّل الصور و GIF المتحرك إلى TGS", "Image & Animated GIF to TGS"),
                        color = palette.textPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    Text(
                        text = buildString {
                            append(
                                if (TgradishNativeBridge.isRustLoaded)
                                    tr("محرك Rust Zopfli مفعّل", "Rust JNI Zopfli Active")
                                else
                                    tr("محرك Kotlin RLE مفعّل", "Kotlin RLE Engine Active")
                            )
                            append(if (hdGifUnlocked) " · HD 36×36 ✓" else " · 26×26")
                        },
                        color = palette.mintAccent,
                        fontSize = 11.sp
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = palette.royalPurple,
                    modifier = Modifier.clickable { onPickMediaToConvert() }
                ) {
                    Text(
                        text = tr("تحويل صورة/GIF", "Convert Media"),
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp)
                    )
                }
            }
        }

        if (doc == null || previewJson.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = palette.card,
                border = BorderStroke(1.dp, palette.glassBorder),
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
                            .background(palette.royalPurple),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.UploadFile, null, tint = Color.White, modifier = Modifier.size(32.dp))
                    }
                    Text(
                        text = tr("اختر ملف .tgs أو Lottie .json من جهازك", "Pick a .tgs or Lottie .json file"),
                        color = palette.textPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                    Text(
                        text = tr(
                            "سيتم فك ضغطه تلقائياً لتعديل ألوانه، إصلاح مقاساته وضغطه تحت 64KB، تطبيق الفلاتر، وحفظه أو مشاركته.",
                            "Auto-decompresses .tgs so you can recolor palettes, auto-fix 64KB limits, apply filters, toggle layers & export."
                        ),
                        color = palette.textMuted,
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
                    .background(palette.stageBg)
                    .border(1.5.dp, palette.acidLime.copy(alpha = 0.55f), RoundedCornerShape(26.dp)),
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

            // Acid-Lime Inspector, Auto-Fixer & Export Card
            val v = doc.validation
            val issues = v.issues(isAr)
            Surface(shape = RoundedCornerShape(24.dp), color = palette.acidLime, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (v.isTelegramValid)
                                    tr("فحص تليجرام: متوافق 100% ✓", "Telegram Check: 100% Valid ✓")
                                else
                                    tr("تنبيهات توافق تليجرام", "Telegram Compatibility Alerts"),
                                color = palette.acidLimeInk.copy(alpha = 0.78f),
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.sp
                            )
                            Text(
                                text = "${String.format(Locale.US, "%.1f", v.compressedBytes / 1024.0)} / 64 KB",
                                color = palette.acidLimeInk,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 24.sp
                            )
                            Text(
                                text = "${v.width}×${v.height} · ${v.fps} fps · ${v.frames} ${tr("فريم", "frames")}",
                                color = palette.acidLimeInk,
                                fontSize = 12.sp
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(palette.acidLimeInk)
                                    .clickable { vm.shareToTelegram(context) },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null, tint = palette.acidLime, modifier = Modifier.size(19.dp))
                            }
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(palette.acidLimeInk)
                                    .clickable { vm.exportRawLottieJson(context) },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.DataObject, contentDescription = "JSON", tint = palette.acidLime, modifier = Modifier.size(19.dp))
                            }
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(palette.acidLimeInk)
                                    .clickable { onSaveEdited() },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Download,
                                    contentDescription = tr("حفظ المعدّل", "Save TGS"),
                                    tint = palette.acidLime,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }
                    }

                    if (issues.isNotEmpty()) {
                        issues.forEach { issue ->
                            Text("• $issue", color = Color(0xFFB71C1C), fontWeight = FontWeight.SemiBold, fontSize = 11.sp)
                        }
                    }

                    // 1-Tap Smart Auto-Fix & 64KB Optimizer Button
                    Surface(
                        shape = CircleShape,
                        color = palette.acidLimeInk,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { vm.autoFixImportedForTelegram() }
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 9.dp, horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(Icons.Default.AutoFixHigh, contentDescription = null, tint = palette.acidLime, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = tr("إصلاح تلقائي وضغط ذكي لتوافق 64KB", "1-Tap Auto-Fix & Smart 64KB Shrink"),
                                color = palette.acidLime,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }

            // Royal Purple Toolkit Controls Panel
            Surface(shape = RoundedCornerShape(26.dp), color = palette.royalPurple, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    // 1. Filters (16 Built-in + 4 HDR Cinema Pack)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = tr("فلاتر الألوان المتجهة", "Vector Color Filters"),
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        if (!hdrUnlocked) {
                            Surface(
                                shape = CircleShape,
                                color = palette.acidLime,
                                modifier = Modifier.clickable { vm.navigateTo(StudioDestination.SETTINGS) }
                            ) {
                                Text(
                                    text = tr("+ تحميل HDR", "+ Get HDR Pack"),
                                    color = palette.acidLimeInk,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    val availableFilters = remember(hdrUnlocked) {
                        TgsColorFilter.entries.filter { !it.isHdrPack || hdrUnlocked }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(availableFilters) { f ->
                            val selected = doc.colorFilter == f
                            Surface(
                                shape = CircleShape,
                                color = if (selected) palette.acidLime else palette.royalPurpleSoft,
                                modifier = Modifier.clickable { vm.setImportedFilter(f) }
                            ) {
                                Text(
                                    text = f.label(isAr),
                                    color = if (selected) palette.acidLimeInk else Color.White,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }

                    // 2. Extracted Palette Live Recolor
                    if (doc.paletteArgb.isNotEmpty()) {
                        Text(
                            text = tr("تغيير أي لون داخل الملصق (اضغط على لون لاستبداله)", "Live Palette Recolor (Tap any color to replace)"),
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(doc.paletteArgb) { argb ->
                                val picked = selectedPaletteColor == argb
                                Box(
                                    modifier = Modifier
                                        .size(if (picked) 38.dp else 30.dp)
                                        .clip(CircleShape)
                                        .background(Color(argb))
                                        .border(if (picked) 3.dp else 1.dp, if (picked) palette.acidLime else Color.White, CircleShape)
                                        .clickable { selectedPaletteColor = argb }
                                )
                            }
                        }
                        selectedPaletteColor?.let { oldColor ->
                            Surface(shape = RoundedCornerShape(16.dp), color = palette.card, modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    ColorSwatchRow(
                                        label = tr("اختر اللون البديل:", "Pick replacement color:"),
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
                    Text(
                        text = tr(
                            "سرعة الحركة: ${String.format(Locale.US, "%.1fx", doc.speedMultiplier)}",
                            "Playback Speed: ${String.format(Locale.US, "%.1fx", doc.speedMultiplier)}"
                        ),
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp
                    )
                    Slider(
                        value = doc.speedMultiplier,
                        onValueChange = { vm.setImportedSpeed(it) },
                        valueRange = 0.5f..1.5f
                    )

                    // 4. Imported Layers Toggle / Delete
                    Text(
                        text = tr("طبقات الملف (${doc.layers.size})", "Sticker Layers (${doc.layers.size})"),
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        doc.layers.forEach { layer ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = palette.royalPurpleSoft,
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
                                                tint = Color(0xFF66F0E3),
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

        Spacer(Modifier.height(98.dp))
    }
}
