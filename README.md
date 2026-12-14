# Boost Pro X

**Boost Pro X** is an audio playback and processing studio by **Kuro**, built to shape, enhance, and export audio with a set of real-time controls and studio-style effects.

## Features

- **Audio player** — Load and play MP3, WAV, M4A, FLAC, and OGG files with playback, seeking, and repeat controls.
- **Volume & Boost** — Adjust volume, gain, bass, treble, and frequency controls.
- **10-band Equalizer** — Shape the sound with EQ controls and presets.
- **Brightness** — Harmonic brightness processing with Clarity, Presence, Air, and Harmonic Exciter controls.
- **Vocal controls** — Adjust vocal presence and level.
- **Preamp** — Apply preamp and saturation/exciter processing.
- **Voice changer** — Change pitch and playback character.
- **Audio effects** — Chorus, Phaser, Delay, and Reverb.
- **Dynamics** — Compressor, Limiter, Soft Clip, and Anti-Distortion controls.
- **3D Stereo** — Stereo width, panning, spatial presets, and rotation effects.
- **Vocal / Instrument split** — Karaoke-style center-channel removal for compatible stereo tracks. This is not AI source separation.
- **Audio export** — Export processed audio as MP3 or WAV.

## Export Options

| Format | Options |
|---|---|
| MP3 | Adjustable bitrate from 128 to 320 kbps |
| WAV | 16-bit, 24-bit, and 32-bit Float |
| Sample rate | 44.1, 48, 88.2, and 96 kHz |

Export settings determine the output format, bitrate or bit depth, and sample rate.

## Run Locally

**Requirements:** Android Studio and a compatible Android SDK.

1. Clone or download this repository.
2. Open the project directory in Android Studio.
3. Allow Android Studio to sync the Gradle project and install any required SDK components.
4. Select an emulator or connect an Android device with developer debugging enabled.
5. Build and run the app from Android Studio.

You can also build a debug APK from the project root with the Gradle wrapper:

```bash
./gradlew :app:assembleDebug
```

The generated APK is located in:

```
app/build/outputs/apk/debug/
```

## Notes

- The available audio formats depend on the device's media decoding support.
- Center-channel removal works best with standard stereo recordings; results vary by track.
- High sample rates and bit depths can produce larger files and require more processing time.

---

<div align="center">

**Made by Kuro** · **Boost Pro X**

</div>
