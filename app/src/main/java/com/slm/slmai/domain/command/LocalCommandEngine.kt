package com.slm.slmai.domain.command

import com.slm.slmai.domain.model.CommandExecutionType
import com.slm.slmai.domain.model.InstalledAppInfo

sealed interface AssistantIntentAction {
    data class LaunchApp(val app: InstalledAppInfo) : AssistantIntentAction
    data class YouTubeSearchAndPlay(val query: String) : AssistantIntentAction
    data object OpenYouTubeHome : AssistantIntentAction
    data class WebSearch(val query: String) : AssistantIntentAction
    data class OpenSettings(val section: SettingsSection) : AssistantIntentAction
    data class SetAlarm(val hour: Int, val minute: Int) : AssistantIntentAction
    data class DialPhone(val number: String) : AssistantIntentAction
    data class AccessibilityControl(val control: AccessibilityActionType) : AssistantIntentAction
    data object OpenCamera : AssistantIntentAction
    data object SpeakTime : AssistantIntentAction
    data object SpeakDate : AssistantIntentAction
    data object SpeakBattery : AssistantIntentAction
}

enum class SettingsSection {
    MAIN,
    WIFI,
    BLUETOOTH,
    DISPLAY,
    SOUND,
}

enum class AccessibilityActionType {
    BACK,
    HOME,
    RECENTS,
    NOTIFICATIONS,
    QUICK_SETTINGS,
    SCREENSHOT,
}

sealed interface CommandResolution {
    data class LocalAction(
        val action: AssistantIntentAction,
        val executionType: CommandExecutionType,
        val actionLabel: String,
        val spokenReply: String,
        val languageTag: String,
        val confidence: Float,
    ) : CommandResolution

    data class NeedsAiFallback(
        val query: String,
        val isBangla: Boolean,
    ) : CommandResolution
}

class LocalCommandEngine {

    fun resolveBestHypothesis(
        hypotheses: List<String>,
        installedApps: List<InstalledAppInfo>,
    ): CommandResolution {
        val cleaned = hypotheses.map { it.trim() }.filter { it.isNotEmpty() }
        if (cleaned.isEmpty()) {
            return CommandResolution.NeedsAiFallback(query = "", isBangla = false)
        }

        var bestLocal: CommandResolution.LocalAction? = null
        for (hypothesis in cleaned) {
            val res = resolveSingle(hypothesis, installedApps)
            if (res is CommandResolution.LocalAction) {
                if (bestLocal == null || res.confidence > bestLocal.confidence) {
                    bestLocal = res
                }
            }
        }
        if (bestLocal != null) return bestLocal

        val primary = cleaned.first()
        return CommandResolution.NeedsAiFallback(
            query = primary,
            isBangla = isBanglaOrBanglish(primary),
        )
    }

    fun resolveSingle(
        rawInput: String,
        installedApps: List<InstalledAppInfo>,
    ): CommandResolution {
        val trimmed = rawInput.trim()
        val normalized = FuzzyMatcher.normalize(trimmed)
        val bangla = isBanglaOrBanglish(trimmed)
        val langTag = if (bangla) "bn" else "en"

        if (normalized.isEmpty()) {
            return CommandResolution.NeedsAiFallback("", bangla)
        }

        // 1. Compound YouTube / Play Music / Video commands
        parseYouTubeCommand(trimmed, normalized, bangla)?.let { return it }

        // 2. Accessibility hands-free navigation commands
        parseAccessibilityCommand(normalized, bangla)?.let { return it }

        // 3. Time / Date / Battery device utilities
        if (matchesAnyPhrase(normalized, TIME_TRIGGERS)) {
            return CommandResolution.LocalAction(
                action = AssistantIntentAction.SpeakTime,
                executionType = CommandExecutionType.DEVICE_UTILITY,
                actionLabel = "Current Time",
                spokenReply = "",
                languageTag = langTag,
                confidence = 0.95f,
            )
        }
        if (matchesAnyPhrase(normalized, DATE_TRIGGERS)) {
            return CommandResolution.LocalAction(
                action = AssistantIntentAction.SpeakDate,
                executionType = CommandExecutionType.DEVICE_UTILITY,
                actionLabel = "Today's Date",
                spokenReply = "",
                languageTag = langTag,
                confidence = 0.95f,
            )
        }
        if (matchesAnyPhrase(normalized, BATTERY_TRIGGERS)) {
            return CommandResolution.LocalAction(
                action = AssistantIntentAction.SpeakBattery,
                executionType = CommandExecutionType.DEVICE_UTILITY,
                actionLabel = "Battery Status",
                spokenReply = "",
                languageTag = langTag,
                confidence = 0.95f,
            )
        }

        // 4. Alarm setting
        parseAlarmCommand(normalized, bangla)?.let { return it }

        // 5. Dial phone number
        parseDialCommand(normalized, bangla)?.let { return it }

        // 6. Settings shortcuts
        parseSettingsCommand(normalized, bangla)?.let { return it }

        // 7. Camera shortcut
        if (matchesAnyPhrase(normalized, CAMERA_TRIGGERS)) {
            val reply = if (bangla) "ক্যামেরা খুলছি।" else "Opening Camera."
            return CommandResolution.LocalAction(
                action = AssistantIntentAction.OpenCamera,
                executionType = CommandExecutionType.OPEN_APP,
                actionLabel = "Camera",
                spokenReply = reply,
                languageTag = langTag,
                confidence = 0.92f,
            )
        }

        // 8. Google Web Search
        parseWebSearchCommand(trimmed, normalized, bangla)?.let { return it }

        // 9. Installed App Launch (supports Bangla script, Banglish, unclear pronunciation)
        parseAppLaunchCommand(normalized, installedApps, bangla)?.let { return it }

        // 10. Fallback to Gemini AI
        return CommandResolution.NeedsAiFallback(trimmed, bangla)
    }

    fun findBestInstalledApp(
        targetName: String,
        installedApps: List<InstalledAppInfo>,
    ): InstalledAppInfo? {
        val candidate = FuzzyMatcher.normalize(targetName)
        if (candidate.isBlank()) return null

        val aliasMapped = APP_ALIAS_MAP.entries.firstOrNull { (_, aliases) ->
            aliases.any { alias ->
                candidate == alias ||
                    candidate.contains(alias) ||
                    FuzzyMatcher.similarity(candidate, alias) >= 0.78f
            }
        }?.key

        val targets = listOfNotNull(aliasMapped, candidate)
        var bestApp: InstalledAppInfo? = null
        var bestScore = 0f

        for (app in installedApps) {
            for (target in targets) {
                val direct = FuzzyMatcher.similarity(target, app.normalizedName)
                val transliterated = FuzzyMatcher.similarity(
                    FuzzyMatcher.transliterateBanglaToLatin(target),
                    app.normalizedName,
                )
                val containsBonus = if (
                    app.normalizedName.contains(target) || target.contains(app.normalizedName)
                ) 0.91f else 0f
                val tokenBest = app.normalizedName.split(" ").maxOfOrNull { token ->
                    FuzzyMatcher.similarity(target, token)
                } ?: 0f

                val score = maxOf(direct, transliterated, containsBonus, tokenBest * 0.94f)
                if (score > bestScore) {
                    bestScore = score
                    bestApp = app
                }
            }
        }
        return if (bestScore >= 0.66f) bestApp else null
    }

    private fun parseAccessibilityCommand(
        normalized: String,
        bangla: Boolean,
    ): CommandResolution.LocalAction? {
        val (control, label, enReply, bnReply) = when {
            BACK_TRIGGERS.any { normalized.contains(it) } -> Quad(
                AccessibilityActionType.BACK,
                "Go Back",
                "Going back.",
                "পিছনে যাচ্ছি।",
            )
            HOME_TRIGGERS.any { normalized.contains(it) } -> Quad(
                AccessibilityActionType.HOME,
                "Go Home",
                "Going to home screen.",
                "হোম স্ক্রিনে যাচ্ছি।",
            )
            RECENTS_TRIGGERS.any { normalized.contains(it) } -> Quad(
                AccessibilityActionType.RECENTS,
                "Recent Apps",
                "Opening recent apps.",
                "রিসেন্ট অ্যাপস দেখাচ্ছি।",
            )
            NOTIFICATION_TRIGGERS.any { normalized.contains(it) } -> Quad(
                AccessibilityActionType.NOTIFICATIONS,
                "Notifications",
                "Opening notifications.",
                "নোটিফিকেশন খুলছি।",
            )
            QUICK_SETTINGS_TRIGGERS.any { normalized.contains(it) } -> Quad(
                AccessibilityActionType.QUICK_SETTINGS,
                "Quick Settings",
                "Opening quick settings.",
                "কুইক সেটিংস খুলছি।",
            )
            SCREENSHOT_TRIGGERS.any { normalized.contains(it) } -> Quad(
                AccessibilityActionType.SCREENSHOT,
                "Screenshot",
                "Taking screenshot.",
                "স্ক্রিনশট নিচ্ছি।",
            )
            else -> return null
        }

        return CommandResolution.LocalAction(
            action = AssistantIntentAction.AccessibilityControl(control),
            executionType = CommandExecutionType.ACCESSIBILITY_ACTION,
            actionLabel = label,
            spokenReply = if (bangla) bnReply else enReply,
            languageTag = if (bangla) "bn" else "en",
            confidence = 0.93f,
        )
    }

    private fun parseYouTubeCommand(
        raw: String,
        normalized: String,
        bangla: Boolean,
    ): CommandResolution.LocalAction? {
        val mentionsYouTube = YOUTUBE_ALIASES.any { alias ->
            normalized.contains(alias) ||
                normalized.split(" ").any { token ->
                    token.length >= 4 && FuzzyMatcher.similarity(token, alias) >= 0.78f
                }
        }
        val mentionsPlayVerb = PLAY_VERBS.any { verb -> normalized.contains(verb) }

        if (!mentionsYouTube && !mentionsPlayVerb) return null

        val stripped = stripCommandNoise(raw)
        if (mentionsYouTube && stripped.isBlank()) {
            val reply = if (bangla) "ইউটিউব খুলছি।" else "Opening YouTube."
            return CommandResolution.LocalAction(
                action = AssistantIntentAction.OpenYouTubeHome,
                executionType = CommandExecutionType.YOUTUBE_PLAY_SEARCH,
                actionLabel = "Open YouTube",
                spokenReply = reply,
                languageTag = if (bangla) "bn" else "en",
                confidence = 0.94f,
            )
        }

        if (mentionsYouTube && stripped.isNotBlank()) {
            val reply = if (bangla) {
                "ইউটিউবে \"$stripped\" খুঁজে চালাচ্ছি।"
            } else {
                "Opening YouTube and searching for $stripped."
            }
            return CommandResolution.LocalAction(
                action = AssistantIntentAction.YouTubeSearchAndPlay(stripped),
                executionType = CommandExecutionType.YOUTUBE_PLAY_SEARCH,
                actionLabel = "YouTube: $stripped",
                spokenReply = reply,
                languageTag = if (bangla) "bn" else "en",
                confidence = 0.97f,
            )
        }

        val hasSongOrVideoHint = MEDIA_NOUNS.any { normalized.contains(it) }
        if (mentionsPlayVerb && hasSongOrVideoHint && stripped.isNotBlank()) {
            val reply = if (bangla) {
                "ইউটিউবে \"$stripped\" চালাচ্ছি।"
            } else {
                "Playing $stripped on YouTube."
            }
            return CommandResolution.LocalAction(
                action = AssistantIntentAction.YouTubeSearchAndPlay(stripped),
                executionType = CommandExecutionType.YOUTUBE_PLAY_SEARCH,
                actionLabel = "YouTube: $stripped",
                spokenReply = reply,
                languageTag = if (bangla) "bn" else "en",
                confidence = 0.90f,
            )
        }

        return null
    }

    private fun stripCommandNoise(raw: String): String {
        var text = raw.trim()
        val noisePatterns = listOf(
            "(?i)\\b(please|hey|ok|slm|nova|orion|can you|could you|plz)\\b",
            "(?i)\\b(open|launch|start|go to|run|play|watch|listen to|search|find|on|in|for|and|then)\\b",
            "(?i)\\b(youtube|utube|you tube|yt)\\b",
            "(?i)\\b(kholo|khulo|open koro|chalu koro|chalao|sunao|shunao|dekhao|search koro|play koro|ar|ebong|er|te|e)\\b",
            "(ইউটিউব|ইয়ুটিউব|ইউটিউবে|খোলো|খুলো|ওপেন করো|ওপেন|চালু করো|চালাও|বাজাও|দেখাও|সার্চ করো|খোঁজো|আর|এবং|দিয়ে|থেকে|এর|এ)",
        )
        for (pattern in noisePatterns) {
            text = text.replace(Regex(pattern), " ")
        }
        return text.replace(Regex("\\s+"), " ").trim(' ', ',', '.', '।', '-', ':')
    }

    private fun parseAlarmCommand(
        normalized: String,
        bangla: Boolean,
    ): CommandResolution.LocalAction? {
        val isAlarm = ALARM_TRIGGERS.any { normalized.contains(it) }
        if (!isAlarm) return null

        val latinized = FuzzyMatcher.transliterateBanglaToLatin(normalized)
        val timeRegex = Regex("(\\d{1,2})\\s*[:.\\s]?\\s*(\\d{1,2})?")
        val match = timeRegex.find(latinized)
        val rawHour = match?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 7
        val rawMinute = match?.groupValues?.getOrNull(2)?.toIntOrNull() ?: 0
        val isPm = normalized.contains("pm") || normalized.contains("বিকাল") ||
            normalized.contains("সন্ধ্যা") || normalized.contains("রাত")
        val hour = when {
            isPm && rawHour in 1..11 -> rawHour + 12
            else -> rawHour.coerceIn(0, 23)
        }
        val minute = rawMinute.coerceIn(0, 59)
        val formattedTime = "%02d:%02d".format(hour, minute)
        val reply = if (bangla) {
            "$formattedTime টার জন্য অ্যালার্ম সেট করছি।"
        } else {
            "Setting an alarm for $formattedTime."
        }
        return CommandResolution.LocalAction(
            action = AssistantIntentAction.SetAlarm(hour, minute),
            executionType = CommandExecutionType.DEVICE_UTILITY,
            actionLabel = "Alarm $formattedTime",
            spokenReply = reply,
            languageTag = if (bangla) "bn" else "en",
            confidence = 0.91f,
        )
    }

    private fun parseDialCommand(
        normalized: String,
        bangla: Boolean,
    ): CommandResolution.LocalAction? {
        val isCall = CALL_TRIGGERS.any { normalized.contains(it) }
        if (!isCall) return null

        val latinized = FuzzyMatcher.transliterateBanglaToLatin(normalized)
        val digits = latinized.filter { it.isDigit() || it == '+' }
        if (digits.length < 3) return null

        val reply = if (bangla) "$digits নম্বরে ডায়ালার খুলছি।" else "Opening dialer for $digits."
        return CommandResolution.LocalAction(
            action = AssistantIntentAction.DialPhone(digits),
            executionType = CommandExecutionType.DEVICE_UTILITY,
            actionLabel = "Dial $digits",
            spokenReply = reply,
            languageTag = if (bangla) "bn" else "en",
            confidence = 0.92f,
        )
    }

    private fun parseSettingsCommand(
        normalized: String,
        bangla: Boolean,
    ): CommandResolution.LocalAction? {
        val section = when {
            WIFI_TRIGGERS.any { normalized.contains(it) } &&
                (normalized.contains("open") || normalized.contains("setting") ||
                    normalized.contains("খোল") || normalized.contains("khol") ||
                    normalized.contains("on") || normalized.contains("turn")) -> SettingsSection.WIFI
            BLUETOOTH_TRIGGERS.any { normalized.contains(it) } &&
                (normalized.contains("open") || normalized.contains("setting") ||
                    normalized.contains("খোল") || normalized.contains("khol") ||
                    normalized.contains("on") || normalized.contains("turn")) -> SettingsSection.BLUETOOTH
            normalized.contains("display setting") || normalized.contains("brightness") -> SettingsSection.DISPLAY
            normalized.contains("sound setting") || normalized.contains("volume setting") -> SettingsSection.SOUND
            SETTINGS_TRIGGERS.any { normalized.contains(it) } -> SettingsSection.MAIN
            else -> null
        } ?: return null

        val label = when (section) {
            SettingsSection.WIFI -> "Wi-Fi Settings"
            SettingsSection.BLUETOOTH -> "Bluetooth Settings"
            SettingsSection.DISPLAY -> "Display Settings"
            SettingsSection.SOUND -> "Sound Settings"
            SettingsSection.MAIN -> "Device Settings"
        }
        val reply = if (bangla) "$label খুলছি।" else "Opening $label."
        return CommandResolution.LocalAction(
            action = AssistantIntentAction.OpenSettings(section),
            executionType = CommandExecutionType.DEVICE_UTILITY,
            actionLabel = label,
            spokenReply = reply,
            languageTag = if (bangla) "bn" else "en",
            confidence = 0.90f,
        )
    }

    private fun parseWebSearchCommand(
        raw: String,
        normalized: String,
        bangla: Boolean,
    ): CommandResolution.LocalAction? {
        val isSearch = SEARCH_TRIGGERS.any { normalized.contains(it) }
        if (!isSearch) return null

        var query = raw
        val prefixes = listOf(
            "(?i)\\b(google search|search google for|search on google|search for|google|search|web search)\\b",
            "(?i)\\b(google e|search koro|khujo)\\b",
            "(গুগলে সার্চ করো|গুগল সার্চ|সার্চ করো|খোঁজো|গুগল)",
        )
        for (pattern in prefixes) {
            query = query.replace(Regex(pattern), " ")
        }
        query = query.replace(Regex("\\s+"), " ").trim()
        if (query.isBlank()) return null

        val reply = if (bangla) "গুগলে \"$query\" খুঁজছি।" else "Searching Google for $query."
        return CommandResolution.LocalAction(
            action = AssistantIntentAction.WebSearch(query),
            executionType = CommandExecutionType.WEB_SEARCH,
            actionLabel = "Search: $query",
            spokenReply = reply,
            languageTag = if (bangla) "bn" else "en",
            confidence = 0.89f,
        )
    }

    private fun parseAppLaunchCommand(
        normalized: String,
        installedApps: List<InstalledAppInfo>,
        bangla: Boolean,
    ): CommandResolution.LocalAction? {
        val hasLaunchVerb = LAUNCH_VERBS.any { normalized.contains(it) }
        val candidateText = stripLaunchVerbs(normalized)

        if (!hasLaunchVerb && candidateText.split(" ").size > 2) return null
        if (candidateText.isBlank()) return null

        val matchedApp = findBestInstalledApp(candidateText, installedApps) ?: return null
        val reply = if (bangla) "${matchedApp.appName} খুলছি।" else "Opening ${matchedApp.appName}."
        return CommandResolution.LocalAction(
            action = AssistantIntentAction.LaunchApp(matchedApp),
            executionType = CommandExecutionType.OPEN_APP,
            actionLabel = "Open ${matchedApp.appName}",
            spokenReply = reply,
            languageTag = if (bangla) "bn" else "en",
            confidence = if (hasLaunchVerb) 0.93f else 0.85f,
        )
    }

    private fun stripLaunchVerbs(normalized: String): String {
        var text = normalized
        val verbs = listOf(
            "open", "launch", "start", "run", "please", "app", "application",
            "kholo", "khulo", "open koro", "chalu koro", "chalao",
            "খোলো", "খুলো", "ওপেন করো", "ওপেন", "চালু করো", "চালাও", "অ্যাপ", "দাও", "করো",
        )
        for (v in verbs) {
            text = text.replace(Regex("(?i)\\b${Regex.escape(v)}\\b"), " ")
            text = text.replace(v, " ")
        }
        return text.replace(Regex("\\s+"), " ").trim()
    }

    private fun matchesAnyPhrase(normalized: String, phrases: List<String>): Boolean {
        return phrases.any { phrase ->
            normalized.contains(phrase) || FuzzyMatcher.similarity(normalized, phrase) >= 0.82f
        }
    }

    private fun isBanglaOrBanglish(text: String): Boolean {
        if (FuzzyMatcher.containsBanglaScript(text)) return true
        val lower = text.lowercase()
        return BANGLISH_KEYWORDS.any { lower.contains(it) }
    }

    private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

    companion object {
        private val YOUTUBE_ALIASES = listOf(
            "youtube", "utube", "you tube", "yt", "ইউটিউব", "ইয়ুটিউব", "ইউটিউবে",
        )
        private val PLAY_VERBS = listOf(
            "play", "watch", "listen", "chalao", "bajao", "sunao", "shunao", "চালাও", "বাজাও", "শোনাও", "দেখাও",
        )
        private val MEDIA_NOUNS = listOf(
            "song", "songs", "music", "video", "videos", "gaan", "gan", "natok", "movie",
            "গান", "মিউজিক", "ভিডিও", "নাটক", "সিনেমা",
        )
        private val LAUNCH_VERBS = listOf(
            "open", "launch", "start", "run", "kholo", "khulo", "chalu", "খোলো", "খুলো", "ওপেন", "চালু",
        )
        private val BACK_TRIGGERS = listOf(
            "go back", "navigate back", "press back", "ব্যাক যাও", "ব্যাক করো", "পিছনে যাও", "back jao", "back koro",
        )
        private val HOME_TRIGGERS = listOf(
            "go home", "home screen", "go to home", "হোমে যাও", "হোম স্ক্রিন", "home e jao",
        )
        private val RECENTS_TRIGGERS = listOf(
            "recent apps", "open recents", "show recents", "রিসেন্ট অ্যাপস", "রিসেন্ট দেখাও",
        )
        private val NOTIFICATION_TRIGGERS = listOf(
            "open notifications", "show notifications", "notification panel", "নোটিফিকেশন দেখাও", "নোটিফিকেশন খোলো",
        )
        private val QUICK_SETTINGS_TRIGGERS = listOf(
            "quick settings", "কুইক সেটিংস",
        )
        private val SCREENSHOT_TRIGGERS = listOf(
            "take screenshot", "take a screenshot", "capture screen", "স্ক্রিনশট নাও", "স্ক্রিনশট",
        )
        private val TIME_TRIGGERS = listOf(
            "what time", "current time", "tell me the time", "time now",
            "কয়টা বাজে", "কটা বাজে", "সময় কত", "এখন কয়টা", "koyta baje", "kota baje", "somoy koto",
        )
        private val DATE_TRIGGERS = listOf(
            "today date", "today's date", "what day is it", "what is the date",
            "আজকের তারিখ", "আজ কি বার", "আজকে কি বার", "কত তারিখ", "ajker tarikh", "aj ki bar",
        )
        private val BATTERY_TRIGGERS = listOf(
            "battery", "charge level", "how much charge",
            "ব্যাটারি", "চার্জ কত", "battery koto",
        )
        private val ALARM_TRIGGERS = listOf(
            "set alarm", "set an alarm", "wake me", "alarm", "অ্যালার্ম", "এলার্ম",
        )
        private val CALL_TRIGGERS = listOf(
            "call ", "dial ", "phone ", "কল করো", "ডায়াল", "ফোন করো",
        )
        private val WIFI_TRIGGERS = listOf("wifi", "wi-fi", "ওয়াইফাই", "ওয়াই-ফাই")
        private val BLUETOOTH_TRIGGERS = listOf("bluetooth", "ব্লুটুথ")
        private val SETTINGS_TRIGGERS = listOf("open settings", "settings", "সেটিংস", "setting kholo")
        private val CAMERA_TRIGGERS = listOf("open camera", "camera", "ক্যামেরা", "camra")
        private val SEARCH_TRIGGERS = listOf(
            "google search", "search google", "search for", "search on google",
            "গুগলে সার্চ", "সার্চ করো", "খোঁজো", "search koro",
        )
        private val BANGLISH_KEYWORDS = listOf(
            "kholo", "khulo", "koro", "chalao", "bajao", "koyta", "baje", "tarikh",
            "koto", "gaan", "ami", "tumi", "kemon", "acho", "dhonnobad", "bangla", "jao",
        )

        private val APP_ALIAS_MAP: Map<String, List<String>> = mapOf(
            "youtube" to listOf("youtube", "utube", "you tube", "yt", "ইউটিউব", "ইয়ুটিউব"),
            "whatsapp" to listOf("whatsapp", "watsap", "whatsap", "whats up", "হোয়াটসঅ্যাপ", "হোয়াটস অ্যাপ"),
            "facebook" to listOf("facebook", "fesbuk", "fasebook", "fb", "ফেসবুক"),
            "instagram" to listOf("instagram", "insta", "instagam", "ইন্সটাগ্রাম", "ইনস্টাগ্রাম"),
            "chrome" to listOf("chrome", "google chrome", "krome", "ক্রোম"),
            "gmail" to listOf("gmail", "email", "জিমেইল"),
            "maps" to listOf("maps", "google maps", "map", "ম্যাপস", "ম্যাপ"),
            "spotify" to listOf("spotify", "spottify", "স্পটিফাই"),
            "messenger" to listOf("messenger", "mesenger", "মেসেঞ্জার"),
            "telegram" to listOf("telegram", "tele", "টেলিগ্রাম"),
            "play store" to listOf("play store", "playstore", "প্লে স্টোর"),
            "calculator" to listOf("calculator", "calc", "ক্যালকুলেটর"),
            "calendar" to listOf("calendar", "calender", "ক্যালেন্ডার"),
            "clock" to listOf("clock", "ghori", "ঘড়ি"),
            "contacts" to listOf("contacts", "contact", "কন্টাক্ট"),
            "messages" to listOf("messages", "sms", "মেসেজ"),
            "tiktok" to listOf("tiktok", "tik tok", "টিকটক"),
            "camera" to listOf("camera", "camra", "ক্যামেরা"),
        )
    }
}
