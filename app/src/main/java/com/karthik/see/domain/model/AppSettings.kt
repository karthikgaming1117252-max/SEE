package com.karthik.see.domain.model

enum class ThemeMode(val id: String) {
    DARK("dark"),
    LIGHT("light"),
    SYSTEM("system");

    companion object {
        fun fromId(id: String?): ThemeMode = entries.find { it.id == id } ?: DARK
    }
}

enum class AppLanguage(val tag: String, val displayName: String) {
    ENGLISH("en", "English"),
    MALAYALAM("ml", "മലയാളം (Malayalam)");

    companion object {
        fun fromTag(tag: String?): AppLanguage = entries.find { it.tag == tag } ?: ENGLISH
    }
}

enum class ProviderMode(val id: String) {
    PROXY("proxy"),
    OPENAI_COMPATIBLE("openai_compatible");

    companion object {
        fun fromId(id: String?): ProviderMode = entries.find { it.id == id } ?: PROXY
    }
}

data class AiProviderConfig(
    val mode: ProviderMode = ProviderMode.PROXY,
    val endpointUrl: String = "",
    val modelName: String = "gpt-4o-mini",
    val sessionApiToken: String = ""
) {
    val isConfigured: Boolean
        get() = endpointUrl.trim().startsWith("https://", ignoreCase = true) &&
            endpointUrl.trim().length > 10 &&
            (mode == ProviderMode.PROXY || sessionApiToken.isNotBlank())
}

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val language: AppLanguage = AppLanguage.ENGLISH,
    val saveHistoryEnabled: Boolean = true,
    val aiConfig: AiProviderConfig = AiProviderConfig()
)
