package id.lancarjaya.dao;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;

import id.lancarjaya.model.Denda;
import id.lancarjaya.model.Pengembalian;

/** Pengembalian beserta denda dan pembayarannya (P3). */
public interface PengembalianDao {
    Pengembalian ambil(Connection c, int bookingId) throws SQLException;
    int tambah(Connection c, Pengembalian p) throws SQLException;
    void tambahDenda(Connection c, int pengembalianId, Denda d) throws SQLException;
    List<Denda> denda(Connection c, int pengembalianId) throws SQLException;
    void tambahPembayaran(Connection c, int bookingId, int penggunaId, LocalDateTime waktu,
                          BigDecimal jumlah) throws SQLException;
    BigDecimal totalBayar(Connection c, int bookingId) throws SQLException;
}
