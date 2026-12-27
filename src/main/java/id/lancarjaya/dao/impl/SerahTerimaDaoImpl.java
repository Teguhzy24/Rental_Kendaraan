package id.lancarjaya.dao.impl;

import id.lancarjaya.dao.SerahTerimaDao;
import id.lancarjaya.model.SerahTerima;

import java.sql.Connection;
import java.sql.SQLException;

public class SerahTerimaDaoImpl implements SerahTerimaDao {

    @Override
    public SerahTerima ambil(Connection c, int bookingId) throws SQLException {
        return Sql.satu(c, "SELECT * FROM serah_terima WHERE booking_id=?",
                r -> new SerahTerima(r.getInt("booking_id"), r.getInt("pengguna_id"),
                        Sql.waktu(r, "waktu"), r.getInt("km_awal"), r.getString("kondisi"),
                        r.getString("kelengkapan")), bookingId);
    }

    @Override
    public void tambah(Connection c, SerahTerima s) throws SQLException {
        Sql.tambah(c, "INSERT INTO serah_terima (booking_id, pengguna_id, waktu, km_awal, kondisi, "
                + "kelengkapan) VALUES (?,?,?,?,?,?)", s.bookingId(), s.penggunaId(), s.waktu(),
                s.kmAwal(), s.kondisi(), s.kelengkapan());
    }
}
