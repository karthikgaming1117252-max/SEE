package com.karthik.see.ui.screens.analysis

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.karthik.see.R
import com.karthik.see.domain.model.AnalysisCategory
import com.karthik.see.domain.model.AppSettings
import com.karthik.see.domain.model.ChatMessage
import com.karthik.see.ui.components.EmptyStateCard
import com.karthik.see.ui.components.SeeCard
import com.karthik.see.ui.components.VisionErrorBanner
import com.karthik.see.ui.theme.SeeSuccess
import com.karthik.see.ui.theme.SeeWarning
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnalysisScreen(
    uiState: AnalysisUiState,
    settings: AppSettings,
    onBack: () -> Unit,
    onConfigureAi: () -> Unit,
    onAnalyzeAi: () -> Unit,
    onRunOcr: () -> Unit,
    onTranslateOcr: () -> Unit,
    onReplaceImage: (android.net.Uri) -> Unit,
    onRemoveImage: () -> Unit,
    onCategoryChange: (AnalysisCategory) -> Unit,
    onSendQuestion: (String) -> Unit,
    onRetryQuestion: () -> Unit,
    onClearChat: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val copiedMsg = stringResource(R.string.analysis_copied)

    var questionInput by remember { mutableStateOf("") }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onReplaceImage(uri)
        }
    }

    val suggestedQuestions = remember {
        listOf(
            "What is this object?",
            "What is this used for?",
            "How does it work?",
            "What material might this be?",
            "Explain this in simple words.",
            "Is this a computer component?",
            "What does this label mean?",
            "Translate this text into Malayalam."
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.analysis_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                actions = {
                    if (uiState.savedToHistory) {
                        Row(
                            modifier = Modifier.padding(end = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CheckCircle,
                                contentDescription = null,
                                tint = SeeSuccess,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = stringResource(R.string.analysis_save_history),
                                style = MaterialTheme.typography.labelSmall,
                                color = SeeSuccess
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Image Preview & Controls
            item {
                if (uiState.imageUri == null) {
                    EmptyStateCard(
                        icon = Icons.Outlined.Image,
                        title = stringResource(R.string.err_empty_image),
                        description = stringResource(R.string.home_subheading),
                        actionLabel = stringResource(R.string.home_upload_button),
                        onAction = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    )
                } else {
                    SeeCard {
                        Column(modifier = Modifier.padding(12.dp)) {
                            AsyncImage(
                                model = uiState.imageUri,
                                contentDescription = "Selected image for analysis",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(240.dp)
                                    .clip(MaterialTheme.shapes.small)
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(
                                                ActivityResultContracts.PickVisualMedia.ImageOnly
                                            )
                                        )
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        Icons.Outlined.PhotoLibrary,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(stringResource(R.string.analysis_replace_image))
                                }
                                OutlinedButton(
                                    onClick = onRemoveImage
                                ) {
                                    Icon(
                                        Icons.Outlined.DeleteOutline,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(stringResource(R.string.analysis_remove_image))
                                }
                            }
                        }
                    }
                }
            }

            // 2. Category Selector Chips
            if (uiState.imageUri != null) {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(AnalysisCategory.entries, key = { it.id }) { cat ->
                            FilterChip(
                                selected = uiState.category == cat,
                                onClick = { onCategoryChange(cat) },
                                label = { Text(stringResource(cat.titleRes)) }
                            )
                        }
                    }
                }

                // 3. Primary Actions: Analyze with SEE & Read Text (On-Device)
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = onAnalyzeAi,
                                enabled = !uiState.isAnalyzing,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(54.dp)
                            ) {
                                if (uiState.isAnalyzing) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                } else {
                                    Icon(
                                        Icons.Outlined.AutoAwesome,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.analysis_run_ai),
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 2
                                )
                            }

                            OutlinedButton(
                                onClick = onRunOcr,
                                enabled = !uiState.isRunningOcr,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(54.dp)
                            ) {
                                if (uiState.isRunningOcr) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(
                                        Icons.Outlined.DocumentScanner,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.analysis_extract_text),
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 2
                                )
                            }
                        }

                        Text(
                            text = stringResource(R.string.analysis_remote_notice),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Category-specific safety guidance
            if (uiState.category == AnalysisCategory.TECHNOLOGY) {
                item {
                    SafetyNoteBanner(text = stringResource(R.string.analysis_safety_tech))
                }
            } else if (uiState.category == AnalysisCategory.NATURE || uiState.category == AnalysisCategory.ANIMALS) {
                item {
                    SafetyNoteBanner(text = stringResource(R.string.analysis_safety_nature))
                }
            }

            // 4. AI Vision Error or Result
            uiState.visionError?.let { error ->
                item {
                    VisionErrorBanner(
                        error = error,
                        onRetry = onAnalyzeAi,
                        onConfigureAi = onConfigureAi
                    )
                }
            }

            uiState.visionResult?.let { result ->
                item {
                    SeeCard {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = result.title,
                                    style = MaterialTheme.typography.titleLarge,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(result.summary))
                                        scope.launch { snackbarHostState.showSnackbar(copiedMsg) }
                                    }
                                ) {
                                    Icon(
                                        Icons.Outlined.ContentCopy,
                                        contentDescription = stringResource(R.string.analysis_copy)
                                    )
                                }
                            }

                            SelectionContainer {
                                Text(
                                    text = result.summary,
                                    style = MaterialTheme.typography.bodyLarge
                                )
                            }

                            if (result.details.isNotEmpty()) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    result.details.forEach { bullet ->
                                        Text(
                                            text = "• $bullet",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            result.confidenceNote?.let { note ->
                                Text(
                                    text = note,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            result.uncertaintyGuidance?.let { guidance ->
                                Text(
                                    text = guidance,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SeeWarning
                                )
                            }

                            result.safetyNote?.let { safety ->
                                SafetyNoteBanner(text = safety)
                            }
                        }
                    }
                }
            }

            // 5. On-Device OCR Section
            uiState.ocrError?.let { error ->
                item {
                    VisionErrorBanner(error = error, onRetry = onRunOcr, onConfigureAi = onConfigureAi)
                }
            }

            uiState.ocrResult?.let { ocr ->
                item {
                    SeeCard {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.analysis_ocr_title),
                                style = MaterialTheme.typography.titleMedium
                            )

                            if (ocr.fullText.isBlank()) {
                                Text(
                                    text = stringResource(R.string.analysis_ocr_empty),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                SelectionContainer {
                                    Text(
                                        text = ocr.fullText,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = {
                                            clipboard.setText(AnnotatedString(ocr.fullText))
                                            scope.launch { snackbarHostState.showSnackbar(copiedMsg) }
                                        }
                                    ) {
                                        Icon(
                                            Icons.Outlined.ContentCopy,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(stringResource(R.string.analysis_copy))
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(Intent.EXTRA_TEXT, ocr.fullText)
                                            }
                                            context.startActivity(
                                                Intent.createChooser(sendIntent, null)
                                            )
                                        }
                                    ) {
                                        Icon(
                                            Icons.Outlined.Share,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(stringResource(R.string.analysis_share))
                                    }
                                }

                                OutlinedButton(
                                    onClick = onTranslateOcr,
                                    enabled = !uiState.isTranslatingOcr,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    if (uiState.isTranslatingOcr) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp
                                        )
                                    } else {
                                        Icon(
                                            Icons.Outlined.Translate,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(stringResource(R.string.analysis_translate_ml))
                                }

                                uiState.translatedOcrText?.let { translated ->
                                    Surface(
                                        shape = MaterialTheme.shapes.small,
                                        color = MaterialTheme.colorScheme.surfaceVariant
                                    ) {
                                        SelectionContainer {
                                            Text(
                                                text = translated,
                                                style = MaterialTheme.typography.bodyMedium,
                                                modifier = Modifier.padding(12.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            Text(
                                text = stringResource(R.string.analysis_ocr_limitation),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // 6. Ask SEE Conversational Interface
            if (uiState.imageUri != null) {
                item {
                    SeeCard {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(R.string.analysis_ask_title),
                                    style = MaterialTheme.typography.titleMedium
                                )
                                if (uiState.chatMessages.isNotEmpty()) {
                                    TextButton(onClick = onClearChat) {
                                        Text(stringResource(R.string.analysis_clear_chat))
                                    }
                                }
                            }

                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(suggestedQuestions) { suggestion ->
                                    AssistChip(
                                        onClick = { onSendQuestion(suggestion) },
                                        label = { Text(suggestion) }
                                    )
                                }
                            }

                            uiState.chatMessages.forEach { msg ->
                                ChatBubble(
                                    message = msg,
                                    onCopy = {
                                        clipboard.setText(AnnotatedString(msg.content))
                                        scope.launch { snackbarHostState.showSnackbar(copiedMsg) }
                                    }
                                )
                            }

                            if (uiState.isSendingChat) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp
                                    )
                                    Text(
                                        text = "SEE is analysing…",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            uiState.chatError?.let { error ->
                                VisionErrorBanner(
                                    error = error,
                                    onRetry = if (uiState.lastFailedQuestion != null) onRetryQuestion else null,
                                    onConfigureAi = onConfigureAi
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = questionInput,
                                    onValueChange = { questionInput = it },
                                    modifier = Modifier.weight(1f),
                                    placeholder = { Text(stringResource(R.string.analysis_ask_hint)) },
                                    maxLines = 3
                                )
                                IconButton(
                                    onClick = {
                                        val q = questionInput.trim()
                                        if (q.isNotEmpty()) {
                                            questionInput = ""
                                            onSendQuestion(q)
                                        }
                                    },
                                    enabled = questionInput.isNotBlank() && !uiState.isSendingChat
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Send,
                                        contentDescription = stringResource(R.string.analysis_ask_send),
                                        tint = MaterialTheme.colorScheme.primary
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

@Composable
private fun ChatBubble(
    message: ChatMessage,
    onCopy: () -> Unit
) {
    val alignment = if (message.isUser) Alignment.End else Alignment.Start
    val containerColor = if (message.isUser) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = alignment
    ) {
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = containerColor,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                SelectionContainer {
                    Text(
                        text = message.content,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                if (!message.isUser) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        IconButton(
                            onClick = onCopy,
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ContentCopy,
                                contentDescription = stringResource(R.string.analysis_copy),
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SafetyNoteBanner(text: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.small,
        color = SeeWarning.copy(alpha = 0.1f),
        border = BorderStroke(1.dp, SeeWarning.copy(alpha = 0.35f))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(12.dp)
        )
    }
}
