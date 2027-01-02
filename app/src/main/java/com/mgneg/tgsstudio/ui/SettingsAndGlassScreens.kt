package com.mgneg.tgsstudio.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.mgneg.tgsstudio.BuildConfig
import com.mgneg.tgsstudio.engine.AppUpdateReport
import com.mgneg.tgsstudio.engine.ModuleInstallState
import com.mgneg.tgsstudio.engine.StudioModulesAndUpdatesManager
import com.mgneg.tgsstudio.engine.TgradishNativeBridge
import kotlin.math.cos
import kotlin.math.sin

/**
 * Full Settings Hub containing:
 * 1. Language Switcher (Arabic / English with full live RTL / LTR support)
 * 2. Theme Mode Switcher (Dark Mode / Light Mode)
 * 3. Required Libraries Auto-Downloader (click any library -> auto-download + live % progress bar + green checkmark + live activation)
 * 4. Check for Updates Button -> Featured Update Card (Previous Version -> New Version, numbered What's New, Improvements, Additions, Issues/Fixes, and Update Button underneath)
 * 5. Liquid Glass About Button -> Liquid Glass Developer & Project Showcase Modal
 */
@Composable
fun StudioSettingsScreen(
    state: EditorUiState,
    vm: TgsEditorViewModel
) {
    val context = LocalContext.current
    val palette = LocalStudioPalette.current
    val isAr = state.isArabic

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(palette.card)
                        .border(1.dp, palette.glassBorder, CircleShape)
                        .clickable { vm.navigateTo(StudioDestination.HOME) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = tr("رجوع", "Back"),
                        tint = palette.textPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column {
                    Text(
                        text = tr("الإعدادات ومركز المكتبات", "Settings & Libraries Hub"),
                        color = palette.textPrimary,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 21.sp
                    )
                    Text(
                        text = tr(
                            "Android 15+ · الإصدار v${BuildConfig.VERSION_NAME}",
                            "Android 15+ · Version v${BuildConfig.VERSION_NAME}"
                        ),
                        color = palette.textMuted,
                        fontSize = 12.sp
                    )
                }
            }

            // Quick Liquid Glass About Trigger Pill
            Surface(
                shape = CircleShape,
                color = palette.royalPurple,
                modifier = Modifier.clickable { vm.setShowAboutDialog(true) }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = palette.acidLime, modifier = Modifier.size(16.dp))
                    Text(tr("عني وعن المشروع", "About"), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }

        // Status Banner (e.g., library installed notification)
        state.statusBanner?.let { msg ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = palette.cardElevated,
                border = BorderStroke(1.dp, palette.acidLime.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(msg, color = palette.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, modifier = Modifier.weight(1f))
                    IconButton(onClick = { vm.clearBanner() }, modifier = Modifier.size(24.dp)) {
                        Icon(Icons.Default.Close, contentDescription = null, tint = palette.textMuted, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        // === 1. Language Switcher (Arabic RTL <-> English LTR) ===
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = palette.card,
            border = BorderStroke(1.dp, palette.glassBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(palette.royalPurple.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Language, contentDescription = null, tint = palette.royalPurple)
                    }
                    Column {
                        Text(
                            text = tr("لغة التطبيق (Language)", "App Language (اللغة)"),
                            color = palette.textPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        Text(
                            text = tr("تبديل فوري بين العربية (RTL) والإنجليزية (LTR)", "Instant switch between Arabic (RTL) & English (LTR)"),
                            color = palette.textMuted,
                            fontSize = 11.sp
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CircleShape)
                        .background(palette.cardElevated)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LanguageSegmentOption(
                        title = "العربية (RTL)",
                        selected = state.language == AppLanguage.AR,
                        onClick = { vm.setLanguage(context, AppLanguage.AR) },
                        modifier = Modifier.weight(1f)
                    )
                    LanguageSegmentOption(
                        title = "English (LTR)",
                        selected = state.language == AppLanguage.EN,
                        onClick = { vm.setLanguage(context, AppLanguage.EN) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // === 2. Dark Mode / Light Mode Switcher ===
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = palette.card,
            border = BorderStroke(1.dp, palette.glassBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(palette.acidLime.copy(alpha = 0.22f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (state.themeMode.isDark) Icons.Default.DarkMode else Icons.Default.LightMode,
                            contentDescription = null,
                            tint = if (state.themeMode.isDark) palette.acidLime else palette.royalPurple
                        )
                    }
                    Column {
                        Text(
                            text = tr("مظهر التطبيق (Dark / Light Mode)", "Appearance (Dark / Light Mode)"),
                            color = palette.textPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        Text(
                            text = tr("اختر بين الوضع الليلي النيون أو الوضع النهاري النقي", "Switch between Neo-Obsidian Dark or Crisp Light Mode"),
                            color = palette.textMuted,
                            fontSize = 11.sp
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CircleShape)
                        .background(palette.cardElevated)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ThemeSegmentOption(
                        title = tr("الوضع الداكن · Dark", "Dark Mode"),
                        icon = Icons.Default.DarkMode,
                        selected = state.themeMode == AppThemeMode.DARK,
                        onClick = { vm.setThemeMode(context, AppThemeMode.DARK) },
                        modifier = Modifier.weight(1f)
                    )
                    ThemeSegmentOption(
                        title = tr("الوضع الفاتح · Light", "Light Mode"),
                        icon = Icons.Default.LightMode,
                        selected = state.themeMode == AppThemeMode.LIGHT,
                        onClick = { vm.setThemeMode(context, AppThemeMode.LIGHT) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // === 3. Required Libraries Auto-Downloader & Live Engine Activator ===
        RequiredLibrariesDownloaderCard(
            modules = state.modules,
            isArabic = isAr,
            onDownloadSingle = { moduleId -> vm.downloadAndActivateLibrary(context, moduleId) },
            onDownloadAll = { vm.downloadAllLibraries(context) }
        )

        // === 4. Check for Updates + Featured Update Card ===
        UpdatesCheckerSection(
            isChecking = state.isCheckingUpdate,
            report = state.updateReport,
            isArabic = isAr,
            onCheckUpdates = { vm.checkForUpdates() },
            onPerformUpdate = { url -> vm.openExternalUrl(context, url) }
        )

        // === 5. Liquid Glass About Button (Full Launch Card) ===
        LiquidGlassLaunchBanner(
            onClick = { vm.setShowAboutDialog(true) }
        )

        Spacer(Modifier.height(98.dp))
    }
}

@Composable
private fun LanguageSegmentOption(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalStudioPalette.current
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(if (selected) palette.royalPurple else Color.Transparent)
            .clickable { onClick() }
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = title,
            color = if (selected) Color.White else palette.textPrimary,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            fontSize = 13.sp
        )
    }
}

@Composable
private fun ThemeSegmentOption(
    title: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalStudioPalette.current
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(if (selected) palette.acidLime else Color.Transparent)
            .clickable { onClick() }
            .padding(vertical = 10.dp, horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) palette.acidLimeInk else palette.textMuted,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = title,
                color = if (selected) palette.acidLimeInk else palette.textPrimary,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Required Libraries Manager:
 * Tap any library -> auto-downloads and activates in the project with a live 0%..100% progress bar,
 * and shows a green CheckCircle checkmark next to downloaded libraries.
 */
@Composable
private fun RequiredLibrariesDownloaderCard(
    modules: List<ModuleInstallState>,
    isArabic: Boolean,
    onDownloadSingle: (String) -> Unit,
    onDownloadAll: () -> Unit
) {
    val palette = LocalStudioPalette.current
    val downloadedCount = modules.count { it.isDownloaded }
    val allInstalled = downloadedCount == modules.size

    Surface(
        shape = RoundedCornerShape(26.dp),
        color = palette.card,
        border = BorderStroke(1.dp, palette.glassBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.Extension, contentDescription = null, tint = palette.mintAccent, modifier = Modifier.size(20.dp))
                        Text(
                            text = tr("تحميل المكتبات اللازمة للعمل", "Required Studio Libraries"),
                            color = palette.textPrimary,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 16.sp
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = tr(
                            "اضغط على أي مكتبة لتحميلها وتشغيلها تلقائياً في المشروع ($downloadedCount/${modules.size} مفعّلة)",
                            "Tap any library to auto-download & activate it in the project ($downloadedCount/${modules.size} active)"
                        ),
                        color = palette.textMuted,
                        fontSize = 11.sp
                    )
                }

                if (!allInstalled) {
                    Surface(
                        shape = CircleShape,
                        color = palette.acidLime,
                        modifier = Modifier.clickable { onDownloadAll() }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Default.CloudDownload, contentDescription = null, tint = palette.acidLimeInk, modifier = Modifier.size(16.dp))
                            Text(
                                text = tr("تحميل الكل", "Get All"),
                                color = palette.acidLimeInk,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }

            // Native Rust JNI core badge
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = palette.cardElevated,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = palette.successGreen,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = if (TgradishNativeBridge.isRustLoaded)
                                    tr("نواة Rust JNI Zopfli (16KB Android 15+)", "Rust JNI Zopfli Core (16KB Android 15+)")
                                else
                                    tr("نواة Kotlin RLE & GZIP المدمجة", "Built-in Kotlin RLE & GZIP Core"),
                                color = palette.textPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                            Text(
                                text = tr("مدمجة ومفعّلة تلقائياً ✓", "Bundled & active ✓"),
                                color = palette.successGreen,
                                fontSize = 11.sp
                            )
                        }
                    }
                    Text("100%", color = palette.successGreen, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                }
            }

            // Individual Clickable Libraries with % Progress Bar & Checkmark Icon
            modules.forEach { item ->
                LibraryModuleRowCard(
                    item = item,
                    isArabic = isArabic,
                    onClick = { onDownloadSingle(item.module.id) }
                )
            }
        }
    }
}

@Composable
private fun LibraryModuleRowCard(
    item: ModuleInstallState,
    isArabic: Boolean,
    onClick: () -> Unit
) {
    val palette = LocalStudioPalette.current
    val animatedProgress by animateFloatAsState(
        targetValue = (item.progressPercent / 100f).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 160),
        label = "module_dl_progress"
    )

    val borderCol = when {
        item.isDownloaded -> palette.successGreen.copy(alpha = 0.55f)
        item.isDownloading -> palette.royalPurple
        else -> palette.glassBorder
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = palette.cardElevated,
        border = BorderStroke(1.2.dp, borderCol),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = !item.isDownloaded && !item.isDownloading) { onClick() }
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Status Icon next to library: Checkmark when downloaded, spinner/percent when downloading, download icon otherwise
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    item.isDownloaded -> palette.successGreen.copy(alpha = 0.18f)
                                    item.isDownloading -> palette.royalPurple.copy(alpha = 0.22f)
                                    else -> palette.card
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        when {
                            item.isDownloaded -> Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = tr("تم التحميل", "Downloaded"),
                                tint = palette.successGreen,
                                modifier = Modifier.size(22.dp)
                            )
                            item.isDownloading -> CircularProgressIndicator(
                                progress = { animatedProgress },
                                strokeWidth = 2.5.dp,
                                color = palette.royalPurple,
                                modifier = Modifier.size(20.dp)
                            )
                            else -> Icon(
                                imageVector = Icons.Default.Download,
                                contentDescription = tr("تحميل", "Download"),
                                tint = palette.royalPurple,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.module.title(isArabic),
                            color = palette.textPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                        Text(
                            text = item.module.desc(isArabic),
                            color = palette.textMuted,
                            fontSize = 11.sp
                        )
                    }
                }

                Spacer(Modifier.width(8.dp))

                // Right/End status pill + checkmark indicator
                when {
                    item.isDownloaded -> Surface(
                        shape = CircleShape,
                        color = palette.successGreen.copy(alpha = 0.16f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = palette.successGreen,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = tr("مفعّلة", "Active"),
                                color = palette.successGreen,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            )
                        }
                    }

                    item.isDownloading -> Text(
                        text = "${item.progressPercent}%",
                        color = palette.royalPurple,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp
                    )

                    else -> Surface(
                        shape = CircleShape,
                        color = palette.royalPurple
                    ) {
                        Text(
                            text = item.module.sizeLabel,
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            // Progress bar with explicit 0%..100% counter shown during download and completed state
            if (item.isDownloading || item.isDownloaded) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (item.isDownloaded)
                                tr("اكتمل التحميل والتشغيل في المشروع ✓", "Downloaded & running in project ✓")
                            else
                                tr("جاري التحميل والتفعيل التلقائي...", "Downloading & activating..."),
                            color = if (item.isDownloaded) palette.successGreen else palette.textMuted,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "${item.progressPercent}%",
                            color = if (item.isDownloaded) palette.successGreen else palette.textPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(CircleShape)
                            .background(palette.card)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(if (item.isDownloaded) 1f else animatedProgress.coerceAtLeast(0.03f))
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .background(
                                    Brush.horizontalGradient(
                                        colors = if (item.isDownloaded) {
                                            listOf(palette.successGreen, palette.mintAccent)
                                        } else {
                                            listOf(palette.royalPurple, palette.acidLime)
                                        }
                                    )
                                )
                        )
                    }
                }
            }
        }
    }
}

/**
 * Check for Updates section + Featured Update Card:
 * - Shows Previous Version pointing with an arrow to New Version (v4.5.0 -> v5.0.0)
 * - Divided into 4 numbered sections:
 *   1. ما الجديد (What's New)
 *   2. التحسينات (Improvements)
 *   3. الإضافات (Additions)
 *   4. المشاكل التي تم حلها (Fixes / Issues)
 * - Prominent Update button directly underneath the card!
 */
@Composable
private fun UpdatesCheckerSection(
    isChecking: Boolean,
    report: AppUpdateReport?,
    isArabic: Boolean,
    onCheckUpdates: () -> Unit,
    onPerformUpdate: (String) -> Unit
) {
    val palette = LocalStudioPalette.current

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Check for Updates Action Card / Button
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = palette.card,
            border = BorderStroke(1.dp, palette.glassBorder),
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = !isChecking) { onCheckUpdates() }
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(palette.mintAccent.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isChecking) {
                            CircularProgressIndicator(
                                strokeWidth = 2.5.dp,
                                color = palette.mintAccent,
                                modifier = Modifier.size(20.dp)
                            )
                        } else {
                            Icon(Icons.Default.SystemUpdate, contentDescription = null, tint = palette.mintAccent)
                        }
                    }
                    Column {
                        Text(
                            text = tr("التحقق من التحديثات", "Check for Updates"),
                            color = palette.textPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        Text(
                            text = if (isChecking)
                                tr("جاري فحص أحدث إصدار على GitHub...", "Checking latest GitHub release...")
                            else
                                tr("اضغط لفحص التحديثات الجديدة وسجل التغييرات", "Tap to check for new releases & changelog"),
                            color = palette.textMuted,
                            fontSize = 11.sp
                        )
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = palette.royalPurple
                ) {
                    Text(
                        text = if (isChecking) tr("جاري الفحص...", "Checking...") else tr("فحص الآن", "Check Now"),
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }
        }

        // Featured Update Card + Update Button underneath when an update is available
        AnimatedVisibility(
            visible = report != null && report.hasUpdate,
            enter = fadeIn() + expandVertically()
        ) {
            if (report != null) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    FeaturedUpdateCard(report = report, isArabic = isArabic)

                    // Update Button directly underneath the Featured Update Card
                    Button(
                        onClick = { onPerformUpdate(report.downloadUrl) },
                        shape = RoundedCornerShape(20.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.acidLime,
                            contentColor = palette.acidLimeInk
                        ),
                        contentPadding = PaddingValues(vertical = 15.dp, horizontal = 20.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.SystemUpdateAlt, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = tr(
                                "تحديث الآن إلى الإصدار v${report.newVersion}",
                                "Update Now to v${report.newVersion}"
                            ),
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FeaturedUpdateCard(
    report: AppUpdateReport,
    isArabic: Boolean
) {
    val palette = LocalStudioPalette.current

    Surface(
        shape = RoundedCornerShape(28.dp),
        color = Color.Transparent,
        border = BorderStroke(
            width = 1.8.dp,
            brush = Brush.linearGradient(
                colors = listOf(palette.acidLime, palette.mintAccent, palette.royalPurple)
            )
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        colors = if (palette.isDark) {
                            listOf(Color(0xFF231F3D), Color(0xFF191926))
                        } else {
                            listOf(Color(0xFFEDE9FF), Color(0xFFFFFFFF))
                        }
                    )
                )
                .padding(18.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                // Top Badge + Version Pointer Header (Previous Version ---> New Version)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        shape = CircleShape,
                        color = palette.royalPurple
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(Icons.Default.NewReleases, contentDescription = null, tint = palette.acidLime, modifier = Modifier.size(15.dp))
                            Text(
                                text = tr("يتوفر تحديث جديد!", "New Update Available!"),
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            )
                        }
                    }

                    Text(
                        text = "Android 15+",
                        color = palette.mintAccent,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                }

                // Previous Version pointing directly to New Version
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = palette.card.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, palette.glassBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        // Previous Version Pill
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = tr("الإصدار السابق", "Previous Version"),
                                color = palette.textMuted,
                                fontSize = 11.sp
                            )
                            Spacer(Modifier.height(4.dp))
                            Surface(
                                shape = CircleShape,
                                color = palette.cardElevated
                            ) {
                                Text(
                                    text = "v${report.previousVersion}",
                                    color = palette.textMuted,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                )
                            }
                        }

                        // Directional Arrow pointing from Previous Version to New Version (auto-mirrors in RTL/LTR!)
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(palette.royalPurple.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = tr("يشير إلى الإصدار الجديد", "Points to new version"),
                                tint = palette.royalPurple,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        // New Version Highlighted Pill
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = tr("الإصدار الجديد", "New Version"),
                                color = palette.mintAccent,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.sp
                            )
                            Spacer(Modifier.height(4.dp))
                            Surface(
                                shape = CircleShape,
                                color = palette.acidLime
                            ) {
                                Text(
                                    text = "v${report.newVersion} ✨",
                                    color = palette.acidLimeInk,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 16.sp,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                // 4 Divided Numbered Changelog Sections:
                // 1. ما الجديد (What's New)
                UpdateNumberedSection(
                    title = tr("ما الجديد", "What's New"),
                    icon = Icons.Default.AutoAwesome,
                    accentColor = if (palette.isDark) palette.acidLime else palette.royalPurple,
                    items = report.whatsNew(isArabic)
                )

                // 2. التحسينات (Improvements)
                UpdateNumberedSection(
                    title = tr("التحسينات", "Improvements"),
                    icon = Icons.Default.Speed,
                    accentColor = palette.mintAccent,
                    items = report.improvements(isArabic)
                )

                // 3. الإضافات (Additions)
                UpdateNumberedSection(
                    title = tr("الإضافات", "Additions"),
                    icon = Icons.Default.AddCircleOutline,
                    accentColor = palette.royalPurpleSoft,
                    items = report.additions(isArabic)
                )

                // 4. المشاكل التي تم حلها (Fixes / Issues)
                UpdateNumberedSection(
                    title = tr("المشاكل التي تم إصلاحها", "Resolved Issues"),
                    icon = Icons.Default.BugReport,
                    accentColor = palette.successGreen,
                    items = report.fixes(isArabic)
                )
            }
        }
    }
}

@Composable
private fun UpdateNumberedSection(
    title: String,
    icon: ImageVector,
    accentColor: Color,
    items: List<String>
) {
    val palette = LocalStudioPalette.current
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = palette.card.copy(alpha = 0.78f),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.28f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(13.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                Icon(icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(17.dp))
                Text(
                    text = title,
                    color = accentColor,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 13.sp
                )
            }

            items.forEachIndexed { idx, line ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(21.dp)
                            .clip(CircleShape)
                            .background(accentColor.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${idx + 1}",
                            color = accentColor,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                    }
                    Text(
                        text = "• $line",
                        color = palette.textPrimary,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

/**
 * Shimmering Liquid Glass Banner Button in Settings to open the Liquid Glass About Experience.
 */
@Composable
private fun LiquidGlassLaunchBanner(
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(26.dp),
        color = Color.Transparent,
        border = BorderStroke(
            width = 1.4.dp,
            brush = Brush.linearGradient(
                listOf(
                    Color.White.copy(alpha = 0.65f),
                    Color(0xFF66F0E3).copy(alpha = 0.45f),
                    Color(0xFFBAFA2E).copy(alpha = 0.55f)
                )
            )
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Box(
            modifier = Modifier
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            Color(0xDD3B2685),
                            Color(0xDD1A2C47),
                            Color(0xDD281B59)
                        )
                    )
                )
                .padding(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.16f))
                            .border(1.dp, Color.White.copy(alpha = 0.45f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Info, contentDescription = null, tint = Color(0xFFBAFA2E), modifier = Modifier.size(24.dp))
                    }
                    Column {
                        Text(
                            text = tr("حول المطور والمشروع (About)", "About Developer & Project"),
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 16.sp
                        )
                        Text(
                            text = tr(
                                "بطاقة تعريفية بتصميم الزجاج السائل · mgnegypt & TGS Studio",
                                "Liquid Glass interactive showcase · mgnegypt & TGS Studio"
                            ),
                            color = Color.White.copy(alpha = 0.8f),
                            fontSize = 11.sp
                        )
                    }
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = Color(0xFF66F0E3)
                )
            }
        }
    }
}

/**
 * Liquid Glass (زجاجي سائل) Developer & Project Showcase Modal Dialog.
 * Features live animated liquid plasma orbs refracting behind multi-layered frosted glass cards
 * with diagonal specular rim highlights.
 */
@Composable
fun LiquidGlassAboutDialog(
    onDismiss: () -> Unit,
    onOpenUrl: (String) -> Unit
) {
    val infinite = rememberInfiniteTransition(label = "liquid_glass_aurora")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "liquid_phase"
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.93f)
                .clip(RoundedCornerShape(34.dp))
                .background(Color(0xE6101222))
                .border(
                    width = 1.6.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.72f),
                            Color(0xFF66F0E3).copy(alpha = 0.35f),
                            Color.White.copy(alpha = 0.12f),
                            Color(0xFFBAFA2E).copy(alpha = 0.55f)
                        )
                    ),
                    shape = RoundedCornerShape(34.dp)
                )
        ) {
            // Animated Liquid Aurora Plasma Backdrop Canvas
            Canvas(modifier = Modifier.matchParentSize()) {
                val w = size.width
                val h = size.height
                val orb1 = Offset(
                    x = w * (0.28f + 0.22f * cos(phase)),
                    y = h * (0.22f + 0.14f * sin(phase))
                )
                val orb2 = Offset(
                    x = w * (0.74f + 0.20f * sin(phase * 0.85f)),
                    y = h * (0.55f + 0.18f * cos(phase * 0.85f))
                )
                val orb3 = Offset(
                    x = w * (0.45f + 0.24f * cos(phase + 1.8f)),
                    y = h * (0.82f + 0.12f * sin(phase + 1.8f))
                )

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x776C47FF), Color.Transparent),
                        center = orb1,
                        radius = w * 0.62f
                    ),
                    center = orb1,
                    radius = w * 0.62f
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x6666F0E3), Color.Transparent),
                        center = orb2,
                        radius = w * 0.56f
                    ),
                    center = orb2,
                    radius = w * 0.56f
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x59BAFA2E), Color.Transparent),
                        center = orb3,
                        radius = w * 0.52f
                    ),
                    center = orb3,
                    radius = w * 0.52f
                )
            }

            // Frosted Specular Refraction Overlay Content
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.12f),
                                Color.White.copy(alpha = 0.04f),
                                Color.White.copy(alpha = 0.09f)
                            )
                        )
                    )
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Top Glass Header & Close Pill
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = Color(0xFFBAFA2E), modifier = Modifier.size(15.dp))
                            Text(
                                text = "LIQUID GLASS · ABOUT",
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 11.sp
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.14f))
                            .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape)
                            .clickable { onDismiss() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Close, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                }

                // === Liquid Glass Developer Bio Card (تعريفي ليا) ===
                LiquidGlassSubCard {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(58.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        listOf(Color(0xFFBAFA2E), Color(0xFF66F0E3), Color(0xFF6C47FF))
                                    )
                                )
                                .border(1.5.dp, Color.White.copy(alpha = 0.75f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "MG",
                                color = Color(0xFF101220),
                                fontWeight = FontWeight.Black,
                                fontSize = 20.sp
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr("المطور · Developer", "Developer · المطور"),
                                color = Color(0xFF66F0E3),
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.sp
                            )
                            Text(
                                text = "mgnegypt",
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 22.sp
                            )
                            Text(
                                text = tr(
                                    "مطور تطبيقات أندرويد وأنظمة Rust وأدوات تليجرام الإبداعية.",
                                    "Android 15+, Jetpack Compose, Rust JNI & Telegram Tools Developer."
                                ),
                                color = Color.White.copy(alpha = 0.85f),
                                fontSize = 12.sp,
                                lineHeight = 17.sp
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LiquidLinkButton(
                            label = "GitHub @mgnegypt",
                            icon = Icons.Default.Code,
                            accent = Color(0xFFBAFA2E),
                            onClick = { onOpenUrl(StudioModulesAndUpdatesManager.DEV_GITHUB_URL) },
                            modifier = Modifier.weight(1f)
                        )
                        LiquidLinkButton(
                            label = "Telegram @eg_yp",
                            icon = Icons.AutoMirrored.Filled.OpenInNew,
                            accent = Color(0xFF66F0E3),
                            onClick = { onOpenUrl(StudioModulesAndUpdatesManager.DEV_TELEGRAM_URL) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // === Liquid Glass Project Showcase Card (تعريفي للمشروع) ===
                LiquidGlassSubCard {
                    Text(
                        text = tr("عن المشروع · TGS Studio Ultra", "About Project · TGS Studio Ultra"),
                        color = Color(0xFFBAFA2E),
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = tr(
                            "استوديو احترافي متكامل لنظام Android 15 وأحدث لإنشاء وتعديل وفحص وتحويل ملصقات تليجرام المتحركة (.tgs) بدقة 512×512 وسرعة 60 إطار/ثانية مع ضغط Zopfli النيتيف عبر Rust JNI لحجم أقل من 64 KB.",
                            "A complete native studio built for Android 15+ to design, animate, inspect, recolor, and convert 512×512 60fps Telegram animated stickers (.tgs) powered by Kotlin, Jetpack Compose & Rust JNI Zopfli compression."
                        ),
                        color = Color.White.copy(alpha = 0.90f),
                        fontSize = 12.sp,
                        lineHeight = 18.sp
                    )

                    Spacer(Modifier.height(10.dp))

                    // Liquid Glass Tech Stack Pills
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            GlassTechChip("Android 15+ (API 35/36)")
                            GlassTechChip("Kotlin 2.5 + Compose")
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            GlassTechChip("Rust 2024 JNI + Zopfli")
                            GlassTechChip("100 Motions · 20 Filters")
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    LiquidLinkButton(
                        label = tr("مستودع المشروع المفتوح على GitHub", "View Open-Source Repository on GitHub"),
                        icon = Icons.AutoMirrored.Filled.OpenInNew,
                        accent = Color.White,
                        onClick = { onOpenUrl(StudioModulesAndUpdatesManager.REPO_URL) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Bottom Dismiss Button
                Button(
                    onClick = onDismiss,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White.copy(alpha = 0.18f),
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape)
                ) {
                    Text(tr("إغلاق البطاقة الزجاجية", "Close"), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun LiquidGlassSubCard(
    content: @Composable ColumnScope.() -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.18f),
                        Color.White.copy(alpha = 0.07f),
                        Color.White.copy(alpha = 0.13f)
                    )
                )
            )
            .border(
                width = 1.2.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.55f),
                        Color.White.copy(alpha = 0.14f),
                        Color(0xFF66F0E3).copy(alpha = 0.38f)
                    )
                ),
                shape = RoundedCornerShape(24.dp)
            )
            .padding(16.dp)
    ) {
        Column(content = content)
    }
}

@Composable
private fun GlassTechChip(text: String) {
    Surface(
        shape = CircleShape,
        color = Color.White.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f))
    ) {
        Text(
            text = text,
            color = Color.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

@Composable
private fun LiquidLinkButton(
    label: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = CircleShape,
        color = Color.White.copy(alpha = 0.13f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
        modifier = modifier.clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
