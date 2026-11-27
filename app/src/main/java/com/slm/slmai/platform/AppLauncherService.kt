package com.slm.slmai.platform

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.provider.AlarmClock
import android.provider.MediaStore
import android.provider.Settings
import com.slm.slmai.domain.command.AccessibilityActionType
import com.slm.slmai.domain.command.AssistantIntentAction
import com.slm.slmai.domain.command.FuzzyMatcher
import com.slm.slmai.domain.command.SettingsSection
import com.slm.slmai.domain.model.InstalledAppInfo
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ActionExecutionOutcome(
    val success: Boolean,
    val message: String,
)

class AppLauncherService(private val context: Context) {

    fun getInstalledLaunchableApps(): List<InstalledAppInfo> {
        val pm = context.packageManager
        val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(
                mainIntent,
                PackageManager.ResolveInfoFlags.of(0L),
            )
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(mainIntent, 0)
        }

        val myPackage = context.packageName
        return resolveInfos
            .asSequence()
            .filter { it.activityInfo?.packageName != myPackage }
            .mapNotNull { info ->
                val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                val label = info.loadLabel(pm)?.toString()?.trim().orEmpty()
                if (label.isEmpty()) return@mapNotNull null
                InstalledAppInfo(
                    packageName = pkg,
                    appName = label,
                    normalizedName = FuzzyMatcher.normalize(label),
                )
            }
            .distinctBy { it.packageName }
            .sortedBy { it.appName.lowercase(Locale.ROOT) }
            .toList()
    }

    fun execute(action: AssistantIntentAction, isBangla: Boolean): ActionExecutionOutcome {
        return when (action) {
            is AssistantIntentAction.LaunchApp -> launchPackage(action.app, isBangla)
            is AssistantIntentAction.YouTubeSearchAndPlay -> launchYouTubeSearch(action.query, isBangla)
            AssistantIntentAction.OpenYouTubeHome -> launchYouTubeHome(isBangla)
            is AssistantIntentAction.WebSearch -> launchWebSearch(action.query, isBangla)
            is AssistantIntentAction.OpenSettings -> launchSettings(action.section, isBangla)
            is AssistantIntentAction.SetAlarm -> setAlarm(action.hour, action.minute, isBangla)
            is AssistantIntentAction.DialPhone -> dialNumber(action.number, isBangla)
            is AssistantIntentAction.AccessibilityControl -> performAccessibility(action.control, isBangla)
            AssistantIntentAction.OpenCamera -> openCamera(isBangla)
            AssistantIntentAction.SpeakTime -> ActionExecutionOutcome(true, formatCurrentTime(isBangla))
            AssistantIntentAction.SpeakDate -> ActionExecutionOutcome(true, formatCurrentDate(isBangla))
            AssistantIntentAction.SpeakBattery -> ActionExecutionOutcome(true, readBatteryStatus(isBangla))
        }
    }

    private fun performAccessibility(
        control: AccessibilityActionType,
        isBangla: Boolean,
    ): ActionExecutionOutcome {
        if (!SlmAccessibilityService.isServiceEnabled(context)) {
            val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(intent) }
            return ActionExecutionOutcome(
                false,
                if (isBangla) {
                    "এই ভয়েস কমান্ডের জন্য Accessibility সেটিংস থেকে SLM AI চালু করুন।"
                } else {
                    "Please enable SLM AI in Accessibility Settings to use hands-free navigation."
                },
            )
        }

        val actionId = when (control) {
            AccessibilityActionType.BACK -> AccessibilityService.GLOBAL_ACTION_BACK
            AccessibilityActionType.HOME -> AccessibilityService.GLOBAL_ACTION_HOME
            AccessibilityActionType.RECENTS -> AccessibilityService.GLOBAL_ACTION_RECENTS
            AccessibilityActionType.NOTIFICATIONS -> AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS
            AccessibilityActionType.QUICK_SETTINGS -> AccessibilityService.GLOBAL_ACTION_QUICK_SETTINGS
            AccessibilityActionType.SCREENSHOT ->
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    AccessibilityService.GLOBAL_ACTION_TAKE_SCREENSHOT
                } else {
                    return ActionExecutionOutcome(
                        false,
                        if (isBangla) "এই অ্যান্ড্রয়েড ভার্সনে ভয়েস স্ক্রিনশট সমর্থিত নয়।" else "Voice screenshot requires Android 9+.",
                    )
                }
        }

        val ok = SlmAccessibilityService.performGlobal(actionId)
        return ActionExecutionOutcome(
            ok,
            if (ok) {
                if (isBangla) "সম্পন্ন হয়েছে।" else "Done."
            } else {
                if (isBangla) "অ্যাক্সেসিবিলিটি অ্যাকশন চালানো যায়নি।" else "Could not perform accessibility action."
            },
        )
    }

    private fun launchPackage(app: InstalledAppInfo, isBangla: Boolean): ActionExecutionOutcome {
        val launchIntent = context.packageManager.getLaunchIntentForPackage(app.packageName)
        return if (launchIntent != null) {
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching {
                context.startActivity(launchIntent)
                ActionExecutionOutcome(
                    true,
                    if (isBangla) "${app.appName} খুলছি।" else "Opening ${app.appName}.",
                )
            }.getOrElse {
                ActionExecutionOutcome(
                    false,
                    if (isBangla) "${app.appName} খোলা যায়নি।" else "Could not open ${app.appName}.",
                )
            }
        } else {
            ActionExecutionOutcome(
                false,
                if (isBangla) "${app.appName} চালু করা সম্ভব হয়নি।" else "${app.appName} cannot be launched.",
            )
        }
    }

    private fun launchYouTubeSearch(query: String, isBangla: Boolean): ActionExecutionOutcome {
        val encoded = Uri.encode(query)
        val ytPackage = "com.google.android.youtube"

        val searchIntent = Intent(Intent.ACTION_SEARCH).apply {
            setPackage(ytPackage)
            putExtra("query", query)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (searchIntent.resolveActivity(context.packageManager) != null) {
            val started = runCatching { context.startActivity(searchIntent) }.isSuccess
            if (started) {
                return ActionExecutionOutcome(
                    true,
                    if (isBangla) "ইউটিউবে \"$query\" খুঁজে চালাচ্ছি।" else "Searching YouTube for \"$query\".",
                )
            }
        }

        val webIntent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://www.youtube.com/results?search_query=$encoded"),
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(webIntent)
            ActionExecutionOutcome(
                true,
                if (isBangla) "ইউটিউবে \"$query\" খুলছি।" else "Opening YouTube results for \"$query\".",
            )
        }.getOrElse {
            ActionExecutionOutcome(
                false,
                if (isBangla) "ইউটিউব বা ব্রাউজার পাওয়া যায়নি।" else "No app available to open YouTube results.",
            )
        }
    }

    private fun launchYouTubeHome(isBangla: Boolean): ActionExecutionOutcome {
        val ytLaunch = context.packageManager.getLaunchIntentForPackage("com.google.android.youtube")
        if (ytLaunch != null) {
            ytLaunch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (runCatching { context.startActivity(ytLaunch) }.isSuccess) {
                return ActionExecutionOutcome(true, if (isBangla) "ইউটিউব খুলছি।" else "Opening YouTube.")
            }
        }
        val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://m.youtube.com")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(webIntent)
            ActionExecutionOutcome(true, if (isBangla) "ইউটিউব খুলছি।" else "Opening YouTube.")
        }.getOrElse {
            ActionExecutionOutcome(false, if (isBangla) "ইউটিউব খোলা যায়নি।" else "Unable to open YouTube.")
        }
    }

    private fun launchWebSearch(query: String, isBangla: Boolean): ActionExecutionOutcome {
        val url = "https://www.google.com/search?q=${Uri.encode(query)}"
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            ActionExecutionOutcome(
                true,
                if (isBangla) "গুগলে \"$query\" খুঁজছি।" else "Searching Google for \"$query\".",
            )
        }.getOrElse {
            ActionExecutionOutcome(false, if (isBangla) "ব্রাউজার খোলা যায়নি।" else "No browser found.")
        }
    }

    private fun launchSettings(section: SettingsSection, isBangla: Boolean): ActionExecutionOutcome {
        val actionName = when (section) {
            SettingsSection.WIFI -> Settings.ACTION_WIFI_SETTINGS
            SettingsSection.BLUETOOTH -> Settings.ACTION_BLUETOOTH_SETTINGS
            SettingsSection.DISPLAY -> Settings.ACTION_DISPLAY_SETTINGS
            SettingsSection.SOUND -> Settings.ACTION_SOUND_SETTINGS
            SettingsSection.MAIN -> Settings.ACTION_SETTINGS
        }
        val intent = Intent(actionName).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
        return runCatching {
            context.startActivity(intent)
            ActionExecutionOutcome(true, if (isBangla) "সেটিংস খুলছি।" else "Opening system settings.")
        }.getOrElse {
            ActionExecutionOutcome(false, if (isBangla) "সেটিংস খোলা যায়নি।" else "Unable to open settings.")
        }
    }

    private fun setAlarm(hour: Int, minute: Int, isBangla: Boolean): ActionExecutionOutcome {
        val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
            putExtra(AlarmClock.EXTRA_HOUR, hour)
            putExtra(AlarmClock.EXTRA_MINUTES, minute)
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val formatted = "%02d:%02d".format(hour, minute)
        return runCatching {
            context.startActivity(intent)
            ActionExecutionOutcome(
                true,
                if (isBangla) "$formatted টার অ্যালার্ম খুলছি।" else "Setting alarm for $formatted.",
            )
        }.getOrElse {
            ActionExecutionOutcome(false, if (isBangla) "ক্লক অ্যাপ পাওয়া যায়নি।" else "No clock app available.")
        }
    }

    private fun dialNumber(number: String, isBangla: Boolean): ActionExecutionOutcome {
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            ActionExecutionOutcome(true, if (isBangla) "$number ডায়াল করছি।" else "Opening dialer for $number.")
        }.getOrElse {
            ActionExecutionOutcome(false, if (isBangla) "ডায়ালার পাওয়া যায়নি।" else "No dialer app found.")
        }
    }

    private fun openCamera(isBangla: Boolean): ActionExecutionOutcome {
        val intent = Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            ActionExecutionOutcome(true, if (isBangla) "ক্যামেরা খুলছি।" else "Opening Camera.")
        }.getOrElse {
            ActionExecutionOutcome(false, if (isBangla) "ক্যামেরা খোলা যায়নি।" else "No camera app available.")
        }
    }

    private fun formatCurrentTime(isBangla: Boolean): String {
        val locale = if (isBangla) Locale("bn", "BD") else Locale.getDefault()
        val time = SimpleDateFormat("h:mm a", locale).format(Date())
        return if (isBangla) "এখন সময় $time।" else "The current time is $time."
    }

    private fun formatCurrentDate(isBangla: Boolean): String {
        val locale = if (isBangla) Locale("bn", "BD") else Locale.getDefault()
        val date = SimpleDateFormat("EEEE, d MMMM yyyy", locale).format(Date())
        return if (isBangla) "আজকের তারিখ $date।" else "Today is $date."
    }

    private fun readBatteryStatus(isBangla: Boolean): String {
        val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        val pct = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: -1
        val charging = bm?.isCharging == true
        return if (pct >= 0) {
            if (isBangla) {
                val state = if (charging) "চার্জ হচ্ছে" else "চার্জ হচ্ছে না"
                "আপনার ফোনের ব্যাটারি $pct শতাংশ ($state)।"
            } else {
                val state = if (charging) "and currently charging" else "and not charging"
                "Your battery is at $pct percent $state."
            }
        } else {
            if (isBangla) "ব্যাটারির তথ্য পড়া যায়নি।" else "Battery status is unavailable on this device."
        }
    }
}
