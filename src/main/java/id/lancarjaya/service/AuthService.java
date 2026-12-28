package id.lancarjaya.service;

import id.lancarjaya.config.Database;
import id.lancarjaya.dao.PenggunaDao;
import id.lancarjaya.model.Pengguna;
import id.lancarjaya.util.Sandi;

public class AuthService {

    public static final String PESAN_GAGAL = "Username atau kata sandi salah";

    private final Database db;
    private final PenggunaDao dao;

    public AuthService(Database db, PenggunaDao dao) {
        this.db = db;
        this.dao = dao;
    }

    public Pengguna login(String username, char[] sandi) {
        Validasi.wajib("Username", username, "Kata sandi", new String(sandi));
        Pengguna p = db.baca(c -> dao.cariUsername(c, username.trim()));
        if (p == null || !Sandi.cocok(sandi, p.salt(), p.hash())) {
            throw new AturanException(PESAN_GAGAL);
        }
        if (!p.aktif()) {
            throw new AturanException("Akun ini sudah dinonaktifkan.");
        }
        return p;
    }
}
