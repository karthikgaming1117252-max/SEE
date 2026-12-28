package com.karthik.see.ui.screens.settings

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.karthik.see.BuildConfig
import com.karthik.see.R
import com.karthik.see.domain.model.AiProviderConfig
import com.karthik.see.domain.model.AppLanguage
import com.karthik.see.domain.model.AppSettings
import com.karthik.see.domain.model.ProviderMode
import com.karthik.see.domain.model.ThemeMode
import com.karthik.see.ui.components.SeeCard
import com.karthik.see.ui.components.SeeLogo
import com.karthik.see.ui.theme.SeeSuccess
import com.karthik.see.ui.theme.SeeWarning

@Composable
fun SettingsScreen(
    settings: AppSettings,
    onThemeChange: (ThemeMode) -> Unit,
    onLanguageChange: (AppLanguage) -> Unit,
    onSaveHistoryChange: (Boolean) -> Unit,
    onSaveAiConfig: (AiProviderConfig) -> Unit,
    onClearAiConfig: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val cameraGranted = remember(context) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
    }

    var mode by remember(settings.aiConfig.mode) { mutableStateOf(settings.aiConfig.mode) }
    var endpoint by remember(settings.aiConfig.endpointUrl) { mutableStateOf(settings.aiConfig.endpointUrl) }
    var modelName by remember(settings.aiConfig.modelName) { mutableStateOf(settings.aiConfig.modelName) }
    var sessionToken by remember(settings.aiConfig.sessionApiToken) { mutableStateOf(settings.aiConfig.sessionApiToken) }
    var showHelpDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        // Appearance & Language
        item {
            SeeCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = stringResource(R.string.settings_appearance),
                        style = MaterialTheme.typography.titleMedium
                    )

                    Text(
                        text = stringResource(R.string.settings_theme),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = settings.themeMode == ThemeMode.DARK,
                            onClick = { onThemeChange(ThemeMode.DARK) },
                            label = { Text(stringResource(R.string.settings_theme_dark)) }
                        )
                        FilterChip(
                            selected = settings.themeMode == ThemeMode.LIGHT,
                            onClick = { onThemeChange(ThemeMode.LIGHT) },
                            label = { Text(stringResource(R.string.settings_theme_light)) }
                        )
                        FilterChip(
                            selected = settings.themeMode == ThemeMode.SYSTEM,
                            onClick = { onThemeChange(ThemeMode.SYSTEM) },
                            label = { Text(stringResource(R.string.settings_theme_system)) }
                        )
                    }

                    Text(
                        text = stringResource(R.string.settings_language),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = settings.language == AppLanguage.ENGLISH,
                            onClick = { onLanguageChange(AppLanguage.ENGLISH) },
                            label = { Text(stringResource(R.string.settings_lang_en)) }
                        )
                        FilterChip(
                            selected = settings.language == AppLanguage.MALAYALAM,
                            onClick = { onLanguageChange(AppLanguage.MALAYALAM) },
                            label = { Text(stringResource(R.string.settings_lang_ml)) }
                        )
                    }
                }
            }
        }

        // AI Provider Configuration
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
                            text = stringResource(R.string.settings_ai_section),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = if (settings.aiConfig.isConfigured) {
                                stringResource(R.string.settings_ai_configured, settings.aiConfig.modelName)
                            } else {
                                stringResource(R.string.settings_ai_not_configured)
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = if (settings.aiConfig.isConfigured) SeeSuccess else SeeWarning
                        )
                    }

                    Text(
                        text = stringResource(R.string.settings_ai_mode),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = mode == ProviderMode.PROXY,
                            onClick = { mode = ProviderMode.PROXY },
                            label = { Text(stringResource(R.string.settings_ai_mode_proxy)) }
                        )
                        FilterChip(
                            selected = mode == ProviderMode.OPENAI_COMPATIBLE,
                            onClick = { mode = ProviderMode.OPENAI_COMPATIBLE },
                            label = { Text(stringResource(R.string.settings_ai_mode_direct)) }
                        )
                    }

                    OutlinedTextField(
                        value = endpoint,
                        onValueChange = { endpoint = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(stringResource(R.string.settings_ai_endpoint)) },
                        placeholder = { Text("https://your-proxy.example.com/v1/chat/completions") },
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = modelName,
                        onValueChange = { modelName = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(stringResource(R.string.settings_ai_model)) },
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = sessionToken,
                        onValueChange = { sessionToken = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(stringResource(R.string.settings_ai_api_key)) },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                onSaveAiConfig(
                                    AiProviderConfig(
                                        mode = mode,
                                        endpointUrl = endpoint.trim(),
                                        modelName = modelName.trim().ifEmpty { "gpt-4o-mini" },
                                        sessionApiToken = sessionToken.trim()
                                    )
                                )
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(stringResource(R.string.settings_ai_save))
                        }

                        OutlinedButton(
                            onClick = {
                                endpoint = ""
                                sessionToken = ""
                                onClearAiConfig()
                            }
                        ) {
                            Text(stringResource(R.string.settings_ai_clear))
                        }
                    }
                }
            }
        }

        // Privacy & Permissions
        item {
            SeeCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Security,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = stringResource(R.string.settings_privacy_section),
                            style = MaterialTheme.typography.titleMedium
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.settings_privacy_save_history),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = settings.saveHistoryEnabled,
                            onCheckedChange = onSaveHistoryChange
                        )
                    }

                    Text(
                        text = stringResource(R.string.settings_privacy_explain),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = stringResource(R.string.settings_permissions_camera),
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                text = if (cameraGranted) {
                                    stringResource(R.string.settings_granted)
                                } else {
                                    stringResource(R.string.settings_not_granted)
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (cameraGranted) SeeSuccess else SeeWarning
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                val intent = Intent(
                                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                    Uri.fromParts("package", context.packageName, null)
                                )
                                context.startActivity(intent)
                            }
                        ) {
                            Text(stringResource(R.string.camera_open_settings))
                        }
                    }
                }
            }
        }

        // About SEE
        item {
            SeeCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SeeLogo(size = 28.dp)
                        Column {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = stringResource(R.string.app_tagline),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Text(
                        text = stringResource(R.string.settings_version, BuildConfig.VERSION_NAME),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = stringResource(R.string.developer_credit),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )

                    OutlinedButton(
                        onClick = { showHelpDialog = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.HelpOutline, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.settings_help_feedback))
                    }
                }
            }
        }
    }

    if (showHelpDialog) {
        AlertDialog(
            onDismissRequest = { showHelpDialog = false },
            title = { Text(stringResource(R.string.settings_help_feedback)) },
            text = {
                Text(
                    "SEE supports two secure ways to connect an AI Vision model:\n\n" +
                        "1. Backend Proxy (Recommended): Host a lightweight HTTPS proxy that holds your API key on the server and forwards requests to your vision model. Enter the proxy HTTPS URL above.\n\n" +
                        "2. OpenAI-Compatible HTTPS API: Enter an HTTPS /v1/chat/completions endpoint and a session token (held only in memory, never embedded in the APK).\n\n" +
                        "On-device Text Recognition (ML Kit) always works offline without any API key."
                )
            },
            confirmButton = {
                TextButton(onClick = { showHelpDialog = false }) {
                    Text(stringResource(R.string.confirm))
                }
            }
        )
    }
}
