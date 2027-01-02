package com.mgneg.tgsstudio.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.airbnb.lottie.compose.*
import com.mgneg.tgsstudio.engine.*
import java.util.Locale

@Composable
fun TgsEditorScreen(
    vm: TgsEditorViewModel = viewModel()
) {
    val state by vm.uiState.collectAsState()
    val context = LocalContext.current
    val palette = LocalStudioPalette.current

    // Android 15+ Predictive Back navigation back to Home
    BackHandler(enabled = state.destination != StudioDestination.HOME) {
        vm.navigateTo(StudioDestination.HOME)
    }

    val svgPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) vm.importSvgIntoSelectedOrNewLayer(context, uri)
    }

    val fontPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) vm.importCustomFont(context, uri)
    }

    val tgsPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) vm.importExistingTgsOrJson(context, uri)
    }

    val mediaToTgsPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) vm.convertMediaToTgs(context, uri)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        when (state.destination) {
            StudioDestination.HOME -> StudioHomeScreen(
                state = state,
                vm = vm,
                onOpenTemplate = { vm.openTemplateInEditor(it) },
                onImportSvg = { svgPicker.launch(arrayOf("image/svg+xml", "*/*")) },
                onImportTgs = { tgsPicker.launch(arrayOf("*/*")) },
                onOpenEditor = { vm.navigateTo(StudioDestination.EDITOR) },
                onOpenSettings = { vm.navigateTo(StudioDestination.SETTINGS) }
            )

            StudioDestination.EDITOR -> StickerEditorView(
                state = state,
                vm = vm,
                onImportSvg = { svgPicker.launch(arrayOf("image/svg+xml", "*/*")) },
                onImportFont = { fontPicker.launch(arrayOf("font/ttf", "font/otf", "application/octet-stream", "*/*")) },
                onExport = { vm.exportToDownloads(context) },
                onShare = { vm.shareToTelegram(context) }
            )

            StudioDestination.TOOLKIT -> TgsToolkitScreen(
                state = state,
                vm = vm,
                onPickTgsFile = { tgsPicker.launch(arrayOf("*/*")) },
                onPickMediaToConvert = { mediaToTgsPicker.launch(arrayOf("image/*")) },
                onSaveEdited = { vm.exportImportedToDownloads(context) }
            )

            StudioDestination.SETTINGS -> StudioSettingsScreen(
                state = state,
                vm = vm
            )
        }

        // Signature Floating Pill Navigation Bar (Home · Editor · Toolkit · Settings · Quick Save)
        FloatingPillNavBar(
            current = state.destination,
            onSelectHome = { vm.navigateTo(StudioDestination.HOME) },
            onSelectEditor = { vm.navigateTo(StudioDestination.EDITOR) },
            onSelectToolkit = { vm.navigateTo(StudioDestination.TOOLKIT) },
            onSelectSettings = { vm.navigateTo(StudioDestination.SETTINGS) },
            onQuickSave = { vm.exportToDownloads(context) },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 14.dp)
        )

        // Liquid Glass About Modal (accessible from Settings or anywhere)
        if (state.showAboutLiquidGlass) {
            LiquidGlassAboutDialog(
                onDismiss = { vm.setShowAboutDialog(false) },
                onOpenUrl = { url -> vm.openExternalUrl(context, url) }
            )
        }
    }
}

@Composable
private fun StudioHomeScreen(
    state: EditorUiState,
    vm: TgsEditorViewModel,
    onOpenTemplate: (() -> TgsProject) -> Unit,
    onImportSvg: () -> Unit,
    onImportTgs: () -> Unit,
    onOpenEditor: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val context = LocalContext.current
    val palette = LocalStudioPalette.current
    val activeLibs = state.modules.count { it.isDownloaded }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Top Header with Quick Language, Dark/Light & Settings Buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(palette.acidLime),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = palette.acidLimeInk)
                }
                Column {
                    Text(
                        text = tr("استوديو التصميم الاحترافي · Android 15+", "Pro Vector Studio · Android 15+"),
                        color = palette.textMuted,
                        fontSize = 11.sp
                    )
                    Text(
                        text = "TGS Studio Ultra",
                        color = palette.textPrimary,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 17.sp
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                CircleActionButton(
                    icon = Icons.Default.Language,
                    onClick = { vm.toggleLanguage(context) }
                )
                CircleActionButton(
                    icon = if (state.themeMode.isDark) Icons.Default.LightMode else Icons.Default.DarkMode,
                    onClick = { vm.toggleThemeMode(context) }
                )
                CircleActionButton(
                    icon = Icons.Default.Settings,
                    onClick = onOpenSettings
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = tr("اصنع ملصقات\nتليجرام بحرية", "Craft Animated\nTelegram Stickers"),
                color = palette.textPrimary,
                fontSize = 31.sp,
                lineHeight = 37.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = tr(
                    "100 حركة CapCut · 20 فلتر متجه · محرك Rust JNI Zopfli · حفظ في Download/Tgs Telegram",
                    "100 CapCut Motions · 20 Vector Filters · Rust JNI Zopfli · Saves to Download/Tgs Telegram"
                ),
                color = palette.textMuted,
                fontSize = 12.sp
            )
        }

        // Quick Action Pills Row
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                Surface(
                    shape = CircleShape,
                    color = palette.acidLime,
                    modifier = Modifier.clickable { onOpenTemplate(TgsPresets::blankCanvas) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Default.Add, null, tint = palette.acidLimeInk, modifier = Modifier.size(18.dp))
                        Text(tr("ملصق من الصفر", "Blank Canvas"), color = palette.acidLimeInk, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
            item {
                Surface(
                    shape = CircleShape,
                    color = palette.royalPurple,
                    modifier = Modifier.clickable { onImportTgs() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Default.AutoFixHigh, null, tint = palette.acidLime, modifier = Modifier.size(18.dp))
                        Text(tr("تعديل ملف .tgs جاهز", "Edit .tgs / .json"), color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    }
                }
            }
            item {
                Surface(
                    shape = CircleShape,
                    color = palette.card,
                    border = BorderStroke(1.dp, palette.glassBorder),
                    modifier = Modifier.clickable { onImportSvg() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Default.UploadFile, null, tint = palette.mintAccent, modifier = Modifier.size(18.dp))
                        Text(tr("استيراد SVG", "Import SVG"), color = palette.textPrimary, fontSize = 13.sp)
                    }
                }
            }
            item {
                Surface(
                    shape = CircleShape,
                    color = palette.card,
                    border = BorderStroke(1.dp, palette.glassBorder),
                    modifier = Modifier.clickable { onOpenSettings() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (activeLibs == state.modules.size) Icons.Default.CheckCircle else Icons.Default.Extension,
                            contentDescription = null,
                            tint = if (activeLibs == state.modules.size) palette.successGreen else palette.royalPurple,
                            modifier = Modifier.size(17.dp)
                        )
                        Text(
                            text = tr("المكتبات ($activeLibs/${state.modules.size})", "Libraries ($activeLibs/${state.modules.size})"),
                            color = palette.textPrimary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }

        // Saved Editable Projects Gallery (New Feature!)
        if (state.savedProjects.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = tr("مسودات مشاريعك المحفوظة (${state.savedProjects.size})", "Your Saved Project Drafts (${state.savedProjects.size})"),
                    color = palette.textPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(state.savedProjects, key = { it.id }) { draft ->
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = palette.card,
                            border = BorderStroke(1.dp, palette.glassBorder),
                            modifier = Modifier
                                .width(172.dp)
                                .clickable { vm.openSavedProject(draft) }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = draft.name,
                                        color = palette.textPrimary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = tr("${draft.layers.size} طبقات", "${draft.layers.size} layers"),
                                        color = palette.textMuted,
                                        fontSize = 11.sp
                                    )
                                }
                                IconButton(
                                    onClick = { vm.deleteSavedProject(context, draft.id) },
                                    modifier = Modifier.size(26.dp)
                                ) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = null, tint = palette.textMuted, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        // 6 Bento Templates Grid (including 2 new templates!)
        val cards = listOf(
            Triple(
                tr("ترمينال نيون", "Cyber Terminal"),
                tr("Cyber TGS · 60fps", "Cyber TGS · 60fps"),
                Icons.Default.Terminal
            ) to TgsPresets::cyberTerminal,
            Triple(
                tr("توثيق تليجرام VIP", "Telegram Verified"),
                tr("درع ماسي مضيء", "Glowing Octagon Badge"),
                Icons.Default.Verified
            ) to TgsPresets::telegramVerifiedPro,
            Triple(
                tr("بادج اسم مضيء", "Neon Name Badge"),
                tr("خطوط TTF عربي/إنجليزي", "Arabic & English TTF"),
                Icons.Default.Title
            ) to TgsPresets::neonNameBadge,
            Triple(
                tr("بطاقة ترحيب ملكية", "Royal Greeting"),
                tr("تاج ذهبي ونص متحرك", "Golden Crown & Text"),
                Icons.Default.WorkspacePremium
            ) to TgsPresets::arabicGreetingCard,
            Triple(
                tr("قلب نابض", "Pulsing Heart"),
                tr("حركة Heartbeat نيون", "Neon Heartbeat Loop"),
                Icons.Default.Favorite
            ) to TgsPresets::pulsingHeart,
            Triple(
                tr("نجمة دوارة", "Spinning Star"),
                tr("دوران 360° مستمر", "Continuous 360° Spin"),
                Icons.Default.Star
            ) to TgsPresets::spinningStar
        )

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            cards.chunked(2).forEachIndexed { rowIdx, pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    pair.forEachIndexed { colIdx, (meta, factory) ->
                        val isLimeHero = (rowIdx == 0 && colIdx == 0)
                        BentoTemplateCard(
                            title = meta.first,
                            subtitle = meta.second,
                            icon = meta.third,
                            isLimeFeatured = isLimeHero,
                            onClick = { onOpenTemplate(factory) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Toolkit + Libraries Callout Cards
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = palette.royalPurple,
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onImportTgs() }
        ) {
            Row(
                modifier = Modifier.padding(18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tr("محرر وفاحص ملفات TGS", "TGS Sticker Inspector & Editor"),
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = tr(
                            "افتح أي ملصق تليجرام .tgs جاهز، غيّر ألوانه أو أصلحه تلقائياً واحفظه.",
                            "Open any .tgs sticker, recolor its palette, auto-fix 64KB limits & re-save."
                        ),
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 12.sp
                    )
                }
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(palette.acidLime),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = palette.acidLimeInk)
                }
            }
        }

        Spacer(Modifier.height(96.dp))
    }
}

@Composable
private fun BentoTemplateCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    isLimeFeatured: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalStudioPalette.current
    val bg = if (isLimeFeatured) palette.acidLime else palette.card
    val titleColor = if (isLimeFeatured) palette.acidLimeInk else palette.textPrimary
    val subColor = if (isLimeFeatured) palette.acidLimeInk.copy(alpha = 0.72f) else palette.textMuted
    val badgeBg = if (isLimeFeatured) palette.acidLimeInk else palette.royalPurple.copy(alpha = 0.14f)
    val badgeTint = if (isLimeFeatured) palette.acidLime else palette.royalPurple

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = bg,
        border = if (isLimeFeatured) null else BorderStroke(1.dp, palette.glassBorder),
        modifier = modifier
            .height(156.dp)
            .clickable { onClick() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(badgeBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = badgeTint, modifier = Modifier.size(20.dp))
            }

            Column {
                Text(title, color = titleColor, fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(3.dp))
                Text(subtitle, color = subColor, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(titleColor.copy(alpha = 0.16f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.65f)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(if (isLimeFeatured) palette.acidLimeInk else palette.royalPurple)
                    )
                }
            }
        }
    }
}

@Composable
private fun StickerEditorView(
    state: EditorUiState,
    vm: TgsEditorViewModel,
    onImportSvg: () -> Unit,
    onImportFont: () -> Unit,
    onExport: () -> Unit,
    onShare: () -> Unit
) {
    val context = LocalContext.current
    val palette = LocalStudioPalette.current
    val isAr = state.isArabic
    var panelTab by remember { mutableIntStateOf(0) }
    var showAddMenu by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(top = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Top Utility Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                shape = CircleShape,
                color = palette.card,
                border = BorderStroke(1.dp, palette.glassBorder)
            ) {
                Text(
                    text = "512×512 · 60 FPS · ${state.project.colorFilter.label(isAr)}",
                    color = palette.mintAccent,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                CircleActionButton(icon = Icons.AutoMirrored.Filled.Undo, enabled = state.canUndo, onClick = { vm.undo() })
                CircleActionButton(icon = Icons.AutoMirrored.Filled.Redo, enabled = state.canRedo, onClick = { vm.redo() })
                CircleActionButton(icon = Icons.Default.BookmarkBorder, onClick = { vm.saveCurrentProjectDraft(context) })
                CircleActionButton(icon = Icons.Default.Share, onClick = onShare)
                CircleActionButton(icon = Icons.Default.Settings, onClick = { vm.navigateTo(StudioDestination.SETTINGS) })
            }
        }

        state.statusBanner?.let { msg ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = palette.cardElevated,
                border = BorderStroke(1.dp, palette.glassBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(msg, color = palette.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, modifier = Modifier.weight(1f))
                    IconButton(onClick = { vm.clearBanner() }, modifier = Modifier.size(26.dp)) {
                        Icon(Icons.Default.Close, null, tint = palette.textMuted, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        // Interactive 512x512 Sticker Stage with Safe-Margin, Grid & Telegram Chat Backdrop Preview
        InteractiveStickerStage(
            lottieJson = state.buildResult?.lottieJson,
            selectedLayer = state.selectedLayer,
            isPlaying = state.isPlaying,
            showGrid = state.showGrid,
            backdrop = state.stageBackdrop,
            onDirectTransform = { dx, dy, zoom, rot -> vm.transformSelectedLayerDirect(dx, dy, zoom, rot) },
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .align(Alignment.CenterHorizontally)
        )

        // Pro Quick Tools Bar (Magic Remix, Stage Backdrop, Grid, Lock, Center, Flip H/V)
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                AssistChip(
                    onClick = { vm.magicRemixProject() },
                    label = { Text(tr("ريمكس ذكي ✨", "Magic Remix ✨"), fontSize = 11.sp) },
                    leadingIcon = { Icon(Icons.Default.AutoAwesome, null, modifier = Modifier.size(15.dp)) }
                )
            }
            item {
                AssistChip(
                    onClick = { vm.cycleStageBackdrop() },
                    label = {
                        Text(
                            text = when (state.stageBackdrop) {
                                StageBackdrop.DARK_STUDIO -> tr("خلفية: استوديو", "Bg: Studio")
                                StageBackdrop.TELEGRAM_CHAT -> tr("خلفية: شات تليجرام", "Bg: Telegram Chat")
                                StageBackdrop.LIGHT_CHECKER -> tr("خلفية: شفاف فاتح", "Bg: Light Checker")
                            },
                            fontSize = 11.sp
                        )
                    },
                    leadingIcon = { Icon(Icons.Default.Wallpaper, null, modifier = Modifier.size(15.dp)) }
                )
            }
            item {
                FilterChip(
                    selected = state.showGrid,
                    onClick = { vm.toggleGrid() },
                    label = { Text(tr("شبكة وحدود", "Safe Grid"), fontSize = 11.sp) },
                    leadingIcon = { Icon(Icons.Default.GridOn, null, modifier = Modifier.size(15.dp)) }
                )
            }
            item {
                FilterChip(
                    selected = state.selectedLayer?.locked == true,
                    onClick = { vm.toggleSelectedLayerLock() },
                    label = {
                        Text(
                            text = if (state.selectedLayer?.locked == true) tr("مقفول", "Locked") else tr("قفل", "Lock"),
                            fontSize = 11.sp
                        )
                    },
                    leadingIcon = {
                        Icon(
                            if (state.selectedLayer?.locked == true) Icons.Default.Lock else Icons.Default.LockOpen,
                            null,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                )
            }
            item {
                AssistChip(
                    onClick = { vm.alignSelectedLayer(centerX = true, centerY = true) },
                    label = { Text(tr("توسيط", "Center"), fontSize = 11.sp) }
                )
            }
            item {
                AssistChip(
                    onClick = { vm.flipSelectedLayer(horizontal = true) },
                    label = { Text(tr("قلب أفقي", "Flip H"), fontSize = 11.sp) }
                )
            }
            item {
                AssistChip(
                    onClick = { vm.flipSelectedLayer(horizontal = false) },
                    label = { Text(tr("قلب رأسي", "Flip V"), fontSize = 11.sp) }
                )
            }
        }

        // Acid-Lime Hero Status & Export Card
        LimeTgsBudgetCard(
            projectName = state.project.name,
            onProjectNameChange = { vm.updateProjectName(it) },
            buildResult = state.buildResult,
            isPlaying = state.isPlaying,
            onTogglePlay = { vm.togglePlay() },
            onSmartShrink = { vm.smartShrinkCurrentProject() },
            onExportJson = { vm.exportRawLottieJson(context) },
            onSave = onExport,
            modifier = Modifier.padding(horizontal = 16.dp)
        )

        // CapCut-Style Visual Multi-Track Timeline Strip
        CapCutTimelineCard(
            layers = state.project.layers,
            selectedLayerId = state.selectedLayer?.id,
            durationFrames = state.project.durationFrames,
            isArabic = isAr,
            onSelectLayer = { vm.selectLayer(it) },
            modifier = Modifier.padding(horizontal = 16.dp)
        )

        // Royal Purple Bottom Sheet Inspector Panel
        Surface(
            shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp, bottomStart = 24.dp, bottomEnd = 24.dp),
            color = palette.royalPurple,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = tr("عناصر الملصق (${state.project.layers.size})", "Sticker Layers (${state.project.layers.size})"),
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp
                    )
                    Box {
                        Surface(
                            shape = CircleShape,
                            color = palette.acidLime,
                            modifier = Modifier.clickable { showAddMenu = true }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Default.Add, null, tint = palette.acidLimeInk, modifier = Modifier.size(18.dp))
                                Text(tr("إضافة عنصر", "Add Layer"), color = palette.acidLimeInk, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                        DropdownMenu(expanded = showAddMenu, onDismissRequest = { showAddMenu = false }) {
                            DropdownMenuItem(
                                text = { Text(tr("خلفية / إطار هندسي", "Geometric Background")) },
                                leadingIcon = { Icon(Icons.Default.Category, null) },
                                onClick = {
                                    showAddMenu = false
                                    vm.addLayer(TgsLayer.BackgroundShape(name = if (isAr) "خلفية" else "Background"))
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(tr("نص متحرك (عربي / إنجليزي)", "Animated Vector Text")) },
                                leadingIcon = { Icon(Icons.Default.Title, null) },
                                onClick = {
                                    showAddMenu = false
                                    vm.addLayer(TgsLayer.TextVector(name = if (isAr) "نص متحرك" else "Vector Text", text = if (isAr) "أهلاً" else "HELLO"))
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(tr("أيقونة فيكتور", "Vector Icon")) },
                                leadingIcon = { Icon(Icons.Default.Star, null) },
                                onClick = {
                                    showAddMenu = false
                                    vm.addLayer(TgsLayer.IconShape(name = if (isAr) "أيقونة" else "Icon", icon = BuiltInIcon.CROWN))
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(tr("استيراد ملف SVG", "Import SVG File")) },
                                leadingIcon = { Icon(Icons.Default.UploadFile, null) },
                                onClick = { showAddMenu = false; onImportSvg() }
                            )
                            DropdownMenuItem(
                                text = { Text(tr("رسم حر باللمس", "Freehand Brush")) },
                                leadingIcon = { Icon(Icons.Default.Brush, null) },
                                onClick = {
                                    showAddMenu = false
                                    vm.addLayer(TgsLayer.FreehandDrawing(name = if (isAr) "رسم حر" else "Freehand"))
                                }
                            )
                        }
                    }
                }

                // 4-Tab CapCut/PicsArt Inspector Switcher
                val tabLabels = listOf(
                    tr("الطبقات", "Layers"),
                    tr("التصميم", "Design"),
                    tr("حركات 100", "100 Motions"),
                    tr("الفلاتر", "Filters")
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.24f))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    tabLabels.forEachIndexed { idx, label ->
                        val active = panelTab == idx
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .background(if (active) palette.acidLime else Color.Transparent)
                                .clickable { panelTab = idx }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                color = if (active) palette.acidLimeInk else Color.White,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 11.sp,
                                maxLines = 1
                            )
                        }
                    }
                }

                when (panelTab) {
                    0 -> LayersListPanel(
                        layers = state.project.layers,
                        selectedId = state.selectedLayer?.id,
                        isArabic = isAr,
                        onSelect = { vm.selectLayer(it); panelTab = 1 },
                        onMoveUp = { vm.moveLayerOrder(it, +1) },
                        onMoveDown = { vm.moveLayerOrder(it, -1) },
                        onDuplicate = { vm.duplicateLayer(it) },
                        onToggleVisible = { vm.toggleLayerVisibility(it) },
                        onDelete = { vm.deleteLayer(it) }
                    )

                    1 -> {
                        val layer = state.selectedLayer
                        if (layer != null) {
                            StyleInspectorCard(
                                state = state,
                                layer = layer,
                                vm = vm,
                                onImportSvg = onImportSvg,
                                onImportFont = onImportFont
                            )
                        } else {
                            Text(tr("أضف عنصراً للبدء في تعديله.", "Add a layer to customize its style."), color = Color.White)
                        }
                    }

                    2 -> {
                        val layer = state.selectedLayer
                        if (layer != null) {
                            Motion100InspectorCard(
                                layer = layer,
                                durationFrames = state.project.durationFrames,
                                isArabic = isAr,
                                onDurationChange = { vm.updateDuration(it) },
                                onUpdateLayer = { vm.updateSelectedLayer(recordHistory = false, transform = it) }
                            )
                        } else {
                            Text(tr("اختر عنصراً لاختيار حركته.", "Select a layer to animate."), color = Color.White)
                        }
                    }

                    3 -> {
                        PicsArtFilterPanel(
                            selected = state.project.colorFilter,
                            isArabic = isAr,
                            hdrUnlocked = state.isModuleActive(StudioModulesAndUpdatesManager.MODULE_HDR_FILTERS),
                            onSelect = { vm.setProjectColorFilter(it) },
                            onOpenLibraryManager = { vm.navigateTo(StudioDestination.SETTINGS) }
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(98.dp))
    }
}

@Composable
private fun CapCutTimelineCard(
    layers: List<TgsLayer>,
    selectedLayerId: String?,
    durationFrames: Int,
    isArabic: Boolean,
    onSelectLayer: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalStudioPalette.current
    val trackColors = listOf(Color(0xFF7C4DFF), Color(0xFF00B8D4), Color(0xFF9EE01A), Color(0xFFFF4D8D))

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = palette.card,
        border = BorderStroke(1.dp, palette.glassBorder),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    text = tr("الخط الزمني (Timeline)", "Multi-Track Timeline"),
                    color = palette.textPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
                Text(
                    text = "0.0s — ${String.format(Locale.US, "%.1f", durationFrames / 60f)}s",
                    color = palette.textMuted,
                    fontSize = 11.sp
                )
            }
            layers.reversed().forEachIndexed { idx, layer ->
                val isSel = layer.id == selectedLayerId
                val startFrac = (layer.motion.startFrame.toFloat() / durationFrames.coerceAtLeast(1)).coerceIn(0f, 0.9f)
                val endFrac = (layer.motion.endFrame.toFloat() / durationFrames.coerceAtLeast(1)).coerceIn(startFrac + 0.1f, 1f)
                val trackColor = trackColors[idx % trackColors.size]

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(24.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(palette.cardElevated)
                        .border(if (isSel) 1.5.dp else 0.dp, if (isSel) palette.royalPurple else Color.Transparent, RoundedCornerShape(8.dp))
                        .clickable { onSelectLayer(layer.id) }
                ) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        if (startFrac > 0.01f) Spacer(Modifier.weight(startFrac))
                        Box(
                            modifier = Modifier
                                .weight((endFrac - startFrac).coerceAtLeast(0.1f))
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(6.dp))
                                .background(trackColor.copy(alpha = if (layer.visible) 0.88f else 0.28f))
                                .padding(horizontal = 8.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Text(
                                text = "${layer.name} · ${AnimationLibrary.byId(layer.motion.animationId).label(isArabic)}",
                                color = if (idx % trackColors.size == 2) Color(0xFF121218) else Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (1f - endFrac > 0.01f) Spacer(Modifier.weight(1f - endFrac))
                    }
                }
            }
        }
    }
}

@Composable
private fun PicsArtFilterPanel(
    selected: TgsColorFilter,
    isArabic: Boolean,
    hdrUnlocked: Boolean,
    onSelect: (TgsColorFilter) -> Unit,
    onOpenLibraryManager: () -> Unit
) {
    val palette = LocalStudioPalette.current
    val visibleFilters = remember(hdrUnlocked) {
        TgsColorFilter.entries.filter { !it.isHdrPack || hdrUnlocked }
    }

    Surface(shape = RoundedCornerShape(20.dp), color = palette.card, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = tr("فلاتر ألوان PicsArt المتجهة (${visibleFilters.size})", "Vector Color Filters (${visibleFilters.size})"),
                    color = palette.textPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
                if (!hdrUnlocked) {
                    Surface(
                        shape = CircleShape,
                        color = palette.royalPurple,
                        modifier = Modifier.clickable { onOpenLibraryManager() }
                    ) {
                        Text(
                            text = tr("تحميل فلاتر HDR +4", "Unlock +4 HDR Filters"),
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }
            Text(
                text = tr(
                    "تُطبق مباشرة على مسارات الملصق بدون زيادة حجم ملف TGS.",
                    "Transforms Lottie RGBA vectors directly with zero file-size overhead."
                ),
                color = palette.textMuted,
                fontSize = 11.sp
            )
            visibleFilters.chunked(2).forEach { pair ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    pair.forEach { f ->
                        val active = f == selected
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (active) palette.acidLime else palette.cardElevated,
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onSelect(f) }
                        ) {
                            Text(
                                text = f.label(isArabic),
                                color = if (active) palette.acidLimeInk else palette.textPrimary,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Motion100InspectorCard(
    layer: TgsLayer,
    durationFrames: Int,
    isArabic: Boolean,
    onDurationChange: (Int) -> Unit,
    onUpdateLayer: ((TgsLayer) -> TgsLayer) -> Unit
) {
    val palette = LocalStudioPalette.current
    var selectedCat by remember { mutableStateOf(AnimationLibrary.byId(layer.motion.animationId).category) }
    val catAnimations = remember(selectedCat) { AnimationLibrary.byCategory(selectedCat) }

    Surface(shape = RoundedCornerShape(20.dp), color = palette.card, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = tr("مكتبة الـ 100 حركة (CapCut Style)", "100 CapCut Vector Animations"),
                color = palette.textPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(AnimationCategory.entries) { cat ->
                    FilterChip(
                        selected = selectedCat == cat,
                        onClick = { selectedCat = cat },
                        label = { Text(cat.label(isArabic), fontSize = 11.sp) }
                    )
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(catAnimations, key = { it.id }) { spec ->
                    val active = layer.motion.animationId == spec.id
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (active) palette.acidLime else palette.cardElevated,
                        modifier = Modifier.clickable {
                            onUpdateLayer { l -> l.withMotion(l.motion.copy(animationId = spec.id)) }
                        }
                    ) {
                        Text(
                            text = spec.label(isArabic),
                            color = if (active) palette.acidLimeInk else palette.textPrimary,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            Text(
                text = tr(
                    "بداية الحركة: فريم ${layer.motion.startFrame}  |  النهاية: فريم ${layer.motion.endFrame}",
                    "Start: Frame ${layer.motion.startFrame}  |  End: Frame ${layer.motion.endFrame}"
                ),
                color = palette.mintAccent,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Slider(
                    value = layer.motion.startFrame.toFloat(),
                    onValueChange = { sf ->
                        onUpdateLayer { l -> l.withMotion(l.motion.copy(startFrame = sf.toInt().coerceAtMost(l.motion.endFrame - 12))) }
                    },
                    valueRange = 0f..(durationFrames - 16).coerceAtLeast(10).toFloat(),
                    modifier = Modifier.weight(1f)
                )
                Slider(
                    value = layer.motion.endFrame.toFloat(),
                    onValueChange = { ef ->
                        onUpdateLayer { l -> l.withMotion(l.motion.copy(endFrame = ef.toInt().coerceAtLeast(l.motion.startFrame + 12))) }
                    },
                    valueRange = 16f..durationFrames.toFloat(),
                    modifier = Modifier.weight(1f)
                )
            }

            Text(
                text = tr(
                    "قوة / سرعة الحركة: ${String.format(Locale.US, "%.1fx", layer.motion.intensity)}",
                    "Motion Intensity: ${String.format(Locale.US, "%.1fx", layer.motion.intensity)}"
                ),
                color = palette.textPrimary,
                fontSize = 12.sp
            )
            Slider(
                value = layer.motion.intensity,
                onValueChange = { v -> onUpdateLayer { l -> l.withMotion(l.motion.copy(intensity = v)) } },
                valueRange = 0.4f..2.2f
            )

            Text(
                text = tr("شفافية العنصر: ${layer.opacity.toInt()}%", "Layer Opacity: ${layer.opacity.toInt()}%"),
                color = palette.textPrimary,
                fontSize = 12.sp
            )
            Slider(
                value = layer.opacity,
                onValueChange = { opVal ->
                    onUpdateLayer { l ->
                        when (l) {
                            is TgsLayer.BackgroundShape -> l.copy(opacity = opVal)
                            is TgsLayer.IconShape -> l.copy(opacity = opVal)
                            is TgsLayer.TextVector -> l.copy(opacity = opVal)
                            is TgsLayer.FreehandDrawing -> l.copy(opacity = opVal)
                        }
                    }
                },
                valueRange = 10f..100f
            )

            Text(
                text = tr(
                    "مدة الملصق: ${String.format(Locale.US, "%.1f", durationFrames / 60f)} ثانية ($durationFrames فريم)",
                    "Sticker Duration: ${String.format(Locale.US, "%.1f", durationFrames / 60f)}s ($durationFrames frames)"
                ),
                color = palette.textPrimary,
                fontSize = 12.sp
            )
            Slider(
                value = durationFrames.toFloat(),
                onValueChange = { onDurationChange(it.toInt()) },
                valueRange = 60f..180f
            )

            OutlinedButton(
                onClick = { onUpdateLayer { it.withTransform(posX = 256f, posY = 256f, scale = 1f, rotation = 0f) } },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(tr("توسيط وإعادة ضبط موضع العنصر", "Reset Layer Position & Scale"))
            }
        }
    }
}

@Composable
private fun InteractiveStickerStage(
    lottieJson: String?,
    selectedLayer: TgsLayer?,
    isPlaying: Boolean,
    showGrid: Boolean,
    backdrop: StageBackdrop,
    onDirectTransform: (dx: Float, dy: Float, zoom: Float, rotDeg: Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalStudioPalette.current

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(228.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(
                    when (backdrop) {
                        StageBackdrop.DARK_STUDIO -> Brush.linearGradient(listOf(Color(0xFF0E0E15), Color(0xFF151522)))
                        StageBackdrop.TELEGRAM_CHAT -> Brush.verticalGradient(listOf(Color(0xFF1C2B3A), Color(0xFF0F1C2A)))
                        StageBackdrop.LIGHT_CHECKER -> Brush.linearGradient(listOf(Color(0xFFE9ECF5), Color(0xFFDCE1EF)))
                    }
                )
                .border(1.5.dp, palette.glassBorder, RoundedCornerShape(26.dp))
                .pointerInput(selectedLayer?.id) {
                    detectTransformGestures { _, pan, zoom, rotation ->
                        val canvasScale = 512f / size.width.coerceAtLeast(1)
                        onDirectTransform(pan.x * canvasScale, pan.y * canvasScale, zoom, rotation)
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            if (backdrop == StageBackdrop.LIGHT_CHECKER) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cell = 18.dp.toPx()
                    val cols = (size.width / cell).toInt() + 1
                    val rows = (size.height / cell).toInt() + 1
                    for (r in 0 until rows) {
                        for (c in 0 until cols) {
                            if ((r + c) % 2 == 0) {
                                drawRect(
                                    color = Color(0xFFD0D5E4),
                                    topLeft = Offset(c * cell, r * cell),
                                    size = Size(cell, cell)
                                )
                            }
                        }
                    }
                }
            }

            if (!lottieJson.isNullOrBlank()) {
                val composition by rememberLottieComposition(
                    LottieCompositionSpec.JsonString(lottieJson),
                    cacheKey = lottieJson.hashCode().toString()
                )
                val progress by animateLottieCompositionAsState(
                    composition = composition,
                    isPlaying = isPlaying,
                    iterations = LottieConstants.IterateForever
                )
                LottieAnimation(
                    composition = composition,
                    progress = { progress },
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                CircularProgressIndicator(color = palette.acidLime)
            }

            if (showGrid) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val gridColor = if (backdrop == StageBackdrop.LIGHT_CHECKER) Color.Black.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.14f)
                    drawLine(gridColor, Offset(size.width / 2f, 0f), Offset(size.width / 2f, size.height), 1f)
                    drawLine(gridColor, Offset(0f, size.height / 2f), Offset(size.width, size.height / 2f), 1f)
                    val pad = size.width * 0.08f
                    drawRect(
                        color = Color(0xFF66F0E3).copy(alpha = 0.32f),
                        topLeft = Offset(pad, pad),
                        size = Size(size.width - pad * 2, size.height - pad * 2),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(1.2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f)))
                    )
                }
            }

            selectedLayer?.let { layer ->
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val px = (layer.posX / 512f) * size.width
                    val py = (layer.posY / 512f) * size.height
                    drawCircle(color = Color(0xFFBAFA2E).copy(alpha = 0.88f), radius = 7f, center = Offset(px, py))
                    drawCircle(
                        color = Color(0xFF6C47FF).copy(alpha = 0.5f),
                        radius = 22f,
                        center = Offset(px, py),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(
                            width = 2f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
                        )
                    )
                }
            }
        }
        Text(
            text = tr(
                "اسحب بإصبعك لتحريك العنصر، أو استخدم إصبعين للتكبير والتدوير",
                "Drag to move selected layer, or pinch with 2 fingers to zoom & rotate"
            ),
            color = palette.textMuted,
            fontSize = 11.sp
        )
    }
}

@Composable
private fun LimeTgsBudgetCard(
    projectName: String,
    onProjectNameChange: (String) -> Unit,
    buildResult: TgsBuildResult?,
    isPlaying: Boolean,
    onTogglePlay: () -> Unit,
    onSmartShrink: () -> Unit,
    onExportJson: () -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalStudioPalette.current
    val bytes = buildResult?.tgsBytes?.size ?: 0
    val kb = bytes / 1024f
    val ratio = (bytes.toFloat() / TgsProject.MAX_TGS_BYTES.toFloat()).coerceIn(0f, 1f)

    Surface(shape = RoundedCornerShape(26.dp), color = palette.acidLime, modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tr("حجم ملف TGS (حد تليجرام 64 KB)", "TGS Size Budget (64 KB Telegram Limit)"),
                        color = palette.acidLimeInk.copy(alpha = 0.74f),
                        fontSize = 11.sp
                    )
                    Text(
                        text = "${String.format(Locale.US, "%.1f", kb)} / 64 KB",
                        color = palette.acidLimeInk,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 24.sp
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(palette.acidLimeInk)
                            .clickable { onTogglePlay() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow, null, tint = palette.acidLime)
                    }
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(palette.acidLimeInk)
                            .clickable { onSmartShrink() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Compress, contentDescription = tr("ضغط ذكي", "Smart Shrink"), tint = palette.acidLime, modifier = Modifier.size(19.dp))
                    }
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(palette.acidLimeInk)
                            .clickable { onExportJson() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.DataObject, contentDescription = "JSON", tint = palette.acidLime, modifier = Modifier.size(19.dp))
                    }
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(palette.acidLimeInk)
                            .clickable { onSave() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Download,
                            contentDescription = tr("حفظ TGS", "Save TGS"),
                            tint = palette.acidLime,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(11.dp)
                    .clip(CircleShape)
                    .background(palette.acidLimeInk.copy(alpha = 0.22f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(ratio.coerceAtLeast(0.06f))
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(if (buildResult?.isValidForTelegram != false) palette.royalPurple else Color(0xFFD50000))
                )
            }

            OutlinedTextField(
                value = projectName,
                onValueChange = onProjectNameChange,
                label = {
                    Text(
                        text = tr("اسم الملف في Download/Tgs Telegram", "File Name in Download/Tgs Telegram"),
                        color = palette.acidLimeInk.copy(alpha = 0.78f)
                    )
                },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = palette.acidLimeInk,
                    unfocusedTextColor = palette.acidLimeInk,
                    focusedBorderColor = palette.acidLimeInk,
                    unfocusedBorderColor = palette.acidLimeInk.copy(alpha = 0.4f)
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun LayersListPanel(
    layers: List<TgsLayer>,
    selectedId: String?,
    isArabic: Boolean,
    onSelect: (String) -> Unit,
    onMoveUp: (String) -> Unit,
    onMoveDown: (String) -> Unit,
    onDuplicate: (String) -> Unit,
    onToggleVisible: (String) -> Unit,
    onDelete: (String) -> Unit
) {
    val palette = LocalStudioPalette.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        layers.reversed().forEach { layer ->
            val isSelected = layer.id == selectedId
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = if (isSelected) Color.Black.copy(alpha = 0.35f) else palette.royalPurpleSoft,
                border = if (isSelected) BorderStroke(1.5.dp, palette.acidLime) else null,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelect(layer.id) }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = layer.name,
                            color = if (layer.visible) Color.White else Color.White.copy(alpha = 0.45f),
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                        Text(
                            text = "${tr("حركة", "Motion")}: ${AnimationLibrary.byId(layer.motion.animationId).label(isArabic)}",
                            color = palette.acidLime,
                            fontSize = 11.sp
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        IconButton(onClick = { onMoveUp(layer.id) }, modifier = Modifier.size(30.dp)) {
                            Icon(Icons.Default.KeyboardArrowUp, null, tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { onMoveDown(layer.id) }, modifier = Modifier.size(30.dp)) {
                            Icon(Icons.Default.KeyboardArrowDown, null, tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { onDuplicate(layer.id) }, modifier = Modifier.size(30.dp)) {
                            Icon(Icons.Default.ContentCopy, null, tint = Color(0xFF66F0E3), modifier = Modifier.size(16.dp))
                        }
                        IconButton(onClick = { onToggleVisible(layer.id) }, modifier = Modifier.size(30.dp)) {
                            Icon(
                                if (layer.visible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        IconButton(onClick = { onDelete(layer.id) }, modifier = Modifier.size(30.dp)) {
                            Icon(Icons.Default.DeleteOutline, null, tint = Color(0xFFFFB3B3), modifier = Modifier.size(17.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StyleInspectorCard(
    state: EditorUiState,
    layer: TgsLayer,
    vm: TgsEditorViewModel,
    onImportSvg: () -> Unit,
    onImportFont: () -> Unit
) {
    val context = LocalContext.current
    val palette = LocalStudioPalette.current
    val isAr = state.isArabic
    val fontsModuleReady = state.isModuleActive(StudioModulesAndUpdatesManager.MODULE_ARABIC_FONTS)
    val extendedIconsReady = state.isModuleActive(StudioModulesAndUpdatesManager.MODULE_EXTENDED_ICONS)

    Surface(shape = RoundedCornerShape(20.dp), color = palette.card, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            when (layer) {
                is TgsLayer.BackgroundShape -> {
                    Text(tr("شكل الخلفية", "Background Geometry"), color = palette.textPrimary, fontWeight = FontWeight.SemiBold)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(BackgroundShapeType.entries) { shape ->
                            FilterChip(
                                selected = layer.shapeType == shape,
                                onClick = { vm.updateSelectedLayer(true) { (it as TgsLayer.BackgroundShape).copy(shapeType = shape) } },
                                label = { Text(shape.label(isAr)) }
                            )
                        }
                    }
                    ColorSwatchRow(tr("لون الخلفية", "Fill Color"), layer.fillColorArgb, { c ->
                        vm.updateSelectedLayer { (it as TgsLayer.BackgroundShape).copy(fillColorArgb = c) }
                    })
                    ColorSwatchRow(tr("لون الإطار والتوهج", "Rim & Glow Color"), layer.rimColorArgb, { c ->
                        vm.updateSelectedLayer { (it as TgsLayer.BackgroundShape).copy(rimColorArgb = c) }
                    })
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(tr("لمعة دوارة على الإطار", "Rotating Rim Sweep"), color = palette.textPrimary)
                        Switch(checked = layer.hasRotatingSweep, onCheckedChange = { v -> vm.updateSelectedLayer(true) { (it as TgsLayer.BackgroundShape).copy(hasRotatingSweep = v) } })
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(tr("خطوط Scanlines سينمائية", "Cyber Scanlines"), color = palette.textPrimary)
                        Switch(checked = layer.hasScanlines, onCheckedChange = { v -> vm.updateSelectedLayer(true) { (it as TgsLayer.BackgroundShape).copy(hasScanlines = v) } })
                    }
                }

                is TgsLayer.TextVector -> {
                    OutlinedTextField(
                        value = layer.text,
                        onValueChange = { txt -> vm.updateSelectedLayer { (it as TgsLayer.TextVector).copy(text = txt) } },
                        label = { Text(tr("اكتب أي نص (عربي أو إنجليزي)", "Enter text (Arabic or English)")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(FontStyleOption.entries.filter { it != FontStyleOption.CUSTOM_TTF }) { font ->
                            FilterChip(
                                selected = layer.fontStyle == font,
                                onClick = { vm.updateSelectedLayer(true) { (it as TgsLayer.TextVector).copy(fontStyle = font) } },
                                label = { Text(font.label(isAr)) }
                            )
                        }
                    }

                    // Pro Arabic Cairo Font Module Integration
                    if (fontsModuleReady) {
                        FilledTonalButton(
                            onClick = { vm.applyDownloadedCairoFontIfAvailable(context) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.CheckCircle, null, tint = palette.successGreen)
                            Spacer(Modifier.width(8.dp))
                            Text(tr("تفعيل خط Cairo Bold المحمّل ✓", "Use Downloaded Cairo Bold ✓"))
                        }
                    } else {
                        OutlinedButton(
                            onClick = { vm.navigateTo(StudioDestination.SETTINGS) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.CloudDownload, null)
                            Spacer(Modifier.width(8.dp))
                            Text(tr("تحميل حزمة الخطوط العربية من الإعدادات", "Download Arabic Fonts Pack in Settings"))
                        }
                    }

                    FilledTonalButton(onClick = onImportFont, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.FontDownload, null)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            layer.customFontName?.let { tr("الخط: $it (تغيير)", "Font: $it (Change)") }
                                ?: tr("اختيار خط مخصص من الجهاز (.ttf / .otf)", "Import Custom Device Font (.ttf / .otf)")
                        )
                    }
                    Text(tr("حجم الخط: ${layer.fontSizePx.toInt()}", "Font Size: ${layer.fontSizePx.toInt()}"), color = palette.textPrimary)
                    Slider(value = layer.fontSizePx, onValueChange = { sz -> vm.updateSelectedLayer { (it as TgsLayer.TextVector).copy(fontSizePx = sz) } }, valueRange = 28f..150f)
                    ColorSwatchRow(tr("لون النص", "Text Color"), layer.fillColorArgb, { c -> vm.updateSelectedLayer { (it as TgsLayer.TextVector).copy(fillColorArgb = c) } })
                    ColorSwatchRow(tr("لون التوهج", "Glow Color"), layer.glowColorArgb, { c -> vm.updateSelectedLayer { (it as TgsLayer.TextVector).copy(glowColorArgb = c) } })
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(tr("توهج نيون", "Neon Glow"), color = palette.textPrimary)
                        Switch(checked = layer.hasGlow, onCheckedChange = { v -> vm.updateSelectedLayer(true) { (it as TgsLayer.TextVector).copy(hasGlow = v) } })
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(tr("خط مفرغ (Outline فقط)", "Outline Stroke Only"), color = palette.textPrimary)
                        Switch(checked = layer.strokeOnly, onCheckedChange = { v -> vm.updateSelectedLayer(true) { (it as TgsLayer.TextVector).copy(strokeOnly = v) } })
                    }
                }

                is TgsLayer.IconShape -> {
                    val visibleIcons = remember(extendedIconsReady) {
                        BuiltInIcon.entries.filter { it != BuiltInIcon.CUSTOM_SVG && (!it.isExtendedPack || extendedIconsReady) }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(visibleIcons) { ic ->
                            FilterChip(
                                selected = layer.icon == ic,
                                onClick = { vm.updateSelectedLayer(true) { (it as TgsLayer.IconShape).copy(icon = ic) } },
                                label = { Text(ic.label(isAr)) }
                            )
                        }
                    }
                    if (!extendedIconsReady) {
                        OutlinedButton(
                            onClick = { vm.navigateTo(StudioDestination.SETTINGS) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Extension, null)
                            Spacer(Modifier.width(6.dp))
                            Text(tr("فتح +8 أيقونات إضافية من مركز المكتبات", "Unlock +8 Vector Icons in Library Hub"))
                        }
                    }
                    FilledTonalButton(onClick = onImportSvg, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.UploadFile, null)
                        Spacer(Modifier.width(6.dp))
                        Text(tr("استيراد أو استبدال بملف SVG", "Import or Replace with SVG"))
                    }
                    ColorSwatchRow(tr("اللون الأساسي", "Core Color"), layer.coreColorArgb, { c -> vm.updateSelectedLayer { (it as TgsLayer.IconShape).copy(coreColorArgb = c) } })
                    ColorSwatchRow(tr("لون التوهج", "Glow Color"), layer.glowColorArgb, { c -> vm.updateSelectedLayer { (it as TgsLayer.IconShape).copy(glowColorArgb = c) } })
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(tr("تعبئة كاملة (Fill)", "Solid Fill Mode"), color = palette.textPrimary)
                        Switch(checked = layer.fillMode, onCheckedChange = { v -> vm.updateSelectedLayer(true) { (it as TgsLayer.IconShape).copy(fillMode = v) } })
                    }
                }

                is TgsLayer.FreehandDrawing -> {
                    FreehandDrawingPad(
                        existingStrokes = layer.strokes,
                        onStrokeFinished = { vm.addFreehandStroke(it) },
                        onUndo = { vm.undoFreehandStroke() },
                        onClear = { vm.clearFreehandStrokes() }
                    )
                }
            }
        }
    }
}

@Composable
private fun FloatingPillNavBar(
    current: StudioDestination,
    onSelectHome: () -> Unit,
    onSelectEditor: () -> Unit,
    onSelectToolkit: () -> Unit,
    onSelectSettings: () -> Unit,
    onQuickSave: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalStudioPalette.current
    Surface(
        shape = CircleShape,
        color = palette.pillNavBg,
        shadowElevation = 14.dp,
        border = BorderStroke(1.dp, palette.glassBorder),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            PillNavIcon(icon = Icons.Default.Home, active = current == StudioDestination.HOME, onClick = onSelectHome)
            PillNavIcon(icon = Icons.Default.Layers, active = current == StudioDestination.EDITOR, onClick = onSelectEditor)
            PillNavIcon(icon = Icons.Default.AutoFixHigh, active = current == StudioDestination.TOOLKIT, onClick = onSelectToolkit)
            PillNavIcon(icon = Icons.Default.Settings, active = current == StudioDestination.SETTINGS, onClick = onSelectSettings)
            PillNavIcon(icon = Icons.Default.Download, active = false, onClick = onQuickSave)
        }
    }
}

@Composable
private fun PillNavIcon(icon: ImageVector, active: Boolean, onClick: () -> Unit) {
    val palette = LocalStudioPalette.current
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(if (active) palette.acidLime else Color.Transparent)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (active) palette.acidLimeInk else palette.textPrimary.copy(alpha = 0.85f),
            modifier = Modifier.size(21.dp)
        )
    }
}

@Composable
private fun CircleActionButton(icon: ImageVector, enabled: Boolean = true, onClick: () -> Unit) {
    val palette = LocalStudioPalette.current
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(palette.card)
            .border(1.dp, palette.glassBorder, CircleShape)
            .clickable(enabled = enabled) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (enabled) palette.textPrimary else palette.textMuted.copy(alpha = 0.4f),
            modifier = Modifier.size(19.dp)
        )
    }
}

private fun TgsLayer.withMotion(newMotion: LayerMotion): TgsLayer = when (this) {
    is TgsLayer.BackgroundShape -> copy(motion = newMotion)
    is TgsLayer.IconShape -> copy(motion = newMotion)
    is TgsLayer.TextVector -> copy(motion = newMotion)
    is TgsLayer.FreehandDrawing -> copy(motion = newMotion)
}

private fun TgsLayer.withTransform(
    posX: Float = this.posX,
    posY: Float = this.posY,
    scale: Float = this.scale,
    rotation: Float = this.rotation
): TgsLayer = when (this) {
    is TgsLayer.BackgroundShape -> copy(posX = posX, posY = posY, scale = scale, rotation = rotation)
    is TgsLayer.IconShape -> copy(posX = posX, posY = posY, scale = scale, rotation = rotation)
    is TgsLayer.TextVector -> copy(posX = posX, posY = posY, scale = scale, rotation = rotation)
    is TgsLayer.FreehandDrawing -> copy(posX = posX, posY = posY, scale = scale, rotation = rotation)
}
