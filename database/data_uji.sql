-- TODO: data uji (akun, tipe motor, unit, pelanggan, transaksi)
-- Data uji Lancar Jaya. Jalankan setelah schema.sql.
-- Akun: admin/admin123, petugas/petugas123, pemilik/pemilik123, lama/lama123 (nonaktif).
-- Kata sandi disimpan sebagai PBKDF2-HMAC-SHA256 bersalt (120.000 iterasi).
USE lancarjaya;

INSERT INTO pengguna (id, username, hash, salt, peran, aktif) VALUES
(1,'admin',  '6bdaab7097be271c7d0e2f40e17551aa51915477b7663cc1bf19c4a3f2e97c19','d324a90cc8e04f21217d764db64c276f','ADMIN',TRUE),
(2,'petugas','c4596cf4db5a5ae1e4bb0199f42ad0c51764a9fa38b0c5ff4e8079383555cdc2','7be2a293b15491991d81a909be8cd431','PETUGAS',TRUE),
(3,'pemilik','0e39ad14975b7c75e12dbde12f21d2f59d813459d35d27b6080016414707357b','8a7caeaacc4d1065f9d4b03c86ed5053','PEMILIK',TRUE),
(4,'lama',   '26f5451c8b9cb496663e1d4c05bf87a1c19ba91aca3c49f4445deb3ed34486bb','d426a6336af3d5270fefe0d309038bc0','PETUGAS',FALSE);

INSERT INTO tipe_motor (id, nama, kategori, tarif_harian, batas_km_servis) VALUES
(1,'Honda Beat','MATIC',75000,3000),
(2,'Honda Vario 160','MATIC',100000,3000),
(3,'Honda Supra X 125','MANUAL',70000,4000),
(4,'Yamaha Vixion','MANUAL',120000,4000);

INSERT INTO motor (id, tipe_id, pelat, nama, km_terakhir, km_servis_terakhir, status) VALUES
(1,1,'D 1001 LJ','Beat Hitam',12500,11000,'TERSEDIA'),
(2,1,'D 1002 LJ','Beat Putih',8200,6000,'TERSEDIA'),
(3,2,'D 2001 LJ','Vario Merah',5999,3000,'TERSEDIA'),
(4,2,'D 2002 LJ','Vario Hitam',15400,14000,'DISEWA'),
(5,3,'D 3001 LJ','Supra Biru',21000,18000,'TERSEDIA'),
(6,3,'D 3002 LJ','Supra Hitam',30100,26000,'PERLU_SERVIS'),
(7,4,'D 4001 LJ','Vixion Merah',9000,8000,'TERSEDIA');

INSERT INTO pelanggan (id, nama, nik, no_sim, telepon, alamat) VALUES
(1,'Andi Pratama', '3273010101000001','120012345601','081200000001','Jl. Merdeka 1, Bandung'),
(2,'Siti Rahma',   '3273010101000002','120012345602','081200000002','Jl. Braga 12, Bandung'),
(3,'Budi Santoso', '3273010101000003','120012345603','081200000003','Jl. Dago 45, Bandung'),
(4,'Dewi Lestari', '3273010101000004','120012345604','081200000004','Jl. Setiabudi 9, Bandung'),
(5,'Rizky Maulana','3273010101000005','120012345605','081200000005','Jl. Buah Batu 77, Bandung');

SET @kini = CAST(DATE_FORMAT(NOW(), '%Y-%m-%d %H:%i:00') AS DATETIME);

-- Riwayat selesai (bahan laporan November dan Desember 2026)
INSERT INTO booking (id, pelanggan_id, motor_id, pengguna_id, mulai, selesai, hari, tarif_harian, diskon, total, status) VALUES
(1,1,1,2,'2026-11-03 09:00','2026-11-04 09:00',1, 75000,    0, 75000,'SELESAI'),
(2,2,3,2,'2026-11-10 08:00','2026-11-13 08:00',3,100000,15000,285000,'SELESAI'),
(3,3,5,2,'2026-11-20 10:00','2026-11-23 10:00',3, 70000,21000,189000,'SELESAI'),
(4,4,7,2,'2026-12-01 09:00','2026-12-03 09:00',2,120000,    0,240000,'SELESAI'),
(5,5,2,2,'2026-12-08 09:00','2026-12-12 09:00',4, 75000,15000,285000,'SELESAI'),
(6,2,1,2,'2026-12-18 13:00','2026-12-19 13:00',1, 75000,    0, 75000,'SELESAI');

-- Sedang berjalan dan sudah terlambat (bahan uji P3, denda, dan peringatan AB-07)
INSERT INTO booking (id, pelanggan_id, motor_id, pengguna_id, mulai, selesai, hari, tarif_harian, diskon, total, status) VALUES
(7,1,4,2,@kini - INTERVAL 51 HOUR, @kini - INTERVAL 3 HOUR, 2,100000,0,200000,'BERJALAN'),
(8,3,4,2,@kini - INTERVAL 1 HOUR,  @kini + INTERVAL 23 HOUR,1,100000,0,100000,'DIPESAN'),
(9,4,1,2,@kini + INTERVAL 48 HOUR, @kini + INTERVAL 120 HOUR,3,75000,11250,213750,'DIPESAN');

INSERT INTO serah_terima (booking_id, pengguna_id, waktu, km_awal, kondisi, kelengkapan) VALUES
(1,2,'2026-11-03 09:00',12000,'Baik','Helm, STNK, jas hujan'),
(2,2,'2026-11-10 08:00', 5400,'Baik','Helm, STNK'),
(3,2,'2026-11-20 10:00',20500,'Baik','Helm, STNK'),
(4,2,'2026-12-01 09:00', 8600,'Baik','Helm, STNK'),
(5,2,'2026-12-08 09:00', 7800,'Baik','2 helm, STNK'),
(6,2,'2026-12-18 13:00',12400,'Baik','Helm, STNK'),
(7,2,@kini - INTERVAL 51 HOUR,15400,'Baik','Helm, STNK, jas hujan');

INSERT INTO pengembalian (id, booking_id, pengguna_id, waktu, km_akhir, kondisi) VALUES
(1,1,2,'2026-11-04 08:50',12100,'BAIK'),
(2,2,2,'2026-11-13 11:00', 5700,'BAIK'),
(3,3,2,'2026-11-23 09:30',20800,'BAIK'),
(4,4,2,'2026-12-03 09:20', 8900,'RUSAK'),
(5,5,2,'2026-12-12 08:00', 8200,'BAIK'),
(6,6,2,'2026-12-19 12:40',12500,'BAIK');

INSERT INTO denda (pengembalian_id, jenis, jumlah, keterangan) VALUES
(2,'TELAT',30000,'Terlambat 3 jam'),
(4,'KERUSAKAN',50000,'Spion kiri pecah');

INSERT INTO pembayaran (booking_id, pengguna_id, waktu, jumlah) VALUES
(1,2,'2026-11-04 09:00', 75000),
(2,2,'2026-11-13 11:05',200000),
(2,2,'2026-11-14 10:00',115000),
(3,2,'2026-11-23 09:40',189000),
(4,2,'2026-12-03 09:30',290000),
(5,2,'2026-12-12 08:10',285000),
(6,2,'2026-12-19 12:45', 75000);

INSERT INTO perawatan (motor_id, pengguna_id, tanggal_mulai, tanggal_selesai, jenis, biaya, catatan, status) VALUES
(1,1,'2026-10-05','2026-10-05','Servis rutin',85000,'Ganti oli','SELESAI'),
(5,1,CURDATE() + INTERVAL 10 DAY, CURDATE() + INTERVAL 11 DAY,'Servis preventif',150000,'Cek rantai dan rem','TERJADWAL');
