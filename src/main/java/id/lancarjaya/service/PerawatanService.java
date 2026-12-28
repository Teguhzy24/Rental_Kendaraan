package id.lancarjaya.service;

import id.lancarjaya.config.Database;
import id.lancarjaya.dao.BookingDao;
import id.lancarjaya.dao.MotorDao;
import id.lancarjaya.dao.PerawatanDao;
import id.lancarjaya.model.Booking;
import id.lancarjaya.model.Motor;
import id.lancarjaya.model.Perawatan;
import id.lancarjaya.model.StatusMotor;
import id.lancarjaya.model.StatusPerawatan;
import id.lancarjaya.util.Format;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

/** P4 Perawatan: Terjadwal, Berjalan, Selesai. */
public class PerawatanService {

    private final Database db;
    private final PerawatanDao dao;
    private final MotorDao motorDao;
    private final BookingDao bookingDao;
    private final Clock jam;

    public PerawatanService(Database db, PerawatanDao dao, MotorDao motorDao, BookingDao bookingDao,
                            Clock jam) {
        this.db = db;
        this.dao = dao;
        this.motorDao = motorDao;
        this.bookingDao = bookingDao;
        this.jam = jam;
    }

    public List<Perawatan> semua() {
        return db.baca(dao::semua);
    }

    /** Menjadwalkan saja: status motor belum berubah, hanya rentang tanggalnya yang terblokir. */
    public void jadwalkan(int motorId, int penggunaId, LocalDate mulai, LocalDate selesai, String jenis,
                          String catatan, BigDecimal biaya) {
        Validasi.wajib("Jenis servis", jenis);
        Validasi.panjang("Jenis servis", jenis.trim(), 60);
        Validasi.panjang("Catatan", catatan, 500);
        if (selesai.isBefore(mulai)) {
            throw new AturanException("Tanggal selesai tidak boleh sebelum tanggal mulai.");
        }
        if (mulai.isBefore(LocalDate.now(jam))) {
            throw new AturanException("Tanggal mulai servis sudah lewat.");
        }
        if (biaya == null || biaya.signum() < 0) {
            throw new AturanException("Biaya tidak boleh negatif.");
        }
        db.transaksi(c -> {
            Motor m = Validasi.ada(motorDao.kunci(c, motorId), "Motor");
            if (!m.isAktif()) {
                throw new AturanException("Unit motor sudah dinonaktifkan.");
            }
            var dari = mulai.atStartOfDay();
            var sampai = selesai.plusDays(1).atStartOfDay();
            List<Booking> booking = bookingDao.bentrok(c, motorId, dari, sampai, 0);
            if (!booking.isEmpty()) {
                StringBuilder s = new StringBuilder("Jadwal servis bentrok dengan:");
                for (Booking b : booking) {
                    s.append('\n').append(b.nomor()).append(' ').append(Format.waktu(b.mulai()))
                            .append(" s.d. ").append(Format.waktu(b.selesai()));
                }
                throw new AturanException(s.toString());
            }
            List<Perawatan> lain = dao.bentrok(c, motorId, dari, sampai);
            if (!lain.isEmpty()) {
                throw new AturanException("Jadwal bentrok dengan servis " + Format.tanggal(lain.get(0).tanggalMulai())
                        + " s.d. " + Format.tanggal(lain.get(0).tanggalSelesai()) + ".");
            }
            dao.tambah(c, new Perawatan(0, motorId, penggunaId, mulai, selesai, jenis.trim(), biaya,
                    catatan == null ? "" : catatan.trim(), StatusPerawatan.TERJADWAL, null));
            return null;
        });
    }

    public void mulai(int perawatanId) {
        db.transaksi(c -> {
            Perawatan p = Validasi.ada(dao.ambil(c, perawatanId), "Perawatan");
            Motor m = Validasi.ada(motorDao.kunci(c, p.motorId()), "Motor");
            // Baca ulang setelah motor terkunci.
            p = dao.ambil(c, perawatanId);
            if (p.status() != StatusPerawatan.TERJADWAL) {
                throw new AturanException("Hanya servis berstatus Terjadwal yang bisa dimulai.");
            }
            m.mulaiServis();
            LocalDate hariIni = LocalDate.now(jam);
            // Dimulai lebih awal: hari-hari tambahan tidak boleh sudah dipesan pelanggan.
            if (p.tanggalMulai().isAfter(hariIni) && !bookingDao.bentrok(c, p.motorId(),
                    hariIni.atStartOfDay(), p.tanggalMulai().atStartOfDay(), 0).isEmpty()) {
                throw new AturanException("Belum bisa dimulai: ada booking sebelum jadwal servis ini.");
            }
            LocalDate mulai = p.tanggalMulai().isAfter(hariIni) ? hariIni : p.tanggalMulai();
            LocalDate selesai = p.tanggalSelesai().isBefore(hariIni) ? hariIni : p.tanggalSelesai();
            dao.ubah(c, salin(p, mulai, selesai, p.biaya(), p.catatan(), StatusPerawatan.BERJALAN));
            motorDao.simpanKeadaan(c, m);
            return null;
        });
    }

    public void selesaikan(int perawatanId, String catatan, BigDecimal biaya) {
        Validasi.panjang("Catatan", catatan, 500);
        if (biaya == null || biaya.signum() < 0) {
            throw new AturanException("Biaya tidak boleh negatif.");
        }
        db.transaksi(c -> {
            Perawatan p = Validasi.ada(dao.ambil(c, perawatanId), "Perawatan");
            Motor m = Validasi.ada(motorDao.kunci(c, p.motorId()), "Motor");
            p = dao.ambil(c, perawatanId);
            if (p.status() != StatusPerawatan.BERJALAN || m.getStatus() != StatusMotor.SERVIS) {
                throw new AturanException("Servis belum dimulai atau sudah selesai.");
            }
            m.selesaiServis();
            LocalDate hariIni = LocalDate.now(jam);
            LocalDate selesai = hariIni.isBefore(p.tanggalMulai()) ? p.tanggalMulai() : hariIni;
            dao.ubah(c, salin(p, p.tanggalMulai(), selesai, biaya,
                    catatan == null ? "" : catatan.trim(), StatusPerawatan.SELESAI));
            motorDao.simpanKeadaan(c, m);
            return null;
        });
    }

    private static Perawatan salin(Perawatan p, LocalDate mulai, LocalDate selesai, BigDecimal biaya,
                                   String catatan, StatusPerawatan status) {
        return new Perawatan(p.id(), p.motorId(), p.penggunaId(), mulai, selesai, p.jenis(), biaya,
                catatan, status, p.pelat());
    }
}
