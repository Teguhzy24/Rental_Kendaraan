package id.lancarjaya.dao.impl;

import id.lancarjaya.dao.PerawatanDao;
import id.lancarjaya.model.Perawatan;
import id.lancarjaya.model.StatusPerawatan;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public class PerawatanDaoImpl implements PerawatanDao {

    private static final String PILIH =
            "SELECT p.*, m.pelat FROM perawatan p JOIN motor m ON m.id = p.motor_id ";

    private static Perawatan petakan(ResultSet r) throws SQLException {
        return new Perawatan(r.getInt("id"), r.getInt("motor_id"), r.getInt("pengguna_id"),
                r.getObject("tanggal_mulai", LocalDate.class),
                r.getObject("tanggal_selesai", LocalDate.class), r.getString("jenis"),
                r.getBigDecimal("biaya"), r.getString("catatan"),
                StatusPerawatan.valueOf(r.getString("status")), r.getString("pelat"));
    }

    @Override
    public List<Perawatan> semua(Connection c) throws SQLException {
        return Sql.daftar(c, PILIH + "ORDER BY FIELD(p.status,'BERJALAN','TERJADWAL','SELESAI'), "
                + "p.tanggal_mulai DESC", PerawatanDaoImpl::petakan);
    }

    @Override
    public Perawatan ambil(Connection c, int id) throws SQLException {
        return Sql.satu(c, PILIH + "WHERE p.id=?", PerawatanDaoImpl::petakan, id);
    }

    @Override
    public List<Perawatan> bentrok(Connection c, int motorId, LocalDateTime mulai, LocalDateTime selesai)
            throws SQLException {
        return Sql.daftar(c, PILIH + "WHERE p.motor_id=? AND p.status IN ('TERJADWAL','BERJALAN') "
                        + "AND ? < TIMESTAMP(p.tanggal_selesai) + INTERVAL 1 DAY "
                        + "AND ? > TIMESTAMP(p.tanggal_mulai)",
                PerawatanDaoImpl::petakan, motorId, mulai, selesai);
    }

    @Override
    public void tambah(Connection c, Perawatan p) throws SQLException {
        Sql.tambah(c, "INSERT INTO perawatan (motor_id, pengguna_id, tanggal_mulai, tanggal_selesai, "
                        + "jenis, biaya, catatan, status) VALUES (?,?,?,?,?,?,?,?)", p.motorId(),
                p.penggunaId(), p.tanggalMulai(), p.tanggalSelesai(), p.jenis(), p.biaya(),
                p.catatan(), p.status());
    }

    @Override
    public void ubah(Connection c, Perawatan p) throws SQLException {
        Sql.jalankan(c, "UPDATE perawatan SET tanggal_mulai=?, tanggal_selesai=?, biaya=?, catatan=?, "
                        + "status=? WHERE id=?", p.tanggalMulai(), p.tanggalSelesai(), p.biaya(),
                p.catatan(), p.status(), p.id());
    }
}
