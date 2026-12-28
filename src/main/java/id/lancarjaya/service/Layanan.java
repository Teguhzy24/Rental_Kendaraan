package id.lancarjaya.service;

import java.time.Clock;

import id.lancarjaya.config.Database;
import id.lancarjaya.dao.impl.PenggunaDaoImpl;

/** Merakit DAO dan service. */
public class Layanan {

    public final AuthService auth;

    public Layanan(Database db, Clock jam) {
        auth = new AuthService(db, new PenggunaDaoImpl());
    }
}