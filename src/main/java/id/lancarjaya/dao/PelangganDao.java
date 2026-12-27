package id.lancarjaya.dao;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

import id.lancarjaya.model.Pelanggan;

public interface PelangganDao {

    List<Pelanggan> cari(Connection c, String kata, boolean hanyaAktif) throws SQLException;

    /**
     * Nama data yang sudah dipakai pelanggan lain: "NIK", "Nomor SIM".
     */
    List<String> ganda(Connection c, Pelanggan p) throws SQLException;

    Pelanggan ambil(Connection c, int id) throws SQLException;

    int tambah(Connection c, Pelanggan p) throws SQLException;

    void ubah(Connection c, Pelanggan p) throws SQLException;

    void setAktif(Connection c, int id, boolean aktif) throws SQLException;

    int jumlahBooking(Connection c, int id, boolean hanyaBelumSelesai) throws SQLException;

    void hapus(Connection c, int id) throws SQLException;
}
