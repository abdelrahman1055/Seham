package com.sihamalislam.quran.core.design.i18n

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import com.sihamalislam.quran.core.domain.model.AppLanguage
import com.sihamalislam.quran.core.domain.model.AyahHideLevel
import com.sihamalislam.quran.core.domain.model.ReadingThemeMode
import com.sihamalislam.quran.features.adhkar.domain.model.AdhkarCategoryType
import com.sihamalislam.quran.features.prayer.domain.model.AsrJuristicMethod
import com.sihamalislam.quran.features.prayer.domain.model.CalculationMethod
import com.sihamalislam.quran.features.prayer.domain.model.PrayerType
import com.sihamalislam.quran.features.tasbeeh.domain.model.VibrationFeedbackMode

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
    val settingsContentDesc: String,
    // Phase 5: Inline Reader Audio, Tafsir & Settings
    val readerNowPlaying: String,
    val readerPausedLabel: String,
    val readerBufferingLabel: String,
    val playAyahLabel: String,
    val pauseAyahLabel: String,
    val prevAyahLabel: String,
    val nextAyahLabel: String,
    val repeatAyahLabel: String,
    val closeMiniPlayerLabel: String,
    val ayahToolsLabel: String,
    val retryLabel: String,
    val tafsirMuyassarTitle: String,
    val tafsirLoadingText: String,
    val copyTafsirButton: String,
    val shareTafsirButton: String,
    val closeSheetButton: String,
    val tafsirCopiedSnackbar: String,
    val tafsirNotFoundMessage: String,
    val tafsirLoadErrorMessage: String,
    val tafsirAttributionLine: String,
    val ayahToolsSectionTitle: String,
    val reciterAndReaderSection: String,
    val chooseReciterLabel: String,
    val tapToPlayTitle: String,
    val tapToPlaySubtitle: String,
    val aboutAppSectionTitle: String,
    val aboutAppBody: String,
    val offlineRecitationMessage: String,
    val playSurahLabel: String,
    val pauseSurahLabel: String,
    val resumeSurahLabel: String,
    // Wave B & C: Continue Reading, 4-tab Navigation & 3 Font Presets
    val continueWhereLeftOffTitle: String,
    val recentPositionsTitle: String,
    val lastThreeSurahsTitle: String,
    val openSurahsBigButton: String,
    val openSurahsSubtitle: String,
    val bookmarkPositionButton: String,
    val positionSavedSnackbar: String,
    val navHome: String,
    val navSurahs: String,
    val navMemorization: String,
    val navSettings: String,
    val fontSizeSectionTitle: String,
    val fontSizeSmallLabel: String,
    val fontSizeMediumLabel: String,
    val fontSizeLargeLabel: String,
    // Prayer Time Notifications
    val prayerNotificationsSection: String,
    val prayerNotificationsToggleTitle: String,
    val prayerNotificationsToggleSubtitle: String,
    val prayerNotifySelectLabel: String,
    // Prayer Times & Card
    val prayerTimesTitle: String,
    val prayerSettingsContentDesc: String,
    val gpsLocateContentDesc: String,
    val gpsPermissionDeniedMsg: String,
    val changeCityButton: String,
    val todayPrayersDetailTitle: String,
    val nextPrayerBadge: String,
    val nextPrayerLabel: String,
    val remainingInLabel: (String) -> String,
    val qiblaShortButton: String,
    val prayerAlertsTitle: String,
    val prayerAlertsSubtitle: String,
    val prayerAlertsPermissionNotice: String,
    val allowShortButton: String,
    val calcMethodBannerPrefix: String,
    val asrMethodBannerPrefix: String,
    val hijriOffsetBannerPrefix: String,
    val hijriOffsetNone: String,
    val hijriOffsetDays: (Int) -> String,
    val openQiblaCompassButton: String,
    val chooseCitySheetTitle: String,
    val citySearchPlaceholder: String,
    val clearContentDesc: String,
    val noMatchingCityMsg: String,
    val calcMethodDialogLabel: String,
    val asrMethodDialogLabel: String,
    val hijriOffsetDialogLabel: String,
    val adhanAlertsSwitchLabel: String,
    val doneButton: String,
    // Qibla Screen
    val qiblaTitle: String,
    val qiblaBearingLabel: (String) -> String,
    val distanceToKaabaLabel: String,
    val distanceKmFormat: (Int) -> String,
    val qiblaCalibrationWarning: String,
    val qiblaFacingTitle: String,
    val qiblaFacingSubtitle: String,
    val qiblaNoSensorTitle: String,
    val qiblaNoSensorBody: (String, String) -> String,
    val qiblaTurnPrompt: (Boolean, Int) -> String,
    val qiblaAlignHint: String,
    // Adhkar Screen
    val adhkarTitle: String,
    val adhkarSearchTitle: String,
    val adhkarFavoritesTitle: String,
    val adhkarResetCategoryDesc: String,
    val adhkarResetCategoryToast: String,
    val adhkarResetAllDesc: String,
    val adhkarResetAllToast: String,
    val adhkarEmptyFavoritesMsg: String,
    val adhkarEmptySearchMsg: String,
    val adhkarSearchPlaceholder: String,
    val adhkarFavoritesChip: String,
    val adhkarCopiedToast: String,
    val adhkarShareChooserTitle: String,
    val adhkarFadlPrefix: String,
    val adhkarSourcePrefix: String,
    val adhkarDoneBadge: String,
    val adhkarResetItemDesc: String,
    val adhkarFavoriteDesc: String,
    val adhkarCopyDesc: String,
    val adhkarShareDesc: String,
    // Tasbeeh Screen
    val tasbeehTitle: String,
    val tasbeehResetDesc: String,
    val tasbeehChangeDhikrDesc: String,
    val tasbeehTapHint: String,
    val tasbeehCompletedCyclesLabel: String,
    val tasbeehTotalLifetimeLabel: String,
    val tasbeehChoosePresetTitle: String,
    val tasbeehResetDialogTitle: String,
    val tasbeehResetDialogBody: String,
    val tasbeehResetCurrentBtn: String,
    val tasbeehResetAllBtn: String
) {
    fun prayerName(prayer: PrayerType): String = if (isEnglish) {
        when (prayer) {
            PrayerType.FAJR -> "Fajr"
            PrayerType.SUNRISE -> "Sunrise"
            PrayerType.DHUHR -> "Dhuhr"
            PrayerType.ASR -> "Asr"
            PrayerType.MAGHRIB -> "Maghrib"
            PrayerType.ISHA -> "Isha"
        }
    } else {
        prayer.arabicName
    }

    fun calculationMethodLabel(method: CalculationMethod): String = if (isEnglish) {
        when (method) {
            CalculationMethod.EGYPTIAN -> "Egyptian General Authority of Survey"
            CalculationMethod.MUSLIM_WORLD_LEAGUE -> "Muslim World League"
            CalculationMethod.UMM_AL_QURA -> "Umm Al-Qura (Makkah)"
            CalculationMethod.KARACHI -> "Univ. of Islamic Sciences, Karachi"
            CalculationMethod.NORTH_AMERICA -> "Islamic Society of North America (ISNA)"
            CalculationMethod.DUBAI -> "Dubai"
        }
    } else {
        method.arabicName
    }

    fun asrMethodLabel(method: AsrJuristicMethod): String = if (isEnglish) {
        when (method) {
            AsrJuristicMethod.STANDARD -> "Standard (Shafi'i, Maliki, Hanbali)"
            AsrJuristicMethod.HANAFI -> "Hanafi"
        }
    } else {
        method.arabicName
    }

    fun adhkarCategoryTitle(cat: AdhkarCategoryType): String = if (isEnglish) {
        when (cat) {
            AdhkarCategoryType.MORNING -> "Morning Adhkar"
            AdhkarCategoryType.EVENING -> "Evening Adhkar"
            AdhkarCategoryType.AFTER_PRAYER -> "After Prayer Adhkar"
            AdhkarCategoryType.SLEEP -> "Sleep Adhkar"
            AdhkarCategoryType.WAKING -> "Waking Up Adhkar"
            AdhkarCategoryType.MISC -> "General Duas & Adhkar"
        }
    } else {
        cat.titleArabic
    }

    fun adhkarCategorySubtitle(cat: AdhkarCategoryType): String = if (isEnglish) {
        when (cat) {
            AdhkarCategoryType.MORNING -> "Protection & blessing to start your day"
            AdhkarCategoryType.EVENING -> "Fortress and peace for your evening"
            AdhkarCategoryType.AFTER_PRAYER -> "Sunnah remembrance after prayer"
            AdhkarCategoryType.SLEEP -> "Rest and protection through the night"
            AdhkarCategoryType.WAKING -> "Gratitude upon waking up"
            AdhkarCategoryType.MISC -> "Authentic Prophetic supplications"
        }
    } else {
        cat.subtitleArabic
    }

    fun vibrationModeLabel(mode: VibrationFeedbackMode): String = if (isEnglish) {
        when (mode) {
            VibrationFeedbackMode.ON_EACH_TAP -> "Every Tap"
            VibrationFeedbackMode.ON_CYCLE_ONLY -> "Cycle Only"
            VibrationFeedbackMode.OFF -> "Off"
        }
    } else {
        mode.arabicName
    }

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
        when (mode) {
            ReadingThemeMode.SYSTEM -> "تلقائي (النظام)"
            ReadingThemeMode.LIGHT -> "فاتح"
            ReadingThemeMode.DARK -> "داكن"
            ReadingThemeMode.WARM_NIGHT -> "ليلي دافئ"
        }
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
            3 -> "3 أيام"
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
    lastReadingLabel = "كمّل من حيث وقفت",
    surahWord = "سورة",
    ayahWord = "الآية",
    continueReading = "كمّل القراءة",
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
    developerNameLabel = "المطور",
    developerNameValue = "Abdelrahman Samy",
    developerEmailLabel = "البريد الإلكتروني",
    developerEmailValue = "abdelrahman1055@gmail.com",
    backContentDesc = "رجوع",
    settingsContentDesc = "الإعدادات",
    readerNowPlaying = "بتتشغّل دلوقتي",
    readerPausedLabel = "متوقفة مؤقتًا",
    readerBufferingLabel = "جارٍ التحميل...",
    playAyahLabel = "تشغيل الآية",
    pauseAyahLabel = "إيقاف مؤقت",
    prevAyahLabel = "الآية اللي قبلها",
    nextAyahLabel = "الآية اللي بعدها",
    repeatAyahLabel = "تكرار الآية",
    closeMiniPlayerLabel = "إغلاق المشغّل",
    ayahToolsLabel = "التفسير وأدوات الآية",
    retryLabel = "إعادة",
    tafsirMuyassarTitle = "التفسير الميسر",
    tafsirLoadingText = "جارٍ تحميل التفسير...",
    copyTafsirButton = "نسخ",
    shareTafsirButton = "مشاركة",
    closeSheetButton = "إغلاق",
    tafsirCopiedSnackbar = "تم نسخ التفسير",
    tafsirNotFoundMessage = "التفسير غير متوفر لهذه الآية",
    tafsirLoadErrorMessage = "تعذّر تحميل التفسير المحلي.",
    tafsirAttributionLine = "التفسير الميسر - مجمع الملك فهد لطباعة المصحف الشريف، عبر QuranEnc",
    ayahToolsSectionTitle = "أدوات الآية",
    reciterAndReaderSection = "القارئ والتشغيل في القراءة",
    chooseReciterLabel = "اختيار القارئ",
    tapToPlayTitle = "تشغيل الآية عند الدوس",
    tapToPlaySubtitle = "عند التفعيل يشغّل الدوس القصير التلاوة من الآية ويفتح الدوس الطويل التفسير",
    aboutAppSectionTitle = "عن التطبيق",
    aboutAppBody = "تطبيق «سهام الإسلام» لقراءة القرآن الكريم بالرسم العثماني مع التفسير الميسر والحفظ والتلاوات دون إنترنت.",
    offlineRecitationMessage = "محتاج نت للتلاوة",
    playSurahLabel = "تشغيل السورة",
    pauseSurahLabel = "إيقاف التلاوة مؤقتًا",
    resumeSurahLabel = "استكمال التلاوة",
    continueWhereLeftOffTitle = "كمّل من حيث وقفت",
    recentPositionsTitle = "آخر ما قرأت",
    lastThreeSurahsTitle = "آخر 3 سور",
    openSurahsBigButton = "السور",
    openSurahsSubtitle = "تصفّح 114 سورة والأجزاء والعلامات",
    bookmarkPositionButton = "علامة",
    positionSavedSnackbar = "تم حفظ موضع القراءة",
    navHome = "الرئيسية",
    navSurahs = "السور",
    navMemorization = "الحفظ",
    navSettings = "الإعدادات",
    fontSizeSectionTitle = "حجم خط الآيات",
    fontSizeSmallLabel = "صغير",
    fontSizeMediumLabel = "متوسط",
    fontSizeLargeLabel = "كبير",
    prayerNotificationsSection = "تنبيهات مواقيت الصلاة",
    prayerNotificationsToggleTitle = "تفعيل إشعارات الأذان",
    prayerNotificationsToggleSubtitle = "إشعار محلي عند دخول وقت الصلوات الخمس حسب مدينتك",
    prayerNotifySelectLabel = "الصلوات المفعّلة للتنبيه",
    prayerTimesTitle = "مواقيت الصلاة والتقويم",
    prayerSettingsContentDesc = "إعدادات الحساب والتنبيهات",
    gpsLocateContentDesc = "تحديد موقعي GPS",
    gpsPermissionDeniedMsg = "تم رفض إذن الموقع، يمكنك اختيار مدينتك من القائمة",
    changeCityButton = "تغيير المدينة",
    todayPrayersDetailTitle = "مواقيت اليوم بالتفصيل",
    nextPrayerBadge = "الصلاة القادمة",
    nextPrayerLabel = "الصلاة القادمة",
    remainingInLabel = { duration -> "خلال $duration" },
    qiblaShortButton = "القبلة",
    prayerAlertsTitle = "تنبيهات الأذان ومواقيت الصلاة",
    prayerAlertsSubtitle = "إشعار محلي عند دخول وقت الصلوات المختارة",
    prayerAlertsPermissionNotice = "يلزم السماح بالإشعارات لتشغيل تنبيهات الصلاة.",
    allowShortButton = "سماح",
    calcMethodBannerPrefix = "طريقة الحساب",
    asrMethodBannerPrefix = "المذهب في صلاة العصر",
    hijriOffsetBannerPrefix = "تعديل التقويم الهجري",
    hijriOffsetNone = "بدون تعديل",
    hijriOffsetDays = { days -> "$days يوم" },
    openQiblaCompassButton = "فتح بوصلة اتجاه القبلة",
    chooseCitySheetTitle = "اختر المدينة أو المحافظة",
    citySearchPlaceholder = "ابحث باسم المدينة أو الدولة...",
    clearContentDesc = "مسح",
    noMatchingCityMsg = "لا توجد مدينة مطابقة لبحثك.",
    calcMethodDialogLabel = "طريقة الحساب المعتمدة:",
    asrMethodDialogLabel = "المذهب في صلاة العصر:",
    hijriOffsetDialogLabel = "تعديل التقويم الهجري:",
    adhanAlertsSwitchLabel = "تنبيهات الأذان",
    doneButton = "تم",
    qiblaTitle = "اتجاه القبلة الشريفة",
    qiblaBearingLabel = { deg -> "الزاوية: $deg من الشمال" },
    distanceToKaabaLabel = "المسافة للكعبة",
    distanceKmFormat = { km -> "$km كم" },
    qiblaCalibrationWarning = "تنبيه: يوجد تداخل مغناطيسي، يرجى تحريك الهاتف في الهواء في مسار رقم 8 لمعايرة البوصلة.",
    qiblaFacingTitle = "أنت الآن باتجاه الكعبة المشرفة!",
    qiblaFacingSubtitle = "تقبل الله صلاتك وطاعتك",
    qiblaNoSensorTitle = "حساس البوصلة غير متوفر في هذا الجهاز",
    qiblaNoSensorBody = { city, deg -> "اتجاه القبلة لمدينتك ($city) هو $deg درجة من الشمال الحقيقي." },
    qiblaTurnPrompt = { turnRight, deg -> "أدر الهاتف ${if (turnRight) "يميناً" else "يساراً"} بمقدار $deg°" },
    qiblaAlignHint = "وجّه السهم الذهبي حتى يشير إلى رمز الكعبة مباشرة",
    adhkarTitle = "حصن المسلم والأذكار الموثقة",
    adhkarSearchTitle = "نتائج البحث في الأذكار",
    adhkarFavoritesTitle = "الأذكار المفضلة",
    adhkarResetCategoryDesc = "إعادة تعيين العدادات",
    adhkarResetCategoryToast = "تمت إعادة تعيين عدادات القسم",
    adhkarResetAllDesc = "تصفير جميع العدادات",
    adhkarResetAllToast = "تم تصفير جميع عدادات اليوم",
    adhkarEmptyFavoritesMsg = "لا توجد أذكار في المفضلة بعد.",
    adhkarEmptySearchMsg = "لا توجد نتائج مطابقة.",
    adhkarSearchPlaceholder = "بحث في الأذكار والأدعية...",
    adhkarFavoritesChip = "المفضلة",
    adhkarCopiedToast = "تم نسخ الذكر",
    adhkarShareChooserTitle = "مشاركة الذكر",
    adhkarFadlPrefix = "فضله:",
    adhkarSourcePrefix = "المصدر:",
    adhkarDoneBadge = "تم ✓",
    adhkarResetItemDesc = "تصفير",
    adhkarFavoriteDesc = "المفضلة",
    adhkarCopyDesc = "نسخ",
    adhkarShareDesc = "مشاركة",
    tasbeehTitle = "السبحة الإلكترونية",
    tasbeehResetDesc = "تصفير",
    tasbeehChangeDhikrDesc = "تغيير الذكر",
    tasbeehTapHint = "اضغط للتسبيح",
    tasbeehCompletedCyclesLabel = "الدورات المكتملة",
    tasbeehTotalLifetimeLabel = "إجمالي التسبيح لهذا الذكر",
    tasbeehChoosePresetTitle = "اختر صيغة الذكر",
    tasbeehResetDialogTitle = "إعادة تعيين العداد",
    tasbeehResetDialogBody = "هل تريد تصفير العداد الحالي فقط أم مسح الإجمالي المحفوظ أيضاً؟",
    tasbeehResetCurrentBtn = "تصفير الحالي فقط",
    tasbeehResetAllBtn = "مسح الإجمالي بالكامل"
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
    developerNameValue = "Abdelrahman Samy",
    developerEmailLabel = "Email",
    developerEmailValue = "abdelrahman1055@gmail.com",
    backContentDesc = "Back",
    settingsContentDesc = "Settings",
    readerNowPlaying = "Playing now",
    readerPausedLabel = "Paused",
    readerBufferingLabel = "Loading...",
    playAyahLabel = "Play Ayah",
    pauseAyahLabel = "Pause",
    prevAyahLabel = "Previous Ayah",
    nextAyahLabel = "Next Ayah",
    repeatAyahLabel = "Repeat Ayah",
    closeMiniPlayerLabel = "Close player",
    ayahToolsLabel = "Tafsir & Ayah tools",
    retryLabel = "Retry",
    tafsirMuyassarTitle = "Al-Tafsir Al-Muyassar",
    tafsirLoadingText = "Loading Tafsir...",
    copyTafsirButton = "Copy",
    shareTafsirButton = "Share",
    closeSheetButton = "Close",
    tafsirCopiedSnackbar = "Tafsir copied to clipboard",
    tafsirNotFoundMessage = "التفسير غير متوفر لهذه الآية",
    tafsirLoadErrorMessage = "Failed to load local Tafsir file.",
    tafsirAttributionLine = "التفسير الميسر - مجمع الملك فهد لطباعة المصحف الشريف، عبر QuranEnc",
    ayahToolsSectionTitle = "Ayah Tools",
    reciterAndReaderSection = "Reciter & Tap Playback",
    chooseReciterLabel = "Select Reciter",
    tapToPlayTitle = "Play Ayah on tap",
    tapToPlaySubtitle = "When enabled, short tap plays recitation from the Ayah and long press opens Tafsir",
    aboutAppSectionTitle = "About the App",
    aboutAppBody = "Siham Al-Islam is an offline-first Uthmani Quran app with Al-Tafsir Al-Muyassar, audio recitations, and spaced repetition memorization.",
    offlineRecitationMessage = "محتاج نت للتلاوة",
    playSurahLabel = "Play Surah",
    pauseSurahLabel = "Pause Recitation",
    resumeSurahLabel = "Resume Recitation",
    continueWhereLeftOffTitle = "Continue Where You Left Off",
    recentPositionsTitle = "Recent Reading",
    lastThreeSurahsTitle = "Last 3 Surahs",
    openSurahsBigButton = "Surahs",
    openSurahsSubtitle = "Browse 114 Surahs, Juzs & Bookmarks",
    bookmarkPositionButton = "Bookmark",
    positionSavedSnackbar = "Reading position saved",
    navHome = "Home",
    navSurahs = "Surahs",
    navMemorization = "Memorize",
    navSettings = "Settings",
    fontSizeSectionTitle = "Ayah Font Size",
    fontSizeSmallLabel = "Small",
    fontSizeMediumLabel = "Medium",
    fontSizeLargeLabel = "Large",
    prayerNotificationsSection = "Prayer Time Notifications",
    prayerNotificationsToggleTitle = "Enable prayer alerts",
    prayerNotificationsToggleSubtitle = "Local notification when each of the 5 daily prayers begins",
    prayerNotifySelectLabel = "Prayers to notify",
    prayerTimesTitle = "Prayer Times & Calendar",
    prayerSettingsContentDesc = "Calculation & Alert Settings",
    gpsLocateContentDesc = "Locate via GPS",
    gpsPermissionDeniedMsg = "Location permission denied. You can choose your city manually.",
    changeCityButton = "Change City",
    todayPrayersDetailTitle = "Today's Prayer Times",
    nextPrayerBadge = "Next Prayer",
    nextPrayerLabel = "Next",
    remainingInLabel = { duration -> "in $duration" },
    qiblaShortButton = "Qibla",
    prayerAlertsTitle = "Adhan & Prayer Alerts",
    prayerAlertsSubtitle = "Local notification when selected prayers begin",
    prayerAlertsPermissionNotice = "Notification permission is required for prayer alerts.",
    allowShortButton = "Allow",
    calcMethodBannerPrefix = "Calculation Method",
    asrMethodBannerPrefix = "Asr Method",
    hijriOffsetBannerPrefix = "Hijri Adjustment",
    hijriOffsetNone = "None",
    hijriOffsetDays = { days -> "$days d" },
    openQiblaCompassButton = "Open Qibla Compass",
    chooseCitySheetTitle = "Select City",
    citySearchPlaceholder = "Search by city or country...",
    clearContentDesc = "Clear",
    noMatchingCityMsg = "No matching city found.",
    calcMethodDialogLabel = "Calculation Method:",
    asrMethodDialogLabel = "Asr Juristic Method:",
    hijriOffsetDialogLabel = "Hijri Calendar Offset:",
    adhanAlertsSwitchLabel = "Prayer Alerts",
    doneButton = "Done",
    qiblaTitle = "Qibla Direction",
    qiblaBearingLabel = { deg -> "Bearing: $deg from North" },
    distanceToKaabaLabel = "Distance to Kaaba",
    distanceKmFormat = { km -> "$km km" },
    qiblaCalibrationWarning = "Magnetic interference detected. Move your phone in a figure-8 motion to calibrate the compass.",
    qiblaFacingTitle = "You are facing the Qibla!",
    qiblaFacingSubtitle = "May Allah accept your prayers",
    qiblaNoSensorTitle = "Compass sensor unavailable on this device",
    qiblaNoSensorBody = { city, deg -> "The Qibla bearing for $city is $deg from True North." },
    qiblaTurnPrompt = { turnRight, deg -> "Turn ${if (turnRight) "right" else "left"} by $deg°" },
    qiblaAlignHint = "Align the golden arrow directly with the Kaaba emblem",
    adhkarTitle = "Hisn Al-Muslim & Adhkar",
    adhkarSearchTitle = "Adhkar Search Results",
    adhkarFavoritesTitle = "Favorite Adhkar",
    adhkarResetCategoryDesc = "Reset counters",
    adhkarResetCategoryToast = "Category counters reset",
    adhkarResetAllDesc = "Reset all counters",
    adhkarResetAllToast = "All today's counters reset",
    adhkarEmptyFavoritesMsg = "No favorite adhkar yet.",
    adhkarEmptySearchMsg = "No matching results.",
    adhkarSearchPlaceholder = "Search adhkar & duas...",
    adhkarFavoritesChip = "Favorites",
    adhkarCopiedToast = "Dhikr copied",
    adhkarShareChooserTitle = "Share Dhikr",
    adhkarFadlPrefix = "Virtue:",
    adhkarSourcePrefix = "Source:",
    adhkarDoneBadge = "Done ✓",
    adhkarResetItemDesc = "Reset",
    adhkarFavoriteDesc = "Favorite",
    adhkarCopyDesc = "Copy",
    adhkarShareDesc = "Share",
    tasbeehTitle = "Digital Tasbeeh",
    tasbeehResetDesc = "Reset",
    tasbeehChangeDhikrDesc = "Change Dhikr",
    tasbeehTapHint = "Tap to count",
    tasbeehCompletedCyclesLabel = "Completed Cycles",
    tasbeehTotalLifetimeLabel = "Total Count for This Dhikr",
    tasbeehChoosePresetTitle = "Choose Dhikr",
    tasbeehResetDialogTitle = "Reset Counter",
    tasbeehResetDialogBody = "Reset only the current counter or clear the saved total as well?",
    tasbeehResetCurrentBtn = "Reset Current Only",
    tasbeehResetAllBtn = "Clear Total"
)

fun stringsFor(language: AppLanguage): SihamStrings = when (language) {
    AppLanguage.ARABIC_EG -> ArabicEgStrings
    AppLanguage.ENGLISH -> EnglishStrings
}

val LocalAppStrings = staticCompositionLocalOf { ArabicEgStrings }
