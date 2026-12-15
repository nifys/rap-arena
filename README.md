# RAP ARENA

Android rap battle game for Android 8.0+ built with Kotlin, Jetpack Compose and Material 3.

## Features

- AI rap opponent with five styles and three difficulties
- Three-round battle engine with deterministic rhyme, punch, topic, vocabulary and rhythm scoring
- Microphone recording, playback, normalisation, pitch shift, bass boost, robot/radio/reverb/echo/distortion effects
- Wi-Fi local multiplayer via TCP on port 7777 and LAN discovery on UDP 7779
- Procedurally generated looping original battle beat
- Profile, battle history and high-score persistence with Room

## Build locally

Requirements: JDK 17 and Android SDK 35.

```bash
./gradlew assembleDebug
```

APK output: `app/build/outputs/apk/debug/app-debug.apk`

## Local multiplayer

1. Connect both Android devices to the same Wi-Fi network or hotspot.
2. Device A opens **ЛОКАЛЬНАЯ СЕТЬ** and taps **СОЗДАТЬ КОМНАТУ**.
3. Device B taps **НАЙТИ КОМНАТУ** or enters the IP shown on A.
4. Keep both devices on the same LAN. The app opens ports 7777/TCP and 7779/UDP.
