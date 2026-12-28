package id.lancarjaya.dao;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;

import id.lancarjaya.model.Motor;
import id.lancarjaya.model.StatusMotor;

public interface MotorDao {
    /**
     * @param kata   dicocokkan ke nama, tipe, atau pelat
     * @param status null berarti semua status
     * @param dari   bila diisi bersama sampai, hanya unit yang bisa dibooking pada rentang itu
     */
    List<Motor> cari(Connection c, String kata, StatusMotor status, LocalDateTime dari,
                     LocalDateTime sampai, boolean hanyaAktif) throws SQLException;
    Motor ambil(Connection c, int id) throws SQLException;
    /** Mengunci baris motor (SELECT ... FOR UPDATE) sampai transaksi selesai. */
    Motor kunci(Connection c, int id) throws SQLException;
    void tambah(Connection c, Motor m) throws SQLException;
    /** Hanya mengubah tipe, pelat, dan nama. Status dan km tidak bisa diubah manual. */
    void ubahIdentitas(Connection c, int id, int tipeId, String pelat, String nama) throws SQLException;
    /** Menyimpan status dan km hasil perubahan pada objek Motor. */
    void simpanKeadaan(Connection c, Motor m) throws SQLException;
    void setAktif(Connection c, int id, boolean aktif) throws SQLException;
    boolean pernahDipakai(Connection c, int id) throws SQLException;
    boolean punyaTransaksiAktif(Connection c, int id) throws SQLException;
    void hapus(Connection c, int id) throws SQLException;
}
