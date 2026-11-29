# Lisensi & atribusi pihak ketiga

Aplikasi Mentor memuat atau memakai komponen berikut:

| Komponen | Lisensi | Keterangan |
|---|---|---|
| eSpeak NG (WebAssembly, lewat `@echogarden/espeak-ng-emscripten`) | GPL-3.0 | Suara pria bawaan saat perangkat tidak punya suara pria. Jika aplikasi dibagikan, sertakan kode sumber aplikasi ini dan lisensi GPL-3.0. |
| Data Al-Qur'an Indonesia (`quran-json` 3.1.2) | CC BY 4.0 | Dipakai untuk mengenali ayat yang dikutip dalam dokumen. |
| Audio murottal Mishary Rashid Alafasy | Sesuai ketentuan penyedia (everyayah.com / islamic.network) | Diputar lewat internet; tidak disertakan dalam aplikasi. |
| Capacitor, `@capacitor-community/speech-recognition` | MIT | Pembungkus Android. |
| Tesseract.js, pdf.js, mammoth, JSZip, dsb. | Apache-2.0 / MIT | Dimuat saat dibutuhkan untuk OCR dan pembacaan berkas. |

Kode aplikasi Mentor sendiri: lisensi menyesuaikan keputusan pemilik repositori. Karena memuat eSpeak NG (GPL-3.0), publikasi luas sebaiknya memakai lisensi yang kompatibel dengan GPL-3.0.

## Suara offline neural
- **Piper** (rhasspy/piper, MIT) dan model **id_ID-news_tts-medium** (dilatih dari korpus berita; lisensi dataset lihat kartu model rhasspy/piper-voices).
- **onnxruntime-web** (Microsoft, MIT).
- Fonemisasi memakai eSpeak NG (GPL-3.0), sudah tercantum di atas.
