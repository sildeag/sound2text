package com.sildeag.sound2text.featurestt.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sildeag.sound2text.featurestt.state.SttBatchUiState
import com.sildeag.sound2text.featurestt.viewmodel.BatchFileStatus
import com.sildeag.sound2text.featurestt.viewmodel.SttBatchFileItem
@Composable
fun BatchTranscriptionSection(
    uiBatchState: SttBatchUiState,
    onStartBatch: () -> Unit,
    onCancelBatch: () -> Unit,
    onClearBatch: () -> Unit,
    modifier: Modifier = Modifier
) {
    val totalCount = uiBatchState.batchItems.size
    val completedCount = uiBatchState.batchItems.count {
        it.status == BatchFileStatus.COMPLETED ||
                it.status == BatchFileStatus.FAILED ||
                it.status == BatchFileStatus.CANCELLED
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Header & Action Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Batch Audio Queue",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                if (totalCount > 0) {
                    Text(
                        text = "$completedCount of $totalCount processed",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (uiBatchState.isBatchRunning) {
                    Button(
                        onClick = onCancelBatch,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError
                        )
                    ) {
                        Text("Cancel Batch")
                    }
                } else {
                    Button(
                        onClick = onStartBatch,
                        enabled = totalCount > 0
                    ) {
                        Text("Start Batch")
                    }
                    if (totalCount > 0) {
                        OutlinedButton(onClick = onClearBatch) {
                            Text("Clear")
                        }
                    }
                }
            }
        }
        // 2. Overall Progress Bar
        if (uiBatchState.isBatchRunning && totalCount > 0) {
            LinearProgressIndicator(
                progress = { completedCount.toFloat() / totalCount.toFloat() },
                modifier = Modifier.fillMaxWidth()
            )
        }
        // 3. Error Banner
        uiBatchState.errorBanner?.let { message ->
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = message,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }
        // 4. Live Partial Hypothesis Card
        if (uiBatchState.isBatchRunning) {
            val activeFileName = uiBatchState.batchItems
                .getOrNull(uiBatchState.currentFileIndex)
                ?.fileName
                ?: "Preparing stream..."
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "Live Hypothesis — $activeFileName",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = uiBatchState.livePartialText.ifBlank
                        { "Listening..." },
                        style = MaterialTheme.typography.bodyMedium,
                        fontStyle = if (uiBatchState.livePartialText.isBlank()) {
                            FontStyle.Italic
                        } else {
                            FontStyle.Normal
                        },
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
        }
        // 5. Per-File Status & Transcript List
        if (uiBatchState.batchItems.isEmpty()) {
            Text(
                text = "Select .wav or .mp3 files to begin sequential transcription.",
                        style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(
                    items = uiBatchState.batchItems,
                    key = { index, item -> "${item.filePath}#$index" }
                ) { index, item ->
                    BatchFileRow(index = index + 1, item = item)
                }
            }
        }
    }
}
@Composable
private fun BatchFileRow(
    index: Int,
    item: SttBatchFileItem,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha =
                0.45f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "$index. ${item.fileName}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                StatusBadge(status = item.status)
            }
            if (item.transcript.isNotBlank()) {
                Text(
                    text = item.transcript,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            item.error?.let { err ->
                Text(
                    text = "Error: $err",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}
@Composable
private fun StatusBadge(status: BatchFileStatus) {
    val (label, containerColor, contentColor) = when (status) {
        BatchFileStatus.PENDING,
        BatchFileStatus.QUEUED -> Triple(
            "Queued",
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant
        )
        BatchFileStatus.PROCESSING,
        BatchFileStatus.TRANSCRIBING -> Triple(
            "Transcribing",
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer
        )
        BatchFileStatus.COMPLETED -> Triple(
            "Completed",
            MaterialTheme.colorScheme.tertiaryContainer,
            MaterialTheme.colorScheme.onTertiaryContainer
        )
        BatchFileStatus.FAILED -> Triple(
            "Failed",
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.onErrorContainer
        )
        BatchFileStatus.CANCELLED -> Triple(
            "Cancelled",
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
    Surface(
        color = containerColor,
        shape = MaterialTheme.shapes.extraSmall
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (status == BatchFileStatus.TRANSCRIBING) {
                CircularProgressIndicator(
                    modifier = Modifier.size(12.dp),
                    strokeWidth = 2.dp,
                    color = contentColor
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = contentColor,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
