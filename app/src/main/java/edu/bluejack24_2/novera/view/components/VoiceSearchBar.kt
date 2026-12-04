package edu.bluejack24_2.novera.view.components

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import edu.bluejack24_2.novera.service.SpeechToTextService
import edu.bluejack24_2.novera.utils.AudioRecordingManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File

enum class VoiceSearchState {
    IDLE,
    REQUESTING_PERMISSION,
    RECORDING,
    PROCESSING,
    ERROR
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoiceSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onSearch: (String) -> Unit,
    placeholder: String = "Search novels...",
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    
    var voiceSearchState by remember { mutableStateOf(VoiceSearchState.IDLE) }
    var errorMessage by remember { mutableStateOf("") }
    
    val audioRecordingManager = remember { AudioRecordingManager(context) }
    val speechToTextService = remember { SpeechToTextService() }
    
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            startVoiceRecording(
                audioRecordingManager = audioRecordingManager,
                onStateChange = { voiceSearchState = it },
                onError = { errorMessage = it }
            )
        } else {
            voiceSearchState = VoiceSearchState.ERROR
            errorMessage = "Microphone permission is required for voice search"
        }
    }

    Column(modifier = modifier) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = { Text(placeholder) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = "Search"
                )
            },
            trailingIcon = {
                Row {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Clear"
                            )
                        }
                    }
                    
                    VoiceSearchButton(
                        state = voiceSearchState,
                        onClick = {
                            when (voiceSearchState) {
                                VoiceSearchState.IDLE -> {
                                    if (audioRecordingManager.hasAudioPermission()) {
                                        startVoiceRecording(
                                            audioRecordingManager = audioRecordingManager,
                                            onStateChange = { voiceSearchState = it },
                                            onError = { errorMessage = it }
                                        )
                                    } else {
                                        permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                }
                                VoiceSearchState.RECORDING -> {
                                    stopVoiceRecording(
                                        audioRecordingManager = audioRecordingManager,
                                        speechToTextService = speechToTextService,
                                        onStateChange = { voiceSearchState = it },
                                        onResult = { transcription ->
                                            onQueryChange(transcription)
                                        },
                                        onError = { errorMessage = it },
                                        scope = scope
                                    )
                                }
                                VoiceSearchState.PROCESSING -> {
                                    audioRecordingManager.cancelRecording()
                                    voiceSearchState = VoiceSearchState.IDLE
                                }
                                VoiceSearchState.ERROR -> {
                                    voiceSearchState = VoiceSearchState.IDLE
                                    errorMessage = ""
                                }
                                else -> { }
                            }
                        }
                    )
                }
            },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            singleLine = true
        )
        
        if (voiceSearchState == VoiceSearchState.ERROR && errorMessage.isNotEmpty()) {
            Text(
                text = errorMessage,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(start = 16.dp, top = 4.dp)
            )
        }
        
        if (voiceSearchState == VoiceSearchState.RECORDING) {
            RecordingIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
            )
        }
    }
}

@Composable
private fun VoiceSearchButton(
    state: VoiceSearchState,
    onClick: () -> Unit
) {
    IconButton(onClick = onClick) {
        when (state) {
            VoiceSearchState.IDLE -> {
                Icon(
                    imageVector = Icons.Default.Mic,
                    contentDescription = "Voice Search",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            VoiceSearchState.RECORDING -> {
                Icon(
                    imageVector = Icons.Default.Mic,
                    contentDescription = "Stop Recording",
                    tint = Color.Red
                )
            }
            VoiceSearchState.PROCESSING -> {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp
                )
            }
            VoiceSearchState.ERROR -> {
                Icon(
                    imageVector = Icons.Default.Mic,
                    contentDescription = "Retry Voice Search",
                    tint = MaterialTheme.colorScheme.error
                )
            }
            else -> {
                Icon(
                    imageVector = Icons.Default.Mic,
                    contentDescription = "Voice Search"
                )
            }
        }
    }
}

@Composable
private fun RecordingIndicator(modifier: Modifier = Modifier) {
    var alpha by remember { mutableStateOf(1f) }
    
    LaunchedEffect(Unit) {
        while (true) {
            alpha = if (alpha == 1f) 0.3f else 1f
            delay(500)
        }
    }
    
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .background(
                    Color.Red.copy(alpha = alpha),
                    shape = RoundedCornerShape(4.dp)
                )
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = "Recording... Tap microphone to stop",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

private fun startVoiceRecording(
    audioRecordingManager: AudioRecordingManager,
    onStateChange: (VoiceSearchState) -> Unit,
    onError: (String) -> Unit
) {
    val file = audioRecordingManager.startRecording()
    if (file != null) {
        onStateChange(VoiceSearchState.RECORDING)
    } else {
        onStateChange(VoiceSearchState.ERROR)
        onError("Failed to start recording")
    }
}

private fun stopVoiceRecording(
    audioRecordingManager: AudioRecordingManager,
    speechToTextService: SpeechToTextService,
    onStateChange: (VoiceSearchState) -> Unit,
    onResult: (String) -> Unit,
    onError: (String) -> Unit,
    scope: kotlinx.coroutines.CoroutineScope
) {
    val audioFile = audioRecordingManager.stopRecording()
    if (audioFile != null) {
        onStateChange(VoiceSearchState.PROCESSING)
        
        scope.launch {
            speechToTextService.transcribeAudio(audioFile)
                .onSuccess { transcription ->
                    if (transcription.isNotBlank()) {
                        onResult(transcription)
                        onStateChange(VoiceSearchState.IDLE)
                    } else {
                        onStateChange(VoiceSearchState.ERROR)
                        onError("No speech detected")
                    }
                }
                .onFailure { exception ->
                    onStateChange(VoiceSearchState.ERROR)
                    onError("Transcription failed: ${exception.message}")
                }
                
            audioFile.delete()
        }
    } else {
        onStateChange(VoiceSearchState.ERROR)
        onError("Failed to stop recording")
    }
}