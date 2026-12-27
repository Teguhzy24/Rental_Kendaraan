package id.lancarjaya.dao;

import java.sql.Connection;
import java.sql.SQLException;

import id.lancarjaya.model.SerahTerima;

public interface SerahTerimaDao {

    SerahTerima ambil(Connection c, int bookingId) throws SQLException;

    void tambah(Connection c, SerahTerima s) throws SQLException;
}
