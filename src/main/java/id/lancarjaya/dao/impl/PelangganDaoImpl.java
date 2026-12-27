package id.lancarjaya.dao.impl;

import id.lancarjaya.dao.PelangganDao;
import id.lancarjaya.model.Pelanggan;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class PelangganDaoImpl implements PelangganDao {

    private static Pelanggan petakan(ResultSet r) throws SQLException {
        return new Pelanggan(r.getInt("id"), r.getString("nama"), r.getString("nik"),
                r.getString("no_sim"), r.getString("telepon"), r.getString("alamat"),
                r.getBoolean("aktif"));
    }

    @Override
    public List<Pelanggan> cari(Connection c, String kata, boolean hanyaAktif) throws SQLException {
        String pola = Sql.mengandung(kata);
        return Sql.daftar(c, "SELECT * FROM pelanggan WHERE (nama LIKE ? OR nik LIKE ? OR no_sim LIKE ?) "
                + "AND (? = FALSE OR aktif = TRUE) ORDER BY nama",
                PelangganDaoImpl::petakan, pola, pola, pola, hanyaAktif);
    }

    @Override
    public List<String> ganda(Connection c, Pelanggan p) throws SQLException {
        List<String> hasil = new ArrayList<>();
        if (Sql.satu(c, "SELECT id FROM pelanggan WHERE nik = ? AND id <> ?",
                r -> 1, p.nik(), p.id()) != null) {
            hasil.add("NIK");
        }
        if (Sql.satu(c, "SELECT id FROM pelanggan WHERE no_sim = ? AND id <> ?",
                r -> 1, p.noSim(), p.id()) != null) {
            hasil.add("Nomor SIM");
        }
        return hasil;
    }

    @Override
    public Pelanggan ambil(Connection c, int id) throws SQLException {
        return Sql.satu(c, "SELECT * FROM pelanggan WHERE id = ?", PelangganDaoImpl::petakan, id);
    }

    @Override
    public int tambah(Connection c, Pelanggan p) throws SQLException {
        return Sql.tambah(c, "INSERT INTO pelanggan (nama, nik, no_sim, telepon, alamat) VALUES (?,?,?,?,?)",
                p.nama(), p.nik(), p.noSim(), p.telepon(), p.alamat());
    }

    @Override
    public void ubah(Connection c, Pelanggan p) throws SQLException {
        Sql.jalankan(c, "UPDATE pelanggan SET nama=?, nik=?, no_sim=?, telepon=?, alamat=? WHERE id=?",
                p.nama(), p.nik(), p.noSim(), p.telepon(), p.alamat(), p.id());
    }

    @Override
    public void setAktif(Connection c, int id, boolean aktif) throws SQLException {
        Sql.jalankan(c, "UPDATE pelanggan SET aktif=? WHERE id=?", aktif, id);
    }

    @Override
    public int jumlahBooking(Connection c, int id, boolean hanyaBelumSelesai) throws SQLException {
        return Sql.satu(c, "SELECT COUNT(*) FROM booking WHERE pelanggan_id = ? "
                + "AND (? = FALSE OR status IN ('DIPESAN','BERJALAN'))",
                r -> r.getInt(1), id, hanyaBelumSelesai);
    }

    @Override
    public void hapus(Connection c, int id) throws SQLException {
        Sql.jalankan(c, "DELETE FROM pelanggan WHERE id=?", id);
    }
}
