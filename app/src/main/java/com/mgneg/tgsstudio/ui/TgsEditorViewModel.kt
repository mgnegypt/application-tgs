package com.mgneg.tgsstudio.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.datastore.preferences.core.edit
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mgneg.tgsstudio.engine.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

enum class StudioDestination {
    HOME,
    EDITOR,
    TOOLKIT,
    SETTINGS
}

enum class StageBackdrop {
    DARK_STUDIO,
    TELEGRAM_CHAT,
    LIGHT_CHECKER
}

data class EditorUiState(
    val destination: StudioDestination = StudioDestination.HOME,
    val language: AppLanguage = AppLanguage.AR,
    val themeMode: AppThemeMode = AppThemeMode.DARK,
    val project: TgsProject = TgsPresets.cyberTerminal(),
    val savedProjects: List<TgsProject> = emptyList(),
    val selectedLayerId: String? = null,
    val buildResult: TgsBuildResult? = null,
    val isPlaying: Boolean = true,
    val statusBanner: String? = null,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val showGrid: Boolean = true,
    val stageBackdrop: StageBackdrop = StageBackdrop.DARK_STUDIO,
    // Imported .tgs/.json Toolkit state
    val importedDoc: ImportedTgsDocument? = null,
    val importedPreviewJson: String? = null,
    // Settings, Update Card, Liquid Glass About & Library Downloader state
    val modules: List<ModuleInstallState> = StudioModulesAndUpdatesManager.catalog.map { ModuleInstallState(it) },
    val isCheckingUpdate: Boolean = false,
    val updateReport: AppUpdateReport? = null,
    val showAboutLiquidGlass: Boolean = false
) {
    val isArabic: Boolean get() = language.isArabic

    val selectedLayer: TgsLayer?
        get() = project.layers.firstOrNull { it.id == selectedLayerId } ?: project.layers.lastOrNull()

    fun isModuleActive(moduleId: String): Boolean =
        modules.any { it.module.id == moduleId && it.isDownloaded }
}

class TgsEditorViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(EditorUiState())
    val uiState: StateFlow<EditorUiState> = _uiState.asStateFlow()

    private val undoStack = ArrayDeque<TgsProject>()
    private val redoStack = ArrayDeque<TgsProject>()
    private var prefsLoaded = false

    init {
        val initial = TgsPresets.cyberTerminal()
        _uiState.value = EditorUiState(
            destination = StudioDestination.HOME,
            project = initial,
            selectedLayerId = initial.layers.lastOrNull()?.id
        )
        recompile()
    }

    fun initializeAppPreferences(context: Context) {
        if (prefsLoaded) return
        prefsLoaded = true
        val appCtx = context.applicationContext
        viewModelScope.launch {
            val prefs = withContext(Dispatchers.IO) { appCtx.studioDataStore.data.first() }
            val savedLang = prefs[StudioPrefKeys.LANGUAGE]?.let { code ->
                AppLanguage.entries.firstOrNull { it.code == code }
            } ?: AppLanguage.AR
            val savedTheme = prefs[StudioPrefKeys.THEME_MODE]?.let { name ->
                AppThemeMode.entries.firstOrNull { it.name == name }
            } ?: AppThemeMode.DARK
            val installedIds = StudioModulesAndUpdatesManager.loadVerifiedInstalledIds(appCtx)
            val savedDrafts = parseSavedProjectsJson(prefs[StudioPrefKeys.SAVED_PROJECTS])

            _uiState.update { state ->
                state.copy(
                    language = savedLang,
                    themeMode = savedTheme,
                    savedProjects = savedDrafts,
                    modules = StudioModulesAndUpdatesManager.catalog.map { mod ->
                        ModuleInstallState(
                            module = mod,
                            isDownloaded = mod.id in installedIds,
                            isDownloading = false,
                            progressPercent = if (mod.id in installedIds) 100 else 0
                        )
                    }
                )
            }
            recompile()
        }
    }

    private fun msg(ar: String, en: String): String =
        if (_uiState.value.isArabic) ar else en

    fun navigateTo(dest: StudioDestination) {
        _uiState.update { it.copy(destination = dest) }
    }

    fun setLanguage(context: Context, lang: AppLanguage) {
        _uiState.update { it.copy(language = lang) }
        val appCtx = context.applicationContext
        viewModelScope.launch(Dispatchers.IO) {
            appCtx.studioDataStore.edit { it[StudioPrefKeys.LANGUAGE] = lang.code }
        }
    }

    fun toggleLanguage(context: Context) {
        val next = if (_uiState.value.language == AppLanguage.AR) AppLanguage.EN else AppLanguage.AR
        setLanguage(context, next)
    }

    fun setThemeMode(context: Context, mode: AppThemeMode) {
        _uiState.update { it.copy(themeMode = mode) }
        val appCtx = context.applicationContext
        viewModelScope.launch(Dispatchers.IO) {
            appCtx.studioDataStore.edit { it[StudioPrefKeys.THEME_MODE] = mode.name }
        }
    }

    fun toggleThemeMode(context: Context) {
        val next = if (_uiState.value.themeMode == AppThemeMode.DARK) AppThemeMode.LIGHT else AppThemeMode.DARK
        setThemeMode(context, next)
    }

    fun setShowAboutDialog(show: Boolean) {
        _uiState.update { it.copy(showAboutLiquidGlass = show) }
    }

    // === Check for Updates ===
    fun checkForUpdates() {
        if (_uiState.value.isCheckingUpdate) return
        _uiState.update { it.copy(isCheckingUpdate = true) }
        viewModelScope.launch {
            val report = StudioModulesAndUpdatesManager.checkForUpdates()
            _uiState.update {
                it.copy(
                    isCheckingUpdate = false,
                    updateReport = report
                )
            }
        }
    }

    fun openExternalUrl(context: Context, url: String) {
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }.getOrNull()
    }

    // === Required Libraries Auto-Downloader & Live Engine Activator ===
    fun downloadAndActivateLibrary(context: Context, moduleId: String) {
        val currentEntry = _uiState.value.modules.firstOrNull { it.module.id == moduleId } ?: return
        if (currentEntry.isDownloading || currentEntry.isDownloaded) return

        val appCtx = context.applicationContext
        viewModelScope.launch {
            updateModuleState(moduleId) { it.copy(isDownloading = true, progressPercent = 1) }

            val ok = StudioModulesAndUpdatesManager.downloadAndActivateModule(
                context = appCtx,
                module = currentEntry.module,
                onProgress = { pct ->
                    updateModuleState(moduleId) { it.copy(isDownloading = true, progressPercent = pct) }
                }
            )

            updateModuleState(moduleId) {
                it.copy(
                    isDownloading = false,
                    isDownloaded = ok,
                    progressPercent = if (ok) 100 else 0
                )
            }

            if (ok) {
                val title = currentEntry.module.title(_uiState.value.isArabic)
                _uiState.update {
                    it.copy(
                        statusBanner = msg(
                            "تم تحميل وتفعيل \"$title\" بنجاح في المشروع ✓",
                            "Downloaded & activated \"$title\" in project ✓"
                        )
                    )
                }
                recompile()
            } else {
                _uiState.update {
                    it.copy(
                        statusBanner = msg(
                            "تعذر تحميل المكتبة، حاول مرة أخرى",
                            "Failed to download library, please try again"
                        )
                    )
                }
            }
        }
    }

    fun downloadAllLibraries(context: Context) {
        _uiState.value.modules
            .filter { !it.isDownloaded && !it.isDownloading }
            .forEach { downloadAndActivateLibrary(context, it.module.id) }
    }

    private fun updateModuleState(moduleId: String, transform: (ModuleInstallState) -> ModuleInstallState) {
        _uiState.update { state ->
            state.copy(
                modules = state.modules.map { if (it.module.id == moduleId) transform(it) else it }
            )
        }
    }

    fun applyDownloadedCairoFontIfAvailable(context: Context) {
        val cairoFile = StudioModulesAndUpdatesManager.downloadedArabicFontFile(context)
        val layer = _uiState.value.selectedLayer
        if (layer is TgsLayer.TextVector) {
            if (cairoFile != null) {
                updateSelectedLayer(recordHistory = true) {
                    (it as TgsLayer.TextVector).copy(
                        fontStyle = FontStyleOption.CUSTOM_TTF,
                        customFontPath = cairoFile.absolutePath,
                        customFontName = "Cairo Bold (Pro)"
                    )
                }
                _uiState.update { it.copy(statusBanner = msg("تم تفعيل خط Cairo Bold الاحترافي ✓", "Applied Cairo Bold Pro font ✓")) }
            } else {
                updateSelectedLayer(recordHistory = true) {
                    (it as TgsLayer.TextVector).copy(
                        fontStyle = FontStyleOption.SANS_BOLD,
                        customFontName = "Cairo Sans Pro"
                    )
                }
                _uiState.update { it.copy(statusBanner = msg("تم تفعيل نمط الخط العربي العريض ✓", "Applied Bold Arabic Vector style ✓")) }
            }
        }
    }

    // === Saved Editable Projects Gallery ===
    fun saveCurrentProjectDraft(context: Context) {
        val current = _uiState.value.project.copy(updatedAtEpochMs = System.currentTimeMillis())
        val updatedList = (listOf(current) + _uiState.value.savedProjects.filterNot { it.id == current.id }).take(12)
        _uiState.update {
            it.copy(
                project = current,
                savedProjects = updatedList,
                statusBanner = msg("تم حفظ المشروع \"${current.name}\" في مسوداتك ✓", "Saved project \"${current.name}\" to drafts ✓")
            )
        }
        persistSavedProjects(context.applicationContext, updatedList)
    }

    fun openSavedProject(proj: TgsProject) {
        undoStack.clear()
        redoStack.clear()
        _uiState.update {
            it.copy(
                destination = StudioDestination.EDITOR,
                project = proj,
                selectedLayerId = proj.layers.lastOrNull()?.id,
                canUndo = false,
                canRedo = false,
                statusBanner = null
            )
        }
        recompile()
    }

    fun deleteSavedProject(context: Context, projectId: String) {
        val updated = _uiState.value.savedProjects.filterNot { it.id == projectId }
        _uiState.update { it.copy(savedProjects = updated) }
        persistSavedProjects(context.applicationContext, updated)
    }

    private fun persistSavedProjects(appCtx: Context, list: List<TgsProject>) {
        viewModelScope.launch(Dispatchers.IO) {
            val arr = JSONArray(list.map { org.json.JSONObject(it.toJson()) }).toString()
            appCtx.studioDataStore.edit { it[StudioPrefKeys.SAVED_PROJECTS] = arr }
        }
    }

    private fun parseSavedProjectsJson(raw: String?): List<TgsProject> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    add(TgsProject.fromJson(obj.toString()))
                }
            }
        }.getOrDefault(emptyList())
    }

    // === Templates & Magic Remix ===
    fun openTemplateInEditor(factory: () -> TgsProject) {
        val proj = factory()
        undoStack.clear()
        redoStack.clear()
        _uiState.update {
            it.copy(
                destination = StudioDestination.EDITOR,
                project = proj,
                selectedLayerId = proj.layers.lastOrNull()?.id,
                statusBanner = null,
                canUndo = false,
                canRedo = false
            )
        }
        recompile()
    }

    fun magicRemixProject() {
        _uiState.update { state ->
            pushHistory(state.project)
            val remixed = TgsPresets.magicRemix(state.project)
            state.copy(
                project = remixed,
                canUndo = undoStack.isNotEmpty(),
                canRedo = false,
                statusBanner = msg("تم توليد مزيج ألوان وحركات جديد ✨", "Generated fresh colors & motions ✨")
            )
        }
        recompile()
    }

    fun cycleStageBackdrop() {
        val entries = StageBackdrop.entries
        val next = entries[(_uiState.value.stageBackdrop.ordinal + 1) % entries.size]
        _uiState.update { it.copy(stageBackdrop = next) }
    }

    fun smartShrinkCurrentProject() {
        TgradishNativeBridge.ultraOptimizerModuleEnabled = true
        recompile()
        _uiState.update {
            it.copy(
                statusBanner = msg(
                    "تم ضغط وتحسين مسارات الملصق تلقائياً لتقليل الحجم ✓",
                    "Smart vector compaction applied to shrink TGS size ✓"
                )
            )
        }
    }

    private fun pushHistory(current: TgsProject) {
        if (undoStack.size >= 30) undoStack.removeFirst()
        undoStack.addLast(current)
        redoStack.clear()
    }

    fun undo() {
        if (undoStack.isEmpty()) return
        val prev = undoStack.removeLast()
        redoStack.addLast(_uiState.value.project)
        _uiState.update {
            it.copy(
                project = prev,
                selectedLayerId = prev.layers.firstOrNull { l -> l.id == it.selectedLayerId }?.id
                    ?: prev.layers.lastOrNull()?.id,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty()
            )
        }
        recompile()
    }

    fun redo() {
        if (redoStack.isEmpty()) return
        val next = redoStack.removeLast()
        undoStack.addLast(_uiState.value.project)
        _uiState.update {
            it.copy(
                project = next,
                selectedLayerId = next.layers.firstOrNull { l -> l.id == it.selectedLayerId }?.id
                    ?: next.layers.lastOrNull()?.id,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty()
            )
        }
        recompile()
    }

    fun updateProjectName(name: String) {
        _uiState.update { it.copy(project = it.project.copy(name = name)) }
        recompile()
    }

    fun setProjectColorFilter(filter: TgsColorFilter) {
        _uiState.update {
            pushHistory(it.project)
            it.copy(
                project = it.project.copy(colorFilter = filter),
                canUndo = undoStack.isNotEmpty(),
                canRedo = false
            )
        }
        recompile()
    }

    fun updateDuration(frames: Int) {
        val clamped = frames.coerceIn(30, TgsProject.MAX_FRAMES)
        _uiState.update { it.copy(project = it.project.copy(durationFrames = clamped)) }
        recompile()
    }

    fun selectLayer(id: String) {
        _uiState.update { it.copy(selectedLayerId = id) }
    }

    fun togglePlay() {
        _uiState.update { it.copy(isPlaying = !it.isPlaying) }
    }

    fun addLayer(layer: TgsLayer) {
        _uiState.update { state ->
            pushHistory(state.project)
            state.copy(
                destination = StudioDestination.EDITOR,
                project = state.project.copy(layers = state.project.layers + layer),
                selectedLayerId = layer.id,
                canUndo = undoStack.isNotEmpty(),
                canRedo = false
            )
        }
        recompile()
    }

    fun duplicateLayer(id: String) {
        val target = _uiState.value.project.layers.firstOrNull { it.id == id } ?: return
        addLayer(target.duplicate())
    }

    fun deleteLayer(id: String) {
        _uiState.update { state ->
            pushHistory(state.project)
            val updated = state.project.layers.filterNot { it.id == id }
            val nextSelected = if (state.selectedLayerId == id) updated.lastOrNull()?.id else state.selectedLayerId
            state.copy(
                project = state.project.copy(layers = updated),
                selectedLayerId = nextSelected,
                canUndo = undoStack.isNotEmpty(),
                canRedo = false
            )
        }
        recompile()
    }

    fun toggleLayerVisibility(id: String) {
        updateLayerById(id, recordHistory = true) { layer ->
            when (layer) {
                is TgsLayer.BackgroundShape -> layer.copy(visible = !layer.visible)
                is TgsLayer.IconShape -> layer.copy(visible = !layer.visible)
                is TgsLayer.TextVector -> layer.copy(visible = !layer.visible)
                is TgsLayer.FreehandDrawing -> layer.copy(visible = !layer.visible)
            }
        }
    }

    fun moveLayerOrder(id: String, delta: Int) {
        _uiState.update { state ->
            val list = state.project.layers.toMutableList()
            val idx = list.indexOfFirst { it.id == id }
            if (idx == -1) return@update state
            val target = (idx + delta).coerceIn(0, list.lastIndex)
            if (target == idx) return@update state
            pushHistory(state.project)
            val item = list.removeAt(idx)
            list.add(target, item)
            state.copy(
                project = state.project.copy(layers = list),
                canUndo = undoStack.isNotEmpty(),
                canRedo = false
            )
        }
        recompile()
    }

    fun transformSelectedLayerDirect(
        deltaXCanvas: Float,
        deltaYCanvas: Float,
        zoomFactor: Float,
        rotationDeltaDeg: Float
    ) {
        val sel = _uiState.value.selectedLayer ?: return
        if (sel.locked) return
        val id = sel.id
        updateLayerById(id, recordHistory = false) { layer ->
            val nx = (layer.posX + deltaXCanvas).coerceIn(32f, 480f)
            val ny = (layer.posY + deltaYCanvas).coerceIn(32f, 480f)
            val ns = (layer.scale * zoomFactor).coerceIn(0.25f, 2.5f)
            val nr = ((layer.rotation + rotationDeltaDeg + 180f) % 360f) - 180f
            when (layer) {
                is TgsLayer.BackgroundShape -> layer.copy(posX = nx, posY = ny, scale = ns, rotation = nr)
                is TgsLayer.IconShape -> layer.copy(posX = nx, posY = ny, scale = ns, rotation = nr)
                is TgsLayer.TextVector -> layer.copy(posX = nx, posY = ny, scale = ns, rotation = nr)
                is TgsLayer.FreehandDrawing -> layer.copy(posX = nx, posY = ny, scale = ns, rotation = nr)
            }
        }
    }

    fun updateSelectedLayer(recordHistory: Boolean = false, transform: (TgsLayer) -> TgsLayer) {
        val id = _uiState.value.selectedLayer?.id ?: return
        updateLayerById(id, recordHistory = recordHistory, transform = transform)
    }

    private fun updateLayerById(id: String, recordHistory: Boolean, transform: (TgsLayer) -> TgsLayer) {
        _uiState.update { state ->
            if (recordHistory) pushHistory(state.project)
            val updated = state.project.layers.map { if (it.id == id) transform(it) else it }
            state.copy(
                project = state.project.copy(layers = updated),
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty()
            )
        }
        recompile()
    }

    // === Custom TTF/OTF Font Import ===
    fun importCustomFont(context: Context, uri: Uri) {
        viewModelScope.launch {
            val savedFont = withContext(Dispatchers.IO) {
                runCatching {
                    val displayName = queryDisplayName(context, uri) ?: "custom_font_${System.currentTimeMillis()}.ttf"
                    val fontsDir = File(context.filesDir, "custom_fonts").apply { mkdirs() }
                    val outFile = File(fontsDir, displayName)
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        FileOutputStream(outFile).use { output -> input.copyTo(output) }
                    }
                    outFile.absolutePath to displayName
                }.getOrNull()
            }
            if (savedFont == null) {
                _uiState.update {
                    it.copy(statusBanner = msg("تعذر تحميل ملف الخط، تأكد أنه .ttf أو .otf", "Could not load font file (.ttf / .otf)"))
                }
                return@launch
            }
            val (path, fontName) = savedFont
            val current = _uiState.value.selectedLayer
            if (current is TgsLayer.TextVector) {
                updateSelectedLayer(recordHistory = true) {
                    (it as TgsLayer.TextVector).copy(
                        fontStyle = FontStyleOption.CUSTOM_TTF,
                        customFontPath = path,
                        customFontName = fontName
                    )
                }
            } else {
                addLayer(
                    TgsLayer.TextVector(
                        name = msg("نص بخط مخصص", "Custom Font Text"),
                        text = msg("أهلاً بك", "Hello"),
                        fontStyle = FontStyleOption.CUSTOM_TTF,
                        customFontPath = path,
                        customFontName = fontName
                    )
                )
            }
            _uiState.update { it.copy(statusBanner = msg("تم تطبيق الخط: $fontName", "Applied font: $fontName")) }
        }
    }

    // === SVG Import ===
    fun importSvgIntoSelectedOrNewLayer(context: Context, uri: Uri) {
        viewModelScope.launch {
            val paths = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use { SvgPathExtractor.extractPathDataList(it) } ?: emptyList()
                }.getOrDefault(emptyList())
            }
            if (paths.isEmpty()) {
                _uiState.update {
                    it.copy(statusBanner = msg("تعذر استخراج مسارات Vector من ملف الـ SVG", "No vector paths found in SVG file"))
                }
                return@launch
            }
            val current = _uiState.value.selectedLayer
            if (current is TgsLayer.IconShape) {
                updateSelectedLayer(recordHistory = true) {
                    (it as TgsLayer.IconShape).copy(icon = BuiltInIcon.CUSTOM_SVG, customSvgPathData = paths, name = msg("SVG مخصص", "Custom SVG"))
                }
            } else {
                addLayer(
                    TgsLayer.IconShape(
                        name = msg("SVG مخصص", "Custom SVG"),
                        icon = BuiltInIcon.CUSTOM_SVG,
                        customSvgPathData = paths,
                        motion = LayerMotion("loop_pulse")
                    )
                )
            }
            _uiState.update {
                it.copy(statusBanner = msg("تم استيراد ${paths.size} مسار من ملف SVG بنجاح", "Imported ${paths.size} SVG vector paths"))
            }
        }
    }

    // === Freehand Strokes ===
    fun addFreehandStroke(stroke: FreehandStroke) {
        val selected = _uiState.value.selectedLayer
        if (selected is TgsLayer.FreehandDrawing) {
            updateSelectedLayer(recordHistory = true) { (it as TgsLayer.FreehandDrawing).copy(strokes = it.strokes + stroke) }
        }
    }

    fun undoFreehandStroke() {
        val selected = _uiState.value.selectedLayer
        if (selected is TgsLayer.FreehandDrawing && selected.strokes.isNotEmpty()) {
            updateSelectedLayer(recordHistory = true) { (it as TgsLayer.FreehandDrawing).copy(strokes = it.strokes.dropLast(1)) }
        }
    }

    fun clearFreehandStrokes() {
        val selected = _uiState.value.selectedLayer
        if (selected is TgsLayer.FreehandDrawing) {
            updateSelectedLayer(recordHistory = true) { (it as TgsLayer.FreehandDrawing).copy(strokes = emptyList()) }
        }
    }

    // === Import & Edit Existing .tgs / .json Toolkit ===
    fun importExistingTgsOrJson(context: Context, uri: Uri) {
        viewModelScope.launch {
            val loaded = withContext(Dispatchers.IO) {
                runCatching {
                    val name = queryDisplayName(context, uri) ?: "imported_sticker.tgs"
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        TgsInspectorAndEditor.loadFromStream(name, stream)
                    }
                }.getOrNull()
            }
            if (loaded == null) {
                _uiState.update {
                    it.copy(statusBanner = msg("تعذر قراءة الملف — تأكد أنه .tgs أو Lottie .json سليم", "Failed to parse file — ensure valid .tgs or Lottie .json"))
                }
                return@launch
            }
            _uiState.update {
                it.copy(
                    destination = StudioDestination.TOOLKIT,
                    importedDoc = loaded,
                    importedPreviewJson = TgsInspectorAndEditor.applySpeedAndFilter(loaded),
                    statusBanner = msg("تم فتح ${loaded.fileName} (${loaded.layers.size} طبقة)", "Opened ${loaded.fileName} (${loaded.layers.size} layers)")
                )
            }
        }
    }

    fun autoFixImportedForTelegram() {
        val doc = _uiState.value.importedDoc ?: return
        viewModelScope.launch {
            val fixed = withContext(Dispatchers.Default) {
                TgsInspectorAndEditor.autoFixAndOptimizeForTelegram(doc)
            }
            refreshImportedDoc(fixed)
            _uiState.update {
                it.copy(statusBanner = msg("تم إصلاح الأبعاد وضغط المسارات لتوافق تليجرام ✓", "Auto-fixed 512×512 specs & compacted paths ✓"))
            }
        }
    }

    fun setImportedFilter(filter: TgsColorFilter) {
        val doc = _uiState.value.importedDoc ?: return
        refreshImportedDoc(doc.copy(colorFilter = filter))
    }

    fun setImportedSpeed(speed: Float) {
        val doc = _uiState.value.importedDoc ?: return
        refreshImportedDoc(doc.copy(speedMultiplier = speed))
    }

    fun recolorImportedDoc(oldArgb: Long, newArgb: Long) {
        val doc = _uiState.value.importedDoc ?: return
        viewModelScope.launch {
            val updated = withContext(Dispatchers.Default) {
                TgsInspectorAndEditor.replaceColor(doc, oldArgb, newArgb)
            }
            refreshImportedDoc(updated)
        }
    }

    fun toggleImportedLayer(index: Int) {
        val doc = _uiState.value.importedDoc ?: return
        viewModelScope.launch {
            val updated = withContext(Dispatchers.Default) {
                TgsInspectorAndEditor.toggleImportedLayerVisibility(doc, index)
            }
            refreshImportedDoc(updated)
        }
    }

    fun deleteImportedLayer(index: Int) {
        val doc = _uiState.value.importedDoc ?: return
        viewModelScope.launch {
            val updated = withContext(Dispatchers.Default) {
                TgsInspectorAndEditor.deleteImportedLayer(doc, index)
            }
            refreshImportedDoc(updated)
        }
    }

    private fun refreshImportedDoc(doc: ImportedTgsDocument) {
        viewModelScope.launch {
            val finalJson = withContext(Dispatchers.Default) {
                TgsInspectorAndEditor.applySpeedAndFilter(doc)
            }
            val refreshedValidation = withContext(Dispatchers.Default) {
                TgsInspectorAndEditor.validateLottieJson(finalJson)
            }
            _uiState.update {
                it.copy(
                    importedDoc = doc.copy(validation = refreshedValidation),
                    importedPreviewJson = finalJson
                )
            }
        }
    }

    fun exportImportedToDownloads(context: Context) {
        val doc = _uiState.value.importedDoc ?: return
        val json = _uiState.value.importedPreviewJson ?: return
        viewModelScope.launch {
            val bytes = withContext(Dispatchers.Default) { TgradishNativeBridge.compressOptimal(json) }
            val outcome = withContext(Dispatchers.IO) {
                TgsExporter.saveToDownloads(context, "${doc.fileName}_edited", bytes)
            }
            val kb = String.format(Locale.US, "%.1f KB", outcome.sizeBytes / 1024.0)
            _uiState.update {
                it.copy(
                    statusBanner = if (outcome.success) {
                        msg("تم الحفظ في: ${outcome.displayPath} ($kb)", "Saved to: ${outcome.displayPath} ($kb)")
                    } else {
                        msg("فشل الحفظ: ${outcome.error}", "Save failed: ${outcome.error}")
                    }
                )
            }
        }
    }

    // === Studio Export & Share ===
    fun exportToDownloads(context: Context) {
        if (_uiState.value.destination == StudioDestination.TOOLKIT && _uiState.value.importedDoc != null) {
            exportImportedToDownloads(context)
            return
        }
        val result = _uiState.value.buildResult ?: return
        if (!result.isValidForTelegram) {
            _uiState.update { it.copy(statusBanner = result.validationMessage(it.isArabic)) }
            return
        }
        viewModelScope.launch {
            val outcome = withContext(Dispatchers.IO) {
                TgsExporter.saveToDownloads(context, _uiState.value.project.name, result.tgsBytes)
            }
            val kb = String.format(Locale.US, "%.1f KB", outcome.sizeBytes / 1024.0)
            _uiState.update {
                it.copy(
                    statusBanner = if (outcome.success) {
                        msg("تم الحفظ في: ${outcome.displayPath} ($kb)", "Saved to: ${outcome.displayPath} ($kb)")
                    } else {
                        msg("فشل الحفظ: ${outcome.error}", "Save failed: ${outcome.error}")
                    }
                )
            }
        }
    }

    fun exportRawLottieJson(context: Context) {
        val (fileName, json) = if (_uiState.value.destination == StudioDestination.TOOLKIT && _uiState.value.importedPreviewJson != null) {
            (_uiState.value.importedDoc?.fileName ?: "sticker") to _uiState.value.importedPreviewJson!!
        } else {
            val res = _uiState.value.buildResult ?: return
            _uiState.value.project.name to res.lottieJson
        }
        viewModelScope.launch {
            val outcome = withContext(Dispatchers.IO) {
                TgsExporter.saveJsonToDownloads(context, fileName, json)
            }
            _uiState.update {
                it.copy(
                    statusBanner = if (outcome.success) {
                        msg("تم تصدير ملف JSON في: ${outcome.displayPath}", "Exported Lottie JSON to: ${outcome.displayPath}")
                    } else {
                        msg("فشل تصدير JSON: ${outcome.error}", "JSON export failed: ${outcome.error}")
                    }
                )
            }
        }
    }

    fun shareToTelegram(context: Context) {
        val title = msg("مشاركة ملف TGS إلى تليجرام", "Share TGS Sticker to Telegram")
        if (_uiState.value.destination == StudioDestination.TOOLKIT && _uiState.value.importedPreviewJson != null) {
            val doc = _uiState.value.importedDoc ?: return
            val json = _uiState.value.importedPreviewJson ?: return
            viewModelScope.launch {
                val bytes = withContext(Dispatchers.Default) { TgradishNativeBridge.compressOptimal(json) }
                TgsExporter.shareTgsFile(context, doc.fileName, bytes, title)
            }
            return
        }
        val result = _uiState.value.buildResult ?: return
        if (!result.isValidForTelegram) {
            _uiState.update { it.copy(statusBanner = result.validationMessage(it.isArabic)) }
            return
        }
        TgsExporter.shareTgsFile(context, _uiState.value.project.name, result.tgsBytes, title)
    }

    fun toggleGrid() {
        _uiState.update { it.copy(showGrid = !it.showGrid) }
    }

    fun toggleSelectedLayerLock() {
        updateSelectedLayer(recordHistory = true) { layer ->
            when (layer) {
                is TgsLayer.BackgroundShape -> layer.copy(locked = !layer.locked)
                is TgsLayer.IconShape -> layer.copy(locked = !layer.locked)
                is TgsLayer.TextVector -> layer.copy(locked = !layer.locked)
                is TgsLayer.FreehandDrawing -> layer.copy(locked = !layer.locked)
            }
        }
    }

    fun flipSelectedLayer(horizontal: Boolean) {
        updateSelectedLayer(recordHistory = true) { layer ->
            when (layer) {
                is TgsLayer.BackgroundShape -> if (horizontal) layer.copy(flipX = !layer.flipX) else layer.copy(flipY = !layer.flipY)
                is TgsLayer.IconShape -> if (horizontal) layer.copy(flipX = !layer.flipX) else layer.copy(flipY = !layer.flipY)
                is TgsLayer.TextVector -> if (horizontal) layer.copy(flipX = !layer.flipX) else layer.copy(flipY = !layer.flipY)
                is TgsLayer.FreehandDrawing -> if (horizontal) layer.copy(flipX = !layer.flipX) else layer.copy(flipY = !layer.flipY)
            }
        }
    }

    fun alignSelectedLayer(centerX: Boolean, centerY: Boolean) {
        updateSelectedLayer(recordHistory = true) { layer ->
            val nx = if (centerX) 256f else layer.posX
            val ny = if (centerY) 256f else layer.posY
            when (layer) {
                is TgsLayer.BackgroundShape -> layer.copy(posX = nx, posY = ny)
                is TgsLayer.IconShape -> layer.copy(posX = nx, posY = ny)
                is TgsLayer.TextVector -> layer.copy(posX = nx, posY = ny)
                is TgsLayer.FreehandDrawing -> layer.copy(posX = nx, posY = ny)
            }
        }
    }

    fun convertMediaToTgs(context: Context, uri: Uri) {
        val hdGrid = if (_uiState.value.isModuleActive(StudioModulesAndUpdatesManager.MODULE_MULTIFRAME_GIF)) 36 else 26
        viewModelScope.launch {
            val converted = withContext(Dispatchers.IO) {
                runCatching {
                    val name = queryDisplayName(context, uri)?.substringBeforeLast(".") ?: "pixel_art"
                    val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return@runCatching null
                    val json = TgradishNativeBridge.convertImageBytesToLottieJson(bytes, gridSize = hdGrid) ?: return@runCatching null
                    TgsInspectorAndEditor.parseDocument(name, json)
                }.getOrNull()
            }
            if (converted == null) {
                _uiState.update {
                    it.copy(statusBanner = msg("تعذر تحويل الصورة إلى TGS — جرب PNG/WebP/GIF أوضح", "Failed to vectorize media — try a clearer PNG/WebP/GIF"))
                }
                return@launch
            }
            val engineTag = if (TgradishNativeBridge.isRustLoaded) "Rust JNI Zopfli" else "Kotlin RLE"
            _uiState.update {
                it.copy(
                    destination = StudioDestination.TOOLKIT,
                    importedDoc = converted,
                    importedPreviewJson = TgsInspectorAndEditor.applySpeedAndFilter(converted),
                    statusBanner = msg("تم التحويل إلى TGS بنجاح! ($engineTag · ${hdGrid}×$hdGrid)", "Converted to TGS! ($engineTag · ${hdGrid}×$hdGrid)")
                )
            }
        }
    }

    fun clearBanner() {
        _uiState.update { it.copy(statusBanner = null) }
    }

    private fun queryDisplayName(context: Context, uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }.getOrNull()
    }

    private fun recompile() {
        val snapshot = _uiState.value.project
        viewModelScope.launch {
            val compiled = withContext(Dispatchers.Default) {
                TgsExporter.compileAndValidate(snapshot)
            }
            _uiState.update { it.copy(buildResult = compiled) }
        }
    }
}
