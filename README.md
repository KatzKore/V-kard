# V-Kard (`com.katzkore.vkard`)

![V-Kard Feature Banner](store_assets/feature_graphic_1024x500.png)

A modern, privacy-first Android digital business card application built with **Kotlin + Jetpack Compose + Material 3**. Share your complete vCard via **phone-to-phone NFC Host Card Emulation (HCE)**, an instant **QR code fallback**, or standard `.vcf` file export.

---

## Screenshots

<table>
  <tr>
    <td align="center"><img src="store_assets/screenshots/01_share_nfc_ready.png" width="180" alt="Share NFC Card"/><br/><sub><b>Share & NFC Tap</b></sub></td>
    <td align="center"><img src="store_assets/screenshots/02_qr_fallback.png" width="180" alt="QR Fallback"/><br/><sub><b>QR Code Toggle</b></sub></td>
    <td align="center"><img src="store_assets/screenshots/03_customize_studio.png" width="180" alt="Customize Studio"/><br/><sub><b>Card Studio</b></sub></td>
    <td align="center"><img src="store_assets/screenshots/04_aurora_glass_theme.png" width="180" alt="Aurora Glass Theme"/><br/><sub><b>Themes & Layouts</b></sub></td>
    <td align="center"><img src="store_assets/screenshots/05_edit_complete_vcard.png" width="180" alt="Edit vCard Info"/><br/><sub><b>Edit vCard Info</b></sub></td>
  </tr>
</table>

---

## Key Features

- **Phone-to-Phone NFC Tap (HCE)**: Emulates an NFC Forum Type 4 Tag (`AID D2760000850101`) serving a standard `text/vcard` NDEF MIME payload (`android:requireDeviceUnlock="true"` and foreground priority routing).
- **Instant QR Fallback**: Tap the interactive 3D flip card to reveal a compact, low-density vCard QR code compatible with iPhone Camera and any Android QR scanner.
- **Rich Card Customization Studio**:
  - **7 Curated Presets**: *Obsidian Pro*, *Aurora Cyan*, *Midnight Indigo*, *Emerald Slate*, *Sunset Amber*, *Paper Light*, and *Cyber Pulse*.
  - **5 Card Layouts**: *Classic*, *Minimal*, *Split Banner*, *Executive*, and *Glass Card*.
  - **Full Visual Controls**: Custom primary/secondary/accent/text color picker, gradient angle slider, 5 procedural background patterns (*None*, *Dots*, *Grid*, *Waves*, *NFC Arcs*), 4 font pairings, avatar shapes, brand logo badge, corner radius, glowing border, and Light/Dark/System/Material You app themes.
- **Complete vCard 3.0 Profile**:
  - Prefix, First, Middle, Last, Suffix, Nickname, Job Title, Company, Department.
  - Multiple typed Phone Numbers (`Mobile`, `Work`, `Home`, `Other`) with one-tap country code chips (`+91`, `+1`, `+44`, `+971`, `+65`).
  - Multiple typed Emails, Website, Social profiles (LinkedIn, GitHub, X/Twitter, Instagram, WhatsApp, custom URL), Postal Address, Birthday, Bio/Note, Profile Photo (auto-compressed thumbnail for fast NFC), and per-field privacy switches.
  - Standard `.vcf` import and export via Android Storage Access Framework (`FileProvider`).
- **Zero Network Access**: `INTERNET` permission is omitted; all data stays locally in app-private DataStore storage.

---

## Tech Stack & Architecture

- **Language & UI**: Kotlin `2.2.10`, Jetpack Compose, Material 3
- **Build System**: Gradle `8.13` (Kotlin DSL) + Version Catalog (`gradle/libs.versions.toml`)
- **Min / Target SDK**: `minSdk 26` (Android 8.0) · `targetSdk 34`
- **Architecture** (`com.katzkore.vkard`):
  - `domain/` — Pure Kotlin models, RFC 2426 `VCardSerializer` / `VCardParser`, `NdefType4Formatter`, and `Type4TagApduProcessor` (ISO 7816-4 APDU state machine).
  - `nfc/` — `VCardHostApduService` (`HostApduService`), `NfcStateMonitor`, and `NfcSessionBus`.
  - `data/` — `ProfileRepository` (DataStore JSON persistence, image cropping/compression, `.vcf` import/export).
  - `ui/` — `BusinessCardView`, `ColorPickerDialog`, `ShareScreen`, `EditProfileScreen`, `CustomizeScreen`, and `VKardViewModel`.

---

## Build Without Android Studio (CLI)

Prerequisites: **JDK 17** and **Android SDK** (`local.properties` should point `sdk.dir` to your local Android SDK).

```powershell
# Run JVM unit tests
.\gradlew.bat testDebugUnitTest

# Build debug APK
.\gradlew.bat assembleDebug

# Build minified release APK and Play Store AAB
.\gradlew.bat assembleRelease bundleRelease
```

## Open in Android Studio

Open `f:\Personal\V-kard` directly in Android Studio (Ladybug / Meerkat or newer). The Gradle Wrapper (`8.13`) and Version Catalog are preconfigured.

---

## Google Play Store Assets & Release Notes

- Store-ready graphics are included in [`store_assets/`](store_assets/):
  - `play_icon_512.png` (512×512 Hi-res Icon)
  - `feature_graphic_1024x500.png` (1024×500 Feature Graphic)
  - `screenshots/` (1080×1920 framed screenshots)
- **Signing**: The `release` build type uses the debug signing config locally. Configure a release keystore in `app/build.gradle.kts` before uploading `app-release.aab` to Google Play Console.
- **Target SDK**: Built against `android-34`; update `compileSdk`/`targetSdk` to `35` if Google Play Console requires API 35 at upload time.

---

## License & Attribution

**Developed by Kathir ([skathir38](https://github.com/skathir38))**  
**Copyright © 2026 KatzKore. All Rights Reserved.**

Licensed under the **V-Kard Source & Distribution License** — see [`LICENSE`](LICENSE) for full terms (non-commercial personal/internal use only; no resale, commercial distribution, or rebranding without prior written permission).
