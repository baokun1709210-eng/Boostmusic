package com.example.model

enum class StudioTab(val label: String) {
    PLAY("Nhạc"),
    BOOST("Boost"),
    BRIGHT("Sáng"),
    VOCAL("Vocal"),
    PREAMP("Preamp"),
    EQ("EQ"),
    VOICE("Đổi giọng"),
    FX("FX"),
    COMP("Comp"),
    SPATIAL("3D"),
    SPLIT("Tách"),
    EXPORT("Xuất"),
    MORE("Khác")
}

enum class SplitMode(val label: String) {
    OFF("Tắt"),
    VOCAL("Giọng hát"),
    INSTRUMENTAL("Nhạc nền")
}

enum class ExportFormat(val label: String, val ext: String) {
    MP3("MP3 (nén)", "mp3"),
    WAV_16("WAV 16-bit", "wav"),
    WAV_24("WAV 24-bit", "wav"),
    WAV_32("WAV 32-bit Float", "wav")
}

data class DspState(
    // Track & Playback
    val fileName: String = "",
    val fileSizeBytes: Long = 0L,
    val mimeType: String = "",
    val sampleRate: Int = 48000,
    val durationMs: Long = 0L,
    val currentPosMs: Long = 0L,
    val isLoaded: Boolean = false,
    val isLoadingFile: Boolean = false,
    val isPlaying: Boolean = false,
    val loop: Boolean = false,

    // Boost & Tone
    val volume: Float = 1.0f,
    val boostDb: Float = 0f,
    val gain: Float = 1.0f,
    val bass: Float = 0f,
    val bassFreq: Float = 200f,
    val mid: Float = 0f,
    val midFreq: Float = 1000f,
    val treble: Float = 0f,
    val trebleFreq: Float = 3000f,
    val sat: Float = 0f,
    val exc: Float = 0f,
    val boostPreset: String = "flat",

    // 10-Band EQ
    val eqBands: List<Float> = List(10) { 0f },
    val eqPreset: String = "flat",

    // Brightness Stage
    val brightOn: Boolean = false,
    val brightAmount: Float = 0f,
    val brightAir: Float = 0f,
    val brightPresence: Float = 0f,
    val brightClarity: Float = 0f,
    val brightHarm: Float = 0f,
    val brightPreset: String = "off",

    // Vocal Boost
    val vocalOn: Boolean = false,
    val vocalBoost: Float = 100f,
    val vocalFreq: Float = 1500f,
    val vocalQ: Float = 1.0f,
    val deEss: Float = 0f,
    val vocalPreset: String = "off",

    // Tube Preamp
    val preampOn: Boolean = false,
    val preDrive: Float = 0f,
    val preWarmth: Float = 0f,
    val preAir: Float = 0f,
    val preBody: Float = 0f,
    val prePresence: Float = 0f,
    val preDeHarsh: Float = 0f,
    val preOut: Float = 0f,
    val preampPreset: String = "off",

    // Voice Changer
    val voiceOn: Boolean = false,
    val voicePreset: String = "none",
    val pitch: Float = 0f,
    val rate: Float = 1.0f,
    val formant: Float = 0f,
    val robot: Float = 0f,

    // FX (Chorus, Phaser, Delay)
    val chorusOn: Boolean = false,
    val chorusRate: Float = 1.5f,
    val chorusDepth: Float = 30f,
    val chorusMix: Float = 0f,
    val phaserOn: Boolean = false,
    val phaserRate: Float = 0.5f,
    val phaserDepth: Float = 50f,
    val phaserMix: Float = 0f,
    val delayOn: Boolean = false,
    val delayTime: Float = 0.3f,
    val delayFeedback: Float = 30f,
    val delayMix: Float = 0f,

    // Compressor
    val compOn: Boolean = false,
    val compThreshold: Float = -20f,
    val compKnee: Float = 10f,
    val compRatio: Float = 4f,
    val compAttack: Float = 0.01f,
    val compRelease: Float = 0.2f,
    val compMakeup: Float = 0f,
    val compPreset: String = "off",

    // Spatial 3D
    val spatialPan: Float = 0f,
    val spatialWidth: Float = 100f,
    val haasOn: Boolean = false,
    val haas: Float = 15f,
    val rotateOn: Boolean = false,
    val rotateSpeed: Float = 0.3f,
    val spatialPreset: String = "flat",

    // Split
    val splitMode: SplitMode = SplitMode.OFF,
    val splitAmt: Float = 100f,
    val width: Float = 100f,

    // Export
    val exportFormat: ExportFormat = ExportFormat.MP3,
    val exportBitrate: Int = 320,
    val exportSampleRate: Int = 48000,
    val useKhangCrusherOnExport: Boolean = false,
    val isExporting: Boolean = false,
    val exportProgress: Float = 0f,

    // More / Protection
    val reverbOn: Boolean = false,
    val rev: Float = 0f,
    val limiterOn: Boolean = true,
    val softClipOn: Boolean = true,
    val antiDistOn: Boolean = true,
    val antiDistAmt: Float = 70f,
    val antiDistThr: Float = -6f,
    val antiDistSpeed: Float = 60f
)

object DspConstants {
    val EQ_FREQS = floatArrayOf(32f, 63f, 125f, 250f, 500f, 1000f, 2000f, 4000f, 8000f, 16000f)
    val EQ_LABELS = listOf("32", "63", "125", "250", "500", "1k", "2k", "4k", "8k", "16k")

    val BOOST_PRESETS: Map<String, Pair<String, (DspState) -> DspState>> = linkedMapOf(
        "flat" to ("Gốc" to { s -> s.copy(boostPreset = "flat", volume = 1.0f, boostDb = 0f, gain = 1f, bass = 0f, mid = 0f, treble = 0f, sat = 0f, exc = 0f) }),
        "live" to ("Live" to { s -> s.copy(boostPreset = "live", volume = 1.1f, boostDb = 3000f, gain = 1.5f, bass = 5f, mid = 2f, treble = 3f, sat = 10f, exc = 3f) }),
        "bass" to ("Bass" to { s -> s.copy(boostPreset = "bass", volume = 1.1f, boostDb = 8000f, gain = 2f, bass = 20f, mid = -2f, treble = 2f, sat = 15f, exc = 2f) }),
        "club" to ("Club" to { s -> s.copy(boostPreset = "club", volume = 1.3f, boostDb = 15000f, gain = 3f, bass = 15f, mid = 0f, treble = 6f, sat = 20f, exc = 5f) }),
        "vocal" to ("Vocal" to { s -> s.copy(boostPreset = "vocal", volume = 1.2f, boostDb = 6000f, gain = 2f, bass = -3f, mid = 3f, treble = 5f, sat = 8f, exc = 4f) }),
        "max" to ("Max" to { s -> s.copy(boostPreset = "max", volume = 1.6f, boostDb = 40000f, gain = 5f, bass = 30f, mid = 0f, treble = 10f, sat = 35f, exc = 8f) })
    )

    val BRIGHT_PRESETS: Map<String, Pair<String, (DspState) -> DspState>> = linkedMapOf(
        "off" to ("Tắt" to { s -> s.copy(brightPreset = "off", brightOn = false, brightAmount = 0f, brightAir = 0f, brightPresence = 0f, brightClarity = 0f, brightHarm = 0f) }),
        "soft" to ("Nhẹ" to { s -> s.copy(brightPreset = "soft", brightOn = true, brightAmount = 4f, brightAir = 3f, brightPresence = 2f, brightClarity = 2f, brightHarm = 12f) }),
        "bright" to ("Sáng" to { s -> s.copy(brightPreset = "bright", brightOn = true, brightAmount = 8f, brightAir = 5f, brightPresence = 4f, brightClarity = 3f, brightHarm = 28f) }),
        "hifi" to ("HiFi" to { s -> s.copy(brightPreset = "hifi", brightOn = true, brightAmount = 12f, brightAir = 8f, brightPresence = 6f, brightClarity = 4f, brightHarm = 45f) }),
        "studio" to ("Studio" to { s -> s.copy(brightPreset = "studio", brightOn = true, brightAmount = 6f, brightAir = 6f, brightPresence = 3f, brightClarity = 3f, brightHarm = 22f) }),
        "max" to ("Max" to { s -> s.copy(brightPreset = "max", brightOn = true, brightAmount = 18f, brightAir = 14f, brightPresence = 12f, brightClarity = 10f, brightHarm = 70f) })
    )

    val VOCAL_PRESETS: Map<String, Pair<String, (DspState) -> DspState>> = linkedMapOf(
        "off" to ("Tắt" to { s -> s.copy(vocalPreset = "off", vocalOn = false, vocalBoost = 100f, vocalFreq = 1500f, vocalQ = 1.0f, deEss = 0f) }),
        "soft" to ("Nhẹ" to { s -> s.copy(vocalPreset = "soft", vocalOn = true, vocalBoost = 200f, vocalFreq = 1500f, vocalQ = 1.0f, deEss = 2f) }),
        "strong" to ("Mạnh" to { s -> s.copy(vocalPreset = "strong", vocalOn = true, vocalBoost = 1000f, vocalFreq = 1800f, vocalQ = 1.2f, deEss = 4f) }),
        "max" to ("Max" to { s -> s.copy(vocalPreset = "max", vocalOn = true, vocalBoost = 3000f, vocalFreq = 2000f, vocalQ = 1.5f, deEss = 6f) }),
        "insane" to ("Insane" to { s -> s.copy(vocalPreset = "insane", vocalOn = true, vocalBoost = 6000f, vocalFreq = 2200f, vocalQ = 2.0f, deEss = 10f) }),
        "nuke" to ("Nuke" to { s -> s.copy(vocalPreset = "nuke", vocalOn = true, vocalBoost = 10000f, vocalFreq = 2500f, vocalQ = 2.5f, deEss = 15f) })
    )

    val PREAMP_PRESETS: Map<String, Pair<String, (DspState) -> DspState>> = linkedMapOf(
        "off" to ("Tắt" to { s -> s.copy(preampPreset = "off", preampOn = false, preDrive = 0f, preWarmth = 0f, preAir = 0f, preBody = 0f, prePresence = 0f, preDeHarsh = 0f, preOut = 0f) }),
        "soft" to ("Mềm" to { s -> s.copy(preampPreset = "soft", preampOn = true, preDrive = 12f, preWarmth = 30f, preAir = 2f, preBody = 1.5f, prePresence = 0.5f, preDeHarsh = 1f, preOut = 1f) }),
        "warm" to ("Ấm" to { s -> s.copy(preampPreset = "warm", preampOn = true, preDrive = 25f, preWarmth = 55f, preAir = 1f, preBody = 3f, prePresence = 0.5f, preDeHarsh = 1.5f, preOut = 1f) }),
        "studio" to ("Studio" to { s -> s.copy(preampPreset = "studio", preampOn = true, preDrive = 20f, preWarmth = 25f, preAir = 3f, preBody = 1f, prePresence = 2f, preDeHarsh = 1f, preOut = 0.5f) }),
        "tube" to ("Tube" to { s -> s.copy(preampPreset = "tube", preampOn = true, preDrive = 45f, preWarmth = 60f, preAir = 1.5f, preBody = 4f, prePresence = 1f, preDeHarsh = 2f, preOut = 1f) }),
        "silk" to ("Silk" to { s -> s.copy(preampPreset = "silk", preampOn = true, preDrive = 18f, preWarmth = 40f, preAir = 4f, preBody = 2f, prePresence = 1.5f, preDeHarsh = 2.5f, preOut = 1f) }),
        "asrmax" to ("ASMR" to { s -> s.copy(preampPreset = "asrmax", preampOn = true, preDrive = 8f, preWarmth = 70f, preAir = 5f, preBody = 4f, prePresence = 0f, preDeHarsh = 4f, preOut = 2f) }),
        "vocal" to ("Vocal Pro" to { s -> s.copy(preampPreset = "vocal", preampOn = true, preDrive = 30f, preWarmth = 35f, preAir = 3f, preBody = 2f, prePresence = 3f, preDeHarsh = 2f, preOut = 1f) }),
        "master" to ("Master" to { s -> s.copy(preampPreset = "master", preampOn = true, preDrive = 55f, preWarmth = 45f, preAir = 2f, preBody = 3f, prePresence = 2f, preDeHarsh = 3f, preOut = 1.5f) })
    )

    val EQ_PRESETS: Map<String, Pair<String, List<Float>?>> = linkedMapOf(
        "flat" to ("Phẳng" to listOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f)),
        "pop" to ("Pop" to listOf(1f, 2f, 3f, 2f, 0f, -1f, 1f, 2f, 3f, 2f)),
        "rock" to ("Rock" to listOf(4f, 3f, 2f, 0f, -1f, -2f, 0f, 2f, 3f, 4f)),
        "jazz" to ("Jazz" to listOf(3f, 2f, 1f, 1f, 0f, 0f, 1f, 2f, 2f, 3f)),
        "classical" to ("Classic" to listOf(2f, 1f, 0f, 0f, 0f, 0f, -1f, -1f, 1f, 2f)),
        "custom" to ("Custom" to null)
    )

    val VOICE_PRESETS: Map<String, Pair<String, (DspState) -> DspState>> = linkedMapOf(
        "none" to ("Gốc" to { s -> s.copy(voicePreset = "none", voiceOn = false, pitch = 0f, rate = 1.0f, formant = 0f, robot = 0f) }),
        "baby" to ("Em bé" to { s -> s.copy(voicePreset = "baby", voiceOn = true, pitch = 8f, rate = 1.15f, formant = 8f, robot = 0f) }),
        "child" to ("Trẻ em" to { s -> s.copy(voicePreset = "child", voiceOn = true, pitch = 5f, rate = 1.08f, formant = 5f, robot = 0f) }),
        "female" to ("Nữ" to { s -> s.copy(voicePreset = "female", voiceOn = true, pitch = 3f, rate = 1.0f, formant = 4f, robot = 0f) }),
        "male" to ("Nam" to { s -> s.copy(voicePreset = "male", voiceOn = true, pitch = -3f, rate = 1.0f, formant = -3f, robot = 0f) }),
        "deep" to ("Trầm" to { s -> s.copy(voicePreset = "deep", voiceOn = true, pitch = -6f, rate = 0.95f, formant = -6f, robot = 0f) }),
        "demon" to ("Quỷ" to { s -> s.copy(voicePreset = "demon", voiceOn = true, pitch = -8f, rate = 0.9f, formant = -8f, robot = 30f) }),
        "robot" to ("Robot" to { s -> s.copy(voicePreset = "robot", voiceOn = true, pitch = 0f, rate = 1.0f, formant = 0f, robot = 85f) }),
        "alien" to ("Alien" to { s -> s.copy(voicePreset = "alien", voiceOn = true, pitch = 5f, rate = 0.9f, formant = 3f, robot = 50f) }),
        "chipmunk" to ("Sóc" to { s -> s.copy(voicePreset = "chipmunk", voiceOn = true, pitch = 12f, rate = 1.4f, formant = 6f, robot = 0f) })
    )

    val COMP_PRESETS: Map<String, Pair<String, (DspState) -> DspState>> = linkedMapOf(
        "off" to ("Tắt" to { s -> s.copy(compPreset = "off", compOn = false) }),
        "gentle" to ("Nhẹ" to { s -> s.copy(compPreset = "gentle", compOn = true, compThreshold = -14f, compKnee = 20f, compRatio = 2f, compAttack = 0.02f, compRelease = 0.25f, compMakeup = 3f) }),
        "punch" to ("Punch" to { s -> s.copy(compPreset = "punch", compOn = true, compThreshold = -20f, compKnee = 8f, compRatio = 6f, compAttack = 0.005f, compRelease = 0.15f, compMakeup = 6f) }),
        "loud" to ("Loud" to { s -> s.copy(compPreset = "loud", compOn = true, compThreshold = -30f, compKnee = 6f, compRatio = 8f, compAttack = 0.003f, compRelease = 0.12f, compMakeup = 10f) }),
        "broadcast" to ("Radio" to { s -> s.copy(compPreset = "broadcast", compOn = true, compThreshold = -24f, compKnee = 4f, compRatio = 12f, compAttack = 0.002f, compRelease = 0.1f, compMakeup = 14f) }),
        "limit" to ("Brickwall" to { s -> s.copy(compPreset = "limit", compOn = true, compThreshold = -3f, compKnee = 0f, compRatio = 20f, compAttack = 0.001f, compRelease = 0.05f, compMakeup = 4f) })
    )

    val SPATIAL_PRESETS: Map<String, Pair<String, (DspState) -> DspState>> = linkedMapOf(
        "flat" to ("Stereo" to { s -> s.copy(spatialPreset = "flat", spatialPan = 0f, spatialWidth = 100f, haasOn = false, haas = 15f, rotateOn = false) }),
        "wide" to ("Rộng" to { s -> s.copy(spatialPreset = "wide", spatialPan = 0f, spatialWidth = 180f, haasOn = false, haas = 15f, rotateOn = false) }),
        "club" to ("Club" to { s -> s.copy(spatialPreset = "club", spatialPan = -20f, spatialWidth = 140f, haasOn = true, haas = 12f, rotateOn = false) }),
        "concert" to ("Concert" to { s -> s.copy(spatialPreset = "concert", spatialPan = 0f, spatialWidth = 160f, haasOn = true, haas = 22f, rotateOn = false) }),
        "surround" to ("Surround" to { s -> s.copy(spatialPreset = "surround", spatialPan = 0f, spatialWidth = 200f, haasOn = true, haas = 28f, rotateOn = false) }),
        "rotate" to ("Rotate" to { s -> s.copy(spatialPreset = "rotate", spatialPan = 80f, spatialWidth = 120f, haasOn = false, haas = 15f, rotateOn = true, rotateSpeed = 0.3f) })
    )
}
