package com.sihamalislam.quran.features.tasbeeh.domain.model

enum class VibrationFeedbackMode(val arabicName: String) {
    ON_EACH_TAP("مع كل تسبيحة"),
    ON_CYCLE_ONLY("عند إتمام الدورة فقط"),
    OFF("بدون اهتزاز")
}

data class TasbeehPreset(
    val id: String,
    val arabicText: String,
    val defaultTarget: Int = 33,
    val fadl: String = ""
)

object DefaultTasbeehPresets {
    val presets = listOf(
        TasbeehPreset("subhan_allah", "سُبْحَانَ اللَّهِ", 33, "تغرس لك نخلة في الجنة وتملأ الميزان"),
        TasbeehPreset("alhamdulillah", "الْحَمْدُ لِلَّهِ", 33, "تملأ ما بين السماء والأرض وهي أحب الكلام إلى الله"),
        TasbeehPreset("allahu_akbar", "اللَّهُ أَكْبَرُ", 34, "أعظم الكلمات وأجلها ذكراً"),
        TasbeehPreset("la_ilaha_illallah", "لَا إِلَهَ إِلَّا اللَّهُ", 100, "أفضل ما قاله النبيون، وعصمة من النار"),
        TasbeehPreset("astaghfirullah", "أَسْتَغْفِرُ اللَّهَ وَأَتُوبُ إِلَيْهِ", 100, "مغفرة للذنوب وتفريج للكروب وزيادة في الرزق"),
        TasbeehPreset("salawat", "اللَّهُمَّ صَلِّ وَسَلِّمْ عَلَى نَبِيِّنَا مُحَمَّدٍ", 100, "من صلى عليّ صلاة صلى الله عليه بها عشراً"),
        TasbeehPreset("hawqala", "لَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ", 100, "كنز من كنوز الجنة وباب من أبوابها"),
        TasbeehPreset("subhan_allah_bihamdihi", "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ سُبْحَانَ اللَّهِ الْعَظِيمِ", 100, "كلمتان خفيفتان على اللسان ثقيلتان في الميزان حبيبتان إلى الرحمن")
    )
}

data class TasbeehUiState(
    val selectedPreset: TasbeehPreset = DefaultTasbeehPresets.presets[0],
    val currentCycleCount: Int = 0,
    val targetCycleCount: Int = 33,
    val totalLifetimeCount: Int = 0,
    val completedCycles: Int = 0,
    val vibrationMode: VibrationFeedbackMode = VibrationFeedbackMode.ON_EACH_TAP,
    val isCustomTarget: Boolean = false
)
