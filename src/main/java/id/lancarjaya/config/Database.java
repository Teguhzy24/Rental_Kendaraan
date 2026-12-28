package id.lancarjaya.config;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

import id.lancarjaya.service.AturanException;

/** Membuka koneksi dan menjalankan pekerjaan di dalam transaksi. */
public class Database {

    /** Pekerjaan yang memakai satu koneksi. */
    @FunctionalInterface
    public interface Kerja<T> {
        T jalankan(Connection c) throws SQLException;
    }

    private final String url;
    private final String user;
    private final String password;

    public Database(String url, String user, String password) {
        this.url = url;
        this.user = user;
        this.password = password;
    }

    public static Database dariBerkas(Path berkas) {
        Properties p = new Properties();
        try (Reader r = Files.newBufferedReader(berkas, StandardCharsets.UTF_8)) {
            p.load(r);
        } catch (IOException e) {
            throw new AturanException("Berkas " + berkas.toAbsolutePath()
                    + " tidak dapat dibaca.\nSalin db.properties.example menjadi db.properties.");
        }
        String url = p.getProperty("db.url", "").trim();
        if (url.isEmpty()) {
            throw new AturanException("db.url belum diisi pada db.properties.");
        }
        return new Database(url, p.getProperty("db.user", ""), p.getProperty("db.password", ""));
    }

    private Connection buka() throws SQLException {
        return DriverManager.getConnection(url, user, password);
    }

    /** Untuk membaca data (tanpa transaksi eksplisit). */
    public <T> T baca(Kerja<T> kerja) {
        try (Connection c = buka()) {
            return kerja.jalankan(c);
        } catch (SQLException e) {
            throw terjemahkan(e);
        }
    }

    /** Commit bila seluruh langkah berhasil, rollback bila ada satu saja yang gagal. */
    public <T> T transaksi(Kerja<T> kerja) {
        try (Connection c = buka()) {
            c.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
            c.setAutoCommit(false);
            try {
                T hasil = kerja.jalankan(c);
                c.commit();
                return hasil;
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw terjemahkan(e);
        }
    }

    private static AturanException terjemahkan(SQLException e) {
        String pesan = String.valueOf(e.getMessage());
        String teks;
        if (e.getErrorCode() == 1062) {
            if (pesan.contains("uq_pelanggan_nik")) teks = "NIK sudah terdaftar.";
            else if (pesan.contains("uq_pelanggan_sim")) teks = "Nomor SIM sudah terdaftar.";
            else if (pesan.contains("uq_motor_pelat")) teks = "Pelat nomor sudah terdaftar.";
            else if (pesan.contains("uq_tipe_nama")) teks = "Nama tipe motor sudah terdaftar.";
            else if (pesan.contains("uq_serah_booking")) teks = "Booking ini sudah diserahterimakan.";
            else if (pesan.contains("uq_kembali_booking")) teks = "Booking ini sudah punya pengembalian.";
            else teks = "Data yang sama sudah ada.";
        } else if (e.getSQLState() != null && e.getSQLState().startsWith("08")) {
            teks = "Tidak dapat terhubung ke basis data. Pastikan MySQL sudah berjalan.";
        } else if (e.getErrorCode() == 1045) {
            teks = "Akses basis data ditolak. Periksa db.user dan db.password.";
        } else if (e.getErrorCode() == 1049 || e.getErrorCode() == 1146) {
            teks = "Basis data belum dibuat. Jalankan sql/schema.sql dan sql/data_uji.sql.";
        } else if (e.getErrorCode() == 1205 || e.getErrorCode() == 1213) {
            teks = "Data sedang dipakai proses lain. Silakan coba lagi.";
        } else if (e.getErrorCode() == 1406 || e.getErrorCode() == 1264) {
            teks = "Ada isian yang terlalu panjang atau angkanya terlalu besar.";
        } else {
            teks = "Terjadi kesalahan basis data (kode " + e.getErrorCode() + ").";
        }
        AturanException hasil = new AturanException(teks);
        hasil.initCause(e);
        return hasil;
    }
}
