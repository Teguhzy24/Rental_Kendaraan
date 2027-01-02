package id.lancarjaya.dao.impl;

import id.lancarjaya.dao.TipeMotorDao;
import id.lancarjaya.model.Kategori;
import id.lancarjaya.model.TipeMotor;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

public class TipeMotorDaoImpl implements TipeMotorDao {

    private static TipeMotor petakan(ResultSet r) throws SQLException {
        return new TipeMotor(r.getInt("id"), r.getString("nama"),
                Kategori.valueOf(r.getString("kategori")), r.getBigDecimal("tarif_harian"),
                r.getInt("batas_km_servis"), r.getBoolean("aktif"));
    }

    @Override
    public List<TipeMotor> semua(Connection c) throws SQLException {
        return Sql.daftar(c, "SELECT * FROM tipe_motor ORDER BY nama", TipeMotorDaoImpl::petakan);
    }

    @Override
    public TipeMotor ambil(Connection c, int id) throws SQLException {
        return Sql.satu(c, "SELECT * FROM tipe_motor WHERE id=?", TipeMotorDaoImpl::petakan, id);
    }

    @Override
    public void tambah(Connection c, TipeMotor t) throws SQLException {
        Sql.tambah(c, "INSERT INTO tipe_motor (nama, kategori, tarif_harian, batas_km_servis) VALUES (?,?,?,?)",
                t.nama(), t.kategori(), t.tarifHarian(), t.batasKmServis());
    }

    @Override
    public void ubah(Connection c, TipeMotor t) throws SQLException {
        Sql.jalankan(c, "UPDATE tipe_motor SET nama=?, kategori=?, tarif_harian=?, batas_km_servis=? WHERE id=?",
                t.nama(), t.kategori(), t.tarifHarian(), t.batasKmServis(), t.id());
    }

    @Override
    public void setAktif(Connection c, int id, boolean aktif) throws SQLException {
        Sql.jalankan(c, "UPDATE tipe_motor SET aktif=? WHERE id=?", aktif, id);
    }

    @Override
    public int jumlahMotor(Connection c, int id) throws SQLException {
        return Sql.satu(c, "SELECT COUNT(*) FROM motor WHERE tipe_id=?", r -> r.getInt(1), id);
    }

    @Override
    public void hapus(Connection c, int id) throws SQLException {
        Sql.jalankan(c, "DELETE FROM tipe_motor WHERE id=?", id);
    }
}
