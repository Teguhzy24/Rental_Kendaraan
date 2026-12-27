package id.lancarjaya.service;

import id.lancarjaya.config.Database;
import id.lancarjaya.dao.BookingDao;
import id.lancarjaya.dao.MotorDao;
import id.lancarjaya.dao.SerahTerimaDao;
import id.lancarjaya.model.Booking;
import id.lancarjaya.model.Motor;
import id.lancarjaya.model.SerahTerima;
import id.lancarjaya.model.StatusBooking;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

/**
 * P2 Serah terima: serah_terima baru, booking Berjalan, motor Disewa (satu
 * transaksi).
 */
public class SerahTerimaService {

    private final Database db;
    private final BookingDao bookingDao;
    private final MotorDao motorDao;
    private final SerahTerimaDao serahDao;
    private final BookingService bookingService;
    private final Clock jam;

    public SerahTerimaService(Database db, BookingDao bookingDao, MotorDao motorDao,
            SerahTerimaDao serahDao, BookingService bookingService, Clock jam) {
        this.db = db;
        this.bookingDao = bookingDao;
        this.motorDao = motorDao;
        this.serahDao = serahDao;
        this.bookingService = bookingService;
        this.jam = jam;
    }

    public void serahkan(int bookingId, int penggunaId, boolean identitasDiperiksa, int kmAwal,
            String kondisi, String kelengkapan) {
        if (!identitasDiperiksa) {
            throw new AturanException("Centang verifikasi KTP/SIM C asli sebelum menyerahkan motor.");
        }
        Validasi.wajib("Kondisi awal", kondisi, "Kelengkapan", kelengkapan);
        Validasi.panjang("Kondisi awal", kondisi.trim(), 255);
        Validasi.panjang("Kelengkapan", kelengkapan.trim(), 255);
        db.transaksi(c -> {
            Booking b = Validasi.ada(bookingDao.kunci(c, bookingId), "Booking");
            if (b.status() != StatusBooking.DIPESAN) {
                throw new AturanException("Booking ini sudah diserahterimakan atau tidak berstatus Dipesan.");
            }
            LocalDateTime kini = LocalDateTime.now(jam).truncatedTo(ChronoUnit.MINUTES);
            if (!kini.isBefore(b.selesai())) {
                throw new AturanException("Jadwal booking ini sudah berakhir. Batalkan lalu buat booking baru.");
            }
            Motor motor = Validasi.ada(motorDao.kunci(c, b.motorId()), "Motor");
            motor.sewakan(kmAwal);
            // Serah terima lebih awal tidak boleh memakai jadwal pelanggan lain atau jadwal servis.
            if (kini.isBefore(b.mulai())) {
                bookingService.pastikanJadwalKosong(c, b.motorId(), kini, b.mulai(), b.id());
            }
            serahDao.tambah(c, new SerahTerima(bookingId, penggunaId, kini, kmAwal, kondisi.trim(),
                    kelengkapan.trim()));
            bookingDao.setStatus(c, bookingId, StatusBooking.BERJALAN);
            motorDao.simpanKeadaan(c, motor);
            return null;
        });
    }

    public Motor motorBooking(int bookingId) {
        return db.baca(c -> {
            Booking b = Validasi.ada(bookingDao.ambil(c, bookingId), "Booking");
            return motorDao.ambil(c, b.motorId());
        });
    }
}
