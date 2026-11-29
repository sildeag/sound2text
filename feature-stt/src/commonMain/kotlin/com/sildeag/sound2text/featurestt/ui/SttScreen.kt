package com.sildeag.sound2text.featurestt.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.sildeag.sound2text.featurestt.state.SttFeatureState
import com.sildeag.sound2text.featurestt.viewmodel.SttFeatureViewModel
import com.sildeag.sound2text.featurestt.viewmodel.SttFeatureViewModel.AudioFileTranscriptItem
import com.sildeag.sound2text.featurestt.viewmodel.SttFeatureViewModel.FileTranscriptionStatus
@Composable
fun SttScreen(
    viewModel: SttFeatureViewModel,
    modifier: Modifier = Modifier
) {
    val state by viewModel.state.collectAsState()
    val hasBatchItems = state.fileItems.isNotEmpty()
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Speech to Text",
            style = MaterialTheme.typography.headlineSmall
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!state.isRecording) {
                Button(
                    onClick = { viewModel.startRecording() },
                    enabled = !state.isProcessing
                ) {
                    Text("Start Recording")
                }
            } else {
                OutlinedButton(
                    onClick = { viewModel.stopRecording() }
                ) {
                    Text("Stop Recording")
                }
            }
            if (state.isProcessing && hasBatchItems) {
                OutlinedButton(
                    onClick = { viewModel.cancelTranscription() }
                ) {
                    Text("Cancel Batch")
                }
            }
            if (state.isRecording) {
                Text(
                    text = "Listening...",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            } else if (state.isProcessing && !hasBatchItems) {
                CircularProgressIndicator(modifier =
                    Modifier.size(20.dp))
                Text(
                    text = "Finalizing...",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
        if (hasBatchItems) {
            BatchProgressSection(state = state)
        }
        state.error?.let { errorMessage ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = errorMessage,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = { viewModel.clearError() }
                    ) {
                        Text("Dismiss")
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        if (hasBatchItems) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                state.fileItems.forEachIndexed { index, item ->
                    FileTranscriptCard(
                        item = item,
                        isCurrent = index == state.currentFileIndex
                    )
                }
            }
        } else {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(
                        text = state.transcript.ifBlank { "Transcript will appear here." },
                            style = MaterialTheme.typography.bodyLarge
                            )
                        }
                }
            }
        }
    }
    @Composable
    fun BatchProgressSection(state: SttFeatureState) {
        val activeFileName =
            state.fileItems.getOrNull(state.currentFileIndex)
                ?.path
                ?.fileBaseName()
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Batch progress: ${state.completedFiles} / ${state.totalFiles} files",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = "${(state.batchProgressFraction *
                                100).toInt()}%",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                LinearProgressIndicator(
                    progress = { state.batchProgressFraction.coerceIn(0f,
                        1f) },
                    modifier = Modifier.fillMaxWidth()
                )
                if (activeFileName != null) {
                    Text(
                        text = "Transcribing: $activeFileName",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
    @Composable
    fun FileTranscriptCard(
        item: AudioFileTranscriptItem,
        isCurrent: Boolean
    ) {
        val containerColor = when {
            item.status == FileTranscriptionStatus.Failed ->
                MaterialTheme.colorScheme.errorContainer
            isCurrent || item.status ==
                    FileTranscriptionStatus.Processing ->
                MaterialTheme.colorScheme.secondaryContainer
            else -> MaterialTheme.colorScheme.surfaceVariant
        }
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor =
                containerColor)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = item.path.fileBaseName(),
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = item.status.name,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
                if (item.transcript.isNotBlank()) {
                    Text(
                        text = item.transcript,
                        style = MaterialTheme.typography.bodyMedium
                    )
                } else if (item.status ==
                    FileTranscriptionStatus.Pending) {
                    Text(
                        text = "Waiting in queue...",
                        style = MaterialTheme.typography.bodySmall
                    )
                } else if (item.status ==
                    FileTranscriptionStatus.Processing) {
                    Text(
                        text = "Processing audio...",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                item.error?.let { fileError ->
                    Text(
                        text = fileError,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }

    private fun String.fileBaseName(): String =
        substringAfterLast('/').substringAfterLast('\\')