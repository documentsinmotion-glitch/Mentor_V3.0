# Mentor — Belajar dengan mendengarkan dalam satu genggaman

Aplikasi pembaca dokumen (TTS) berbahasa Indonesia/English: membaca PDF, Word, PowerPoint, Excel, EPUB, HTML, gambar (OCR), dan laman web; kuis lisan; ayat Al-Qur'an dalam dokumen dibacakan Mishary Alafasy.

Repositori ini membungkus aplikasi web (`app/index.html`) menjadi **APK Android** dengan Capacitor. **APK dibangun otomatis oleh GitHub Actions** — Anda tidak perlu memasang Android Studio.

## Cara mendapatkan APK (±10 menit)

1. **Buat repositori baru** di github.com → *New repository* (nama bebas, mis. `mentor-app`; boleh *Private*).
2. **Unggah isi folder ini** (bukan folder induknya):
   - **Cara paling mudah (disarankan):** pasang *GitHub Desktop* → *Add local repository* → *Publish repository*.
   - **Lewat terminal:**
     ```bash
     cd mentor-app
     git init -b main
     git add -A
     git commit -m "Mentor 1.0"
     git remote add origin https://github.com/<akun-anda>/mentor-app.git
     git push -u origin main
     ```
   - **Lewat web (Add file → Upload files):** seret semua berkas. Folder tersembunyi `.github` sering tidak ikut terseret; jika begitu, buat manual: *Add file → Create new file*, ketik nama `.github/workflows/android.yml`, lalu tempel isi dari `scripts/android-workflow.yml`.
3. Buka tab **Actions** di repositori → alur kerja **Build APK Mentor** berjalan otomatis setiap ada *push* (atau tekan **Run workflow**). Proses pertama ±6–10 menit.
4. Setelah ada tanda centang hijau, buka run tersebut → bagian **Artifacts** → unduh **Mentor-debug-apk** (zip berisi `app-debug.apk`).
5. Kirim `app-debug.apk` ke ponsel Android, buka, dan izinkan *Pasang dari sumber ini* bila diminta. Izinkan mikrofon saat kuis lisan.

### APK dengan rilis GitHub
Buat *Release* di GitHub (tab **Releases → Draft a new release**, beri tag mis. `v1.0.0`, *Publish*). APK otomatis terlampir pada rilis itu sehingga mudah dibagikan lewat tautan.

## Mengubah nama, ikon, dan id aplikasi
- **Nama / ID paket:** `capacitor.config.json` (`appName`, `appId`). ID paket harus unik bila nanti diterbitkan ke Google Play.
- **Ikon & layar pembuka:** ganti PNG di folder `assets/` (ukuran sama), lalu *push*.
- **Isi aplikasi:** edit `app/index.html` (berkas tunggal yang sama dengan versi web/Vercel).

## Yang perlu diketahui
- **Suara baca** memakai mesin teks-ke-ucapan Android (Google) lewat plugin native `@capacitor-community/text-to-speech`, karena daftar suara WebView sering kosong. Pasang data suara Indonesia di *Setelan → Teks-ke-ucapan → Mesin Google → Instal data suara → Indonesia*. Jika perangkat tidak punya suara untuk jenis yang dipilih (mis. suara **Pria**, atau tidak ada suara Indonesia sama sekali), aplikasi memakai eSpeak bawaan (offline, agak robotik) sebagai cadangan.
- **Kuis lisan** memakai pengenalan suara Android lewat jembatan `scripts/native-shim.js` (butuh izin mikrofon dan layanan suara Google).
- **Membaca alamat web** memakai `CapacitorHttp` (melewati batas CORS). Jika ada masalah, ubah `enabled` menjadi `false` di `capacitor.config.json`.
- **OCR, pembaca PDF/Word, dan audio ayat** memuat sumber dari internet saat pertama dipakai, jadi perlu koneksi.
- APK ini adalah **debug-signed**: aman dipasang langsung di ponsel, tetapi **tidak bisa diunggah ke Google Play**. Untuk Play Store, diperlukan keystore rilis dan AAB; mintalah bantuan saya untuk menambahkannya.
- Build dikonfigurasi untuk Capacitor 7 (Java 21, Android 6.0+ / API 23).

## Suara Google yang lebih natural (opsional)
Di **Lainnya → Suara Google**, tempel kunci API Google Cloud. Suara Wanita/Pria lalu memakai **Chirp 3 HD** (Kore untuk wanita, Charon untuk pria). Batas gratis per bulan menurut halaman harga Google: 1 juta karakter untuk Chirp 3 HD. Aplikasi menghitung perkiraan pemakaian dan otomatis kembali ke suara perangkat pada 950 ribu karakter.
1. Buat proyek di console.cloud.google.com dan **aktifkan penagihan** (wajib; Google menagih otomatis jika melewati kuota gratis).
2. Aktifkan **Cloud Text-to-Speech API**.
3. *APIs & Services → Credentials → Create credentials → API key*. Batasi kunci hanya ke **Cloud Text-to-Speech API**.
4. Pasang **Budget alert** (mis. Rp 20.000) agar ada pemberitahuan jika biaya muncul.
5. Tempel kunci di aplikasi. Kunci hanya disimpan di perangkat Anda; jangan menaruhnya di repositori.

## Menjalankan di komputer sendiri (opsional)
```bash
npm ci
npm run build:www
npx cap add android && node scripts/patch-android.js
npx capacitor-assets generate --android --assetPath assets
npx cap sync android
cd android && ./gradlew assembleDebug   # butuh JDK 21 + Android SDK
```
APK keluar di `android/app/build/outputs/apk/debug/app-debug.apk`.

Lisensi & atribusi: lihat `NOTICE.md`.

## Suara offline neural (tanpa internet)
Workflow di atas otomatis memasukkan model suara **Piper Indonesia (`id_ID-news_tts-medium`, ±32 MB (diperkecil otomatis ke fp16 oleh `scripts/make-half.py`))** dan mesin **onnxruntime-web** ke dalam APK (folder `neural/`), sehingga APK menjadi ±60 MB tetapi suara baca Indonesia **berjalan sepenuhnya offline**.
- **Wanita:** suara neural asli model.
- **Pria:** suara model yang sama dengan nada dan formant diturunkan lewat pemrosesan sinyal (bukan model pria sungguhan, jadi tidak seluwes suara Google Chirp).
- Urutan pemakaian: Google Chirp (jika kunci diisi) → suara neural offline → suara perangkat → eSpeak.
- Saat pertama dipakai, ada jeda beberapa detik untuk memuat model; setelah itu cepat. Di **Lainnya → Suara offline neural** ada saklar untuk mematikannya.
- Di versi web (bukan APK), tombol **Unduh (±73 MB)** menyimpan model di peramban sekali saja.

## Memilih voice perangkat
Di panel **Suara** ada dua pilihan, **Voice Indonesia** dan **Voice English**, berisi semua voice teks-ke-ucapan yang terpasang di perangkat (♀/♂ menandai perkiraan jenis kelamin, ✦ menandai voice "Natural", *online* berarti perlu internet). Pilih salah satu lalu tekan ▶ untuk mencoba. Voice pilihan dipakai apa adanya (tanpa pengubahan nada) dan tersimpan. Bila dibiarkan **Otomatis**, aplikasi memakai voice perangkat yang paling cocok dengan pilihan Wanita/Pria, dan baru memakai suara cadangan (neural offline, lalu eSpeak) kalau perangkat tidak punya voice Indonesia.
Untuk menambah voice di Android: Setelan → Sistem → Bahasa → Keluaran teks-ke-ucapan → Mesin Google → Instal data suara → Indonesia.

## Suara native Google (v1.9)
APK kini membawa plugin `NaturalTts` (`scripts/native/NaturalTtsPlugin.java`): memaksa **Layanan Suara Google** (`com.google.android.tts`) bila terpasang, otomatis memakai mesin bawaan bila tidak ada/gagal, memilih voice terbaik (kualitas, lokal vs jaringan), memakai AudioAttributes `CONTENT_TYPE_SPEECH` + audio focus (duck), dan `<queries>` untuk Android 11+. Di Pengaturan → Voice perangkat ada kartu "Mesin suara Android" dengan tombol pasang Layanan Suara Google / unduh data suara Indonesia.
Bila plugin gagal dikompilasi, workflow otomatis membangun ulang tanpa plugin (`node scripts/patch-android.js --revert-native`).


## v2.3.0 — suara online di APK & suara pria natural
- Suara online gratis (Google Terjemahan / StreamElements) di APK kini diminta lewat HTTP native Capacitor (tanpa batas CORS WebView); sebelumnya mudah gagal lalu jatuh ke suara robot perangkat.
- Pria Indonesia: suara Google Terjemahan diubah nada & formant-nya menjadi suara pria (online). Pria Inggris: Brian (StreamElements).
- Bila plugin native gagal dikompilasi, tab *Summary* run GitHub Actions kini menampilkan baris `error:` penyebabnya.


## v3.0.0 — Ruang Belajar
Mentor kini memahami isi dokumen (semua lokal, tanpa model atau internet):
- **Intisari**: ringkasan otomatis (TextRank) dalam 3 panjang (kilat ±1 mnt, ringkas, lengkap), bisa didengar kalimat demi kalimat dengan sorotan, plus peta materi dan istilah kunci.
- **Tanya dokumen**: ketik atau ucapkan pertanyaan; Mentor mencari bagian paling relevan (BM25), menyorot kata yang cocok, dan membacakannya.
- **Kartu ingat**: kartu definisi dan isian rumpang dibuat otomatis, dijadwalkan ulang dengan SM-2, jawab dengan layar atau suara; **Mode telinga** tanpa layar.
- **Kendali suara** (tombol mikrofon): putar, jeda, berikutnya, sebelumnya, ulangi, lebih cepat/lambat, intisari, kartu, "tanya apa itu …", "tidur 30 menit". Butuh pengenalan suara peramban (Chrome/Edge); WebView Android umumnya belum mendukung.
- **Timer tidur**, **Media Session**, dan **pustaka tersimpan** di perangkat (IndexedDB) lengkap dengan posisi baca terakhir.

## v3.1.0 — Analisis jawaban otomatis & penjelasan
- Penganalisis offline: menentukan kunci soal tanpa kunci (hitungan, definisi, bukti dari isi dokumen, Benar/Salah, "kecuali/bukan", isian rumpang, "semua benar"). Tingkat keyakinan ditampilkan; yang lemah diberi label "perkiraan".
- Opsi baru Atur › Kuis: "Bacakan penjelasan juga saat jawaban benar" (penjelasan untuk jawaban salah selalu ada).
- Format baru: soal Benar/Salah, tag poin "(5 poin)" dan tingkat kesulitan diabaikan dari teks soal.
- Penggabungan opsi: tombol mode terang/gelap kini satu dengan Tema warna di dialog "Tampilan".
