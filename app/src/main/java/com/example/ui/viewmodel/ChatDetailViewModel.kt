package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.compose.ui.text.input.TextFieldValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.ConversationEntity
import com.example.data.local.NoteEntryEntity
import com.example.data.media.VoiceRecorderManager
import com.example.data.model.ActiveTextFormat
import com.example.data.model.NoteType
import com.example.data.model.RichTextCodec
import com.example.data.model.RichTextSpan
import com.example.data.repository.VaultRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File

data class VoiceRecordingUiState(
    val isRecording: Boolean = false,
    val isPaused: Boolean = false,
    val elapsedMs: Long = 0L,
    val amplitudes: List<Float> = emptyList()
)

@OptIn(ExperimentalCoroutinesApi::class)
class ChatDetailViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = VaultRepository.getInstance(application)
    private val voiceRecorder = VoiceRecorderManager(application)

    private val _conversationId = MutableStateFlow<String?>(null)
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    val conversation: StateFlow<ConversationEntity?> = _conversationId
        .filterNotNull()
        .flatMapLatest { id -> repository.observeConversation(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val notes: StateFlow<List<NoteEntryEntity>> = _conversationId
        .filterNotNull()
        .flatMapLatest { id ->
            _searchQuery.flatMapLatest { q -> repository.observeNotes(id, q) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _editorValue = MutableStateFlow(TextFieldValue(""))
    val editorValue: StateFlow<TextFieldValue> = _editorValue.asStateFlow()

    private val _editorSpans = MutableStateFlow<List<RichTextSpan>>(emptyList())
    val editorSpans: StateFlow<List<RichTextSpan>> = _editorSpans.asStateFlow()

    private val _activeFormat = MutableStateFlow(ActiveTextFormat())
    val activeFormat: StateFlow<ActiveTextFormat> = _activeFormat.asStateFlow()

    private val _editingNoteId = MutableStateFlow<String?>(null)
    val editingNoteId: StateFlow<String?> = _editingNoteId.asStateFlow()

    private val _isMediaBusy = MutableStateFlow(false)
    val isMediaBusy: StateFlow<Boolean> = _isMediaBusy.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _voiceState = MutableStateFlow(VoiceRecordingUiState())
    val voiceState: StateFlow<VoiceRecordingUiState> = _voiceState.asStateFlow()

    private var pendingCaptureFile: File? = null
    private var pendingCaptureType: NoteType? = null
    private var recordingTickerJob: Job? = null

    fun loadConversation(conversationId: String) {
        if (_conversationId.value != conversationId) {
            _conversationId.value = conversationId
            _searchQuery.value = ""
            cancelEditing()
        }
    }

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
    }

    fun onEditorValueChange(newValue: TextFieldValue) {
        val oldText = _editorValue.value.text
        val newText = newValue.text
        if (oldText != newText) {
            _editorSpans.value = RichTextCodec.updateSpansOnTextChange(
                oldText = oldText,
                newText = newText,
                oldSpans = _editorSpans.value,
                activeFormat = _activeFormat.value
            )
        }
        _editorValue.value = newValue
    }

    fun applyTextColor(colorArgb: Long?) {
        val sel = _editorValue.value.selection
        if (!sel.collapsed) {
            _editorSpans.value = RichTextCodec.applyStyleToRange(
                spans = _editorSpans.value,
                textLength = _editorValue.value.text.length,
                rangeStart = sel.start,
                rangeEnd = sel.end
            ) { it.copy(colorArgb = colorArgb) }
        }
        _activeFormat.value = _activeFormat.value.copy(colorArgb = colorArgb)
    }

    fun applyHighlightColor(highlightArgb: Long?) {
        val sel = _editorValue.value.selection
        if (!sel.collapsed) {
            _editorSpans.value = RichTextCodec.applyStyleToRange(
                spans = _editorSpans.value,
                textLength = _editorValue.value.text.length,
                rangeStart = sel.start,
                rangeEnd = sel.end
            ) { it.copy(highlightArgb = highlightArgb) }
        }
        _activeFormat.value = _activeFormat.value.copy(highlightArgb = highlightArgb)
    }

    fun applyFontSize(fontSizeSp: Float?) {
        val sel = _editorValue.value.selection
        if (!sel.collapsed) {
            _editorSpans.value = RichTextCodec.applyStyleToRange(
                spans = _editorSpans.value,
                textLength = _editorValue.value.text.length,
                rangeStart = sel.start,
                rangeEnd = sel.end
            ) { it.copy(fontSizeSp = fontSizeSp) }
        }
        _activeFormat.value = _activeFormat.value.copy(fontSizeSp = fontSizeSp)
    }

    fun toggleBold() {
        val target = !_activeFormat.value.bold
        val sel = _editorValue.value.selection
        if (!sel.collapsed) {
            _editorSpans.value = RichTextCodec.applyStyleToRange(
                spans = _editorSpans.value,
                textLength = _editorValue.value.text.length,
                rangeStart = sel.start,
                rangeEnd = sel.end
            ) { it.copy(bold = target) }
        }
        _activeFormat.value = _activeFormat.value.copy(bold = target)
    }

    fun toggleItalic() {
        val target = !_activeFormat.value.italic
        val sel = _editorValue.value.selection
        if (!sel.collapsed) {
            _editorSpans.value = RichTextCodec.applyStyleToRange(
                spans = _editorSpans.value,
                textLength = _editorValue.value.text.length,
                rangeStart = sel.start,
                rangeEnd = sel.end
            ) { it.copy(italic = target) }
        }
        _activeFormat.value = _activeFormat.value.copy(italic = target)
    }

    fun toggleUnderline() {
        val target = !_activeFormat.value.underline
        val sel = _editorValue.value.selection
        if (!sel.collapsed) {
            _editorSpans.value = RichTextCodec.applyStyleToRange(
                spans = _editorSpans.value,
                textLength = _editorValue.value.text.length,
                rangeStart = sel.start,
                rangeEnd = sel.end
            ) { it.copy(underline = target) }
        }
        _activeFormat.value = _activeFormat.value.copy(underline = target)
    }

    fun resetActiveFormat() {
        _activeFormat.value = ActiveTextFormat()
    }

    fun sendCurrentText() {
        val convId = _conversationId.value ?: return
        val currentText = _editorValue.value.text
        if (currentText.isBlank()) return
        val currentSpans = _editorSpans.value
        val editId = _editingNoteId.value

        viewModelScope.launch {
            if (editId != null) {
                repository.updateTextNote(editId, currentText, currentSpans)
            } else {
                repository.addTextNote(convId, currentText, currentSpans)
            }
            _editorValue.value = TextFieldValue("")
            _editorSpans.value = emptyList()
            _editingNoteId.value = null
        }
    }

    fun startEditingNote(note: NoteEntryEntity) {
        _editingNoteId.value = note.id
        _editorValue.value = TextFieldValue(note.text)
        _editorSpans.value = RichTextCodec.decodeSpans(note.spansJson)
    }

    fun cancelEditing() {
        _editingNoteId.value = null
        _editorValue.value = TextFieldValue("")
        _editorSpans.value = emptyList()
    }

    fun deleteNote(note: NoteEntryEntity) {
        viewModelScope.launch { repository.deleteNote(note) }
    }

    fun importMedia(uri: Uri, typeOverride: NoteType) {
        val convId = _conversationId.value ?: return
        viewModelScope.launch {
            _isMediaBusy.value = true
            try {
                val imported = repository.importUriMedia(uri, typeOverride)
                repository.addMediaNote(convId, imported)
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "تعذر استيراد الملف"
            } finally {
                _isMediaBusy.value = false
            }
        }
    }

    fun preparePhotoCapture(): Uri {
        val (file, uri) = repository.mediaStorage.createTempCaptureUri("photo", "jpg")
        pendingCaptureFile = file
        pendingCaptureType = NoteType.IMAGE
        return uri
    }

    fun prepareVideoCapture(): Uri {
        val (file, uri) = repository.mediaStorage.createTempCaptureUri("video", "mp4")
        pendingCaptureFile = file
        pendingCaptureType = NoteType.VIDEO
        return uri
    }

    fun onCaptureCompleted(success: Boolean) {
        val file = pendingCaptureFile
        val type = pendingCaptureType
        pendingCaptureFile = null
        pendingCaptureType = null

        if (!success || file == null || type == null || !file.exists() || file.length() == 0L) {
            file?.delete()
            return
        }
        val convId = _conversationId.value ?: return
        val mime = if (type == NoteType.IMAGE) "image/jpeg" else "video/mp4"
        viewModelScope.launch {
            _isMediaBusy.value = true
            try {
                val imported = repository.commitCapturedMedia(file, type, mime)
                repository.addMediaNote(convId, imported)
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "تعذر حفظ الوسائط الملتقطة"
            } finally {
                _isMediaBusy.value = false
            }
        }
    }

    fun startVoiceRecording() {
        try {
            voiceRecorder.startRecording()
            _voiceState.value = VoiceRecordingUiState(
                isRecording = true,
                isPaused = false,
                elapsedMs = 0L,
                amplitudes = emptyList()
            )
            startAmplitudeTicker()
        } catch (e: Exception) {
            _errorMessage.value = e.message ?: "تعذر بدء التسجيل الصوتي"
        }
    }

    fun togglePauseVoiceRecording() {
        if (!_voiceState.value.isRecording) return
        if (_voiceState.value.isPaused) {
            voiceRecorder.resumeRecording()
            _voiceState.value = _voiceState.value.copy(isPaused = false)
        } else {
            voiceRecorder.pauseRecording()
            _voiceState.value = _voiceState.value.copy(isPaused = true)
        }
    }

    fun cancelVoiceRecording() {
        recordingTickerJob?.cancel()
        recordingTickerJob = null
        voiceRecorder.cancelRecording()
        _voiceState.value = VoiceRecordingUiState()
    }

    fun stopAndSendVoiceRecording() {
        recordingTickerJob?.cancel()
        recordingTickerJob = null
        val file = voiceRecorder.stopAndReturnFile()
        _voiceState.value = VoiceRecordingUiState()
        if (file == null) return
        val convId = _conversationId.value ?: run {
            file.delete()
            return
        }
        viewModelScope.launch {
            _isMediaBusy.value = true
            try {
                val imported = repository.commitCapturedMedia(file, NoteType.AUDIO, "audio/mp4")
                repository.addMediaNote(convId, imported)
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "تعذر حفظ التسجيل الصوتي"
            } finally {
                _isMediaBusy.value = false
            }
        }
    }

    private fun startAmplitudeTicker() {
        recordingTickerJob?.cancel()
        recordingTickerJob = viewModelScope.launch {
            while (isActive && _voiceState.value.isRecording) {
                delay(100L)
                val current = _voiceState.value
                if (!current.isPaused) {
                    val amp = voiceRecorder.currentNormalizedAmplitude()
                    val updatedAmps = (current.amplitudes + amp).takeLast(36)
                    _voiceState.value = current.copy(
                        elapsedMs = current.elapsedMs + 100L,
                        amplitudes = updatedAmps
                    )
                }
            }
        }
    }

    fun clearError() {
        _errorMessage.value = null
    }

    fun getMediaFile(fileName: String?): File? = repository.mediaStorage.getMediaFile(fileName)

    override fun onCleared() {
        super.onCleared()
        recordingTickerJob?.cancel()
        voiceRecorder.cancelRecording()
    }
}
