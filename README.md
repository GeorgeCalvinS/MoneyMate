# MoneyMate - Student Finance Tracker

Aplikasi Android untuk mencatat keuangan mahasiswa: pemasukan, pengeluaran, tabungan, laporan bulanan, scan struk dengan AI, dan split bill dengan teman.

Dibuat dengan **Kotlin** dan **Firebase**, memakai paket gratis (Spark) tanpa kartu kredit.

## Fitur

| Fitur | User | VIP | Admin |
| --- | :-: | :-: | :-: |
| Daftar, login, lupa password | ✓ | ✓ | ✓ |
| Kunci aplikasi dengan sidik jari atau wajah | ✓ | ✓ | ✓ |
| Mode terang dan gelap | ✓ | ✓ | ✓ |
| Catat, ubah, cari, dan hapus transaksi, juga saat offline | ✓ | ✓ | |
| Tabungan sebagai dompet sendiri, terpisah dari saldo utama | ✓ | ✓ | |
| Target saldo: punya sejumlah uang pada tanggal tertentu | ✓ | ✓ | |
| Anggaran bulanan: batas pengeluaran, dengan sisa dan persennya di Beranda | ✓ | ✓ | |
| Tagihan rutin: kos dan langganan, dengan pengingat di HP dan tombol lunas | ✓ | ✓ | |
| Widget di layar utama HP: sisa anggaran dan tagihan terdekat | ✓ | ✓ | |
| Mata uang utama, dan transaksi dalam 16 mata uang dengan kurs otomatis | ✓ | ✓ | |
| Laporan dan grafik bulanan, dengan rincian transaksi per kategori | ✓ | ✓ | |
| Scan struk: foto dibaca Gemini, lalu diperiksa pengguna | ✓ | ✓ | |
| Ikut split bill teman lewat kode QR | ✓ | ✓ | |
| Membuat split bill: rata, per menu, atau manual | | ✓ | |
| Melihat statistik, memberi VIP, dan memblokir akun | | | ✓ |
| Mengatur kategori untuk profil Mahasiswa dan Umum | | | ✓ |

## Teknologi

- Kotlin, XML dengan View Binding, Fragment, ViewModel, dan StateFlow
- Firebase Authentication dan Cloud Firestore
- Firebase AI Logic (Gemini) dan App Check (Play Integrity) untuk scan struk
- ML Kit document scanner, Google code scanner, dan ZXing untuk QR
- Kurs harian gratis dari [ExchangeRate-API](https://www.exchangerate-api.com), tanpa akun dan tanpa kunci
- AndroidX Biometric dan Material 3

## Susunan kode

```
app/src/main/java/com/example/moneymate/
  data/    Repository. Hanya bagian ini yang berbicara dengan Firebase dan Gemini
  model/   Data dan perhitungan, tanpa kode Android, jadi mudah diuji
  ui/      Layar, satu folder per fitur
  util/    Format uang, tanggal, foto, dan kode QR
firestore.rules   Aturan keamanan database
```

Semua nominal disimpan sebagai Rupiah utuh (`Long`), bukan pecahan. Transaksi dalam mata uang lain juga menyimpan nominal aslinya dalam satuan terkecil, misalnya sen.

Saldo utama adalah semua transaksi dikurangi uang di tabungan. Menabung hanya memindahkan uang, jadi tidak dihitung sebagai pengeluaran.

Pembagian split bill selalu berjumlah tepat sama dengan totalnya.

## Menjalankan proyek

1. Buka folder ini di Android Studio, lalu tunggu Gradle selesai.
2. Jalankan di HP atau emulator dengan Android 7.0 atau lebih baru.

Untuk menjalankan tes perhitungan: `./gradlew testDebugUnitTest`.

### Scan struk di laptop baru

App Check hanya menerima aplikasi dari laptop yang sidik jari kuncinya (SHA-256) sudah didaftarkan. Tanpa itu, fitur lain tetap berjalan, tetapi scan struk menampilkan "belum aktif".

1. Jalankan `./gradlew signingReport`, lalu salin nilai SHA-256 dari varian `debug`.
2. Buka Firebase console, pilih Project settings, lalu tambahkan nilai itu di aplikasi Android.

### Admin pertama

Admin tidak bisa dibuat dari aplikasi. Daftar seperti biasa, lalu ubah `role` menjadi `admin` di Firestore pada `users/{uid}`.

## Panduan demo

Siapkan tiga akun: satu user biasa, satu VIP, dan satu admin. Isi akun VIP dengan beberapa transaksi dari dua bulan berbeda supaya grafiknya terlihat.

1. **Transaksi.** Login sebagai VIP, tambah pengeluaran, lalu tunjukkan saldo dan ringkasan bulan ini di Beranda berubah.
2. **Offline.** Nyalakan mode pesawat, tambah transaksi, lalu matikan lagi. Datanya tersinkron sendiri.
3. **Tabungan dan laporan.** Setor ke satu target, tunjukkan saldo utama berkurang di Beranda, lalu buka Laporan, ganti bulannya, dan ketuk satu kategori untuk melihat transaksinya.
4. **Target saldo.** Di Beranda, buat target Rp 1.000.000 untuk minggu depan. Kartunya menghitung tambahan uang per hari.
5. **Anggaran.** Di Beranda, buat anggaran bulanan. Batangnya dan uang aman per hari ikut menyesuaikan.
6. **Tagihan rutin.** Tambah Kos yang jatuh tempo besok, lalu tekan Tandai lunas. Pengeluarannya tercatat dan jatuh temponya pindah ke bulan depan. Pengingatnya muncul pukul 9 pagi, sehari sebelumnya dan pada harinya.
7. **Widget.** Tekan lama layar utama HP, pilih Widget, lalu cari MoneyMate.
8. **Mata uang.** Tambah pengeluaran, tekan Rp di samping nominal, pilih US$, lalu tunjukkan kedua nominalnya di Beranda.
9. **Scan struk.** Di Beranda, tekan Scan struk, foto satu struk, lalu periksa hasilnya di layar Cek struk.
10. **Split bill.** Dari hasil scan, tekan Bagi dengan teman. Tambah nama teman, pilih siapa memakan apa, lalu simpan.
11. **Undang teman.** Tekan Undang teman, lalu pindai kode QR-nya dari HP kedua dengan akun user biasa.
12. **Kunci aplikasi.** Aktifkan di Profil, tutup aplikasi lebih dari satu menit, lalu buka lagi.
13. **Admin.** Login sebagai admin, jadikan user biasa VIP, tambah satu kategori, lalu tunjukkan keduanya langsung muncul di HP lain.

## Privasi dan keamanan

- Setiap pengguna hanya bisa membaca transaksinya sendiri. Admin pun tidak bisa melihatnya.
- Foto struk tidak disimpan. Foto hanya dikirim ke Gemini setelah pengguna setuju. Pada paket gratis, Google dapat memakainya untuk mengembangkan layanannya.
- Tidak ada API key Gemini di dalam kode.
