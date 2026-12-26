package com.youssef.wakeupme.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import com.youssef.wakeupme.data.MissionType
import java.util.Locale

/** True while the app is showing Arabic. Provided once at the root. */
val LocalArabic = compositionLocalOf { false }

private val AR: Map<String, String> = mapOf(
    // Alarm tab
    "ALARM" to "المنبه",
    "No alarms yet" to "لا توجد منبهات بعد",
    "Tap + to set one. Pick a mission when you set it: maths, typing or shaking." to
        "اضغط + لإضافة منبه. اختر مهمة عند الإعداد: حساب أو كتابة أو رجّ الهاتف.",
    "No alarm set" to "لا يوجد منبه مضبوط",
    "Set one and pick the mission that turns it off." to "اضبط منبهاً واختر المهمة التي توقفه.",
    "Alarm in %s" to "المنبه بعد %s",
    "Delete alarm" to "حذف المنبه",
    "Turn back on for %s" to "يعود في %s",
    "Set alarm" to "ضبط المنبه",
    "Edit alarm" to "تعديل المنبه",
    "Sound" to "الصوت",
    "Default alarm sound" to "نغمة المنبه الافتراضية",
    "Alarm sound" to "نغمة المنبه",
    "Vibration" to "الاهتزاز",
    "Silent" to "صامت",
    "Snooze" to "التأجيل",
    "Snooze length" to "مدة التأجيل",
    "Alarm group" to "مجموعة المنبه",
    "Alarm background" to "خلفية المنبه",
    "Mission to stop it" to "مهمة إيقافه",
    "Wake up" to "استيقظ",
    "Save alarm" to "حفظ المنبه",
    "Save changes" to "حفظ التعديلات",
    "%d minutes" to "%d دقيقة",
    "Maths mission" to "مهمة الحساب",
    "Off for this alarm" to "مغلقة لهذا المنبه",
    "On for this alarm" to "مفتوحة لهذا المنبه",
    "Repeat" to "التكرار",
    "Pick dates" to "اختيار تواريخ",
    "Clear dates" to "مسح التواريخ",
    "Off" to "متوقف",
    "5 minutes" to "5 دقائق",
    "10 minutes" to "10 دقائق",
    "15 minutes" to "15 دقيقة",
    "20 minutes" to "20 دقيقة",
    // Settings
    "Settings" to "الإعدادات",
    "Theme" to "المظهر",
    "Dark" to "داكن",
    "Light" to "فاتح",
    "Language" to "اللغة",
    "English" to "English",
    "العربية" to "العربية",
    "Close" to "إغلاق",
    "Cancel" to "إلغاء",
    "Done" to "تم",
    "Allow" to "السماح",
    "Open" to "فتح",
    "Two quick permissions" to "إذنان سريعان",
    "The alarm needs these to ring on time and to light up your lock screen." to
        "يحتاج المنبه إلى هذين الإذنين ليرن في وقته ويضيء شاشة القفل.",
    "Allow notifications" to "السماح بالإشعارات",
    "Allow alarms and reminders" to "السماح بالمنبهات والتذكيرات",
    "Allow full-screen alarm" to "السماح بالمنبه بشاشة كاملة",
    // stored values shown to the user
    "Default" to "افتراضي",
    "Work" to "العمل",
    "Weekend" to "نهاية الأسبوع",
    "Travel" to "السفر",
    "Forest" to "غابة",
    "Night" to "ليل",
    "Warm" to "دافئ",
    "Once" to "مرة واحدة",
    "Every day" to "كل يوم",
    // vibration patterns
    "Basic call" to "رنة أساسية",
    "Heartbeat" to "نبض",
    "Medium" to "متوسط",
    "Short" to "قصير",
    "Ticktock" to "تِك توك",
    "Waltz" to "فالس",
    "Zig-zig-zig" to "زِج زِج زِج",
    "Long buzz" to "اهتزاز طويل",
    "Pulse" to "نبضة",
    "Rapid" to "سريع",
    "Wave" to "موجة",
    "Alarm clock" to "ساعة منبه",
    // missions
    "Maths problem" to "مسألة حساب",
    "Solve three sums" to "حل ثلاث مسائل",
    "Type a sentence" to "اكتب جملة",
    "Copy the sentence exactly" to "انسخ الجملة كما هي",
    "Shake the phone" to "رجّ الهاتف",
    "Shake it until the ring fills" to "رجّه حتى يكتمل الشريط",
    "Solve %d sums to stop the alarm" to "حل %d مسائل لإيقاف المنبه",
    "%d / %d done" to "%d / %d تم",
    "Not right. Try again." to "غير صحيح. حاول مرة أخرى.",
    "Clear" to "مسح",
    "Enter" to "إدخال",
    "Type this sentence exactly" to "اكتب هذه الجملة بالضبط",
    "Type here" to "اكتب هنا",
    "Correct" to "صحيح",
    "%d of %d characters" to "%d من %d حرف",
    "Give me another sentence" to "أعطني جملة أخرى",
    "Shake the phone to stop the alarm" to "رجّ الهاتف لإيقاف المنبه",
    "of %d shakes" to "من %d رجّة",
    "Hold the phone and shake it firmly, back and forth." to "امسك الهاتف ورجّه بقوة ذهاباً وإياباً.",
    // timer
    "Timer" to "المؤقت",
    "Set a countdown. It rings when it reaches zero." to "اضبط عدّاً تنازلياً، وسيرن عند وصوله إلى صفر.",
    "Start" to "ابدأ",
    "Running" to "يعمل",
    "Paused" to "متوقف مؤقتاً",
    "Pause" to "إيقاف مؤقت",
    "Resume" to "متابعة",
    "Reset" to "تصفير",
    "When the timer ends the alarm rings until you stop it." to "عند انتهاء المؤقت يرن المنبه حتى توقفه.",
    // stopwatch
    "Stopwatch" to "ساعة الإيقاف",
    "Lap" to "لفة",
    "Stop" to "إيقاف",
    "Lap %d" to "لفة %d",
    // world clock
    "World Clock" to "ساعة العالم",
    "Tap a city to add or remove it." to "اضغط على مدينة لإضافتها أو حذفها.",
    "Cities" to "المدن",
    "Add" to "إضافة",
    "Added" to "مضافة",
    "Same time" to "نفس التوقيت",
    "Tomorrow" to "غداً",
    "Yesterday" to "أمس",
    "Today" to "اليوم",
    "Remove %s" to "حذف %s",
    // ringing screen
    "WAKE UP ME" to "أيقظني",
    "TIME'S UP" to "انتهى الوقت",
    "Time's up" to "انتهى الوقت",
    "Your countdown has finished." to "انتهى العدّ التنازلي.",
    "Stop the sound when you are ready." to "أوقف الصوت عندما تكون جاهزاً.",
    "This alarm is no longer in the list." to "هذا المنبه لم يعد في القائمة.",
    "This alarm only stops when the mission is done." to "هذا المنبه لا يتوقف إلا بعد إنجاز المهمة.",
    "Finish the mission to stop the alarm" to "أنجز المهمة لإيقاف المنبه",
    "Snooze %d minutes" to "تأجيل %d دقيقة",
    "Alarm" to "منبه",
    "Wake up me" to "أيقظني",
    "Alarms" to "المنبهات",
    "Alarms that only stop when the mission is done" to "منبهات لا تتوقف إلا بعد إنجاز المهمة",
    "Your timer has finished." to "انتهى المؤقت.",
    "Finish your mission to stop this alarm." to "أنجز مهمتك لإيقاف هذا المنبه.",
    "Dismiss" to "إيقاف"
)

@Composable
fun tr(en: String, vararg args: Any?): String {
    val base = if (LocalArabic.current) AR[en] ?: en else en
    return if (args.isEmpty()) base else String.format(Locale.US, base, *args)
}

fun trIn(arabic: Boolean, en: String, vararg args: Any?): String {
    val base = if (arabic) AR[en] ?: en else en
    return if (args.isEmpty()) base else String.format(Locale.US, base, *args)
}

@Composable
fun missionTitle(type: MissionType): String = tr(type.title)

@Composable
fun missionBlurb(type: MissionType): String = tr(type.blurb)

private val DAY_LETTERS_EN = listOf("S", "M", "T", "W", "T", "F", "S")
private val DAY_LETTERS_AR = listOf("ح", "ن", "ث", "ر", "خ", "ج", "س")
private val DAY_SHORT_EN = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
private val DAY_SHORT_AR = listOf("أحد", "اثن", "ثلا", "أرب", "خمي", "جمع", "سبت")

/** Letter for a Calendar day-of-week (1 = Sunday). */
@Composable
fun dayLetter(calendarDay: Int): String {
    val list = if (LocalArabic.current) DAY_LETTERS_AR else DAY_LETTERS_EN
    return list[(calendarDay - 1).coerceIn(0, 6)]
}

/** "Every day", "Once" or the chosen days. */
@Composable
fun daysLabel(days: Set<Int>): String {
    if (days.isEmpty()) return tr("Once")
    if (days.size == 7) return tr("Every day")
    val list = if (LocalArabic.current) DAY_SHORT_AR else DAY_SHORT_EN
    return days.sorted().joinToString(" ") { list[(it - 1).coerceIn(0, 6)] }
}

@Composable
fun amPm(hour24: Int): String =
    if (LocalArabic.current) (if (hour24 < 12) "ص" else "م")
    else (if (hour24 < 12) "AM" else "PM")

@Composable
fun amPmItems(): List<String> =
    if (LocalArabic.current) listOf("ص", "م") else listOf("AM", "PM")

/** "13 hours 47 minutes" / "13 ساعة و47 دقيقة". */
@Composable
fun untilLabel(untilMillis: Long): String {
    val arabic = LocalArabic.current
    val total = ((untilMillis - System.currentTimeMillis()) / 60_000L).coerceAtLeast(0)
    val days = total / 1440
    val hours = (total % 1440) / 60
    val minutes = total % 60
    val parts = ArrayList<String>(3)
    if (arabic) {
        if (days > 0) parts.add(if (days == 1L) "يوم" else "$days أيام")
        if (hours > 0) parts.add(if (hours == 1L) "ساعة" else "$hours ساعة")
        if (minutes > 0 || parts.isEmpty()) parts.add(if (minutes == 1L) "دقيقة" else "$minutes دقيقة")
        return parts.joinToString(" و")
    }
    if (days > 0) parts.add("$days ${if (days == 1L) "day" else "days"}")
    if (hours > 0) parts.add("$hours ${if (hours == 1L) "hour" else "hours"}")
    if (minutes > 0 || parts.isEmpty()) parts.add("$minutes ${if (minutes == 1L) "minute" else "minutes"}")
    return parts.joinToString(" ")
}

@Composable
fun longDateLabel(millis: Long): String {
    val locale = if (LocalArabic.current) Locale.forLanguageTag("ar") else Locale.US
    val pattern = if (LocalArabic.current) "EEEE، d MMMM" else "EEEE, MMMM d"
    return java.time.Instant.ofEpochMilli(millis)
        .atZone(java.time.ZoneId.systemDefault())
        .format(java.time.format.DateTimeFormatter.ofPattern(pattern, locale))
}

@Composable
fun shortDateLabel(millis: Long): String {
    val locale = if (LocalArabic.current) Locale.forLanguageTag("ar") else Locale.US
    val pattern = if (LocalArabic.current) "d MMMM" else "MMMM d"
    return java.time.Instant.ofEpochMilli(millis)
        .atZone(java.time.ZoneId.systemDefault())
        .format(java.time.format.DateTimeFormatter.ofPattern(pattern, locale))
}

/** Date shown on a chip for a specific-date alarm, e.g. "13 ديسمبر". */
@Composable
fun chipDate(isoDate: String): String = chipDateIn(LocalArabic.current, isoDate)

fun chipDateIn(arabic: Boolean, isoDate: String): String {
    return try {
        val date = java.time.LocalDate.parse(isoDate)
        val locale = if (arabic) Locale.forLanguageTag("ar") else Locale.US
        val pattern = if (arabic) "d MMM" else "MMM d"
        date.format(java.time.format.DateTimeFormatter.ofPattern(pattern, locale))
    } catch (t: Throwable) {
        isoDate
    }
}

private val SENTENCES_EN = listOf(
    "I am awake and I am ready for the day.",
    "The morning is quiet and the street is still asleep.",
    "I will get out of bed and open the window now.",
    "Water, sunlight and a deep breath wake me up.",
    "Today I start early and I finish what I start.",
    "My alarm rings and I choose to stand up.",
    "The sun is already up and so am I.",
    "I am not tired, I am only still waking up."
)

private val SENTENCES_AR = listOf(
    "أنا مستيقظ وجاهز لبدء يومي.",
    "الصباح هادئ والشارع ما زال نائماً.",
    "سأقوم من السرير وأفتح النافذة الآن.",
    "الماء والشمس ونفس عميق يوقظونني.",
    "اليوم أبدأ مبكراً وأكمل ما بدأته.",
    "منبهي يرن وأنا أختار أن أقف.",
    "الشمس أشرقت وأنا أيضاً استيقظت.",
    "لست متعباً، أنا فقط ما زلت أستيقظ."
)

@Composable
fun typingSentences(): List<String> = if (LocalArabic.current) SENTENCES_AR else SENTENCES_EN
