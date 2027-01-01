package com.mgneg.tgsstudio.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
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

private val ObsidianBg = Color(0xFF14141C)
private val CardDark = Color(0xFF1F1F2B)
private val CardDarkElevated = Color(0xFF282838)
private val AcidLime = Color(0xFFBAFA2E)
private val AcidLimeInk = Color(0xFF121218)
private val RoyalPurple = Color(0xFF6C47FF)
private val RoyalPurpleSoft = Color(0xFF7F5EFF)
private val MintAccent = Color(0xFF66F0E3)
private val MutedText = Color(0xFF9E9EB5)

@Composable
fun TgsEditorScreen(
    vm: TgsEditorViewModel = viewModel()
) {
    val state by vm.uiState.collectAsState()
    val context = LocalContext.current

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
            .background(ObsidianBg)
    ) {
        when (state.destination) {
            StudioDestination.HOME -> StudioHomeScreen(
                state = state,
                onOpenTemplate = { vm.openTemplateInEditor(it) },
                onImportSvg = { svgPicker.launch(arrayOf("image/svg+xml", "*/*")) },
                onImportTgs = { tgsPicker.launch(arrayOf("*/*")) },
                onOpenEditor = { vm.navigateTo(StudioDestination.EDITOR) }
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
        }

        // Signature Floating Glassmorphic Pill Navigation Bar
        FloatingPillNavBar(
            current = state.destination,
            onSelectHome = { vm.navigateTo(StudioDestination.HOME) },
            onSelectEditor = { vm.navigateTo(StudioDestination.EDITOR) },
            onSelectToolkit = { vm.navigateTo(StudioDestination.TOOLKIT) },
            onQuickSave = { vm.exportToDownloads(context) },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 18.dp)
        )
    }
}

@Composable
private fun StudioHomeScreen(
    state: EditorUiState,
    onOpenTemplate: (() -> TgsProject) -> Unit,
    onImportSvg: () -> Unit,
    onImportTgs: () -> Unit,
    onOpenEditor: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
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
                        .background(MintAccent),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = AcidLimeInk)
                }
                Column {
                    Text("استوديو التصميم الاحترافي", color = MutedText, fontSize = 12.sp)
                    Text("TGS Studio Pro", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CircleActionButton(icon = Icons.Default.FolderOpen, onClick = onImportTgs)
                CircleActionButton(icon = Icons.Default.Edit, onClick = onOpenEditor)
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "اصنع ملصقات\nتليجرام بحرية",
                color = Color.White,
                fontSize = 32.sp,
                lineHeight = 38.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = "100 حركة CapCut · 16 فلتر PicsArt · محرر TGS جاهز · حفظ في Download/Tgs Telegram",
                color = MutedText,
                fontSize = 12.sp
            )
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                Surface(
                    shape = CircleShape,
                    color = AcidLime,
                    modifier = Modifier.clickable { onOpenTemplate(TgsPresets::blankCanvas) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Default.Add, null, tint = AcidLimeInk, modifier = Modifier.size(18.dp))
                        Text("ملصق من الصفر", color = AcidLimeInk, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
            item {
                Surface(
                    shape = CircleShape,
                    color = RoyalPurple,
                    modifier = Modifier.clickable { onImportTgs() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Default.AutoFixHigh, null, tint = AcidLime, modifier = Modifier.size(18.dp))
                        Text("تعديل ملف .tgs جاهز", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    }
                }
            }
            item {
                Surface(
                    shape = CircleShape,
                    color = CardDark,
                    modifier = Modifier.clickable { onImportSvg() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Default.UploadFile, null, tint = MintAccent, modifier = Modifier.size(18.dp))
                        Text("استيراد SVG", color = Color.White, fontSize = 13.sp)
                    }
                }
            }
        }

        val cards = listOf(
            Triple("ترمينال نيون", "Cyber TGS · 60fps", Icons.Default.Terminal) to TgsPresets::cyberTerminal,
            Triple("بادج اسم مضيء", "خطوط TTF عربي/إنجليزي", Icons.Default.Title) to TgsPresets::neonNameBadge,
            Triple("قلب نابض", "حركة Heartbeat نيون", Icons.Default.Favorite) to TgsPresets::pulsingHeart,
            Triple("نجمة دوارة", "دوران 360° مستمر", Icons.Default.Star) to TgsPresets::spinningStar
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

        Surface(
            shape = RoundedCornerShape(24.dp),
            color = RoyalPurple,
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
                    Text("محرر وفاحص ملفات TGS", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "افتح أي ملصق تليجرام .tgs جاهز، غيّر ألوانه أو طبّق فلاتر PicsArt واحفظه تاني.",
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 12.sp
                    )
                }
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(AcidLime),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.ArrowBack, null, tint = AcidLimeInk)
                }
            }
        }

        Spacer(Modifier.height(92.dp))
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
    val bg = if (isLimeFeatured) AcidLime else CardDark
    val titleColor = if (isLimeFeatured) AcidLimeInk else Color.White
    val subColor = if (isLimeFeatured) AcidLimeInk.copy(alpha = 0.7f) else MutedText
    val badgeBg = if (isLimeFeatured) AcidLimeInk else MintAccent
    val badgeTint = if (isLimeFeatured) AcidLime else AcidLimeInk

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = bg,
        modifier = modifier
            .height(164.dp)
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
                Text(title, color = titleColor, fontWeight = FontWeight.Bold, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(3.dp))
                Text(subtitle, color = subColor, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(titleColor.copy(alpha = 0.18f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.65f)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(if (isLimeFeatured) AcidLimeInk else AcidLime)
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
    var panelTab by remember { mutableIntStateOf(0) } // 0=Layers+Timeline, 1=Style, 2=100 Animations, 3=16 Filters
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
            Surface(shape = CircleShape, color = CardDark) {
                Text(
                    text = "512×512 · 60 FPS · ${state.project.colorFilter.labelAr}",
                    color = MintAccent,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CircleActionButton(icon = Icons.Default.Undo, enabled = state.canUndo, onClick = { vm.undo() })
                CircleActionButton(icon = Icons.Default.Redo, enabled = state.canRedo, onClick = { vm.redo() })
                CircleActionButton(icon = Icons.Default.Share, onClick = onShare)
            }
        }

        state.statusBanner?.let { msg ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = CardDarkElevated,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(msg, color = AcidLime, fontSize = 12.sp, modifier = Modifier.weight(1f))
                    IconButton(onClick = { vm.clearBanner() }, modifier = Modifier.size(26.dp)) {
                        Icon(Icons.Default.Close, null, tint = Color.White, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        // Interactive 512x512 Sticker Stage with Safe-Margin & Alignment Grid
        InteractiveStickerStage(
            lottieJson = state.buildResult?.lottieJson,
            selectedLayer = state.selectedLayer,
            isPlaying = state.isPlaying,
            showGrid = state.showGrid,
            onDirectTransform = { dx, dy, zoom, rot -> vm.transformSelectedLayerDirect(dx, dy, zoom, rot) },
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .align(Alignment.CenterHorizontally)
        )

        // Pro Quick Alignment, Flip, Lock & Grid Bar (CapCut / PicsArt style)
        LazyRow(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                FilterChip(
                    selected = state.showGrid,
                    onClick = { vm.toggleGrid() },
                    label = { Text("شبكة وحدود", fontSize = 11.sp) },
                    leadingIcon = { Icon(Icons.Default.GridOn, null, modifier = Modifier.size(15.dp)) }
                )
            }
            item {
                FilterChip(
                    selected = state.selectedLayer?.locked == true,
                    onClick = { vm.toggleSelectedLayerLock() },
                    label = { Text(if (state.selectedLayer?.locked == true) "مقفول" else "قفل", fontSize = 11.sp) },
                    leadingIcon = { Icon(if (state.selectedLayer?.locked == true) Icons.Default.Lock else Icons.Default.LockOpen, null, modifier = Modifier.size(15.dp)) }
                )
            }
            item {
                AssistChip(
                    onClick = { vm.alignSelectedLayer(centerX = true, centerY = true) },
                    label = { Text("توسيط", fontSize = 11.sp) }
                )
            }
            item {
                AssistChip(
                    onClick = { vm.flipSelectedLayer(horizontal = true) },
                    label = { Text("قلب أفقي", fontSize = 11.sp) }
                )
            }
            item {
                AssistChip(
                    onClick = { vm.flipSelectedLayer(horizontal = false) },
                    label = { Text("قلب رأسي", fontSize = 11.sp) }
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
            onSave = onExport,
            modifier = Modifier.padding(horizontal = 16.dp)
        )

        // CapCut-Style Visual Multi-Track Timeline Strip
        CapCutTimelineCard(
            layers = state.project.layers,
            selectedLayerId = state.selectedLayer?.id,
            durationFrames = state.project.durationFrames,
            onSelectLayer = { vm.selectLayer(it) },
            modifier = Modifier.padding(horizontal = 16.dp)
        )

        // Royal Purple Bottom Sheet Panel
        Surface(
            shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp, bottomStart = 24.dp, bottomEnd = 24.dp),
            color = RoyalPurple,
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
                        text = "عناصر الملصق (${state.project.layers.size})",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp
                    )
                    Box {
                        Surface(
                            shape = CircleShape,
                            color = AcidLime,
                            modifier = Modifier.clickable { showAddMenu = true }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Default.Add, null, tint = AcidLimeInk, modifier = Modifier.size(18.dp))
                                Text("إضافة عنصر", color = AcidLimeInk, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                        DropdownMenu(expanded = showAddMenu, onDismissRequest = { showAddMenu = false }) {
                            DropdownMenuItem(
                                text = { Text("خلفية / إطار هندسي") },
                                leadingIcon = { Icon(Icons.Default.Category, null) },
                                onClick = { showAddMenu = false; vm.addLayer(TgsLayer.BackgroundShape()) }
                            )
                            DropdownMenuItem(
                                text = { Text("نص متحرك (عربي / إنجليزي)") },
                                leadingIcon = { Icon(Icons.Default.Title, null) },
                                onClick = { showAddMenu = false; vm.addLayer(TgsLayer.TextVector(text = "أهلاً")) }
                            )
                            DropdownMenuItem(
                                text = { Text("أيقونة فيكتور") },
                                leadingIcon = { Icon(Icons.Default.Star, null) },
                                onClick = { showAddMenu = false; vm.addLayer(TgsLayer.IconShape(icon = BuiltInIcon.CROWN)) }
                            )
                            DropdownMenuItem(
                                text = { Text("استيراد ملف SVG") },
                                leadingIcon = { Icon(Icons.Default.UploadFile, null) },
                                onClick = { showAddMenu = false; onImportSvg() }
                            )
                            DropdownMenuItem(
                                text = { Text("رسم حر بإيدك") },
                                leadingIcon = { Icon(Icons.Default.Brush, null) },
                                onClick = { showAddMenu = false; vm.addLayer(TgsLayer.FreehandDrawing()) }
                            )
                        }
                    }
                }

                // 4-Tab CapCut/PicsArt Inspector Switcher
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.24f))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    listOf("الطبقات", "التصميم", "حركات 100", "فلاتر 16").forEachIndexed { idx, label ->
                        val active = panelTab == idx
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .background(if (active) AcidLime else Color.Transparent)
                                .clickable { panelTab = idx }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                color = if (active) AcidLimeInk else Color.White,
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
                            StyleInspectorCard(layer = layer, vm = vm, onImportSvg = onImportSvg, onImportFont = onImportFont)
                        } else {
                            Text("أضف عنصراً للبدء في تعديله.", color = Color.White)
                        }
                    }

                    2 -> {
                        val layer = state.selectedLayer
                        if (layer != null) {
                            Motion100InspectorCard(
                                layer = layer,
                                durationFrames = state.project.durationFrames,
                                onDurationChange = { vm.updateDuration(it) },
                                onUpdateLayer = { vm.updateSelectedLayer(recordHistory = false, transform = it) }
                            )
                        } else {
                            Text("اختر عنصراً لاختيار حركته.", color = Color.White)
                        }
                    }

                    3 -> {
                        PicsArtFilterPanel(
                            selected = state.project.colorFilter,
                            onSelect = { vm.setProjectColorFilter(it) }
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(96.dp))
    }
}

@Composable
private fun CapCutTimelineCard(
    layers: List<TgsLayer>,
    selectedLayerId: String?,
    durationFrames: Int,
    onSelectLayer: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val trackColors = listOf(Color(0xFF7C4DFF), Color(0xFF00E5FF), Color(0xFFBAFA2E), Color(0xFFFF4D8D))
    Surface(shape = RoundedCornerShape(20.dp), color = CardDark, modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("الخط الزمني (Timeline)", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                Text("0.0s — ${String.format("%.1f", durationFrames / 60f)}s", color = MutedText, fontSize = 11.sp)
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
                        .background(Color.Black.copy(alpha = 0.35f))
                        .border(if (isSel) 1.5.dp else 0.dp, if (isSel) AcidLime else Color.Transparent, RoundedCornerShape(8.dp))
                        .clickable { onSelectLayer(layer.id) }
                ) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        if (startFrac > 0.01f) Spacer(Modifier.weight(startFrac))
                        Box(
                            modifier = Modifier
                                .weight((endFrac - startFrac).coerceAtLeast(0.1f))
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(6.dp))
                                .background(trackColor.copy(alpha = if (layer.visible) 0.85f else 0.25f))
                                .padding(horizontal = 8.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Text(
                                text = "${layer.name} · ${AnimationLibrary.byId(layer.motion.animationId).labelAr}",
                                color = if (trackColor == AcidLime) AcidLimeInk else Color.White,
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
    onSelect: (TgsColorFilter) -> Unit
) {
    Surface(shape = RoundedCornerShape(20.dp), color = CardDark, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("فلاتر ألوان PicsArt الفورية (16 فلتر)", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Text("بتطبق على كل ألوان الملصق بدون زيادة حجم ملف TGS.", color = MutedText, fontSize = 11.sp)
            TgsColorFilter.entries.chunked(2).forEach { pair ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    pair.forEach { f ->
                        val active = f == selected
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (active) AcidLime else CardDarkElevated,
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onSelect(f) }
                        ) {
                            Text(
                                text = f.labelAr,
                                color = if (active) AcidLimeInk else Color.White,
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
    onDurationChange: (Int) -> Unit,
    onUpdateLayer: ((TgsLayer) -> TgsLayer) -> Unit
) {
    var selectedCat by remember { mutableStateOf(AnimationLibrary.byId(layer.motion.animationId).category) }
    val catAnimations = remember(selectedCat) { AnimationLibrary.byCategory(selectedCat) }

    Surface(shape = RoundedCornerShape(20.dp), color = CardDark, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("مكتبة الـ 100 حركة (CapCut Style)", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)

            // 5 Category Chips
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(AnimationCategory.entries) { cat ->
                    FilterChip(
                        selected = selectedCat == cat,
                        onClick = { selectedCat = cat },
                        label = { Text(cat.labelAr, fontSize = 11.sp) }
                    )
                }
            }

            // 20 Animations in selected category
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(catAnimations, key = { it.id }) { spec ->
                    val active = layer.motion.animationId == spec.id
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (active) AcidLime else CardDarkElevated,
                        modifier = Modifier.clickable {
                            onUpdateLayer { l -> l.withMotion(l.motion.copy(animationId = spec.id)) }
                        }
                    ) {
                        Text(
                            text = spec.labelAr,
                            color = if (active) AcidLimeInk else Color.White,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            // Timing & Intensity Controls
            Text("بداية الحركة: فريم ${layer.motion.startFrame}  |  النهاية: فريم ${layer.motion.endFrame}", color = MintAccent, fontSize = 12.sp)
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

            Text("قوة / سرعة الحركة: ${String.format("%.1fx", layer.motion.intensity)}", color = Color.White, fontSize = 12.sp)
            Slider(
                value = layer.motion.intensity,
                onValueChange = { v -> onUpdateLayer { l -> l.withMotion(l.motion.copy(intensity = v)) } },
                valueRange = 0.4f..2.2f
            )

            Text("شفافية العنصر: ${layer.opacity.toInt()}%", color = Color.White, fontSize = 12.sp)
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

            Text("مدة الملصق: ${String.format("%.1f", durationFrames / 60f)} ثانية ($durationFrames فريم)", color = Color.White, fontSize = 12.sp)
            Slider(
                value = durationFrames.toFloat(),
                onValueChange = { onDurationChange(it.toInt()) },
                valueRange = 60f..180f
            )

            OutlinedButton(
                onClick = { onUpdateLayer { it.withTransform(posX = 256f, posY = 256f, scale = 1f, rotation = 0f) } },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("توسيط وإعادة ضبط موضع العنصر")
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
    onDirectTransform: (dx: Float, dy: Float, zoom: Float, rotDeg: Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(225.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(Color(0xFF0E0E15))
                .border(1.5.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(26.dp))
                .pointerInput(selectedLayer?.id) {
                    detectTransformGestures { _, pan, zoom, rotation ->
                        val canvasScale = 512f / size.width.coerceAtLeast(1)
                        onDirectTransform(pan.x * canvasScale, pan.y * canvasScale, zoom, rotation)
                    }
                },
            contentAlignment = Alignment.Center
        ) {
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
                CircularProgressIndicator(color = AcidLime)
            }

            if (showGrid) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val gridColor = Color.White.copy(alpha = 0.12f)
                    drawLine(gridColor, Offset(size.width / 2f, 0f), Offset(size.width / 2f, size.height), 1f)
                    drawLine(gridColor, Offset(0f, size.height / 2f), Offset(size.width, size.height / 2f), 1f)
                    // Telegram safe margin box (approx 8% inset)
                    val pad = size.width * 0.08f
                    drawRect(
                        color = MintAccent.copy(alpha = 0.22f),
                        topLeft = Offset(pad, pad),
                        size = androidx.compose.ui.geometry.Size(size.width - pad * 2, size.height - pad * 2),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(1.2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f)))
                    )
                }
            }

            selectedLayer?.let { layer ->
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val px = (layer.posX / 512f) * size.width
                    val py = (layer.posY / 512f) * size.height
                    drawCircle(color = AcidLime.copy(alpha = 0.85f), radius = 7f, center = Offset(px, py))
                    drawCircle(
                        color = AcidLime.copy(alpha = 0.35f),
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
            text = "اسحب بإصبعك لتغيير مكان العنصر، أو استخدم إصبعين للتكبير والتدوير",
            color = MutedText,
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
    onSave: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bytes = buildResult?.tgsBytes?.size ?: 0
    val kb = bytes / 1024f
    val ratio = (bytes.toFloat() / TgsProject.MAX_TGS_BYTES.toFloat()).coerceIn(0f, 1f)

    Surface(shape = RoundedCornerShape(26.dp), color = AcidLime, modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("حجم ملف TGS (حد تليجرام 64 KB)", color = AcidLimeInk.copy(alpha = 0.72f), fontSize = 11.sp)
                    Text("${String.format("%.1f", kb)} / 64 KB", color = AcidLimeInk, fontWeight = FontWeight.ExtraBold, fontSize = 25.sp)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(AcidLimeInk)
                            .clickable { onTogglePlay() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow, null, tint = AcidLime)
                    }
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(AcidLimeInk)
                            .clickable { onSave() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Download,
                            contentDescription = "حفظ TGS",
                            tint = AcidLime,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(12.dp)
                    .clip(CircleShape)
                    .background(AcidLimeInk.copy(alpha = 0.22f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(ratio.coerceAtLeast(0.06f))
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(if (buildResult?.isValidForTelegram != false) RoyalPurple else Color(0xFFD50000))
                )
            }

            OutlinedTextField(
                value = projectName,
                onValueChange = onProjectNameChange,
                label = { Text("اسم الملف في Download/Tgs Telegram", color = AcidLimeInk.copy(alpha = 0.75f)) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = AcidLimeInk,
                    unfocusedTextColor = AcidLimeInk,
                    focusedBorderColor = AcidLimeInk,
                    unfocusedBorderColor = AcidLimeInk.copy(alpha = 0.4f)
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
    onSelect: (String) -> Unit,
    onMoveUp: (String) -> Unit,
    onMoveDown: (String) -> Unit,
    onDuplicate: (String) -> Unit,
    onToggleVisible: (String) -> Unit,
    onDelete: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        layers.reversed().forEach { layer ->
            val isSelected = layer.id == selectedId
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = if (isSelected) Color.Black.copy(alpha = 0.35f) else RoyalPurpleSoft,
                border = if (isSelected) androidx.compose.foundation.BorderStroke(1.5.dp, AcidLime) else null,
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
                            text = "حركة: ${AnimationLibrary.byId(layer.motion.animationId).labelAr}",
                            color = AcidLime,
                            fontSize = 11.sp
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        IconButton(onClick = { onMoveUp(layer.id) }, modifier = Modifier.size(30.dp)) {
                            Icon(Icons.Default.KeyboardArrowUp, "أعلى", tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { onMoveDown(layer.id) }, modifier = Modifier.size(30.dp)) {
                            Icon(Icons.Default.KeyboardArrowDown, "أسفل", tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { onDuplicate(layer.id) }, modifier = Modifier.size(30.dp)) {
                            Icon(Icons.Default.ContentCopy, "نسخ", tint = MintAccent, modifier = Modifier.size(16.dp))
                        }
                        IconButton(onClick = { onToggleVisible(layer.id) }, modifier = Modifier.size(30.dp)) {
                            Icon(
                                if (layer.visible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                "إظهار",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        IconButton(onClick = { onDelete(layer.id) }, modifier = Modifier.size(30.dp)) {
                            Icon(Icons.Default.DeleteOutline, "حذف", tint = Color(0xFFFFB3B3), modifier = Modifier.size(17.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StyleInspectorCard(
    layer: TgsLayer,
    vm: TgsEditorViewModel,
    onImportSvg: () -> Unit,
    onImportFont: () -> Unit
) {
    Surface(shape = RoundedCornerShape(20.dp), color = CardDark, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            when (layer) {
                is TgsLayer.BackgroundShape -> {
                    Text("شكل الخلفية", color = Color.White, fontWeight = FontWeight.SemiBold)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(BackgroundShapeType.entries) { shape ->
                            FilterChip(
                                selected = layer.shapeType == shape,
                                onClick = { vm.updateSelectedLayer(true) { (it as TgsLayer.BackgroundShape).copy(shapeType = shape) } },
                                label = { Text(shape.labelAr) }
                            )
                        }
                    }
                    ColorSwatchRow("لون الخلفية", layer.fillColorArgb, { c ->
                        vm.updateSelectedLayer { (it as TgsLayer.BackgroundShape).copy(fillColorArgb = c) }
                    })
                    ColorSwatchRow("لون الإطار والتوهج", layer.rimColorArgb, { c ->
                        vm.updateSelectedLayer { (it as TgsLayer.BackgroundShape).copy(rimColorArgb = c) }
                    })
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("لمعة دوارة على الإطار", color = Color.White)
                        Switch(checked = layer.hasRotatingSweep, onCheckedChange = { v -> vm.updateSelectedLayer(true) { (it as TgsLayer.BackgroundShape).copy(hasRotatingSweep = v) } })
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("خطوط Scanlines سينمائية", color = Color.White)
                        Switch(checked = layer.hasScanlines, onCheckedChange = { v -> vm.updateSelectedLayer(true) { (it as TgsLayer.BackgroundShape).copy(hasScanlines = v) } })
                    }
                }

                is TgsLayer.TextVector -> {
                    OutlinedTextField(
                        value = layer.text,
                        onValueChange = { txt -> vm.updateSelectedLayer { (it as TgsLayer.TextVector).copy(text = txt) } },
                        label = { Text("اكتب أي نص (عربي أو إنجليزي)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(FontStyleOption.entries.filter { it != FontStyleOption.CUSTOM_TTF }) { font ->
                            FilterChip(
                                selected = layer.fontStyle == font,
                                onClick = { vm.updateSelectedLayer(true) { (it as TgsLayer.TextVector).copy(fontStyle = font) } },
                                label = { Text(font.labelAr) }
                            )
                        }
                    }
                    FilledTonalButton(onClick = onImportFont, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.FontDownload, null)
                        Spacer(Modifier.width(8.dp))
                        Text(layer.customFontName?.let { "الخط: $it (تغيير)" } ?: "اختيار خط مخصص (.ttf / .otf)")
                    }
                    Text("حجم الخط: ${layer.fontSizePx.toInt()}", color = Color.White)
                    Slider(value = layer.fontSizePx, onValueChange = { sz -> vm.updateSelectedLayer { (it as TgsLayer.TextVector).copy(fontSizePx = sz) } }, valueRange = 28f..150f)
                    ColorSwatchRow("لون النص", layer.fillColorArgb, { c -> vm.updateSelectedLayer { (it as TgsLayer.TextVector).copy(fillColorArgb = c) } })
                    ColorSwatchRow("لون التوهج", layer.glowColorArgb, { c -> vm.updateSelectedLayer { (it as TgsLayer.TextVector).copy(glowColorArgb = c) } })
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("توهج نيون", color = Color.White)
                        Switch(checked = layer.hasGlow, onCheckedChange = { v -> vm.updateSelectedLayer(true) { (it as TgsLayer.TextVector).copy(hasGlow = v) } })
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("خط مفرغ (Outline فقط)", color = Color.White)
                        Switch(checked = layer.strokeOnly, onCheckedChange = { v -> vm.updateSelectedLayer(true) { (it as TgsLayer.TextVector).copy(strokeOnly = v) } })
                    }
                }

                is TgsLayer.IconShape -> {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(BuiltInIcon.entries.filter { it != BuiltInIcon.CUSTOM_SVG }) { ic ->
                            FilterChip(
                                selected = layer.icon == ic,
                                onClick = { vm.updateSelectedLayer(true) { (it as TgsLayer.IconShape).copy(icon = ic) } },
                                label = { Text(ic.labelAr) }
                            )
                        }
                    }
                    FilledTonalButton(onClick = onImportSvg, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.UploadFile, null)
                        Spacer(Modifier.width(6.dp))
                        Text("استيراد أو استبدال بملف SVG")
                    }
                    ColorSwatchRow("اللون الأساسي", layer.coreColorArgb, { c -> vm.updateSelectedLayer { (it as TgsLayer.IconShape).copy(coreColorArgb = c) } })
                    ColorSwatchRow("لون التوهج", layer.glowColorArgb, { c -> vm.updateSelectedLayer { (it as TgsLayer.IconShape).copy(glowColorArgb = c) } })
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("تعبئة كاملة (Fill)", color = Color.White)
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
    onQuickSave: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = CircleShape,
        color = Color(0xCC2A2A3B),
        shadowElevation = 14.dp,
        border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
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
            PillNavIcon(icon = Icons.Default.Download, active = false, onClick = onQuickSave)
        }
    }
}

@Composable
private fun PillNavIcon(icon: ImageVector, active: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(if (active) AcidLime else Color.Transparent)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = if (active) AcidLimeInk else Color.White.copy(alpha = 0.85f), modifier = Modifier.size(21.dp))
    }
}

@Composable
private fun CircleActionButton(icon: ImageVector, enabled: Boolean = true, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(CardDark)
            .clickable(enabled = enabled) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = if (enabled) Color.White else MutedText.copy(alpha = 0.4f), modifier = Modifier.size(20.dp))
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
