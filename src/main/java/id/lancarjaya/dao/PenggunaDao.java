package id.lancarjaya.dao;

import java.sql.Connection;
import java.sql.SQLException;

import id.lancarjaya.model.Pengguna;

public interface PenggunaDao {
    Pengguna cariUsername(Connection c, String username) throws SQLException;
}
