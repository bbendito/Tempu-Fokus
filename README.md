# Tempu Fokus

> **Scheduled Single App Mode (Android Kiosk Launcher)** — available in **Tetun**, **Bahasa Indonesia**, and **English**.

![description](https://github.com/bbendito/Tempu-Fokus/blob/68687764a6a6258cd56f63b15086ffc152987700/feature.png)

---

## English

**Tempu Fokus** is an Android Kiosk Launcher built with Kotlin and Jetpack Compose that helps users stay focused by locking the device to a single scheduled (or instantly selected) app, protected by an Admin PIN and offline Recovery Code.

### Key Features
- **Trilingual Support:** Choose **Tetun**, **Bahasa Indonesia**, or **English** on first launch and switch anytime in *Permissions & System*.
- **Admin PIN & Offline Recovery Code:** Protected by a 4–6 digit Admin PIN (SHA-256 hashed) plus a unique one-time **Recovery Code** (`TF-XXXX-XXXX`, SHA-256 hashed) to reset a forgotten PIN completely offline. Automatically rotates after each reset.
- **Real Installed Apps & Scheduling:** Lists launchable apps installed on the device (using `<queries>` with `CATEGORY_LAUNCHER` — no `QUERY_ALL_PACKAGES`) so you can set start/end schedules (including overnight) or lock an app immediately.
- **Kiosk Mode & Home Button Protection:** Uses the `CATEGORY_HOME` Default Home App role and an optional `AccessibilityService` to prevent returning to Home or switching away from the target app while locked.
- **Hidden 5-Tap Admin Unlock:** Tap the floating **Tempu Fokus** pill (or the top kiosk header bar) **5 times** in a row to open the Admin PIN dialog.
- **Simulated Time Lab:** Test scheduled locks instantly without waiting for real clock time.
- **Privacy-First & Local Storage:** All settings, schedules, and notes stay locally on the device via DataStore Preferences. `canRetrieveWindowContent="false"` ensures screen contents, keystrokes, and personal messages are never read.

### Tech Stack
- **Language & UI:** Kotlin, Jetpack Compose, Material Design 3
- **Storage & Security:** Android DataStore Preferences, `SecureRandom`, SHA-256 hashing
- **Android APIs:** `AccessibilityService`, `CATEGORY_HOME` Launcher Role, `PackageManager` (`<queries>`)

### Requirements & Build
- **JDK:** 17+ (JDK 21 recommended)
- **Android SDK:** `minSdk = 24`, `compileSdk / targetSdk = 37`

```bash
# Build Debug APK
./gradlew :app:assembleDebug
```
The compiled APK will be created at:
`app/build/outputs/apk/debug/app-debug.apk`

### Setup on an Android Phone
1. Install the APK and choose your language (**Tetun**, **Bahasa Indonesia**, or **English**).
2. Create a 4–6 digit Admin PIN and **save your Recovery Code** somewhere safe.
3. Review the Prominent Disclosure dialogs and enable **Default Home App** and **Accessibility → Tempu Fokus**.
4. Pick any installed app in the Admin panel, configure its schedule (or tap *Lock Now*), and activate Kiosk Mode.

---

## Tetun

**Tempu Fokus** mak aplikasaun Android **Kiosk Launcher** iha lian **Tetun**, **Bahasa Indonesia**, no **English** atu ajuda foku hodi xavi telemóvel ba aplikasaun ida tuir oráriu ka xavi kedas, protejidu ho PIN Admin no Kódigu Rekuperasaun.

### Funsionalidade Prinsipál
- **Lian Tolu:** Hili **Tetun**, **Bahasa Indonesia**, ka **English** bainhira loke ba dala uluk no bele troka iha *Lisensa & Sistema*.
- **PIN Admin & Kódigu Rekuperasaun:** Proteje ho PIN díjitu 4–6 (rai nu'udar hash SHA-256) no **Kódigu Rekuperasaun** (`TF-XXXX-XXXX`) atu reset PIN karik haluha — la presiza internet.
- **Lista Aplikasaun Real & Oráriu:** Hatudu aplikasaun hotu ne'ebé instala iha telemóvel atu tau oráriu ka xavi agora kedas (*Xavi Agora*).
- **Modu Kiosk & Xavi Botaun Home:** Blokeia botaun *Back/Home* no troka aplikasaun bainhira oráriu ativu (uza *Default Home App* no *AccessibilityService*).
- **Loke Xavi Admin Segredu:** Toku pil ki'ik **Tempu Fokus** (ka títulu leten) **dala 5 tutuir malu** atu hatama PIN Admin.
- **Laboratóriu Tempu Simulasaun:** Koko oráriu lalais la presiza hein oras real.
- **Privasidade & Offline:** Dadus hotu rai lokál de'it iha telemóvel (DataStore). La lee konteúdu ekran (`canRetrieveWindowContent="false"`) no la haruka dadus ba servidor liur.

### Oinsá Halo Build
```bash
./gradlew :app:assembleDebug
```
File APK sei mosu iha: `app/build/outputs/apk/debug/app-debug.apk`

---

## Bahasa Indonesia

**Tempu Fokus** adalah aplikasi Android **Kiosk Launcher** dalam bahasa **Tetun**, **Bahasa Indonesia**, dan **English** untuk membantu fokus dengan mengunci perangkat pada satu aplikasi terjadwal atau secara instan, dilindungi PIN Admin dan Kode Pemulihan offline.

### Fitur Utama
- **Tiga Bahasa:** Pilih **Tetun**, **Bahasa Indonesia**, atau **English** saat peluncuran pertama dan dapat diubah kapan saja di *Izin & Sistem*.
- **PIN Admin & Kode Pemulihan:** Dilindungi PIN 4–6 digit (hash SHA-256) serta **Kode Pemulihan** (`TF-XXXX-XXXX`) untuk mereset PIN yang lupa tanpa internet. Kode otomatis diganti dengan yang baru setelah dipakai.
- **Daftar Aplikasi Asli & Jadwal:** Menampilkan aplikasi yang terinstal di HP Anda untuk diatur jadwalnya atau dikunci langsung (*Kunci Sekarang*).
- **Mode Kiosk & Proteksi Tombol Home:** Memblokir tombol *Back/Home* dan perpindahan aplikasi saat sesi fokus aktif menggunakan *Default Home App* dan *AccessibilityService*.
- **Buka Kunci Admin Rahasia:** Ketuk pil kecil **Tempu Fokus** (atau bilah judul atas) **5 kali berturut-turut** untuk memunculkan dialog PIN Admin.
- **Laboratorium Waktu Simulasi:** Uji jadwal secara instan tanpa menunggu jam perangkat berubah.
- **Privasi & Offline:** Seluruh data disimpan lokal di perangkat (DataStore). `canRetrieveWindowContent="false"` memastikan isi layar, ketikan, dan pesan pribadi tidak pernah dibaca.

### Cara Build
```bash
./gradlew :app:assembleDebug
```
File APK akan tersedia di: `app/build/outputs/apk/debug/app-debug.apk`

---

## Security Note
- Do **not** commit `debug.keystore`, release keystores, or `.env` files to GitHub.
- Recommended GitHub topics: `android` `kotlin` `jetpack-compose` `material3` `kiosk-mode` `focus-app` `tetun` `accessibility-service`
