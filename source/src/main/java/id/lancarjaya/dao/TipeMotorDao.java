package id.lancarjaya.dao;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

import id.lancarjaya.model.TipeMotor;

public interface TipeMotorDao {
    List<TipeMotor> semua(Connection c) throws SQLException;
    TipeMotor ambil(Connection c, int id) throws SQLException;
    void tambah(Connection c, TipeMotor t) throws SQLException;
    void ubah(Connection c, TipeMotor t) throws SQLException;
    void setAktif(Connection c, int id, boolean aktif) throws SQLException;
    int jumlahMotor(Connection c, int id) throws SQLException;
    void hapus(Connection c, int id) throws SQLException;
}
