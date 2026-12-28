-- TODO: CREATE DATABASE dan 10 tabel (PRD bagian 8)
-- Lancar Jaya: skema basis data (10 tabel). MySQL 8.0 ke atas.
-- PERHATIAN: skrip ini menghapus database lancarjaya yang sudah ada.
DROP DATABASE IF EXISTS lancarjaya;
CREATE DATABASE lancarjaya CHARACTER SET utf8mb4;
USE lancarjaya;

CREATE TABLE pengguna (
    id          INT AUTO_INCREMENT PRIMARY KEY,
    username    VARCHAR(30)  NOT NULL,
    hash        VARCHAR(64)  NOT NULL,
    salt        VARCHAR(32)  NOT NULL,
    peran       ENUM('ADMIN','PETUGAS','PEMILIK') NOT NULL,
    aktif       BOOLEAN      NOT NULL DEFAULT TRUE,
    CONSTRAINT uq_pengguna_username UNIQUE (username)
);

CREATE TABLE pelanggan (
    id          INT AUTO_INCREMENT PRIMARY KEY,
    nama        VARCHAR(100) NOT NULL,
    nik         CHAR(16)     NOT NULL,
    no_sim      VARCHAR(20)  NOT NULL,
    telepon     VARCHAR(16)  NOT NULL,
    alamat      VARCHAR(255) NOT NULL,
    aktif       BOOLEAN      NOT NULL DEFAULT TRUE,
    CONSTRAINT uq_pelanggan_nik UNIQUE (nik),
    CONSTRAINT uq_pelanggan_sim UNIQUE (no_sim)
);

CREATE TABLE tipe_motor (
    id              INT AUTO_INCREMENT PRIMARY KEY,
    nama            VARCHAR(50)   NOT NULL,
    kategori        ENUM('MATIC','MANUAL') NOT NULL,
    tarif_harian    DECIMAL(12,0) NOT NULL,
    batas_km_servis INT           NOT NULL,
    aktif           BOOLEAN       NOT NULL DEFAULT TRUE,
    CONSTRAINT uq_tipe_nama UNIQUE (nama),
    CONSTRAINT ck_tipe_tarif CHECK (tarif_harian > 0)
);

CREATE TABLE motor (
    id                  INT AUTO_INCREMENT PRIMARY KEY,
    tipe_id             INT          NOT NULL,
    pelat               VARCHAR(12)  NOT NULL,
    nama                VARCHAR(60)  NOT NULL,
    km_terakhir         INT          NOT NULL,
    km_servis_terakhir  INT          NOT NULL,
    status              ENUM('TERSEDIA','DISEWA','PERLU_SERVIS','SERVIS') NOT NULL DEFAULT 'TERSEDIA',
    aktif               BOOLEAN      NOT NULL DEFAULT TRUE,
    CONSTRAINT uq_motor_pelat UNIQUE (pelat),
    CONSTRAINT fk_motor_tipe FOREIGN KEY (tipe_id) REFERENCES tipe_motor(id),
    CONSTRAINT ck_motor_km CHECK (km_terakhir >= 0 AND km_servis_terakhir >= 0
                                  AND km_servis_terakhir <= km_terakhir)
);

CREATE TABLE booking (
    id            INT AUTO_INCREMENT PRIMARY KEY,
    pelanggan_id  INT           NOT NULL,
    motor_id      INT           NOT NULL,
    pengguna_id   INT           NOT NULL,
    mulai         DATETIME      NOT NULL,
    selesai       DATETIME      NOT NULL,
    hari          INT           NOT NULL,
    tarif_harian  DECIMAL(12,0) NOT NULL,
    diskon        DECIMAL(12,0) NOT NULL,
    total         DECIMAL(12,0) NOT NULL,
    status        ENUM('DIPESAN','BERJALAN','SELESAI','DIBATALKAN') NOT NULL DEFAULT 'DIPESAN',
    CONSTRAINT fk_booking_pelanggan FOREIGN KEY (pelanggan_id) REFERENCES pelanggan(id),
    CONSTRAINT fk_booking_motor     FOREIGN KEY (motor_id)     REFERENCES motor(id),
    CONSTRAINT fk_booking_pengguna  FOREIGN KEY (pengguna_id)  REFERENCES pengguna(id),
    CONSTRAINT ck_booking_jadwal CHECK (selesai > mulai),
    INDEX idx_booking_jadwal (motor_id, status, mulai, selesai)
);

CREATE TABLE serah_terima (
    id           INT AUTO_INCREMENT PRIMARY KEY,
    booking_id   INT          NOT NULL,
    pengguna_id  INT          NOT NULL,
    waktu        DATETIME     NOT NULL,
    km_awal      INT          NOT NULL,
    kondisi      VARCHAR(255) NOT NULL,
    kelengkapan  VARCHAR(255) NOT NULL,
    CONSTRAINT uq_serah_booking UNIQUE (booking_id),
    CONSTRAINT fk_serah_booking  FOREIGN KEY (booking_id)  REFERENCES booking(id),
    CONSTRAINT fk_serah_pengguna FOREIGN KEY (pengguna_id) REFERENCES pengguna(id)
);

CREATE TABLE pengembalian (
    id           INT AUTO_INCREMENT PRIMARY KEY,
    booking_id   INT      NOT NULL,
    pengguna_id  INT      NOT NULL,
    waktu        DATETIME NOT NULL,
    km_akhir     INT      NOT NULL,
    kondisi      ENUM('BAIK','RUSAK') NOT NULL,
    CONSTRAINT uq_kembali_booking UNIQUE (booking_id),
    CONSTRAINT fk_kembali_booking  FOREIGN KEY (booking_id)  REFERENCES booking(id),
    CONSTRAINT fk_kembali_pengguna FOREIGN KEY (pengguna_id) REFERENCES pengguna(id)
);

CREATE TABLE denda (
    id               INT AUTO_INCREMENT PRIMARY KEY,
    pengembalian_id  INT           NOT NULL,
    jenis            ENUM('TELAT','KERUSAKAN') NOT NULL,
    jumlah           DECIMAL(12,0) NOT NULL,
    keterangan       VARCHAR(255)  NOT NULL,
    CONSTRAINT fk_denda_kembali FOREIGN KEY (pengembalian_id) REFERENCES pengembalian(id),
    CONSTRAINT ck_denda_jumlah CHECK (jumlah >= 0)
);

CREATE TABLE pembayaran (
    id           INT AUTO_INCREMENT PRIMARY KEY,
    booking_id   INT           NOT NULL,
    pengguna_id  INT           NOT NULL,
    waktu        DATETIME      NOT NULL,
    jumlah       DECIMAL(12,0) NOT NULL,
    CONSTRAINT fk_bayar_booking  FOREIGN KEY (booking_id)  REFERENCES booking(id),
    CONSTRAINT fk_bayar_pengguna FOREIGN KEY (pengguna_id) REFERENCES pengguna(id),
    CONSTRAINT ck_bayar_jumlah CHECK (jumlah > 0)
);

CREATE TABLE perawatan (
    id               INT AUTO_INCREMENT PRIMARY KEY,
    motor_id         INT           NOT NULL,
    pengguna_id      INT           NOT NULL,
    tanggal_mulai    DATE          NOT NULL,
    tanggal_selesai  DATE          NOT NULL,
    jenis            VARCHAR(60)   NOT NULL,
    biaya            DECIMAL(12,0) NOT NULL,
    catatan          VARCHAR(500)  NOT NULL DEFAULT '',
    status           ENUM('TERJADWAL','BERJALAN','SELESAI') NOT NULL DEFAULT 'TERJADWAL',
    CONSTRAINT fk_rawat_motor    FOREIGN KEY (motor_id)    REFERENCES motor(id),
    CONSTRAINT fk_rawat_pengguna FOREIGN KEY (pengguna_id) REFERENCES pengguna(id),
    CONSTRAINT ck_rawat_tanggal CHECK (tanggal_selesai >= tanggal_mulai),
    CONSTRAINT ck_rawat_biaya CHECK (biaya >= 0)
);
