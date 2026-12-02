package com.example.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TextFormat
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.local.NoteEntryEntity
import com.example.data.model.NoteType
import com.example.data.model.RichTextCodec
import com.example.data.model.RichTextVisualTransformation
import com.example.ui.components.AttachmentOptionsSheet
import com.example.ui.components.CompactActionPill
import com.example.ui.components.FormatUtils
import com.example.ui.components.FullScreenImageViewer
import com.example.ui.components.FullScreenNoteReaderDialog
import com.example.ui.components.FullScreenRichEditorDialog
import com.example.ui.components.FullScreenVideoPlayer
import com.example.ui.components.InlineAudioPlayerCard
import com.example.ui.components.RichFormattingToolbar
import com.example.ui.components.VoiceRecorderBar
import com.example.ui.theme.LocalMaatanColors
import com.example.ui.viewmodel.ChatDetailViewModel
import kotlinx.coroutines.launch
import java.io.File

private enum class PendingCameraAction { NONE, PHOTO, VIDEO }

@Composable
fun ChatDetailScreen(
    conversationId: String,
    viewModel: ChatDetailViewModel,
    onBack: () -> Unit,
    onExportConversation: (String, String) -> Unit
) {
    LaunchedEffect(conversationId) {
        viewModel.loadConversation(conversationId)
    }

    val context = LocalContext.current
    val ext = LocalMaatanColors.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val conversation by viewModel.conversation.collectAsStateWithLifecycle()
    val notes by viewModel.notes.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val editorValue by viewModel.editorValue.collectAsStateWithLifecycle()
    val editorSpans by viewModel.editorSpans.collectAsStateWithLifecycle()
    val activeFormat by viewModel.activeFormat.collectAsStateWithLifecycle()
    val editingNoteId by viewModel.editingNoteId.collectAsStateWithLifecycle()
    val isMediaBusy by viewModel.isMediaBusy.collectAsStateWithLifecycle()
    val errorMessage by viewModel.errorMessage.collectAsStateWithLifecycle()
    val voiceState by viewModel.voiceState.collectAsStateWithLifecycle()

    var showSearch by remember { mutableStateOf(false) }
    var showFormatBar by remember { mutableStateOf(false) }
    var showAttachmentSheet by remember { mutableStateOf(false) }
    var showFullEditor by remember { mutableStateOf(false) }
    var readerNote by remember { mutableStateOf<NoteEntryEntity?>(null) }
    var viewingImageFile by remember { mutableStateOf<File?>(null) }
    var viewingVideoFile by remember { mutableStateOf<File?>(null) }
    var pendingCameraAction by remember { mutableStateOf(PendingCameraAction.NONE) }

    val listState = rememberLazyListState()

    LaunchedEffect(notes.size) {
        if (notes.isNotEmpty() && searchQuery.isEmpty()) {
            listState.animateScrollToItem(notes.lastIndex)
        }
    }

    LaunchedEffect(errorMessage) {
        errorMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearError()
        }
    }

    // SAF OpenDocument launchers (zero storage permission, supports all formats & sizes)
    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { viewModel.importMedia(it, NoteType.IMAGE) }
    }

    val videoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { viewModel.importMedia(it, NoteType.VIDEO) }
    }

    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { viewModel.importMedia(it, NoteType.AUDIO) }
    }

    // Camera capture launchers
    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        viewModel.onCaptureCompleted(success)
    }

    val captureVideoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CaptureVideo()
    ) { success ->
        viewModel.onCaptureCompleted(success)
    }

    // Runtime permission launchers
    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val camOk = grants[Manifest.permission.CAMERA] == true
        val micOk = grants[Manifest.permission.RECORD_AUDIO] == true
        when (pendingCameraAction) {
            PendingCameraAction.PHOTO -> {
                if (camOk) {
                    val uri = viewModel.preparePhotoCapture()
                    takePictureLauncher.launch(uri)
                } else {
                    scope.launch { snackbarHostState.showSnackbar("يلزم إذن الكاميرا للالتقاط") }
                }
            }
            PendingCameraAction.VIDEO -> {
                if (camOk && micOk) {
                    val uri = viewModel.prepareVideoCapture()
                    captureVideoLauncher.launch(uri)
                } else {
                    scope.launch { snackbarHostState.showSnackbar("يلزم إذن الكاميرا والميكروفون للتصوير") }
                }
            }
            PendingCameraAction.NONE -> Unit
        }
        pendingCameraAction = PendingCameraAction.NONE
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.startVoiceRecording()
        } else {
            scope.launch { snackbarHostState.showSnackbar("يلزم إذن الميكروفون للتسجيل") }
        }
    }

    fun triggerPhotoCapture() {
        val hasCam = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        if (hasCam) {
            val uri = viewModel.preparePhotoCapture()
            takePictureLauncher.launch(uri)
        } else {
            pendingCameraAction = PendingCameraAction.PHOTO
            cameraPermissionLauncher.launch(arrayOf(Manifest.permission.CAMERA))
        }
    }

    fun triggerVideoCapture() {
        val hasCam = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        val hasMic = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (hasCam && hasMic) {
            val uri = viewModel.prepareVideoCapture()
            captureVideoLauncher.launch(uri)
        } else {
            pendingCameraAction = PendingCameraAction.VIDEO
            cameraPermissionLauncher.launch(
                arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
            )
        }
    }

    fun triggerVoiceRecord() {
        val hasMic = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (hasMic) {
            viewModel.startVoiceRecording()
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    fun copyToClipboard(text: String) {
        val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cb.setPrimaryClip(ClipData.newPlainText("المعطن", text))
        scope.launch { snackbarHostState.showSnackbar("تم النسخ") }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, ext.subtleDivider)
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("chat_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "رجوع",
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = conversation?.title ?: "محادثة",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${notes.size}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        CompactActionPill(
                            icon = Icons.Rounded.Search,
                            label = "بحث",
                            selected = showSearch,
                            onClick = {
                                showSearch = !showSearch
                                if (!showSearch) viewModel.onSearchQueryChange("")
                            },
                            testTag = "chat_search_toggle_button"
                        )

                        CompactActionPill(
                            icon = Icons.Rounded.FileUpload,
                            label = "تصدير",
                            onClick = {
                                onExportConversation(
                                    conversationId,
                                    conversation?.title ?: "مذكرة"
                                )
                            },
                            testTag = "chat_export_button"
                        )
                    }

                    AnimatedVisibility(visible = showSearch) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = viewModel::onSearchQueryChange,
                            singleLine = true,
                            placeholder = { Text("بحث...") },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { viewModel.onSearchQueryChange("") }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "مسح", modifier = Modifier.size(18.dp))
                                    }
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                .testTag("chat_search_input")
                        )
                    }

                    if (isMediaBusy) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxSize()
            ) {
                if (notes.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = if (searchQuery.isBlank()) "دوّن أول فكرة أو أرفق وسائط" else "لا توجد نتائج",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "يدعم النصوص الطويلة جداً والصور والفيديو والصوتيات بأي حجم",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        itemsIndexed(notes, key = { _, item -> item.id }) { index, note ->
                            val prevDate = notes.getOrNull(index - 1)?.let { FormatUtils.formatDate(it.createdAt) }
                            val curDate = FormatUtils.formatDate(note.createdAt)
                            if (prevDate != curDate) {
                                DateDividerChip(dateText = curDate)
                            }
                            NoteBubbleItem(
                                note = note,
                                getMediaFile = viewModel::getMediaFile,
                                onExpandReader = { readerNote = note },
                                onOpenImage = { file -> viewingImageFile = file },
                                onOpenVideo = { file -> viewingVideoFile = file },
                                onCopy = { copyToClipboard(note.text) },
                                onEdit = { viewModel.startEditingNote(note) },
                                onDelete = { viewModel.deleteNote(note) }
                            )
                        }
                    }
                }

                // Bottom Composer & Toolbar Area
                Surface(
                    color = ext.toolbarSurface,
                    border = BorderStroke(1.dp, ext.subtleDivider),
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        AnimatedVisibility(visible = editingNoteId != null) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f))
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "تعديل",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                IconButton(
                                    onClick = viewModel::cancelEditing,
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = "إلغاء", modifier = Modifier.size(18.dp))
                                }
                            }
                        }

                        AnimatedVisibility(visible = showFormatBar && !voiceState.isRecording) {
                            RichFormattingToolbar(
                                activeFormat = activeFormat,
                                onApplyTextColor = viewModel::applyTextColor,
                                onApplyHighlightColor = viewModel::applyHighlightColor,
                                onApplyFontSize = viewModel::applyFontSize,
                                onToggleBold = viewModel::toggleBold,
                                onToggleItalic = viewModel::toggleItalic,
                                onToggleUnderline = viewModel::toggleUnderline,
                                onResetFormat = viewModel::resetActiveFormat,
                                onExpandEditor = { showFullEditor = true }
                            )
                        }

                        if (voiceState.isRecording) {
                            VoiceRecorderBar(
                                voiceState = voiceState,
                                onTogglePause = viewModel::togglePauseVoiceRecording,
                                onCancel = viewModel::cancelVoiceRecording,
                                onSend = viewModel::stopAndSendVoiceRecording
                            )
                        } else {
                            val visualTransformation = remember(editorSpans) {
                                RichTextVisualTransformation(editorSpans)
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                IconButton(
                                    onClick = { showAttachmentSheet = true },
                                    modifier = Modifier
                                        .size(44.dp)
                                        .testTag("open_attachments_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AddCircleOutline,
                                        contentDescription = "إرفاق",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }

                                IconButton(
                                    onClick = { showFormatBar = !showFormatBar },
                                    modifier = Modifier
                                        .size(44.dp)
                                        .testTag("toggle_format_bar_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.TextFormat,
                                        contentDescription = "تنسيق",
                                        tint = if (showFormatBar || !activeFormat.isDefault()) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.size(22.dp)
                                    )
                                }

                                Surface(
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(20.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, ext.bubbleBorder)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 44.dp, max = 140.dp)
                                            .verticalScroll(rememberScrollState())
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        contentAlignment = Alignment.CenterStart
                                    ) {
                                        if (editorValue.text.isEmpty()) {
                                            Text(
                                                text = "اكتب...",
                                                style = MaterialTheme.typography.bodyLarge,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        BasicTextField(
                                            value = editorValue,
                                            onValueChange = viewModel::onEditorValueChange,
                                            textStyle = MaterialTheme.typography.bodyLarge.copy(
                                                color = MaterialTheme.colorScheme.onSurface
                                            ),
                                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                            visualTransformation = visualTransformation,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("chat_message_input")
                                        )
                                    }
                                }

                                if (editorValue.text.isBlank()) {
                                    FilledIconButton(
                                        onClick = ::triggerVoiceRecord,
                                        colors = IconButtonDefaults.filledIconButtonColors(
                                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                        ),
                                        modifier = Modifier
                                            .size(44.dp)
                                            .testTag("start_voice_record_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Mic,
                                            contentDescription = "تسجيل",
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                } else {
                                    FilledIconButton(
                                        onClick = viewModel::sendCurrentText,
                                        colors = IconButtonDefaults.filledIconButtonColors(
                                            containerColor = MaterialTheme.colorScheme.primary,
                                            contentColor = MaterialTheme.colorScheme.onPrimary
                                        ),
                                        modifier = Modifier
                                            .size(44.dp)
                                            .testTag("send_text_note_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.Send,
                                            contentDescription = "إرسال",
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAttachmentSheet) {
        AttachmentOptionsSheet(
            onPickImage = { imagePickerLauncher.launch(arrayOf("image/*")) },
            onPickVideo = { videoPickerLauncher.launch(arrayOf("video/*")) },
            onPickAudio = { audioPickerLauncher.launch(arrayOf("audio/*")) },
            onCapturePhoto = ::triggerPhotoCapture,
            onCaptureVideo = ::triggerVideoCapture,
            onDismiss = { showAttachmentSheet = false }
        )
    }

    if (showFullEditor) {
        FullScreenRichEditorDialog(
            value = editorValue,
            spans = editorSpans,
            activeFormat = activeFormat,
            isEditing = editingNoteId != null,
            onValueChange = viewModel::onEditorValueChange,
            onApplyTextColor = viewModel::applyTextColor,
            onApplyHighlightColor = viewModel::applyHighlightColor,
            onApplyFontSize = viewModel::applyFontSize,
            onToggleBold = viewModel::toggleBold,
            onToggleItalic = viewModel::toggleItalic,
            onToggleUnderline = viewModel::toggleUnderline,
            onResetFormat = viewModel::resetActiveFormat,
            onSend = viewModel::sendCurrentText,
            onDismiss = { showFullEditor = false }
        )
    }

    readerNote?.let { target ->
        val spans = remember(target.spansJson) { RichTextCodec.decodeSpans(target.spansJson) }
        FullScreenNoteReaderDialog(
            text = target.text,
            spans = spans,
            onCopy = { copyToClipboard(target.text) },
            onEdit = { viewModel.startEditingNote(target) },
            onDismiss = { readerNote = null }
        )
    }

    viewingImageFile?.let { file ->
        FullScreenImageViewer(
            imageFile = file,
            onDismiss = { viewingImageFile = null }
        )
    }

    viewingVideoFile?.let { file ->
        FullScreenVideoPlayer(
            videoFile = file,
            onDismiss = { viewingVideoFile = null }
        )
    }
}

@Composable
private fun DateDividerChip(dateText: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            Text(
                text = dateText,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun NoteBubbleItem(
    note: NoteEntryEntity,
    getMediaFile: (String?) -> File?,
    onExpandReader: () -> Unit,
    onOpenImage: (File) -> Unit,
    onOpenVideo: (File) -> Unit,
    onCopy: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val ext = LocalMaatanColors.current
    val noteType = NoteType.fromString(note.type)
    val defaultTextColor = MaterialTheme.colorScheme.onSurface
    val spans = remember(note.spansJson) { RichTextCodec.decodeSpans(note.spansJson) }
    val annotated = remember(note.text, spans, defaultTextColor) {
        RichTextCodec.buildAnnotatedString(note.text, spans, defaultTextColor)
    }
    var menuExpanded by remember { mutableStateOf(false) }

    val isLongText = note.text.length > 650 || note.text.count { it == '\n' } > 12

    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.CenterStart
    ) {
        Surface(
            shape = RoundedCornerShape(topStart = 6.dp, topEnd = 18.dp, bottomStart = 18.dp, bottomEnd = 18.dp),
            color = ext.bubbleSurface,
            border = BorderStroke(1.dp, ext.bubbleBorder),
            modifier = Modifier
                .widthIn(min = 120.dp, max = 560.dp)
                .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 18.dp, bottomStart = 18.dp, bottomEnd = 18.dp))
                .combinedClickable(
                    onClick = {
                        when (noteType) {
                            NoteType.IMAGE -> getMediaFile(note.mediaFileName)?.let(onOpenImage)
                            NoteType.VIDEO -> getMediaFile(note.mediaFileName)?.let(onOpenVideo)
                            NoteType.TEXT -> if (isLongText) onExpandReader() else menuExpanded = true
                            NoteType.AUDIO -> Unit
                        }
                    },
                    onLongClick = { menuExpanded = true }
                )
                .testTag("note_bubble_${note.id}")
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                when (noteType) {
                    NoteType.IMAGE -> {
                        val file = getMediaFile(note.mediaFileName)
                        if (file != null) {
                            AsyncImage(
                                model = file,
                                contentDescription = "صورة",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 160.dp, max = 300.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onOpenImage(file) }
                            )
                        }
                        if (note.fileSizeBytes > 0L) {
                            Text(
                                text = FormatUtils.formatFileSize(note.fileSizeBytes),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    NoteType.VIDEO -> {
                        val videoFile = getMediaFile(note.mediaFileName)
                        val thumbFile = getMediaFile(note.thumbnailFileName)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.Black.copy(alpha = 0.85f))
                                .clickable(enabled = videoFile != null) {
                                    videoFile?.let(onOpenVideo)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (thumbFile != null) {
                                AsyncImage(
                                    model = thumbFile,
                                    contentDescription = "فيديو",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Videocam,
                                    contentDescription = null,
                                    tint = Color.White.copy(alpha = 0.45f),
                                    modifier = Modifier.size(48.dp)
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.65f))
                                    .border(1.dp, Color.White.copy(alpha = 0.7f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = "تشغيل",
                                    tint = Color.White,
                                    modifier = Modifier.size(30.dp)
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color.Black.copy(alpha = 0.7f),
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(8.dp)
                            ) {
                                Text(
                                    text = "${FormatUtils.formatDuration(note.durationMs)} • ${FormatUtils.formatFileSize(note.fileSizeBytes)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    NoteType.AUDIO -> {
                        val audioFile = getMediaFile(note.mediaFileName)
                        InlineAudioPlayerCard(
                            audioFile = audioFile,
                            durationHintMs = note.durationMs,
                            fileSizeBytes = note.fileSizeBytes
                        )
                    }

                    NoteType.TEXT -> Unit
                }

                if (note.text.isNotEmpty()) {
                    Text(
                        text = annotated,
                        style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 26.sp),
                        maxLines = if (isLongText) 12 else Int.MAX_VALUE,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isLongText) {
                        CompactActionPill(
                            icon = Icons.Rounded.OpenInFull,
                            label = "توسيع",
                            onClick = onExpandReader,
                            testTag = "expand_note_reader_${note.id}"
                        )
                    } else {
                        Spacer(modifier = Modifier.width(1.dp))
                    }

                    Text(
                        text = FormatUtils.formatTime(note.createdAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false }
            ) {
                if (noteType == NoteType.TEXT) {
                    DropdownMenuItem(
                        text = { Text("توسيع") },
                        leadingIcon = { Icon(Icons.Rounded.OpenInFull, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        onClick = {
                            menuExpanded = false
                            onExpandReader()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("نسخ") },
                        leadingIcon = { Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        onClick = {
                            menuExpanded = false
                            onCopy()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("تعديل") },
                        leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        onClick = {
                            menuExpanded = false
                            onEdit()
                        }
                    )
                }
                DropdownMenuItem(
                    text = { Text("حذف", color = MaterialTheme.colorScheme.error) },
                    leadingIcon = {
                        Icon(
                            Icons.Rounded.Delete,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onDelete()
                    }
                )
            }
        }
    }
}
