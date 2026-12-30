# Lancar Jaya - Pengelolaan Penyewaan Sepeda Motor

Aplikasi desktop Java Swing + MySQL. Proyek Akhir IF21W0508, Kelompok 3 Kelas A
(Teguh Albab Darun 243040003, Banyu Biankca 243040085, Reza Fauzan Zain 243040027).

## Kebutuhan
- JDK 17 atau lebih baru
- MySQL 8.0 atau lebih baru
- Maven 3.8+ (sudah tersedia di dalam NetBeans dan IntelliJ IDEA)

## Menjalankan
1. Buat basis data dan data uji (**schema.sql menghapus database `lancarjaya` yang lama**):
   ```
   mysql -u root -p -e "source sql/schema.sql"
   mysql -u root -p -e "source sql/data_uji.sql"
   ```
   Bisa juga membuka kedua berkas di MySQL Workbench lalu dijalankan berurutan.
2. Salin `db.properties.example` menjadi `db.properties`, isi user dan kata sandi MySQL.
3. Dari folder proyek:
   ```
   mvn clean package -DskipTests
   java -jar target/lancarjaya.jar
   ```
   Di NetBeans/IntelliJ: buka folder ini sebagai proyek Maven, lalu jalankan `id.lancarjaya.Main`
   dengan folder proyek sebagai working directory.

## Akun uji
| Username | Kata sandi | Peran |
|---|---|---|
| admin | admin123 | Admin |
| petugas | petugas123 | Petugas |
| pemilik | pemilik123 | Pemilik |
| lama | lama123 | Petugas nonaktif (untuk uji penolakan) |

Data uji memakai waktu relatif: `BK-00007` sedang berjalan dan sudah terlambat, sedangkan
`BK-00008` menunggu unit yang sama. Muat ulang kedua skrip sebelum demo agar waktunya segar.

## Skenario demo
1. **petugas** > Pengembalian: pilih BK-00007, isi km akhir 15500, simpan. Muncul denda telat dan
   peringatan booking berikutnya. Bayar sebagian, lalu lunasi.
2. **petugas** > Booking: buat booking baru, lalu Serah Terima dan Pengembalian.
3. **admin** > Perawatan: pilih motor Perlu Servis, buat jadwal hari ini, mulai, selesaikan.
4. **pemilik** > Laporan: L1 untuk November 2026 (3 transaksi, Rp 579.000) dan L2.

## Struktur kode (`src/main/java/id/lancarjaya`)
| Paket | Isi |
|---|---|
| `model` | Objek data; `Motor`, `MotorMatic`, `MotorManual` |
| `dao`, `dao/impl` | Interface DAO dan implementasinya. Semua SQL ada di sini |
| `service` | Aturan bisnis, validasi, transaksi P1-P4, laporan |
| `ui` | Form Swing; akses basis data lewat `SwingWorker` (`Tugas`) |
| `config`, `util` | Koneksi dan transaksi, hash kata sandi, format |

## Bukti konsep OOP (Bab 4.1)
| Konsep | Lokasi |
|---|---|
| Enkapsulasi | `Motor`: status dan km hanya berubah lewat `sewakan`, `kembalikan`, `mulaiServis`, `selesaiServis` |
| Pewarisan | `MotorMatic`, `MotorManual` |
| Abstraksi | `Motor.persenDiskon()`, `Motor.batasKmServis()` |
| Interface | `dao/*Dao` dipakai service, diimplementasikan `dao/impl/*DaoImpl` |
| Polimorfisme | `BookingService.hitung` memanggil `motor.hitungDiskon` lewat tipe `Motor` |

## Pengujian
`mvn test`. `AturanBisnisTest` tidak memerlukan basis data. `AlurTest` memakai server di
`db.properties` dan membuat database terpisah `lancarjaya_uji` (user perlu hak membuat database).
Tanpa `db.properties`, `AlurTest` dilewati.

| ID | Skenario | Method uji |
|---|---|---|
| UJ-01, 02 | Login benar / salah, hak menu | `AlurTest.login` |
| UJ-03 | Tarif "abc" | `AturanBisnisTest.isianUang` |
| UJ-04, 12 | P1 sampai P4, muncul di L1 dan L2 | `AlurTest.alurP1SampaiP4` |
| UJ-05 | Data terbaca ulang | `AlurTest.alurP1SampaiP4` (objek aplikasi baru; tutup-buka jendela diuji manual) |
| UJ-06, 07 | Bersentuhan diterima, tumpang tindih 1 menit ditolak | `AlurTest.jadwalBersentuhanDiterimaTumpangTindihDitolak` |
| UJ-08, 09 | Pencarian ada / tidak ada | `AlurTest.pencarian` |
| UJ-10, 11 | L1 dua periode | `AlurTest.laporanDuaPeriode` |
| Tambahan | Telat 60/61 menit, 2.999/3.000 km | `AturanBisnisTest` |
| Tambahan | Dua pemesanan bersamaan, rollback | `AlurTest` |

## Keputusan yang dipakai
Semua butir bertanda [KEPUTUSAN] di PRD dan [K] di rules diterapkan sesuai usulannya.
**Kelompok perlu menyetujuinya.**

Tambahan di luar kedua dokumen (mohon ikut disetujui atau dihapus):
- Serah terima ditolak bila jadwal booking sudah berakhir.
- Serah terima lebih awal ditolak bila menabrak jadwal lain.
- Servis tidak bisa dijadwalkan di tanggal lampau; dimulai lebih awal hanya bila tidak ada booking.
- Waktu kembali tidak boleh di masa depan.
- Denda kerusakan hanya untuk kondisi Rusak, dan keterangannya wajib.
- NIK 16 digit, nomor SIM 12-20 digit, telepon 8-15 digit.
- Durasi sewa maksimal 365 hari.
- Batas km servis mengikuti kategori (AB-05), tidak bisa diketik.
- Kategori tidak bisa diubah bila sudah dipakai.

## Hal yang perlu dibahas
- Motor yang sudah kembali tetapi belum lunas tetap berstatus Disewa (mengikuti PRD), sehingga
  belum bisa diserahkan ke pelanggan berikutnya.
- L2 menghitung hari kalender (mengikuti PRD): sewa 24 jam dari pukul 09:00 terhitung 2 hari.
- Persetujuan kasus dari dosen lewat aslab belum dicatat (PRD bagian 16).

## Pustaka
MySQL Connector/J 8.4.0 (aplikasi) dan JUnit 5 (uji). Selain itu hanya Java standar.
