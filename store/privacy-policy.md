# Kebijakan Privasi SUNNA

Berlaku sejak: 22 Desember 2026

SUNNA adalah aplikasi widget ayat harian, jadwal salat, dan tasbih. SUNNA tidak punya akun, tidak punya server sendiri, tidak memasang iklan, dan tidak memakai analytics atau pelacakan apa pun.

## Data yang dipakai

**Lokasi perkiraan (opsional).** Kalau kamu mengizinkan, SUNNA membaca lokasi perkiraan HP (izin `ACCESS_COARSE_LOCATION`) untuk menghitung jadwal salat. Perhitungan jadwal dilakukan sepenuhnya di HP.

Untuk menampilkan nama kota, koordinat itu diteruskan satu kali ke layanan geocoding bawaan Android (`Geocoder`), yang di sebagian besar HP disediakan oleh Google. Penggunaan data oleh layanan itu mengikuti kebijakan privasi Google: https://policies.google.com/privacy. SUNNA sendiri tidak mengirim lokasimu ke server mana pun.

Kamu juga bisa memilih kota dari daftar tanpa memberi izin lokasi sama sekali.

**Pengaturan dan hitungan tasbih.** Pilihan bahasa, tema, font, kota tersimpan, dan hitungan tasbih disimpan hanya di HP (DataStore). Data ini ikut cadangan otomatis Android ke akun Google kamu kalau fitur cadangan di HP aktif, dan terhapus saat aplikasi di-uninstall.

**Audio murottal.** Kalau kamu menekan tombol putar di halaman baca Quran, SUNNA memutar murottal Mishary Rashid Alafasy langsung dari everyayah.com. Seperti saat membuka situs web biasa, server itu menerima alamat IP HP kamu dan nomor ayat yang diputar. SUNNA tidak mengirim data lain dan tidak menyimpan riwayat putar. Fitur lain tetap jalan tanpa internet.

**Fitur AI (opsional).** Kalau kamu memakai fitur AI, yaitu cerita "apa yang ingin kamu perbaiki" saat pertama membuka aplikasi dan chat asisten SUNNA AI, teks yang kamu tulis dikirim ke Google (Gemini API melalui Firebase AI Logic) untuk dibuatkan jawaban. Bersama permintaan itu, Firebase App Check memeriksa bahwa aplikasinya asli. SUNNA tidak punya server. Percakapan hilang saat aplikasi ditutup, kecuali 20 jawaban terakhir untuk pertanyaan pembuka yang disimpan di HP paling lama 30 hari supaya pertanyaan yang sama tidak perlu dikirim lagi. Tema fokus, catatan yang kamu tulis, dan kalimat pengingat juga disimpan di HP. SUNNA memakai Gemini API versi gratis: Google boleh memakai teks dan jawabannya untuk mengembangkan produknya, dan peninjau manusia bisa membacanya setelah dilepas dari akun pengembang. Selebihnya mengikuti ketentuan Gemini API dan kebijakan privasi Google. Kalau widget Daily Reminder dipasang, tema fokus dan catatanmu juga dikirim sekitar sebulan sekali, atau saat tema diganti, untuk menulis kalimat baru. Jangan tulis data pribadi sensitif di chat. Fitur ini tidak wajib dipakai.

## Data yang tidak dikumpulkan

SUNNA tidak menjual data pribadi. Tidak ada nama, email, nomor HP, kontak, foto, atau riwayat penggunaan yang dikirim ke luar HP, selain yang dijelaskan di atas.

## Anak-anak

SUNNA ditujukan untuk pengguna berusia 18 tahun ke atas.

## Perubahan

Kalau kebijakan ini berubah, versi terbaru akan dipasang di halaman yang sama dengan tanggal berlaku yang baru.

## Kontak

Pertanyaan soal privasi: qoisyahmad.f@gmail.com

---

# SUNNA Privacy Policy

Effective: 22 December 2026

SUNNA is a widget app for a daily verse, prayer times and a tasbih counter. It has no accounts, no server of its own, no ads, and no analytics or tracking.

**Approximate location (optional).** With your permission, SUNNA reads your phone's approximate location (`ACCESS_COARSE_LOCATION`) to calculate prayer times, entirely on the phone. To show a city name, the coordinates are passed once to Android's built-in geocoding service (`Geocoder`), which on most phones is provided by Google under its privacy policy (https://policies.google.com/privacy). SUNNA itself never sends your location to any server. You can also pick a city from a list without granting location access.

**Settings and tasbih count** are stored only on the phone. They are included in Android's automatic backup to your Google account if backup is on, and are removed when you uninstall the app.

**Recitation audio.** When you tap play in the Quran reader, SUNNA streams Mishary Rashid Alafasy's recitation from everyayah.com. As with opening any website, that server receives your phone's IP address and which verse is played. SUNNA sends nothing else and keeps no listening history. Everything else works without internet.

**AI features (optional).** If you use the AI features (the "what would you like to improve" note on first launch and the SUNNA AI assistant chat), the text you write is sent to Google (the Gemini API through Firebase AI Logic) to generate a reply, and Firebase App Check verifies the app is genuine. SUNNA has no server. The chat is cleared when the app closes, except the last 20 answers to opening questions, which stay on the phone for up to 30 days so the same question doesn't have to be sent again. Your focus themes, your note and reminder lines are also stored on the phone. SUNNA uses the no-cost Gemini API: Google may use the text and the replies to develop its products, and human reviewers may read them after they are disconnected from the developer's account. Otherwise the Gemini API terms and Google's privacy policy apply. If the Daily Reminder widget is on your home screen, your focus themes and note are also sent about once a month, or when you change themes, to write new lines. Avoid writing sensitive personal details in the chat. These features are optional.

SUNNA does not sell personal data, and nothing leaves the phone other than what is described above. It is intended for users aged 18 and over. Contact: qoisyahmad.f@gmail.com
