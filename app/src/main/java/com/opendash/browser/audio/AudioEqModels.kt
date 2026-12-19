package com.opendash.browser.audio

data class EqSettings(
    val enabled: Boolean = false,
    val presetName: String = EqPreset.CAR_BASS.label,
    val bandsDb: List<Int> = EqPreset.FLAT.bandsDb, // 5 bands: 60Hz, 230Hz, 910Hz, 3.6kHz, 14kHz (-12..+12 dB)
    val bassBoostPercent: Int = 0, // 0..100
    val preampDb: Int = 0 // 0..6 dB
) {
    fun normalized(): EqSettings = copy(
        bandsDb = List(5) { idx -> (bandsDb.getOrNull(idx) ?: 0).coerceIn(-12, 12) },
        bassBoostPercent = bassBoostPercent.coerceIn(0, 100),
        preampDb = preampDb.coerceIn(0, 6)
    )
}

enum class EqPreset(val label: String, val bandsDb: List<Int>, val bassBoostPercent: Int, val preampDb: Int) {
    FLAT("Flat", listOf(0, 0, 0, 0, 0), 0, 0),
    CAR_BASS("Car Bass", listOf(6, 4, 0, 2, 4), 45, 2),
    VOCAL("Vocal", listOf(-2, 1, 5, 4, 1), 10, 2),
    CINEMA("Cinema", listOf(5, 2, 1, 3, 5), 35, 3),
    TREBLE("Treble Lift", listOf(0, 0, 1, 5, 7), 0, 1),
    NIGHT("Night Drive", listOf(3, 1, 2, 0, -1), 20, 1)
}

object EqConstants {
    val BAND_LABELS = listOf("60 Hz", "230 Hz", "910 Hz", "3.6 kHz", "14 kHz")
    val BAND_FREQUENCIES_HZ = listOf(60, 230, 910, 3600, 14000)
}
