package id.lancarjaya.dao.impl;

import id.lancarjaya.dao.MotorDao;
import id.lancarjaya.model.Kategori;
import id.lancarjaya.model.Motor;
import id.lancarjaya.model.StatusMotor;
import id.lancarjaya.model.TipeMotor;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;

public class MotorDaoImpl implements MotorDao {

    private static final String PILIH = "SELECT m.*, t.nama AS tipe_nama, t.kategori, t.tarif_harian, "
            + "t.batas_km_servis, t.aktif AS tipe_aktif FROM motor m JOIN tipe_motor t ON t.id = m.tipe_id ";

    private static Motor petakan(ResultSet r) throws SQLException {
        TipeMotor tipe = new TipeMotor(r.getInt("tipe_id"), r.getString("tipe_nama"),
                Kategori.valueOf(r.getString("kategori")), r.getBigDecimal("tarif_harian"),
                r.getInt("batas_km_servis"), r.getBoolean("tipe_aktif"));
        return Motor.buat(r.getInt("id"), tipe, r.getString("pelat"), r.getString("nama"),
                r.getInt("km_terakhir"), r.getInt("km_servis_terakhir"),
                StatusMotor.valueOf(r.getString("status")), r.getBoolean("aktif"));
    }

    @Override
    public List<Motor> cari(Connection c, String kata, StatusMotor status, LocalDateTime dari,
                            LocalDateTime sampai, boolean hanyaAktif) throws SQLException {
        String pola = Sql.mengandung(kata);
        String st = status == null ? "" : status.name();
        boolean pakaiRentang = dari != null && sampai != null;
        String sql = PILIH
                + "WHERE (m.nama LIKE ? OR t.nama LIKE ? OR m.pelat LIKE ?) "
                + "AND (? = '' OR m.status = ?) "
                + "AND (? = FALSE OR (m.aktif AND t.aktif)) "
                + "AND (? = FALSE OR (m.aktif AND t.aktif AND m.status NOT IN ('PERLU_SERVIS','SERVIS') "
                + "  AND NOT EXISTS (SELECT 1 FROM booking b WHERE b.motor_id = m.id "
                + "      AND b.status IN ('DIPESAN','BERJALAN') AND ? < b.selesai AND ? > b.mulai) "
                + "  AND NOT EXISTS (SELECT 1 FROM perawatan p WHERE p.motor_id = m.id "
                + "      AND p.status IN ('TERJADWAL','BERJALAN') "
                + "      AND ? < TIMESTAMP(p.tanggal_selesai) + INTERVAL 1 DAY "
                + "      AND ? > TIMESTAMP(p.tanggal_mulai)))) "
                + "ORDER BY m.pelat";
        return Sql.daftar(c, sql, MotorDaoImpl::petakan, pola, pola, pola, st, st, hanyaAktif,
                pakaiRentang, dari, sampai, dari, sampai);
    }

    @Override
    public Motor ambil(Connection c, int id) throws SQLException {
        return Sql.satu(c, PILIH + "WHERE m.id = ?", MotorDaoImpl::petakan, id);
    }

    @Override
    public Motor kunci(Connection c, int id) throws SQLException {
        Sql.satu(c, "SELECT id FROM motor WHERE id = ? FOR UPDATE", r -> r.getInt(1), id);
        return ambil(c, id);
    }

    @Override
    public void tambah(Connection c, Motor m) throws SQLException {
        Sql.tambah(c, "INSERT INTO motor (tipe_id, pelat, nama, km_terakhir, km_servis_terakhir, status) "
                        + "VALUES (?,?,?,?,?,?)", m.getTipe().id(), m.getPelat(), m.getNama(),
                m.getKmTerakhir(), m.getKmServisTerakhir(), m.getStatus());
    }

    @Override
    public void ubahIdentitas(Connection c, int id, int tipeId, String pelat, String nama)
            throws SQLException {
        Sql.jalankan(c, "UPDATE motor SET tipe_id=?, pelat=?, nama=? WHERE id=?", tipeId, pelat, nama, id);
    }

    @Override
    public void simpanKeadaan(Connection c, Motor m) throws SQLException {
        Sql.jalankan(c, "UPDATE motor SET status=?, km_terakhir=?, km_servis_terakhir=? WHERE id=?",
                m.getStatus(), m.getKmTerakhir(), m.getKmServisTerakhir(), m.getId());
    }

    @Override
    public void setAktif(Connection c, int id, boolean aktif) throws SQLException {
        Sql.jalankan(c, "UPDATE motor SET aktif=? WHERE id=?", aktif, id);
    }

    @Override
    public boolean pernahDipakai(Connection c, int id) throws SQLException {
        return Sql.satu(c, "SELECT (SELECT COUNT(*) FROM booking WHERE motor_id=?) "
                + "+ (SELECT COUNT(*) FROM perawatan WHERE motor_id=?)", r -> r.getInt(1), id, id) > 0;
    }

    @Override
    public boolean punyaTransaksiAktif(Connection c, int id) throws SQLException {
        return Sql.satu(c, "SELECT (SELECT COUNT(*) FROM booking WHERE motor_id=? "
                + "AND status IN ('DIPESAN','BERJALAN')) + (SELECT COUNT(*) FROM perawatan "
                + "WHERE motor_id=? AND status IN ('TERJADWAL','BERJALAN'))", r -> r.getInt(1), id, id) > 0;
    }

    @Override
    public void hapus(Connection c, int id) throws SQLException {
        Sql.jalankan(c, "DELETE FROM motor WHERE id=?", id);
    }
}
