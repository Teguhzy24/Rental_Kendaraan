package id.lancarjaya.service;

import id.lancarjaya.config.Database;
import id.lancarjaya.dao.MotorDao;
import id.lancarjaya.dao.TipeMotorDao;
import id.lancarjaya.model.Kategori;
import id.lancarjaya.model.Motor;
import id.lancarjaya.model.MotorManual;
import id.lancarjaya.model.MotorMatic;
import id.lancarjaya.model.StatusMotor;
import id.lancarjaya.model.TipeMotor;

import java.time.LocalDateTime;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Data master tipe motor dan unit motor, serta pencarian unit. */
public class ArmadaService {

    private static final Pattern PELAT = Pattern.compile("^([A-Z]{1,2})\\s*(\\d{1,4})\\s*([A-Z]{0,3})$");

    private final Database db;
    private final TipeMotorDao tipeDao;
    private final MotorDao motorDao;

    public ArmadaService(Database db, TipeMotorDao tipeDao, MotorDao motorDao) {
        this.db = db;
        this.tipeDao = tipeDao;
        this.motorDao = motorDao;
    }

    public static int batasServis(Kategori k) {
        return k == Kategori.MATIC ? MotorMatic.BATAS_KM : MotorManual.BATAS_KM;
    }

    public List<TipeMotor> semuaTipe() {
        return db.baca(tipeDao::semua);
    }

    public void simpanTipe(int id, String nama, Kategori kategori, java.math.BigDecimal tarif) {
        Validasi.wajib("Nama tipe", nama);
        Validasi.panjang("Nama tipe", nama.trim(), 50);
        if (kategori == null) {
            throw new AturanException("Kategori wajib dipilih.");
        }
        if (tarif == null || tarif.signum() <= 0) {
            throw new AturanException("Tarif harian harus lebih dari 0.");
        }
        db.transaksi(c -> {
            TipeMotor t = new TipeMotor(id, nama.trim(), kategori, tarif, batasServis(kategori), true);
            if (id == 0) {
                tipeDao.tambah(c, t);
            } else {
                TipeMotor lama = Validasi.ada(tipeDao.ambil(c, id), "Tipe motor");
                if (lama.kategori() != kategori && tipeDao.jumlahMotor(c, id) > 0) {
                    throw new AturanException("Kategori tidak bisa diubah karena sudah dipakai unit motor.");
                }
                tipeDao.ubah(c, t);
            }
            return null;
        });
    }

    public String hapusTipe(int id) {
        return db.transaksi(c -> {
            if (tipeDao.jumlahMotor(c, id) == 0) {
                tipeDao.hapus(c, id);
                return "Tipe motor dihapus.";
            }
            boolean sibuk = motorDao.cari(c, "", null, null, null, true).stream()
                    .filter(m -> m.getTipe().id() == id)
                    .anyMatch(m -> m.getStatus() == StatusMotor.DISEWA);
            if (sibuk) {
                throw new AturanException("Masih ada unit tipe ini yang sedang disewa.");
            }
            tipeDao.setAktif(c, id, false);
            return "Tipe motor sudah dipakai, sehingga hanya dinonaktifkan. "
                    + "Unit dengan tipe ini tidak bisa dibooking.";
        });
    }

    public void aktifkanTipe(int id) {
        db.transaksi(c -> {
            tipeDao.setAktif(c, id, true);
            return null;
        });
    }

    public List<Motor> cariMotor(String kata, StatusMotor status, LocalDateTime dari,
                                 LocalDateTime sampai, boolean hanyaAktif) {
        if ((dari == null) != (sampai == null) || (dari != null && !sampai.isAfter(dari))) {
            throw new AturanException("Waktu selesai harus setelah waktu mulai.");
        }
        return db.baca(c -> motorDao.cari(c, kata, status, dari, sampai, hanyaAktif));
    }

    public static String rapikanPelat(String pelat) {
        Matcher m = PELAT.matcher(pelat.trim().toUpperCase());
        if (!m.matches()) {
            throw new AturanException("Format pelat nomor tidak valid, contoh: D 1234 ABC.");
        }
        return (m.group(1) + " " + m.group(2) + " " + m.group(3)).trim();
    }

    /** Status dan km hanya ditentukan saat unit baru; sesudahnya berubah lewat P2, P3, dan P4. */
    public void tambahMotor(int tipeId, String pelat, String nama, int km, int kmServis) {
        Validasi.wajib("Pelat nomor", pelat, "Nama unit", nama);
        Validasi.panjang("Nama unit", nama.trim(), 60);
        if (km < 0 || kmServis < 0) {
            throw new AturanException("Kilometer tidak boleh negatif.");
        }
        if (kmServis > km) {
            throw new AturanException("Km servis terakhir tidak boleh melebihi km terakhir.");
        }
        String rapi = rapikanPelat(pelat);
        db.transaksi(c -> {
            TipeMotor tipe = Validasi.ada(tipeDao.ambil(c, tipeId), "Tipe motor");
            Motor baru = Motor.buat(0, tipe, rapi, nama.trim(), km, kmServis, StatusMotor.TERSEDIA, true);
            if (baru.wajibServis(km)) {
                baru = Motor.buat(0, tipe, rapi, nama.trim(), km, kmServis, StatusMotor.PERLU_SERVIS, true);
            }
            motorDao.tambah(c, baru);
            return null;
        });
    }

    public void ubahMotor(int id, int tipeId, String pelat, String nama) {
        Validasi.wajib("Pelat nomor", pelat, "Nama unit", nama);
        Validasi.panjang("Nama unit", nama.trim(), 60);
        String rapi = rapikanPelat(pelat);
        db.transaksi(c -> {
            Motor lama = Validasi.ada(motorDao.kunci(c, id), "Motor");
            TipeMotor tipe = Validasi.ada(tipeDao.ambil(c, tipeId), "Tipe motor");
            if (lama.getTipe().kategori() != tipe.kategori() && motorDao.pernahDipakai(c, id)) {
                throw new AturanException("Kategori unit yang sudah dipakai transaksi tidak bisa diganti.");
            }
            motorDao.ubahIdentitas(c, id, tipeId, rapi, nama.trim());
            return null;
        });
    }

    public String hapusMotor(int id) {
        return db.transaksi(c -> {
            Motor m = Validasi.ada(motorDao.kunci(c, id), "Motor");
            if (!motorDao.pernahDipakai(c, id)) {
                motorDao.hapus(c, id);
                return "Unit motor dihapus.";
            }
            if (m.getStatus() == StatusMotor.DISEWA || motorDao.punyaTransaksiAktif(c, id)) {
                throw new AturanException("Unit masih punya booking atau servis yang belum selesai.");
            }
            motorDao.setAktif(c, id, false);
            return "Unit sudah dipakai transaksi, sehingga hanya dinonaktifkan.";
        });
    }

    public void aktifkanMotor(int id) {
        db.transaksi(c -> {
            motorDao.setAktif(c, id, true);
            return null;
        });
    }
}
