package com.tcnzhou.ezstudy.data.prefs

import android.content.Context

/**
 * 本机设置项。
 *
 * 当前用 SharedPreferences 明文存储；P5 会迁移到加密存储（见 docs/02-技术方案.md §10）。
 * 注意：备份包不导出这里的任何内容，避免把 Key 泄露给朋友。
 */
class SettingsStore(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    var aiBaseUrl: String
        get() = prefs.getString(KEY_BASE_URL, DEFAULT_BASE_URL) ?: DEFAULT_BASE_URL
        set(value) = prefs.edit().putString(KEY_BASE_URL, value).apply()

    var aiApiKey: String
        get() = prefs.getString(KEY_API_KEY, "") ?: ""
        set(value) = prefs.edit().putString(KEY_API_KEY, value).apply()

    var aiModel: String
        get() = prefs.getString(KEY_MODEL, DEFAULT_MODEL) ?: DEFAULT_MODEL
        set(value) = prefs.edit().putString(KEY_MODEL, value).apply()

    fun saveAiConfig(baseUrl: String, apiKey: String, model: String) {
        prefs.edit()
            .putString(KEY_BASE_URL, baseUrl)
            .putString(KEY_API_KEY, apiKey)
            .putString(KEY_MODEL, model)
            .apply()
    }

    fun hasAiKey(): Boolean = aiApiKey.isNotBlank()

    companion object {
        private const val PREF_NAME = "ezstudy_settings"
        private const val KEY_BASE_URL = "ai_base_url"
        private const val KEY_API_KEY = "ai_api_key"
        private const val KEY_MODEL = "ai_model"

        /**
         * OpenAI 兼容接口的示例地址与示例模型，**仅作占位**，请按你实际使用的服务商修改。
         * 换服务商只需要改这三个框，不需要改代码。
         */
        const val DEFAULT_BASE_URL = "https://dashscope.aliyuncs.com/compatible-mode/v1"
        const val DEFAULT_MODEL = "qwen-vl-plus"
    }
}
