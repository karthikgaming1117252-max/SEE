package com.karthik.see.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.karthik.see.R
import com.karthik.see.domain.model.VisionError
import com.karthik.see.ui.theme.SeeWarning

@Composable
fun SeeCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    borderColor: Color = MaterialTheme.colorScheme.outline,
    content: @Composable ColumnScope.() -> Unit
) {
    val border = BorderStroke(1.dp, borderColor.copy(alpha = 0.7f))
    if (onClick != null) {
        Card(
            onClick = onClick,
            modifier = modifier,
            shape = MaterialTheme.shapes.medium,
            colors = CardDefaults.cardColors(containerColor = containerColor),
            border = border,
            content = content
        )
    } else {
        Card(
            modifier = modifier,
            shape = MaterialTheme.shapes.medium,
            colors = CardDefaults.cardColors(containerColor = containerColor),
            border = border,
            content = content
        )
    }
}

@Composable
fun VisionErrorBanner(
    error: VisionError,
    onRetry: (() -> Unit)? = null,
    onConfigureAi: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val (icon, title, message) = when (error) {
        is VisionError.NoInternet -> Triple(
            Icons.Outlined.CloudOff,
            stringResource(R.string.err_no_internet),
            error.technicalMessage
        )
        is VisionError.AiUnavailable -> Triple(
            Icons.Outlined.Info,
            stringResource(R.string.analysis_ai_unavailable_title),
            stringResource(R.string.analysis_ai_unavailable_desc)
        )
        is VisionError.InvalidConfig -> Triple(
            Icons.Outlined.WarningAmber,
            stringResource(R.string.err_invalid_config),
            error.reason
        )
        is VisionError.CameraPermissionDenied -> Triple(
            Icons.Outlined.WarningAmber,
            stringResource(R.string.camera_permission_title),
            stringResource(R.string.camera_permission_denied)
        )
        is VisionError.CameraUnavailable -> Triple(
            Icons.Outlined.ErrorOutline,
            stringResource(R.string.camera_unavailable),
            null
        )
        is VisionError.UnsupportedImage -> Triple(
            Icons.Outlined.ErrorOutline,
            stringResource(R.string.err_unsupported_image),
            null
        )
        is VisionError.ImageTooLarge -> Triple(
            Icons.Outlined.ErrorOutline,
            stringResource(R.string.err_image_too_large),
            null
        )
        is VisionError.Timeout -> Triple(
            Icons.Outlined.ErrorOutline,
            stringResource(R.string.err_timeout),
            null
        )
        is VisionError.ServerError -> Triple(
            Icons.Outlined.ErrorOutline,
            stringResource(R.string.err_server, error.code),
            error.body
        )
        is VisionError.EmptyImage -> Triple(
            Icons.Outlined.ErrorOutline,
            stringResource(R.string.err_empty_image),
            null
        )
        is VisionError.AnalysisFailed -> Triple(
            Icons.Outlined.ErrorOutline,
            stringResource(R.string.err_analysis_failed),
            error.reason
        )
    }

    val isWarning = error is VisionError.AiUnavailable || error is VisionError.InvalidConfig
    val tint = if (isWarning) SeeWarning else MaterialTheme.colorScheme.error

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = tint.copy(alpha = 0.09f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.35f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            if (!message.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (onRetry != null || (onConfigureAi != null && (error is VisionError.AiUnavailable || error is VisionError.InvalidConfig))) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (onConfigureAi != null && (error is VisionError.AiUnavailable || error is VisionError.InvalidConfig)) {
                        Button(
                            onClick = onConfigureAi,
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                        ) {
                            Icon(Icons.Outlined.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.analysis_configure_now))
                        }
                    }
                    if (onRetry != null) {
                        OutlinedButton(onClick = onRetry) {
                            Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.analysis_retry))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    description: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    SeeCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(36.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (actionLabel != null && onAction != null) {
                Spacer(modifier = Modifier.height(16.dp))
                Button(onClick = onAction) {
                    Text(actionLabel)
                }
            }
        }
    }
}
