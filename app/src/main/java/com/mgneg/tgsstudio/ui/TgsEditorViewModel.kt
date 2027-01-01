package com.mgneg.tgsstudio.ui

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mgneg.tgsstudio.engine.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

enum class StudioDestination {
    HOME,
    EDITOR,
    TOOLKIT // Import & Edit existing .tgs / .json stickers
}

data class EditorUiState(
    val destination: StudioDestination = StudioDestination.HOME,
    val project: TgsProject = TgsPresets.cyberTerminal(),
    val selectedLayerId: String? = null,
    val buildResult: TgsBuildResult? = null,
    val isPlaying: Boolean = true,
    val statusBanner: String? = null,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val showGrid: Boolean = true,
    // Imported .tgs/.json Toolkit state
    val importedDoc: ImportedTgsDocument? = null,
    val importedPreviewJson: String? = null
) {
    val selectedLayer: TgsLayer?
        get() = project.layers.firstOrNull { it.id == selectedLayerId } ?: project.layers.lastOrNull()
}

class TgsEditorViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(EditorUiState())
    val uiState: StateFlow<EditorUiState> = _uiState.asStateFlow()

    private val undoStack = ArrayDeque<TgsProject>()
    private val redoStack = ArrayDeque<TgsProject>()

    init {
        val initial = TgsPresets.cyberTerminal()
        _uiState.value = EditorUiState(
            destination = StudioDestination.HOME,
            project = initial,
            selectedLayerId = initial.layers.lastOrNull()?.id
        )
        recompile()
    }

    fun navigateTo(dest: StudioDestination) {
        _uiState.update { it.copy(destination = dest) }
    }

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
                _uiState.update { it.copy(statusBanner = "تعذر تحميل ملف الخط، تأكد إنه .ttf أو .otf") }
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
                        name = "نص بخط مخصص",
                        text = "أهلاً بك",
                        fontStyle = FontStyleOption.CUSTOM_TTF,
                        customFontPath = path,
                        customFontName = fontName
                    )
                )
            }
            _uiState.update { it.copy(statusBanner = "تم تطبيق الخط: $fontName") }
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
                _uiState.update { it.copy(statusBanner = "تعذر استخراج مسارات Vector من ملف الـ SVG") }
                return@launch
            }
            val current = _uiState.value.selectedLayer
            if (current is TgsLayer.IconShape) {
                updateSelectedLayer(recordHistory = true) {
                    (it as TgsLayer.IconShape).copy(icon = BuiltInIcon.CUSTOM_SVG, customSvgPathData = paths, name = "SVG مخصص")
                }
            } else {
                addLayer(
                    TgsLayer.IconShape(
                        name = "SVG مخصص",
                        icon = BuiltInIcon.CUSTOM_SVG,
                        customSvgPathData = paths,
                        motion = LayerMotion("loop_pulse")
                    )
                )
            }
            _uiState.update { it.copy(statusBanner = "تم استيراد ${paths.size} مسار من ملف SVG بنجاح") }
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
                _uiState.update { it.copy(statusBanner = "تعذر قراءة الملف — تأكد إنه .tgs أو Lottie .json سليم") }
                return@launch
            }
            _uiState.update {
                it.copy(
                    destination = StudioDestination.TOOLKIT,
                    importedDoc = loaded,
                    importedPreviewJson = TgsInspectorAndEditor.applySpeedAndFilter(loaded),
                    statusBanner = "تم فتح ${loaded.fileName} (${loaded.layers.size} طبقة)"
                )
            }
        }
    }

    fun setImportedFilter(filter: TgsColorFilter) {
        val doc = _uiState.value.importedDoc ?: return
        val updated = doc.copy(colorFilter = filter)
        refreshImportedDoc(updated)
    }

    fun setImportedSpeed(speed: Float) {
        val doc = _uiState.value.importedDoc ?: return
        val updated = doc.copy(speedMultiplier = speed)
        refreshImportedDoc(updated)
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
            val bytes = withContext(Dispatchers.Default) { TgsExporter.compressRawJson(json) }
            val outcome = withContext(Dispatchers.IO) {
                TgsExporter.saveToDownloads(context, "${doc.fileName}_edited", bytes)
            }
            _uiState.update {
                it.copy(
                    statusBanner = if (outcome.success) {
                        "تم حفظ الملصق المعدّل في: ${outcome.displayPath} (${String.format("%.1f KB", outcome.sizeBytes / 1024.0)})"
                    } else {
                        "فشل الحفظ: ${outcome.error}"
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
            _uiState.update { it.copy(statusBanner = result.validationMessage) }
            return
        }
        viewModelScope.launch {
            val outcome = withContext(Dispatchers.IO) {
                TgsExporter.saveToDownloads(context, _uiState.value.project.name, result.tgsBytes)
            }
            _uiState.update {
                it.copy(
                    statusBanner = if (outcome.success) {
                        "تم الحفظ في: ${outcome.displayPath} (${String.format("%.1f KB", outcome.sizeBytes / 1024.0)})"
                    } else {
                        "فشل الحفظ: ${outcome.error}"
                    }
                )
            }
        }
    }

    fun shareToTelegram(context: Context) {
        val result = _uiState.value.buildResult ?: return
        if (!result.isValidForTelegram) {
            _uiState.update { it.copy(statusBanner = result.validationMessage) }
            return
        }
        TgsExporter.shareTgsFile(context, _uiState.value.project.name, result.tgsBytes)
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
        viewModelScope.launch {
            val converted = withContext(Dispatchers.IO) {
                runCatching {
                    val name = queryDisplayName(context, uri)?.substringBeforeLast(".") ?: "pixel_art"
                    val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return@runCatching null
                    val json = TgradishNativeBridge.convertImageBytesToLottieJson(bytes) ?: return@runCatching null
                    TgsInspectorAndEditor.parseDocument(name, json)
                }.getOrNull()
            }
            if (converted == null) {
                _uiState.update { it.copy(statusBanner = "تعذر تحويل الصورة إلى TGS — جرب صورة PNG/WebP/GIF أوضح") }
                return@launch
            }
            _uiState.update {
                it.copy(
                    destination = StudioDestination.TOOLKIT,
                    importedDoc = converted,
                    importedPreviewJson = TgsInspectorAndEditor.applySpeedAndFilter(converted),
                    statusBanner = "تم التحويل بنجاح إلى TGS! (${if (TgradishNativeBridge.isRustLoaded) "Rust Zopfli" else "Kotlin Vectorizer"})"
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
