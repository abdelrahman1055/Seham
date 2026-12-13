package com.sihamalislam.quran.core.design.i18n

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import com.sihamalislam.quran.core.domain.model.AppLanguage
import com.sihamalislam.quran.core.domain.model.AyahHideLevel
import com.sihamalislam.quran.core.domain.model.ReadingThemeMode

@Immutable
data class SihamStrings(
    val isEnglish: Boolean,
    val appTitle: String,
    val verifiedBadgePrefix: String,
    val ayahUnit: String,
    val lastReadingLabel: String,
    val surahWord: String,
    val ayahWord: String,
    val continueReading: String,
    val searchQuran: String,
    val audioRecitations: String,
    val dailyWird: String,
    val pagesUnit: String,
    val memorizationProgress: String,
    val memorizedAyahsLabel: (Int) -> String,
    val dueTodayLabel: (Int) -> String,
    val openMemorizationHint: String,
    val tabSurahs: String,
    val tabJuzs: String,
    val tabBookmarks: String,
    val quickFilterPlaceholder: String,
    val emptyFilterMsg: String,
    val emptyBookmarksMsg: String,
    // Memorization Screen
    val memTitle: String,
    val memSubtitle: String,
    val memTabPlan: String,
    val memTabPractice: String,
    val memTabReview: String,
    val chooseSurah: String,
    val fromAyah: String,
    val toAyah: String,
    val repsPerAyah: String,
    val addAndStartTalqeen: String,
    val addSegmentOnly: String,
    val talqeenTitle: String,
    val reciterFromAudioSettings: String,
    val startTalqeen: String,
    val stopTalqeen: String,
    val nextStep: String,
    val markMemorizedBtn: String,
    val phasePlayingAudio: String,
    val phaseFirstWord: String,
    val phaseFullReveal: String,
    val hideLevelsTitle: String,
    val tapToPeekHint: String,
    val dueReviewsTitle: String,
    val allSegmentsTitle: String,
    val noSegmentsYet: String,
    val noDueReviewsNow: String,
    val answerCorrect: String,
    val answerWrong: String,
    val reviewNow: String,
    val practiceNow: String,
    val deleteLabel: String,
    val memorizedStatus: String,
    val inProgressStatus: String,
    val todayStatsTitle: String,
    val todayMemorized: String,
    val todayReviewed: String,
    val todayReps: String,
    // Settings Screen
    val settingsTitle: String,
    val languageSection: String,
    val themeSection: String,
    val reminderSection: String,
    val reminderToggleTitle: String,
    val reminderToggleSubtitle: String,
    val reminderTimeLabel: String,
    val saveReminderTime: String,
    val notificationPermissionNotice: String,
    val grantPermission: String,
    val privacySectionTitle: String,
    val privacyNoticeBody: String,
    val developerSectionTitle: String,
    val developerNameLabel: String,
    val developerNameValue: String,
    val developerEmailLabel: String,
    val developerEmailValue: String,
    val backContentDesc: String,
    val settingsContentDesc: String
) {
    fun hideLevelLabel(level: AyahHideLevel): String =
        if (isEnglish) level.englishLabel else level.arabicLabel

    fun themeModeLabel(mode: ReadingThemeMode): String = if (isEnglish) {
        when (mode) {
            ReadingThemeMode.SYSTEM -> "System"
            ReadingThemeMode.LIGHT -> "Light"
            ReadingThemeMode.DARK -> "Dark"
            ReadingThemeMode.WARM_NIGHT -> "Warm Night"
        }
    } else {
        mode.arabicLabel
    }

    fun intervalLabel(days: Int): String = if (isEnglish) {
        when (days) {
            1 -> "1 day"
            3 -> "3 days"
            7 -> "1 week"
            else -> "1 month"
        }
    } else {
        when (days) {
            1 -> "يوم"
            3 -> "٣ أيام"
            7 -> "أسبوع"
            else -> "شهر"
        }
    }
}

val ArabicEgStrings = SihamStrings(
    isEnglish = false,
    appTitle = "سهام الإسلام",
    verifiedBadgePrefix = "نص موثق",
    ayahUnit = "آية",
    lastReadingLabel = "آخر موضع للقراءة",
    surahWord = "سورة",
    ayahWord = "الآية",
    continueReading = "استكمال القراءة",
    searchQuran = "البحث في القرآن",
    audioRecitations = "التلاوات الصوتية",
    dailyWird = "الورد اليومي",
    pagesUnit = "صفحات",
    memorizationProgress = "تقدم الحفظ",
    memorizedAyahsLabel = { count -> "$count آية محفوظة" },
    dueTodayLabel = { count ->
        if (count > 0) "مستحق للمراجعة النهاردة: $count" else "مفيش مراجعة مستحقة دلوقتي"
    },
    openMemorizationHint = "اضغط لفتح التلقين والمراجعة المتباعدة",
    tabSurahs = "السور",
    tabJuzs = "الأجزاء",
    tabBookmarks = "العلامات",
    quickFilterPlaceholder = "تصفية سريعة باسم السورة أو رقمها...",
    emptyFilterMsg = "لا توجد سورة مطابقة للتصفية الحالية.",
    emptyBookmarksMsg = "لا توجد علامات مرجعية بعد. اضغط على أي آية أثناء القراءة لحفظها هنا.",
    memTitle = "الحفظ والمراجعة",
    memSubtitle = "تلقين ومراجعة متباعدة (أوفلاين)",
    memTabPlan = "مقطع جديد",
    memTabPractice = "التلقين والإخفاء",
    memTabReview = "المراجعة",
    chooseSurah = "اختر السورة",
    fromAyah = "من آية",
    toAyah = "إلى آية",
    repsPerAyah = "تكرار كل آية",
    addAndStartTalqeen = "ابدأ التلقين للمقطع",
    addSegmentOnly = "حفظ في الخطة",
    talqeenTitle = "وضع التلقين",
    reciterFromAudioSettings = "القارئ من إعدادات الصوت:",
    startTalqeen = "ابدأ التلقين",
    stopTalqeen = "إيقاف",
    nextStep = "الخطوة الجاية",
    markMemorizedBtn = "تم حفظ المقطع ✓",
    phasePlayingAudio = "اسمع الآية بصوت القارئ...",
    phaseFirstWord = "سمّع من أول كلمة بس...",
    phaseFullReveal = "اتأكد من الآية كاملة",
    hideLevelsTitle = "مستويات الإخفاء",
    tapToPeekHint = "اضغط على أي آية عشان تشوفها أو تخفيها",
    dueReviewsTitle = "مقاطع مستحقة للمراجعة النهاردة",
    allSegmentsTitle = "كل مقاطع الحفظ",
    noSegmentsYet = "لسه مفيش مقاطع محفوظة. اختار سورة وآيات عشان تبدأ التلقين.",
    noDueReviewsNow = "عاش! مفيش مقاطع مستحقة للمراجعة النهاردة.",
    answerCorrect = "صح ✓",
    answerWrong = "غلط ✗",
    reviewNow = "راجع دلوقتي",
    practiceNow = "تلقين",
    deleteLabel = "حذف",
    memorizedStatus = "محفوظ",
    inProgressStatus = "قيد التلقين",
    todayStatsTitle = "إنجاز النهاردة",
    todayMemorized = "آيات محفوظة",
    todayReviewed = "مراجعات",
    todayReps = "تكرارات",
    settingsTitle = "الإعدادات",
    languageSection = "لغة الواجهة",
    themeSection = "المظهر والوضع الليلي",
    reminderSection = "تذكير المراجعة اليومي",
    reminderToggleTitle = "تنبيه يومي بموعد المراجعة",
    reminderToggleSubtitle = "إشعار محلي يفكرك تراجع مقاطع الحفظ في المعاد اللي تحدده",
    reminderTimeLabel = "معاد التذكير اليومي",
    saveReminderTime = "تثبيت المعاد",
    notificationPermissionNotice = "لازم تسمح بالإشعارات عشان يوصلك التذكير اليومي.",
    grantPermission = "سماح بالإشعارات",
    privacySectionTitle = "الخصوصية ومصدر المصحف",
    privacyNoticeBody = "النص القرآني من مصحف المدينة الموثق داخل التطبيق (أوفلاين بالكامل). كل بيانات الحفظ والمراجعة بتتحفظ على موبايلك فقط من غير أي تتبع أو سيرفرات.",
    developerSectionTitle = "عن المطوّر",
    developerNameLabel = "الاسم",
    developerNameValue = "عبدالرحمن سامي",
    developerEmailLabel = "البريد الإلكتروني",
    developerEmailValue = "abdelrahman1055@gmail.com",
    backContentDesc = "رجوع",
    settingsContentDesc = "الإعدادات"
)

val EnglishStrings = SihamStrings(
    isEnglish = true,
    appTitle = "Siham Al-Islam",
    verifiedBadgePrefix = "Verified Text",
    ayahUnit = "Ayahs",
    lastReadingLabel = "Last Reading Position",
    surahWord = "Surah",
    ayahWord = "Ayah",
    continueReading = "Continue Reading",
    searchQuran = "Search Quran",
    audioRecitations = "Audio Recitations",
    dailyWird = "Daily Wird",
    pagesUnit = "pages",
    memorizationProgress = "Memorization Progress",
    memorizedAyahsLabel = { count -> "$count Memorized Ayahs" },
    dueTodayLabel = { count ->
        if (count > 0) "Due for review today: $count" else "No reviews due right now"
    },
    openMemorizationHint = "Tap to open Talqeen & Spaced Repetition",
    tabSurahs = "Surahs",
    tabJuzs = "Juzs",
    tabBookmarks = "Bookmarks",
    quickFilterPlaceholder = "Quick filter by Surah name or number...",
    emptyFilterMsg = "No Surah matches the current filter.",
    emptyBookmarksMsg = "No bookmarks yet. Tap any Ayah while reading to save it here.",
    memTitle = "Memorization & Review",
    memSubtitle = "Talqeen & Offline Spaced Repetition",
    memTabPlan = "New Segment",
    memTabPractice = "Talqeen & Hide",
    memTabReview = "Review",
    chooseSurah = "Select Surah",
    fromAyah = "From Ayah",
    toAyah = "To Ayah",
    repsPerAyah = "Repetitions per Ayah",
    addAndStartTalqeen = "Start Talqeen Session",
    addSegmentOnly = "Save to Plan",
    talqeenTitle = "Talqeen Mode",
    reciterFromAudioSettings = "Reciter from Audio Settings:",
    startTalqeen = "Start Talqeen",
    stopTalqeen = "Stop",
    nextStep = "Next Step",
    markMemorizedBtn = "Mark Segment Memorized ✓",
    phasePlayingAudio = "Listen to the Ayah...",
    phaseFirstWord = "Recite from first word only...",
    phaseFullReveal = "Verify the full Ayah",
    hideLevelsTitle = "Hide Levels",
    tapToPeekHint = "Tap any Ayah to peek or hide",
    dueReviewsTitle = "Segments Due for Review Today",
    allSegmentsTitle = "All Memorization Segments",
    noSegmentsYet = "No saved segments yet. Pick a Surah and Ayah range to begin.",
    noDueReviewsNow = "Great job! No segments due for review today.",
    answerCorrect = "Correct ✓",
    answerWrong = "Wrong ✗",
    reviewNow = "Review Now",
    practiceNow = "Talqeen",
    deleteLabel = "Delete",
    memorizedStatus = "Memorized",
    inProgressStatus = "Learning",
    todayStatsTitle = "Today's Log",
    todayMemorized = "Memorized",
    todayReviewed = "Reviewed",
    todayReps = "Repetitions",
    settingsTitle = "Settings",
    languageSection = "App Language",
    themeSection = "Theme & Night Mode",
    reminderSection = "Daily Review Reminder",
    reminderToggleTitle = "Daily memorization reminder",
    reminderToggleSubtitle = "Local notification reminding you to review due Quran segments",
    reminderTimeLabel = "Daily reminder time",
    saveReminderTime = "Save Time",
    notificationPermissionNotice = "Notification permission is required for daily reminders.",
    grantPermission = "Allow Notifications",
    privacySectionTitle = "Privacy & Quran Source",
    privacyNoticeBody = "Quran text is served strictly from verified local Uthmani assets. All memorization plans, logs, and schedules remain 100% offline on your device.",
    developerSectionTitle = "Developer Info",
    developerNameLabel = "Name",
    developerNameValue = "عبدالرحمن سامي (Abdelrahman Sami)",
    developerEmailLabel = "Email",
    developerEmailValue = "abdelrahman1055@gmail.com",
    backContentDesc = "Back",
    settingsContentDesc = "Settings"
)

fun stringsFor(language: AppLanguage): SihamStrings = when (language) {
    AppLanguage.ARABIC_EG -> ArabicEgStrings
    AppLanguage.ENGLISH -> EnglishStrings
}

val LocalAppStrings = staticCompositionLocalOf { ArabicEgStrings }
