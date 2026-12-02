package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FormatBold
import androidx.compose.material.icons.rounded.FormatColorFill
import androidx.compose.material.icons.rounded.FormatColorText
import androidx.compose.material.icons.rounded.FormatItalic
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.FormatUnderlined
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.VideoFile
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.ActiveTextFormat
import com.example.data.model.RichTextCodec
import com.example.data.model.RichTextSpan
import com.example.data.model.RichTextVisualTransformation
import com.example.ui.theme.LocalMaatanColors
import com.example.ui.viewmodel.VoiceRecordingUiState
import kotlin.math.roundToInt

private enum class FormatSubPanel { NONE, SIZE, TEXT_COLOR, HIGHLIGHT }

val NoteTextColorPalette: List<Long> = listOf(
    0xFFF4F1EA, // Ivory
    0xFF1F1A17, // Ink
    0xFFE2AD47, // Gold
    0xFF32C4A6, // Emerald
    0xFF56B4E9, // Sky
    0xFFE56B6F, // Coral
    0xFFC084FC, // Violet
    0xFFFF9F43, // Amber
    0xFF8CE99A, // Mint
    0xFFFF6B9D  // Rose
)

val NoteHighlightPalette: List<Long> = listOf(
    0x55E2AD47L, // Warm Gold Highlight
    0x5532C4A6L, // Emerald Highlight
    0x5556B4E9L, // Sky Highlight
    0x55E56B6FL, // Coral Highlight
    0x55C084FCL, // Violet Highlight
    0x55FFE066L  // Classic Yellow Marker
)

@Composable
fun RichFormattingToolbar(
    activeFormat: ActiveTextFormat,
    onApplyTextColor: (Long?) -> Unit,
    onApplyHighlightColor: (Long?) -> Unit,
    onApplyFontSize: (Float?) -> Unit,
    onToggleBold: () -> Unit,
    onToggleItalic: () -> Unit,
    onToggleUnderline: () -> Unit,
    onResetFormat: () -> Unit,
    onExpandEditor: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val ext = LocalMaatanColors.current
    var subPanel by remember { mutableStateOf(FormatSubPanel.NONE) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(ext.toolbarSurface)
    ) {
        AnimatedVisibility(visible = subPanel != FormatSubPanel.NONE) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, ext.subtleDivider),
                modifier = Modifier.fillMaxWidth()
            ) {
                when (subPanel) {
                    FormatSubPanel.SIZE -> {
                        val sizeVal = activeFormat.fontSizeSp ?: 16f
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "${sizeVal.roundToInt()}",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Slider(
                                value = sizeVal,
                                onValueChange = { onApplyFontSize(it.roundToInt().toFloat()) },
                                valueRange = 12f..34f,
                                modifier = Modifier.weight(1f)
                            )
                            CompactActionPill(
                                icon = Icons.Rounded.RestartAlt,
                                label = "افتراضي",
                                onClick = { onApplyFontSize(null) },
                                testTag = "reset_font_size_button"
                            )
                        }
                    }

                    FormatSubPanel.TEXT_COLOR -> {
                        ColorSwatchRow(
                            colors = NoteTextColorPalette,
                            selectedColor = activeFormat.colorArgb,
                            onSelect = { onApplyTextColor(it) },
                            onClear = { onApplyTextColor(null) }
                        )
                    }

                    FormatSubPanel.HIGHLIGHT -> {
                        ColorSwatchRow(
                            colors = NoteHighlightPalette,
                            selectedColor = activeFormat.highlightArgb,
                            onSelect = { onApplyHighlightColor(it) },
                            onClear = { onApplyHighlightColor(null) }
                        )
                    }

                    FormatSubPanel.NONE -> Unit
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CompactActionPill(
                icon = Icons.Rounded.FormatSize,
                label = "حجم",
                selected = subPanel == FormatSubPanel.SIZE || activeFormat.fontSizeSp != null,
                onClick = {
                    subPanel = if (subPanel == FormatSubPanel.SIZE) FormatSubPanel.NONE else FormatSubPanel.SIZE
                },
                testTag = "format_size_button"
            )
            CompactActionPill(
                icon = Icons.Rounded.FormatColorText,
                label = "لون",
                selected = subPanel == FormatSubPanel.TEXT_COLOR || activeFormat.colorArgb != null,
                accentColor = activeFormat.colorArgb?.let { Color(it) } ?: MaterialTheme.colorScheme.primary,
                onClick = {
                    subPanel = if (subPanel == FormatSubPanel.TEXT_COLOR) FormatSubPanel.NONE else FormatSubPanel.TEXT_COLOR
                },
                testTag = "format_color_button"
            )
            CompactActionPill(
                icon = Icons.Rounded.FormatColorFill,
                label = "تظليل",
                selected = subPanel == FormatSubPanel.HIGHLIGHT || activeFormat.highlightArgb != null,
                onClick = {
                    subPanel = if (subPanel == FormatSubPanel.HIGHLIGHT) FormatSubPanel.NONE else FormatSubPanel.HIGHLIGHT
                },
                testTag = "format_highlight_button"
            )
            CompactActionPill(
                icon = Icons.Rounded.FormatBold,
                label = "عريض",
                selected = activeFormat.bold,
                onClick = onToggleBold,
                testTag = "format_bold_button"
            )
            CompactActionPill(
                icon = Icons.Rounded.FormatItalic,
                label = "مائل",
                selected = activeFormat.italic,
                onClick = onToggleItalic,
                testTag = "format_italic_button"
            )
            CompactActionPill(
                icon = Icons.Rounded.FormatUnderlined,
                label = "تسطير",
                selected = activeFormat.underline,
                onClick = onToggleUnderline,
                testTag = "format_underline_button"
            )
            if (onExpandEditor != null) {
                CompactActionPill(
                    icon = Icons.Rounded.OpenInFull,
                    label = "توسيع",
                    onClick = onExpandEditor,
                    testTag = "expand_editor_button"
                )
            }
            if (!activeFormat.isDefault()) {
                CompactActionPill(
                    icon = Icons.Rounded.RestartAlt,
                    label = "مسح",
                    onClick = onResetFormat,
                    testTag = "reset_format_button"
                )
            }
        }
    }
}

@Composable
private fun ColorSwatchRow(
    colors: List<Long>,
    selectedColor: Long?,
    onSelect: (Long) -> Unit,
    onClear: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CompactActionPill(
            icon = Icons.Rounded.Close,
            label = "إزالة",
            selected = selectedColor == null,
            onClick = onClear,
            testTag = "clear_color_swatch"
        )
        colors.forEach { argb ->
            val isSelected = selectedColor == argb
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(Color(argb))
                    .border(
                        width = if (isSelected) 2.5.dp else 1.dp,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                        shape = CircleShape
                    )
                    .clickable { onSelect(argb) }
            )
        }
    }
}

@Composable
fun FullScreenRichEditorDialog(
    value: TextFieldValue,
    spans: List<RichTextSpan>,
    activeFormat: ActiveTextFormat,
    isEditing: Boolean,
    onValueChange: (TextFieldValue) -> Unit,
    onApplyTextColor: (Long?) -> Unit,
    onApplyHighlightColor: (Long?) -> Unit,
    onApplyFontSize: (Float?) -> Unit,
    onToggleBold: () -> Unit,
    onToggleItalic: () -> Unit,
    onToggleUnderline: () -> Unit,
    onResetFormat: () -> Unit,
    onSend: () -> Unit,
    onDismiss: () -> Unit
) {
    val ext = LocalMaatanColors.current
    val visualTransformation = remember(spans) { RichTextVisualTransformation(spans) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CompactActionPill(
                        icon = Icons.Rounded.Close,
                        label = "إغلاق",
                        onClick = onDismiss,
                        testTag = "close_fullscreen_editor"
                    )
                    Text(
                        text = "${value.text.length}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    CompactActionPill(
                        icon = Icons.AutoMirrored.Rounded.Send,
                        label = if (isEditing) "حفظ" else "إرسال",
                        selected = value.text.isNotBlank(),
                        onClick = {
                            if (value.text.isNotBlank()) {
                                onSend()
                                onDismiss()
                            }
                        },
                        testTag = "send_fullscreen_editor"
                    )
                }

                RichFormattingToolbar(
                    activeFormat = activeFormat,
                    onApplyTextColor = onApplyTextColor,
                    onApplyHighlightColor = onApplyHighlightColor,
                    onApplyFontSize = onApplyFontSize,
                    onToggleBold = onToggleBold,
                    onToggleItalic = onToggleItalic,
                    onToggleUnderline = onToggleUnderline,
                    onResetFormat = onResetFormat
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(16.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(ext.bubbleSurface)
                        .border(1.dp, ext.bubbleBorder, RoundedCornerShape(16.dp))
                        .padding(16.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    if (value.text.isEmpty()) {
                        Text(
                            text = "اكتب نصاً طويلاً هنا مع التنسيق الكامل...",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    BasicTextField(
                        value = value,
                        onValueChange = onValueChange,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 16.sp,
                            lineHeight = 28.sp
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        visualTransformation = visualTransformation,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("fullscreen_rich_text_input")
                    )
                }
            }
        }
    }
}

@Composable
fun FullScreenNoteReaderDialog(
    text: String,
    spans: List<RichTextSpan>,
    onCopy: () -> Unit,
    onEdit: () -> Unit,
    onDismiss: () -> Unit
) {
    val defaultColor = MaterialTheme.colorScheme.onSurface
    val annotated = remember(text, spans, defaultColor) {
        RichTextCodec.buildAnnotatedString(text, spans, defaultColor)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CompactActionPill(
                        icon = Icons.Rounded.Close,
                        label = "إغلاق",
                        onClick = onDismiss,
                        testTag = "close_note_reader"
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CompactActionPill(
                            icon = Icons.Rounded.ContentCopy,
                            label = "نسخ",
                            onClick = onCopy,
                            testTag = "copy_note_reader"
                        )
                        CompactActionPill(
                            icon = Icons.Rounded.Edit,
                            label = "تعديل",
                            selected = true,
                            onClick = {
                                onDismiss()
                                onEdit()
                            },
                            testTag = "edit_note_reader"
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = annotated,
                        style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 29.sp),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AttachmentOptionsSheet(
    onPickImage: () -> Unit,
    onPickVideo: () -> Unit,
    onPickAudio: () -> Unit,
    onCapturePhoto: () -> Unit,
    onCaptureVideo: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CompactVerticalButton(
                    icon = Icons.Rounded.Image,
                    label = "صورة",
                    onClick = {
                        onDismiss()
                        onPickImage()
                    },
                    contentColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                    testTag = "attach_image_button"
                )
                CompactVerticalButton(
                    icon = Icons.Rounded.VideoFile,
                    label = "فيديو",
                    onClick = {
                        onDismiss()
                        onPickVideo()
                    },
                    contentColor = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f),
                    testTag = "attach_video_button"
                )
                CompactVerticalButton(
                    icon = Icons.Rounded.AudioFile,
                    label = "صوت",
                    onClick = {
                        onDismiss()
                        onPickAudio()
                    },
                    contentColor = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.weight(1f),
                    testTag = "attach_audio_button"
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CompactVerticalButton(
                    icon = Icons.Rounded.PhotoCamera,
                    label = "كاميرا",
                    onClick = {
                        onDismiss()
                        onCapturePhoto()
                    },
                    modifier = Modifier.weight(1f),
                    testTag = "capture_photo_button"
                )
                CompactVerticalButton(
                    icon = Icons.Rounded.Videocam,
                    label = "تصوير",
                    onClick = {
                        onDismiss()
                        onCaptureVideo()
                    },
                    modifier = Modifier.weight(1f),
                    testTag = "capture_video_button"
                )
            }
        }
    }
}

@Composable
fun VoiceRecorderBar(
    voiceState: VoiceRecordingUiState,
    onTogglePause: () -> Unit,
    onCancel: () -> Unit,
    onSend: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalMaatanColors.current
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 8.dp),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(
                onClick = onCancel,
                modifier = Modifier.testTag("cancel_voice_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Delete,
                    contentDescription = "إلغاء",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(20.dp)
                )
            }

            Icon(
                imageVector = Icons.Rounded.Mic,
                contentDescription = null,
                tint = if (voiceState.isPaused) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error,
                modifier = Modifier.size(18.dp)
            )

            Text(
                text = FormatUtils.formatDuration(voiceState.elapsedMs),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(26.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                val bars = if (voiceState.amplitudes.isEmpty()) List(16) { 0.15f } else voiceState.amplitudes.takeLast(20)
                bars.forEach { amp ->
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .height((6 + amp * 20).dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.85f))
                    )
                }
            }

            CompactActionPill(
                icon = if (voiceState.isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                label = if (voiceState.isPaused) "متابعة" else "إيقاف",
                onClick = onTogglePause,
                testTag = "pause_resume_voice_button"
            )

            FilledIconButton(
                onClick = onSend,
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .size(44.dp)
                    .testTag("send_voice_button")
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
