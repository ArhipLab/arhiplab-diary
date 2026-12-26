package com.nothing.diary.data.local

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class AppThemeMode(val label: String) {
    DARK("ТЁМНАЯ"),
    LIGHT("СВЕТЛАЯ"),
    SYSTEM("СИСТЕМА")
}

/**
 * Securely persists OAuth2/JWT tokens, WebView cookies, and Mosreg student identifiers
 * using AndroidX EncryptedSharedPreferences backed by Android Keystore.
 */
class SessionManager(context: Context) {

    private val prefs: SharedPreferences = createEncryptedPrefs(context.applicationContext)
    private val _themeMode = MutableStateFlow(loadThemeMode())
    val themeMode: StateFlow<AppThemeMode> = _themeMode.asStateFlow()

    private fun loadThemeMode(): AppThemeMode {
        val raw = prefs.getString(KEY_THEME_MODE, AppThemeMode.DARK.name)
        return runCatching { AppThemeMode.valueOf(raw ?: AppThemeMode.DARK.name) }
            .getOrDefault(AppThemeMode.DARK)
    }

    fun setThemeMode(mode: AppThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.name).apply()
        _themeMode.value = mode
    }

    private val _newYearVibe = MutableStateFlow(prefs.getBoolean(KEY_NEW_YEAR_VIBE, false))
    val newYearVibe: StateFlow<Boolean> = _newYearVibe.asStateFlow()

    fun isNewYearVibeEnabled(): Boolean = _newYearVibe.value

    fun setNewYearVibeEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_NEW_YEAR_VIBE, enabled).apply()
        _newYearVibe.value = enabled
    }

    private fun createEncryptedPrefs(appContext: Context): SharedPreferences {
        val masterKey = MasterKey.Builder(appContext)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()

        return EncryptedSharedPreferences.create(
            appContext,
            PREFS_FILE_NAME,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    fun saveSession(
        cookies: String?,
        token: String?,
        portalUrl: String? = null
    ) {
        val mergedCookies = mergeCookieStrings(null, cookies)
        val parsed = parseMosregCookies(mergedCookies)
        val resolvedToken = token?.takeIf { it.isNotBlank() } ?: parsed.aupdToken

        prefs.edit().apply {
            if (!mergedCookies.isNullOrBlank()) putString(KEY_COOKIES, mergedCookies)
            if (!resolvedToken.isNullOrBlank()) putString(KEY_TOKEN, resolvedToken)
            if (!parsed.profileId.isNullOrBlank()) putString(KEY_PROFILE_ID, parsed.profileId)
            if (!parsed.personId.isNullOrBlank()) putString(KEY_PERSON_ID, parsed.personId)
            if (!portalUrl.isNullOrBlank()) putString(KEY_PORTAL_URL, portalUrl)
            putBoolean(KEY_DEMO_MODE, false)
            apply()
        }
    }

    fun updateCookiesFromSetCookie(setCookieHeaders: List<String>) {
        if (setCookieHeaders.isEmpty()) return
        val incomingPairs = setCookieHeaders.mapNotNull { header ->
            header.substringBefore(";").trim().takeIf { it.contains("=") }
        }.joinToString("; ")
        if (incomingPairs.isBlank()) return

        val updated = mergeCookieStrings(getCookies(), incomingPairs) ?: return
        val parsed = parseMosregCookies(updated)
        prefs.edit().apply {
            putString(KEY_COOKIES, updated)
            if (!parsed.aupdToken.isNullOrBlank()) putString(KEY_TOKEN, parsed.aupdToken)
            if (!parsed.profileId.isNullOrBlank()) putString(KEY_PROFILE_ID, parsed.profileId)
            if (!parsed.personId.isNullOrBlank()) putString(KEY_PERSON_ID, parsed.personId)
            apply()
        }
    }

    fun saveResolvedIds(
        profileId: String?,
        personId: String?,
        className: String? = null,
        studentName: String? = null
    ) {
        prefs.edit().apply {
            if (!profileId.isNullOrBlank()) putString(KEY_PROFILE_ID, profileId)
            if (!personId.isNullOrBlank()) putString(KEY_PERSON_ID, personId)
            if (!className.isNullOrBlank()) putString(KEY_CLASS_NAME, className.trim())
            if (!studentName.isNullOrBlank()) putString(KEY_STUDENT_NAME, studentName.trim())
            apply()
        }
    }

    fun enableDemoMode() {
        prefs.edit()
            .putBoolean(KEY_DEMO_MODE, true)
            .apply()
    }

    fun getCookies(): String? = prefs.getString(KEY_COOKIES, null)

    fun getToken(): String? = prefs.getString(KEY_TOKEN, null)

    fun getProfileId(): String? = prefs.getString(KEY_PROFILE_ID, null)

    fun getPersonId(): String? = prefs.getString(KEY_PERSON_ID, null)

    fun getClassName(): String? = prefs.getString(KEY_CLASS_NAME, null)

    fun getStudentName(): String? = prefs.getString(KEY_STUDENT_NAME, null)

    fun getPortalUrl(): String {
        val saved = prefs.getString(KEY_PORTAL_URL, null)
        return if (saved.isNullOrBlank() || saved.contains("portal.example.edu")) {
            DEFAULT_PORTAL_URL
        } else {
            saved
        }
    }

    fun isDemoMode(): Boolean = prefs.getBoolean(KEY_DEMO_MODE, false)

    fun isAuthenticated(): Boolean {
        return isDemoMode() || !getCookies().isNullOrBlank() || !getToken().isNullOrBlank()
    }

    fun isMockSeeded(): Boolean = prefs.getBoolean(KEY_MOCK_SEEDED, false)

    fun setMockSeeded() {
        prefs.edit().putBoolean(KEY_MOCK_SEEDED, true).apply()
    }

    fun clearMockSeededFlag() {
        prefs.edit().putBoolean(KEY_MOCK_SEEDED, false).apply()
    }

    fun getKnownGradeIds(): Set<Long>? {
        if (!prefs.getBoolean(KEY_NOTIF_BASELINE_SET, false)) return null
        val raw = prefs.getString(KEY_KNOWN_GRADE_IDS, null).orEmpty()
        return raw.split(",").mapNotNull { it.toLongOrNull() }.toSet()
    }

    fun getKnownHomeworkIds(): Set<Long>? {
        if (!prefs.getBoolean(KEY_NOTIF_BASELINE_SET, false)) return null
        val raw = prefs.getString(KEY_KNOWN_HW_IDS, null).orEmpty()
        return raw.split(",").mapNotNull { it.toLongOrNull() }.toSet()
    }

    fun saveKnownEntityIds(gradeIds: Collection<Long>, homeworkIds: Collection<Long>) {
        prefs.edit()
            .putBoolean(KEY_NOTIF_BASELINE_SET, true)
            .putString(KEY_KNOWN_GRADE_IDS, gradeIds.joinToString(","))
            .putString(KEY_KNOWN_HW_IDS, homeworkIds.joinToString(","))
            .apply()
    }

    fun getDoneHomeworkKeys(): Set<String> {
        return prefs.getStringSet(KEY_DONE_HW_KEYS, null)?.toSet() ?: emptySet()
    }

    fun setHomeworkDoneKey(key: String, done: Boolean) {
        val updated = HashSet(getDoneHomeworkKeys())
        if (done) {
            updated.add(key)
        } else {
            updated.remove(key)
        }
        prefs.edit().putStringSet(KEY_DONE_HW_KEYS, updated).apply()
    }

    fun clearSession() {
        prefs.edit()
            .remove(KEY_COOKIES)
            .remove(KEY_TOKEN)
            .remove(KEY_PROFILE_ID)
            .remove(KEY_PERSON_ID)
            .remove(KEY_CLASS_NAME)
            .remove(KEY_STUDENT_NAME)
            .remove(KEY_PORTAL_URL)
            .remove(KEY_NOTIF_BASELINE_SET)
            .remove(KEY_KNOWN_GRADE_IDS)
            .remove(KEY_KNOWN_HW_IDS)
            .remove(KEY_DONE_HW_KEYS)
            .putBoolean(KEY_MOCK_SEEDED, false)
            .putBoolean(KEY_DEMO_MODE, false)
            .apply()
    }

    data class ParsedMosregCookies(
        val aupdToken: String?,
        val profileId: String?,
        val personId: String?
    )

    companion object {
        private const val PREFS_FILE_NAME = "nothing_diary_secure_prefs"
        private const val KEY_COOKIES = "session_cookies"
        private const val KEY_TOKEN = "oauth_token"
        private const val KEY_PROFILE_ID = "mosreg_profile_id"
        private const val KEY_PERSON_ID = "mosreg_person_id"
        private const val KEY_CLASS_NAME = "mosreg_class_name"
        private const val KEY_STUDENT_NAME = "mosreg_student_name"
        private const val KEY_PORTAL_URL = "portal_url"
        private const val KEY_DEMO_MODE = "demo_mode"
        private const val KEY_MOCK_SEEDED = "mock_seeded"
        private const val KEY_NOTIF_BASELINE_SET = "notif_baseline_set"
        private const val KEY_KNOWN_GRADE_IDS = "known_grade_ids"
        private const val KEY_KNOWN_HW_IDS = "known_hw_ids"
        private const val KEY_DONE_HW_KEYS = "done_homework_keys"
        private const val KEY_THEME_MODE = "app_theme_mode"
        private const val KEY_NEW_YEAR_VIBE = "new_year_vibe_enabled"
        const val DEFAULT_PORTAL_URL = "https://authedu.mosreg.ru/50/"
        const val DEFAULT_TARGET_REDIRECT = "https://authedu.mosreg.ru/diary"

        private val UUID_REGEX = Regex("^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$")

        fun mergeCookieStrings(existing: String?, incoming: String?): String? {
            val map = linkedMapOf<String, String>()
            listOf(existing, incoming).forEach { raw ->
                if (raw.isNullOrBlank()) return@forEach
                raw.split(";").forEach { part ->
                    val kv = part.trim().split("=", limit = 2)
                    if (kv.size == 2) {
                        val k = kv[0].trim()
                        val v = kv[1].trim()
                        if (k.isNotBlank() && v.isNotBlank()) {
                            map[k] = v
                        }
                    }
                }
            }
            return if (map.isEmpty()) null else map.entries.joinToString("; ") { "${it.key}=${it.value}" }
        }

        fun describeTokenExpiry(token: String?): String {
            if (token.isNullOrBlank()) return "none"
            val parts = token.split(".")
            if (parts.size < 2) return "non-jwt(len=${token.length})"
            return runCatching {
                val decoded = android.util.Base64.decode(
                    parts[1],
                    android.util.Base64.URL_SAFE or android.util.Base64.NO_WRAP or android.util.Base64.NO_PADDING
                ).toString(Charsets.UTF_8)
                val expMatch = Regex("\"exp\"\\s*:\\s*(\\d+)").find(decoded)
                val expSec = expMatch?.groupValues?.getOrNull(1)?.toLongOrNull()
                if (expSec == null) {
                    "jwt(no-exp)"
                } else {
                    val nowSec = System.currentTimeMillis() / 1000L
                    val diff = expSec - nowSec
                    if (diff >= 0) "exp=+${diff}s" else "EXPIRED ${-diff}s ago"
                }
            }.getOrElse { "jwt-parse-err" }
        }

        fun parseMosregCookies(cookieHeader: String?): ParsedMosregCookies {
            if (cookieHeader.isNullOrBlank()) return ParsedMosregCookies(null, null, null)

            var aupdToken: String? = null
            var profileId: String? = null
            var personId: String? = null

            cookieHeader.split(";").forEach { rawPair ->
                val parts = rawPair.trim().split("=", limit = 2)
                if (parts.size != 2) return@forEach
                val key = parts[0].trim()
                val value = parts[1].trim().trim('"')

                when {
                    key == "aupd_token" || key == "aupdtoken" -> {
                        if (value.isNotBlank()) aupdToken = value
                    }
                    key.startsWith("aupd_tok") && value.startsWith("eyJ") && aupdToken == null -> {
                        aupdToken = value
                    }
                    (key == "active_student" || key.startsWith("active_st")) && value.toLongOrNull() != null -> {
                        profileId = value
                    }
                    key.startsWith("student_") && UUID_REGEX.matches(value) -> {
                        personId = value
                    }
                }
            }

            return ParsedMosregCookies(
                aupdToken = aupdToken,
                profileId = profileId,
                personId = personId
            )
        }
    }
}
