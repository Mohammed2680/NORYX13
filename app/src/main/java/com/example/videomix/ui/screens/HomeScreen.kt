package com.example.videomix.ui.screens

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.videomix.R
import com.example.videomix.domain.AppSettings
import com.example.videomix.domain.AppThemePreference
import com.example.videomix.domain.ArchivedDraft
import com.example.videomix.domain.EditorDraft
import com.example.videomix.domain.MediaProject
import com.example.videomix.domain.ToolKind
import com.example.videomix.domain.formatDuration
import com.example.videomix.domain.readableSize
import com.example.videomix.export.ExportManager
import com.example.videomix.ui.screens.export.ExportStatusBanner
import com.example.videomix.ui.screens.export.ExportStatusSheet
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.videomix.ui.designsystem.VmAudioWaveform
import com.example.videomix.ui.designsystem.VmBadge
import com.example.videomix.ui.designsystem.VmBottomSheet
import com.example.videomix.ui.designsystem.VmButton
import com.example.videomix.ui.designsystem.VmCard
import com.example.videomix.ui.designsystem.VmCardVariant
import com.example.videomix.ui.designsystem.VmCenteredContainer
import com.example.videomix.ui.designsystem.VmChip
import com.example.videomix.ui.designsystem.VmConfirmDialog
import com.example.videomix.ui.designsystem.VmEmptyState
import com.example.videomix.ui.designsystem.VmIcons
import com.example.videomix.ui.designsystem.VmRadius
import com.example.videomix.ui.designsystem.VmSectionHeader
import com.example.videomix.ui.designsystem.VmSizes
import com.example.videomix.ui.designsystem.VmSpacing
import com.example.videomix.ui.designsystem.VmStatusBanner
import com.example.videomix.ui.designsystem.VmStatusTone
import com.example.videomix.ui.designsystem.VmTextField
import com.example.videomix.ui.l10n.LocalIsArabic
import com.example.videomix.ui.l10n.localizedDescription
import com.example.videomix.ui.l10n.localizedTitle
import com.example.videomix.ui.l10n.tr
import com.example.videomix.ui.theme.VideoMixTheme

private enum class HomeTab { STUDIO, TOOLS, PROJECTS }

private data class HomeToolItem(
    val kind: ToolKind,
    val icon: ImageVector,
    val accent: Color,
    val wave: Boolean = false
)

@Composable
fun HomeScreen(
    settings: AppSettings,
    projects: List<MediaProject>,
    activeDraft: EditorDraft?,
    draftHistory: List<ArchivedDraft>,
    onOpenFullEditor: () -> Unit,
    onCreateProject: (EditorDraft) -> Unit = {},
    onResumeDraft: (EditorDraft) -> Unit,
    onDiscardActiveDraft: () -> Unit,
    onDuplicateDraft: (EditorDraft) -> Unit,
    onDeleteDraft: (String) -> Unit,
    onOpenTool: (ToolKind) -> Unit,
    onOpenProject: (MediaProject) -> Unit,
    onShareProject: (MediaProject) -> Unit,
    onRenameProject: (MediaProject, String) -> Unit,
    onDeleteProject: (MediaProject) -> Unit,
    onChangeLanguage: (String) -> Unit,
    onChangeTheme: (AppThemePreference) -> Unit
) {
    val isArabic = LocalIsArabic.current
    val context = LocalContext.current
    val vmColors = VideoMixTheme.colors
    val exportJobs by ExportManager.jobs.collectAsStateWithLifecycle()

    var currentTab by rememberSaveable { mutableStateOf(HomeTab.STUDIO) }
    var showPrefsSheet by remember { mutableStateOf(false) }
    var showNewProjectSheet by remember { mutableStateOf(false) }
    var showExportSheet by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<MediaProject?>(null) }
    var renameInput by remember { mutableStateOf("") }
    var deleteTarget by remember { mutableStateOf<MediaProject?>(null) }
    var deleteDraftTarget by remember { mutableStateOf<ArchivedDraft?>(null) }

    val videoTools = remember(vmColors) {
        listOf(
            HomeToolItem(ToolKind.TRIM, VmIcons.forTool(ToolKind.TRIM), vmColors.accentPrimary),
            HomeToolItem(ToolKind.SPLIT, VmIcons.forTool(ToolKind.SPLIT), vmColors.accentAmber),
            HomeToolItem(ToolKind.MERGE, VmIcons.forTool(ToolKind.MERGE), vmColors.accentTeal),
            HomeToolItem(ToolKind.SPEED, VmIcons.forTool(ToolKind.SPEED), vmColors.accentPrimary),
            HomeToolItem(ToolKind.CROP_ROTATE, VmIcons.forTool(ToolKind.CROP_ROTATE), vmColors.accentAmber),
            HomeToolItem(ToolKind.COMPRESS, VmIcons.forTool(ToolKind.COMPRESS), vmColors.accentPrimary)
        )
    }

    val audioTools = remember(vmColors) {
        listOf(
            HomeToolItem(ToolKind.MP3, VmIcons.forTool(ToolKind.MP3), vmColors.accentTeal, wave = true),
            HomeToolItem(ToolKind.MUTE, VmIcons.forTool(ToolKind.MUTE), vmColors.accentRose, wave = true),
            HomeToolItem(ToolKind.REPLACE_AUDIO, VmIcons.forTool(ToolKind.REPLACE_AUDIO), vmColors.accentPrimary, wave = true),
            HomeToolItem(ToolKind.VOICE_CHANGER, VmIcons.forTool(ToolKind.VOICE_CHANGER), vmColors.accentAmber, wave = true)
        )
    }

    val quickStudioTools = remember(videoTools, audioTools) {
        listOf(videoTools[0], videoTools[2], videoTools[3], videoTools[5], audioTools[0], audioTools[3])
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                NavigationBarItem(
                    selected = currentTab == HomeTab.STUDIO,
                    onClick = { currentTab = HomeTab.STUDIO },
                    icon = {
                        Crossfade(
                            targetState = currentTab == HomeTab.STUDIO,
                            animationSpec = tween(durationMillis = 180),
                            label = "nav_studio_icon"
                        ) { active ->
                            Icon(
                                imageVector = if (active) VmIcons.StudioFilled else VmIcons.StudioOutlined,
                                contentDescription = tr("الاستوديو", "Studio"),
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    },
                    label = { Text(tr("الاستوديو", "Studio")) },
                    modifier = Modifier.testTag("tab_studio")
                )
                NavigationBarItem(
                    selected = currentTab == HomeTab.TOOLS,
                    onClick = { currentTab = HomeTab.TOOLS },
                    icon = {
                        Crossfade(
                            targetState = currentTab == HomeTab.TOOLS,
                            animationSpec = tween(durationMillis = 180),
                            label = "nav_tools_icon"
                        ) { active ->
                            Icon(
                                imageVector = if (active) VmIcons.ToolsFilled else VmIcons.ToolsOutlined,
                                contentDescription = tr("الأدوات", "Tools"),
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    },
                    label = { Text(tr("الأدوات", "Tools")) },
                    modifier = Modifier.testTag("tab_tools")
                )
                NavigationBarItem(
                    selected = currentTab == HomeTab.PROJECTS,
                    onClick = { currentTab = HomeTab.PROJECTS },
                    icon = {
                        Crossfade(
                            targetState = currentTab == HomeTab.PROJECTS,
                            animationSpec = tween(durationMillis = 180),
                            label = "nav_projects_icon"
                        ) { active ->
                            Icon(
                                imageVector = if (active) VmIcons.ProjectsFilled else VmIcons.ProjectsOutlined,
                                contentDescription = tr("المشاريع", "Projects"),
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    },
                    label = { Text(tr("المشاريع", "Projects")) },
                    modifier = Modifier.testTag("tab_projects")
                )
            }
        }
    ) { innerPadding ->
        VmCenteredContainer(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val columns = when {
                    maxWidth >= 680.dp -> 4
                    maxWidth >= 520.dp -> 3
                    else -> 2
                }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = VmSpacing.lg,
                        end = VmSpacing.lg,
                        top = VmSpacing.sm,
                        bottom = VmSpacing.xxl
                    ),
                    verticalArrangement = Arrangement.spacedBy(VmSpacing.sm)
                ) {
                    item {
                        HomeHeaderBar(onOpenPreferences = { showPrefsSheet = true })
                    }

                    if (exportJobs.isNotEmpty()) {
                        item {
                            ExportStatusBanner(
                                jobs = exportJobs,
                                onClick = { showExportSheet = true },
                                onCancelActive = { ExportManager.cancelActive(context) }
                            )
                        }
                    }

                    when (currentTab) {
                        HomeTab.STUDIO -> {
                            item {
                                Spacer(modifier = Modifier.height(VmSpacing.xxs))
                                HeroEditorCard(onClick = { showNewProjectSheet = true })
                            }

                            if (activeDraft != null && activeDraft.clips.isNotEmpty()) {
                                item {
                                    ActiveDraftResumeCard(
                                        draft = activeDraft,
                                        onResume = { onResumeDraft(activeDraft) },
                                        onDiscard = onDiscardActiveDraft
                                    )
                                }
                            }

                            item {
                                Spacer(modifier = Modifier.height(VmSpacing.xs))
                                VmSectionHeader(
                                    title = tr("أدوات سريعة", "Quick tools"),
                                    actionLabel = tr("الكل", "All"),
                                    onAction = { currentTab = HomeTab.TOOLS }
                                )
                            }

                            item {
                                ToolGrid(
                                    items = quickStudioTools,
                                    columns = columns,
                                    isArabic = isArabic,
                                    onOpenTool = onOpenTool
                                )
                            }

                            item {
                                Spacer(modifier = Modifier.height(VmSpacing.xs))
                                VmSectionHeader(
                                    title = tr("أحدث التصدير", "Recent exports"),
                                    countBadge = if (projects.isNotEmpty()) projects.size.toString() else null,
                                    actionLabel = if (projects.size > 3) tr("المشاريع", "View all") else null,
                                    onAction = { currentTab = HomeTab.PROJECTS }
                                )
                            }

                            if (projects.isEmpty()) {
                                item {
                                    VmCard(variant = VmCardVariant.Sunken, padding = PaddingValues(VmSpacing.sm)) {
                                        VmEmptyState(
                                            icon = VmIcons.Folder,
                                            title = tr("مساحة عملك جاهزة", "Your workspace is ready"),
                                            message = tr(
                                                "ستظهر هنا أحدث مقاطعك بعد التصدير للوصول السريع والمشاركة.",
                                                "Your latest exports will appear here for quick playback and sharing."
                                            )
                                        )
                                    }
                                }
                            } else {
                                items(
                                    items = projects.take(4),
                                    key = { "studio_${it.contentUri ?: it.path}" }
                                ) { project ->
                                    RecentProjectCard(
                                        project = project,
                                        onOpen = { onOpenProject(project) },
                                        onShare = { onShareProject(project) },
                                        onRename = {
                                            renameTarget = project
                                            renameInput = project.name
                                        },
                                        onDelete = { deleteTarget = project }
                                    )
                                }
                            }
                        }

                        HomeTab.TOOLS -> {
                            item {
                                VmSectionHeader(
                                    title = tr("أدوات الفيديو", "Video tools"),
                                    subtitle = tr("قص، تقسيم، دمج، سرعة، تدوير، وضغط", "Trim, split, merge, speed, crop & compress")
                                )
                            }
                            item {
                                ToolGrid(
                                    items = videoTools,
                                    columns = columns,
                                    isArabic = isArabic,
                                    onOpenTool = onOpenTool
                                )
                            }
                            item {
                                Spacer(modifier = Modifier.height(VmSpacing.xs))
                                VmSectionHeader(
                                    title = tr("أدوات الصوت", "Audio tools"),
                                    subtitle = tr("استخراج، كتم، استبدال، ومغيّر الصوت", "Extract, mute, replace & voice changer")
                                )
                            }
                            item {
                                ToolGrid(
                                    items = audioTools,
                                    columns = columns,
                                    isArabic = isArabic,
                                    onOpenTool = onOpenTool
                                )
                            }
                        }

                        HomeTab.PROJECTS -> {
                            item {
                                VmButton(
                                    label = tr("مشروع جديد في المحرر", "New project in editor"),
                                    icon = VmIcons.Add,
                                    onClick = { showNewProjectSheet = true },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            if (activeDraft != null && activeDraft.clips.isNotEmpty()) {
                                item {
                                    VmSectionHeader(title = tr("المسودة النشطة", "Active draft"))
                                }
                                item {
                                    ActiveDraftResumeCard(
                                        draft = activeDraft,
                                        onResume = { onResumeDraft(activeDraft) },
                                        onDiscard = onDiscardActiveDraft
                                    )
                                }
                            }

                            if (draftHistory.isNotEmpty()) {
                                item {
                                    VmSectionHeader(
                                        title = tr("مسودات محفوظة", "Saved drafts"),
                                        countBadge = draftHistory.size.toString()
                                    )
                                }
                                items(
                                    items = draftHistory,
                                    key = { "draft_${it.draft.id}_${it.savedAtIso}" }
                                ) { entry ->
                                    ArchivedDraftCard(
                                        entry = entry,
                                        onOpen = { onResumeDraft(entry.draft) },
                                        onDuplicate = { onDuplicateDraft(entry.draft) },
                                        onDelete = { deleteDraftTarget = entry }
                                    )
                                }
                            }

                            item {
                                Spacer(modifier = Modifier.height(VmSpacing.xs))
                                VmSectionHeader(
                                    title = tr("التصديرات المحفوظة", "Exported media"),
                                    countBadge = if (projects.isNotEmpty()) projects.size.toString() else null
                                )
                            }

                            if (projects.isEmpty()) {
                                item {
                                    VmCard(variant = VmCardVariant.Sunken, padding = PaddingValues(VmSpacing.sm)) {
                                        VmEmptyState(
                                            icon = VmIcons.Movie,
                                            title = tr("لا توجد تصديرات بعد", "No exports yet"),
                                            message = tr(
                                                "ابدأ مشروعًا جديدًا أو استخدم إحدى الأدوات لتصدير أول فيديو.",
                                                "Start a project or run a tool to save your first export."
                                            )
                                        )
                                    }
                                }
                            } else {
                                items(
                                    items = projects,
                                    key = { "proj_${it.contentUri ?: it.path}" }
                                ) { project ->
                                    RecentProjectCard(
                                        project = project,
                                        onOpen = { onOpenProject(project) },
                                        onShare = { onShareProject(project) },
                                        onRename = {
                                            renameTarget = project
                                            renameInput = project.name
                                        },
                                        onDelete = { deleteTarget = project }
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Spacer(modifier = Modifier.height(VmSpacing.xs))
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(VmSpacing.xxs)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(VmSpacing.xxs)
                            ) {
                                Icon(
                                    imageVector = VmIcons.Privacy,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = tr("معالجة محلية 100% على جهازك", "100% on-device local processing"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "VideoMix Studio · v2.0",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }

    if (showPrefsSheet) {
        VmBottomSheet(onDismiss = { showPrefsSheet = false }) {
            PreferencesSheetContent(
                settings = settings,
                onChangeLanguage = onChangeLanguage,
                onChangeTheme = onChangeTheme
            )
        }
    }

    if (showNewProjectSheet) {
        NewProjectSheet(
            onDismiss = { showNewProjectSheet = false },
            onCreate = { configuredDraft ->
                showNewProjectSheet = false
                onCreateProject(configuredDraft)
            }
        )
    }

    if (showExportSheet) {
        ExportStatusSheet(
            jobs = exportJobs,
            onCancel = { ExportManager.cancelJob(context, it) },
            onRetry = { ExportManager.retryJob(context, it) },
            onDismissJob = { ExportManager.dismissJob(it) },
            onOpenProject = { proj ->
                showExportSheet = false
                onOpenProject(proj)
            },
            onShareProject = { proj ->
                onShareProject(proj)
            },
            onDismiss = { showExportSheet = false }
        )
    }

    val currentRename = renameTarget
    if (currentRename != null) {
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            shape = RoundedCornerShape(VmRadius.xl),
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text(tr("إعادة تسمية", "Rename"), style = MaterialTheme.typography.titleLarge) },
            text = {
                VmTextField(
                    value = renameInput,
                    onValueChange = { renameInput = it },
                    label = tr("الاسم الجديد", "New name"),
                    leadingIcon = VmIcons.Edit,
                    errorText = if (renameInput.isBlank()) tr("أدخل اسمًا صالحًا", "Enter a valid name") else null
                )
            },
            confirmButton = {
                VmButton(
                    label = tr("حفظ", "Save"),
                    onClick = {
                        onRenameProject(currentRename, renameInput)
                        renameTarget = null
                    },
                    enabled = renameInput.isNotBlank(),
                    compact = true
                )
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) {
                    Text(tr("إلغاء", "Cancel"))
                }
            }
        )
    }

    val currentDelete = deleteTarget
    if (currentDelete != null) {
        VmConfirmDialog(
            title = tr("حذف من السجل؟", "Remove from history?"),
            message = tr(
                "سيُزال «${currentDelete.name}» من قائمة الأعمال فقط، ويبقى الملف محفوظًا على جهازك.",
                "\"${currentDelete.name}\" will be removed from the list only. The file stays saved on your device."
            ),
            confirmLabel = tr("حذف", "Remove"),
            dismissLabel = tr("إلغاء", "Cancel"),
            icon = VmIcons.Delete,
            destructive = true,
            onConfirm = {
                onDeleteProject(currentDelete)
                deleteTarget = null
            },
            onDismiss = { deleteTarget = null }
        )
    }

    val currentDeleteDraft = deleteDraftTarget
    if (currentDeleteDraft != null) {
        VmConfirmDialog(
            title = tr("حذف المسودة؟", "Delete draft?"),
            message = tr(
                "سيُحذف مشروع «${currentDeleteDraft.draft.name}» نهائيًا من المسودات المحفوظة.",
                "\"${currentDeleteDraft.draft.name}\" will be permanently removed from saved drafts."
            ),
            confirmLabel = tr("حذف", "Delete"),
            dismissLabel = tr("إلغاء", "Cancel"),
            icon = VmIcons.Delete,
            destructive = true,
            onConfirm = {
                onDeleteDraft(currentDeleteDraft.draft.id)
                deleteDraftTarget = null
            },
            onDismiss = { deleteDraftTarget = null }
        )
    }
}

@Composable
private fun HomeHeaderBar(onOpenPreferences: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Image(
            painter = painterResource(id = R.drawable.videomix_logo),
            contentDescription = "VideoMix",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(VmSizes.iconContainerMd)
                .clip(RoundedCornerShape(VmRadius.sm))
                .border(1.dp, VideoMixTheme.colors.cardBorderSubtle, RoundedCornerShape(VmRadius.sm))
        )
        Spacer(modifier = Modifier.width(VmSpacing.sm))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "VideoMix",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = tr("استوديو المونتاج الاحترافي", "Pro video & audio studio"),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        FilledTonalIconButton(
            onClick = onOpenPreferences,
            modifier = Modifier.testTag("customize_button")
        ) {
            Icon(
                imageVector = VmIcons.Customize,
                contentDescription = tr("التخصيص", "Customize")
            )
        }
    }
}

@Composable
private fun HeroEditorCard(onClick: () -> Unit) {
    val vmColors = VideoMixTheme.colors
    val shape = RoundedCornerShape(VmRadius.xl)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(vmColors.heroStart, vmColors.heroMid, vmColors.heroEnd)
                )
            )
            .clickable(onClick = onClick)
            .testTag("hero_editor_card")
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(vmColors.heroAccentGlow.copy(alpha = 0.28f), Color.Transparent),
                    center = Offset(size.width * 0.85f, size.height * 0.12f),
                    radius = size.width * 0.55f
                ),
                radius = size.width * 0.55f,
                center = Offset(size.width * 0.85f, size.height * 0.12f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(vmColors.accentTeal.copy(alpha = 0.18f), Color.Transparent),
                    center = Offset(size.width * 0.12f, size.height * 0.92f),
                    radius = size.width * 0.42f
                ),
                radius = size.width * 0.42f,
                center = Offset(size.width * 0.12f, size.height * 0.92f)
            )
        }

        Column(modifier = Modifier.padding(VmSpacing.lg)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(VmRadius.pill))
                        .background(Color.White.copy(alpha = 0.15f))
                        .border(1.dp, Color.White.copy(alpha = 0.24f), RoundedCornerShape(VmRadius.pill))
                        .padding(horizontal = VmSpacing.sm, vertical = 5.dp)
                ) {
                    Text(
                        text = tr("استوديو إبداعي", "PRO STUDIO"),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                Box(
                    modifier = Modifier
                        .size(VmSizes.iconContainerMd)
                        .clip(RoundedCornerShape(VmRadius.sm))
                        .background(Color.White.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = VmIcons.Studio,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(VmSizes.iconLg)
                    )
                }
            }

            Spacer(modifier = Modifier.height(VmSpacing.md))
            Text(
                text = tr("مشروع جديد", "New project"),
                style = MaterialTheme.typography.headlineLarge,
                color = Color.White
            )
            Spacer(modifier = Modifier.height(VmSpacing.xxs))
            Text(
                text = tr(
                    "مسارات متعددة، تعليق صوتي، ترجمات مؤقتة، PIP، تجميد إطار وتصدير حتى 4K.",
                    "Multi-track timeline, voiceover, timed captions, PIP, freeze frame & up to 4K export."
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.90f)
            )

            Spacer(modifier = Modifier.height(VmSpacing.md))
            Button(
                onClick = onClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White,
                    contentColor = vmColors.heroButtonText
                ),
                shape = RoundedCornerShape(VmRadius.md),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(VmSizes.buttonHeight)
                    .testTag("start_editing_button")
            ) {
                Icon(
                    imageVector = VmIcons.Play,
                    contentDescription = null,
                    modifier = Modifier.size(VmSizes.iconMd)
                )
                Spacer(modifier = Modifier.width(VmSpacing.xs))
                Text(
                    text = tr("ابدأ التحرير الآن", "Start editing"),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

@Composable
private fun ToolGrid(
    items: List<HomeToolItem>,
    columns: Int,
    isArabic: Boolean,
    onOpenTool: (ToolKind) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(VmSpacing.sm)) {
        items.chunked(columns).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(VmSpacing.sm)
            ) {
                rowItems.forEach { item ->
                    ToolCard(
                        item = item,
                        isArabic = isArabic,
                        onClick = { onOpenTool(item.kind) },
                        modifier = Modifier.weight(1f)
                    )
                }
                repeat(columns - rowItems.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun ToolCard(
    item: HomeToolItem,
    isArabic: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    VmCard(
        modifier = modifier
            .height(126.dp)
            .testTag("tool_${item.kind.routeKey}"),
        padding = PaddingValues(VmSpacing.sm),
        borderColor = item.accent.copy(alpha = 0.22f),
        onClick = onClick
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(VmSizes.iconContainerSm)
                        .clip(RoundedCornerShape(VmRadius.sm))
                        .background(item.accent.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = null,
                        tint = item.accent,
                        modifier = Modifier.size(VmSizes.iconMd)
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                if (item.wave) {
                    Box(modifier = Modifier.width(42.dp)) {
                        VmAudioWaveform(color = item.accent, height = 18.dp)
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        repeat(3) { idx ->
                            Box(
                                modifier = Modifier
                                    .size(width = 9.dp, height = 15.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(item.accent.copy(alpha = 0.16f + idx * 0.16f))
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = item.kind.localizedTitle(isArabic),
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = item.kind.localizedDescription(isArabic),
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun RecentProjectCard(
    project: MediaProject,
    onOpen: () -> Unit,
    onShare: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val accent = if (project.isAudio) VideoMixTheme.colors.accentTeal else MaterialTheme.colorScheme.primary

    VmCard(
        padding = PaddingValues(start = VmSpacing.sm, end = VmSpacing.xxs, top = VmSpacing.xs, bottom = VmSpacing.xs),
        onClick = onOpen
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(VmSizes.iconContainerMd)
                    .clip(RoundedCornerShape(VmRadius.sm))
                    .background(accent.copy(alpha = 0.13f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (project.isAudio) VmIcons.AudioWave else VmIcons.Play,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(VmSizes.iconLg)
                )
            }
            Spacer(modifier = Modifier.width(VmSpacing.sm))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = project.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(3.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs)
                ) {
                    if (project.isAvailable) {
                        VmBadge(
                            text = if (project.isAudio) tr("صوت", "Audio") else tr("فيديو", "Video"),
                            containerColor = accent.copy(alpha = 0.12f),
                            contentColor = accent
                        )
                        Text(
                            text = buildString {
                                append(formatDuration(project.durationMs))
                                if (project.sizeBytes > 0L) {
                                    append(" · ")
                                    append(readableSize(project.sizeBytes))
                                }
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else {
                        Text(
                            text = tr("الملف غير موجود", "File not found"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(
                        imageVector = VmIcons.More,
                        contentDescription = tr("خيارات", "Options"),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false }
                ) {
                    if (project.isAvailable) {
                        DropdownMenuItem(
                            text = { Text(tr("مشاركة", "Share")) },
                            leadingIcon = { Icon(VmIcons.Share, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onShare()
                            }
                        )
                    }
                    DropdownMenuItem(
                        text = { Text(tr("إعادة تسمية", "Rename")) },
                        leadingIcon = { Icon(VmIcons.Edit, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onRename()
                        }
                    )
                    DropdownMenuItem(
                        text = {
                            Text(
                                tr("حذف", "Remove"),
                                color = MaterialTheme.colorScheme.error
                            )
                        },
                        leadingIcon = {
                            Icon(
                                VmIcons.Delete,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onDelete()
                        }
                    )
                }
            }
            Icon(
                imageVector = VmIcons.ChevronEnd,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(end = VmSpacing.xs)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun PreferencesSheetContent(
    settings: AppSettings,
    onChangeLanguage: (String) -> Unit,
    onChangeTheme: (AppThemePreference) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = tr("التخصيص والإعدادات", "Customize & Settings"),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(VmSpacing.xxs))
        Text(
            text = tr("خصص لغة التطبيق ومظهره كما يناسبك.", "Choose your preferred language and studio theme."),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(VmSpacing.lg))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = VmIcons.Language,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(VmSizes.iconMd)
            )
            Spacer(modifier = Modifier.width(VmSpacing.xs))
            Text(
                text = tr("لغة التطبيق", "App language"),
                style = MaterialTheme.typography.titleMedium
            )
        }
        Spacer(modifier = Modifier.height(VmSpacing.xs))
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            SegmentedButton(
                selected = settings.language == "ar",
                onClick = { onChangeLanguage("ar") },
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                modifier = Modifier.testTag("lang_ar_button")
            ) {
                Text("العربية")
            }
            SegmentedButton(
                selected = settings.language == "en",
                onClick = { onChangeLanguage("en") },
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                modifier = Modifier.testTag("lang_en_button")
            ) {
                Text("English")
            }
        }

        Spacer(modifier = Modifier.height(VmSpacing.lg))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = VmIcons.ThemeDark,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(VmSizes.iconMd)
            )
            Spacer(modifier = Modifier.width(VmSpacing.xs))
            Text(
                text = tr("المظهر", "Appearance"),
                style = MaterialTheme.typography.titleMedium
            )
        }
        Spacer(modifier = Modifier.height(VmSpacing.xs))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(VmSpacing.xs),
            verticalArrangement = Arrangement.spacedBy(VmSpacing.xs)
        ) {
            listOf(
                Triple(AppThemePreference.SYSTEM, VmIcons.ThemeSystem, tr("حسب النظام", "System")),
                Triple(AppThemePreference.LIGHT, VmIcons.ThemeLight, tr("فاتح", "Light")),
                Triple(AppThemePreference.DARK, VmIcons.ThemeDark, tr("داكن", "Dark"))
            ).forEach { (pref, icon, label) ->
                val selected = settings.themePreference == pref
                VmChip(
                    label = label,
                    selected = selected,
                    icon = if (selected) VmIcons.Check else icon,
                    onClick = { onChangeTheme(pref) }
                )
            }
        }
        Spacer(modifier = Modifier.height(VmSpacing.xs))
        Text(
            text = when (settings.themePreference) {
                AppThemePreference.SYSTEM -> tr("يتغير المظهر تلقائيًا مع إعدادات جهازك.", "Appearance follows your device settings.")
                AppThemePreference.LIGHT -> tr("المظهر الفاتح مفعل دائمًا.", "Light appearance is always enabled.")
                AppThemePreference.DARK -> tr("المظهر الداكن مفعل دائمًا.", "Dark appearance is always enabled.")
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(VmSpacing.md))
        VmStatusBanner(
            tone = VmStatusTone.Success,
            icon = VmIcons.Privacy,
            title = tr("خصوصيتك أولًا", "Privacy first"),
            text = tr(
                "تعالج VideoMix ملفاتك محليًا على جهازك. لا تُرفع مقاطعك إلى خادم، ولا يستبدل التطبيق الملفات الأصلية.",
                "VideoMix processes media locally on your device. Clips are never uploaded and originals stay intact."
            )
        )
    }
}
