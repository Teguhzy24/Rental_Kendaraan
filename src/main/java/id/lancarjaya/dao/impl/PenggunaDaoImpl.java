package id.lancarjaya.dao.impl;

import java.sql.Connection;
import java.sql.SQLException;

import id.lancarjaya.dao.PenggunaDao;
import id.lancarjaya.model.Pengguna;
import id.lancarjaya.model.Peran;

public class PenggunaDaoImpl implements PenggunaDao {

    @Override
    public Pengguna cariUsername(Connection c, String username) throws SQLException {
        return Sql.satu(c, "SELECT * FROM pengguna WHERE username = ?",
                r -> new Pengguna(r.getInt("id"), r.getString("username"), r.getString("hash"),
                        r.getString("salt"), Peran.valueOf(r.getString("peran")), r.getBoolean("aktif")),
                username);
    }
}
