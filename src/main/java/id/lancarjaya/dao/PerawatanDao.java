package id.lancarjaya.dao;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;

import id.lancarjaya.model.Perawatan;

public interface PerawatanDao {
    List<Perawatan> semua(Connection c) throws SQLException;
    Perawatan ambil(Connection c, int id) throws SQLException;
    /** Jadwal servis aktif yang tumpang tindih dengan rentang waktu (AB-01). */
    List<Perawatan> bentrok(Connection c, int motorId, LocalDateTime mulai, LocalDateTime selesai)
            throws SQLException;
    void tambah(Connection c, Perawatan p) throws SQLException;
    /** Menyimpan status, catatan, biaya, serta tanggal. */
    void ubah(Connection c, Perawatan p) throws SQLException;
}
