package id.lancarjaya.service;

import java.util.List;

import id.lancarjaya.config.Database;
import id.lancarjaya.dao.PelangganDao;
import id.lancarjaya.model.Pelanggan;

public class PelangganService {

    private final Database db;
    private final PelangganDao dao;

    public PelangganService(Database db, PelangganDao dao) {
        this.db = db;
        this.dao = dao;
    }

    public List<Pelanggan> cari(String kata, boolean hanyaAktif) {
        return db.baca(c -> dao.cari(c, kata, hanyaAktif));
    }

    /**
     * id 0 berarti pelanggan baru. Mengembalikan id pelanggan.
     */
    public int simpan(Pelanggan masukan) {
        Validasi.wajib("Nama", masukan.nama(), "NIK", masukan.nik(), "Nomor SIM", masukan.noSim(),
                "Telepon", masukan.telepon(), "Alamat", masukan.alamat());
        Pelanggan p = new Pelanggan(masukan.id(), masukan.nama().trim(), masukan.nik().trim(),
                masukan.noSim().trim(), masukan.telepon().trim(), masukan.alamat().trim(), masukan.aktif());
        Validasi.panjang("Nama", p.nama(), 100);
        Validasi.panjang("Alamat", p.alamat(), 255);
        if (!p.nik().matches("\\d{16}")) {
            throw new AturanException("NIK harus 16 digit angka.");
        }
        if (!p.noSim().matches("\\d{12,20}")) {
            throw new AturanException("Nomor SIM harus 12 sampai 20 digit angka.");
        }
        if (!p.telepon().matches("\\+?\\d{8,15}")) {
            throw new AturanException("Telepon harus 8 sampai 15 digit angka.");
        }
        return db.transaksi(c -> {
            List<String> ganda = dao.ganda(c, p);
            if (!ganda.isEmpty()) {
                throw new AturanException(String.join(" dan ", ganda) + " sudah terdaftar.");
            }
            if (p.id() == 0) {
                return dao.tambah(c, p);
            }
            dao.ubah(c, p);
            return p.id();
        });
    }

    /**
     * Menghapus bila belum pernah dipakai; selain itu hanya menonaktifkan.
     */
    public String hapus(int id) {
        return db.transaksi(c -> {
            if (dao.jumlahBooking(c, id, false) == 0) {
                dao.hapus(c, id);
                return "Pelanggan dihapus.";
            }
            if (dao.jumlahBooking(c, id, true) > 0) {
                throw new AturanException("Pelanggan masih punya booking yang belum selesai.");
            }
            dao.setAktif(c, id, false);
            return "Pelanggan sudah dipakai transaksi, sehingga hanya dinonaktifkan.";
        });
    }

    public void aktifkan(int id) {
        db.transaksi(c -> {
            dao.setAktif(c, id, true);
            return null;
        });
    }
}
