package id.lancarjaya.dao.impl;

import id.lancarjaya.dao.PengembalianDao;
import id.lancarjaya.model.Denda;
import id.lancarjaya.model.Pengembalian;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;

public class PengembalianDaoImpl implements PengembalianDao {

    @Override
    public Pengembalian ambil(Connection c, int bookingId) throws SQLException {
        return Sql.satu(c, "SELECT * FROM pengembalian WHERE booking_id=?",
                r -> new Pengembalian(r.getInt("id"), r.getInt("booking_id"), r.getInt("pengguna_id"),
                        Sql.waktu(r, "waktu"), r.getInt("km_akhir"),
                        "RUSAK".equals(r.getString("kondisi"))), bookingId);
    }

    @Override
    public int tambah(Connection c, Pengembalian p) throws SQLException {
        return Sql.tambah(c, "INSERT INTO pengembalian (booking_id, pengguna_id, waktu, km_akhir, kondisi) "
                        + "VALUES (?,?,?,?,?)", p.bookingId(), p.penggunaId(), p.waktu(), p.kmAkhir(),
                p.rusak() ? "RUSAK" : "BAIK");
    }

    @Override
    public void tambahDenda(Connection c, int pengembalianId, Denda d) throws SQLException {
        Sql.tambah(c, "INSERT INTO denda (pengembalian_id, jenis, jumlah, keterangan) VALUES (?,?,?,?)",
                pengembalianId, d.jenis(), d.jumlah(), d.keterangan());
    }

    @Override
    public List<Denda> denda(Connection c, int pengembalianId) throws SQLException {
        return Sql.daftar(c, "SELECT * FROM denda WHERE pengembalian_id=? ORDER BY id",
                r -> new Denda(r.getString("jenis"), r.getBigDecimal("jumlah"), r.getString("keterangan")),
                pengembalianId);
    }

    @Override
    public void tambahPembayaran(Connection c, int bookingId, int penggunaId, LocalDateTime waktu,
                                 BigDecimal jumlah) throws SQLException {
        Sql.tambah(c, "INSERT INTO pembayaran (booking_id, pengguna_id, waktu, jumlah) VALUES (?,?,?,?)",
                bookingId, penggunaId, waktu, jumlah);
    }

    @Override
    public BigDecimal totalBayar(Connection c, int bookingId) throws SQLException {
        return Sql.satu(c, "SELECT COALESCE(SUM(jumlah), 0) FROM pembayaran WHERE booking_id=?",
                r -> r.getBigDecimal(1), bookingId);
    }
}
