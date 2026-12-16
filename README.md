# Game Launcher (Android 7.0+ / ARMv7)

Launcher native untuk koleksi game web (Construct 3, Phaser, dll.). Semua game dikemas **offline di dalam APK**
dan dijalankan lewat WebView layar penuh.

- Menu grid + pencarian, thumbnail otomatis (huruf berwarna bila game tidak punya ikon)
- `minSdk 24` (Android 7.0) ke atas; tanpa kode native, jadi berjalan di `armeabi-v7a` maupun `arm64-v8a`
- Tiap game punya origin sendiri, sehingga save/localStorage antar-game tidak bertabrakan
- Jembatan `window.Android` disediakan (`gameLoaded`, `showRewardedVideo`, dst.). Tanpa SDK iklan, iklan reward
  dianggap selesai dan hadiahnya langsung diberikan.
- Orientasi otomatis dari `appmanifest.json` (portrait / landscape)

## Struktur repo

```
.github/workflows/build-apk.yml   workflow build
app/                              proyek Android
scripts/prepare_assets.py         salin game + buat games.json + thumbnail
launcher/overrides.json           ubah judul / sembunyikan game / set thumbnail
game_asset/                       <-- taruh folder game di sini (hasil ekstrak game_asset.zip)
```

`game_asset/` berisi folder game langsung di dalamnya:

```
game_asset/
  link_2248/index.html
  chess/index.html
  phaser.min.js  jquery.min.js  fonts/ ...   (library bersama di root)
```

## Build di GitHub

1. Ekstrak `game_asset.zip` ke folder `game_asset/` di repo, lalu commit dan push ke branch `main`.
   (Isi zip ~300 MB terdiri dari banyak file kecil, tidak ada file di atas 100 MB. Jangan commit file `.zip`-nya,
   ukurannya melewati batas 100 MB GitHub.)
2. Workflow **Build APK** jalan otomatis. APK ada di tab **Actions → run terbaru → Artifacts → GameLauncher-apk**.
3. Alternatif tanpa meng-commit game: jalankan workflow manual (**Actions → Build APK → Run workflow**) dan isi
   `assets_url` dengan link langsung ke `game_asset.zip` (mis. file di GitHub Release repo lain).
4. Push tag `v1.0` (dst.) untuk membuat GitHub Release berisi APK.

### Keystore tetap (disarankan)

Tanpa secret, workflow membuat keystore baru di tiap build, sehingga APK hasil build berikutnya
tidak bisa meng-update APK sebelumnya (harus uninstall dulu). Agar bisa update:

```bash
keytool -genkeypair -v -keystore release.jks -storetype PKCS12 -alias gamelauncher \
  -keyalg RSA -keysize 2048 -validity 10000
base64 -w0 release.jks     # salin hasilnya
```

Tambahkan di **Settings → Secrets and variables → Actions**:

| Secret | Isi |
|---|---|
| `KEYSTORE_BASE64` | hasil `base64 -w0 release.jks` |
| `KEYSTORE_PASSWORD` | password keystore |
| `KEY_ALIAS` | `gamelauncher` |
| `KEY_PASSWORD` | password key (boleh sama dengan password keystore) |

Simpan `release.jks` baik-baik; jangan di-commit.

## Build lokal (opsional)

Butuh JDK 17, Android SDK, Gradle 8.5, Python 3 + Pillow.

```bash
pip install pillow
python scripts/prepare_assets.py --src game_asset --out app/build_assets
gradle :app:assembleDebug        # APK debug: app/build/outputs/apk/debug/
```

(`assembleRelease` butuh variabel env `KEYSTORE_FILE`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`.)

## Mengatur game

Edit `launcher/overrides.json`:

```json
{
  "twenty48":  { "title": "2048" },
  "among_us":  { "hidden": true },
  "chess":     { "thumb": "img/cover.png", "orientation": "portrait" }
}
```

- `title`: judul di menu (default: nama folder dirapikan)
- `hidden`: `true` untuk tidak memasukkan game ke APK (APK jadi lebih kecil)
- `thumb`: path gambar **relatif terhadap folder game** untuk dijadikan thumbnail
- `orientation`: `portrait`, `landscape`, atau `any`

Menambah game baru: taruh foldernya (harus ada `index.html`) di `game_asset/`, commit, selesai.

## Catatan

- **Android System WebView / Chrome** di perangkat harus versi modern. Di Android 7 perbarui lewat Play Store;
  jika WebView terlalu lama, game Construct 3 bisa gagal dimuat.
- Folder `ad-viewer`, `dexopt`, `plugins`, `loading-html`, `audience_network.dex`, `cordova.js` dan
  `index.html` (template Unity) di root tidak dimasukkan ke APK karena tidak dipakai.
- Service worker (`sw.js`) dimatikan karena semua file sudah ada lokal.
- Log konsol game muncul di logcat dengan tag `GameConsole` (berguna untuk debug).
- Tombol Back di dalam game: tekan dua kali untuk kembali ke menu.
