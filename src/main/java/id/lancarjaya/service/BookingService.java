package id.lancarjaya.service;

import id.lancarjaya.config.Database;
import id.lancarjaya.dao.BookingDao;
import id.lancarjaya.dao.MotorDao;
import id.lancarjaya.dao.PelangganDao;
import id.lancarjaya.dao.PerawatanDao;
import id.lancarjaya.model.Booking;
import id.lancarjaya.model.Motor;
import id.lancarjaya.model.Pelanggan;
import id.lancarjaya.model.Perawatan;
import id.lancarjaya.model.StatusBooking;
import id.lancarjaya.util.Format;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * P1 Booking: simpan, ganti unit, batalkan, dan pencarian booking.
 */
public class BookingService {

    public static final int MAKSIMAL_HARI = 365;

    public record Rincian(int hari, BigDecimal tarifHarian, BigDecimal diskon, BigDecimal total) {

    }

    private final Database db;
    private final BookingDao bookingDao;
    private final MotorDao motorDao;
    private final PelangganDao pelangganDao;
    private final PerawatanDao perawatanDao;
    private final Clock jam;

    public BookingService(Database db, BookingDao bookingDao, MotorDao motorDao,
            PelangganDao pelangganDao, PerawatanDao perawatanDao, Clock jam) {
        this.db = db;
        this.bookingDao = bookingDao;
        this.motorDao = motorDao;
        this.pelangganDao = pelangganDao;
        this.perawatanDao = perawatanDao;
        this.jam = jam;
    }

    /**
     * Polimorfisme: diskon mengikuti jenis Motor (matic atau manual).
     */
    public static Rincian hitung(Motor motor, BigDecimal tarifHarian, LocalDateTime mulai,
            LocalDateTime selesai) {
        int hari = AturanBisnis.hariSewa(mulai, selesai);
        if (hari > MAKSIMAL_HARI) {
            throw new AturanException("Durasi sewa maksimal " + MAKSIMAL_HARI + " hari.");
        }
        return new Rincian(hari, tarifHarian, motor.hitungDiskon(tarifHarian, hari),
                motor.hitungTotalSewa(tarifHarian, hari));
    }

    /**
     * Ditampilkan sebelum disimpan.
     */
    public Rincian pratinjau(int motorId, LocalDateTime mulai, LocalDateTime selesai) {
        return db.baca(c -> {
            Motor m = Validasi.ada(motorDao.ambil(c, motorId), "Motor");
            return hitung(m, m.getTipe().tarifHarian(), mulai, selesai);
        });
    }

    public int simpan(int pelangganId, int motorId, int penggunaId, LocalDateTime mulaiMentah,
            LocalDateTime selesaiMentah) {
        LocalDateTime mulai = mulaiMentah.truncatedTo(ChronoUnit.MINUTES);
        LocalDateTime selesai = selesaiMentah.truncatedTo(ChronoUnit.MINUTES);
        if (!selesai.isAfter(mulai)) {
            throw new AturanException("Waktu selesai harus setelah waktu mulai.");
        }
        if (mulai.isBefore(LocalDateTime.now(jam).truncatedTo(ChronoUnit.MINUTES))) {
            throw new AturanException("Waktu mulai sudah lewat.");
        }
        return db.transaksi(c -> {
            Pelanggan p = Validasi.ada(pelangganDao.ambil(c, pelangganId), "Pelanggan");
            if (!p.aktif()) {
                throw new AturanException("Pelanggan sudah dinonaktifkan.");
            }
            // Baris motor dikunci dulu agar dua proses tidak memesan unit yang sama bersamaan.
            Motor motor = Validasi.ada(motorDao.kunci(c, motorId), "Motor");
            motor.pastikanBisaDibooking();
            pastikanJadwalKosong(c, motorId, mulai, selesai, 0);
            Rincian r = hitung(motor, motor.getTipe().tarifHarian(), mulai, selesai);
            return bookingDao.tambah(c, new Booking(0, pelangganId, motorId, penggunaId, mulai, selesai,
                    r.hari(), r.tarifHarian(), r.diskon(), r.total(), StatusBooking.DIPESAN, null, null));
        });
    }

    void pastikanJadwalKosong(Connection c, int motorId, LocalDateTime mulai, LocalDateTime selesai,
            int bookingKecuali) throws SQLException {
        List<Booking> lain = bookingDao.bentrok(c, motorId, mulai, selesai, bookingKecuali);
        if (!lain.isEmpty()) {
            Booking b = lain.get(0);
            throw new AturanException("Jadwal bentrok dengan " + b.nomor() + " ("
                    + Format.waktu(b.mulai()) + " s.d. " + Format.waktu(b.selesai())
                    + ").\nPilih unit atau tanggal lain.");
        }
        List<Perawatan> servis = perawatanDao.bentrok(c, motorId, mulai, selesai);
        if (!servis.isEmpty()) {
            Perawatan s = servis.get(0);
            throw new AturanException("Jadwal bentrok dengan servis " + Format.tanggal(s.tanggalMulai())
                    + " s.d. " + Format.tanggal(s.tanggalSelesai())
                    + ".\nPilih unit atau tanggal lain.");
        }
    }

    /**
     * Tipe sama: tarif tetap. Tipe beda: tarif dan diskon dihitung ulang.
     */
    public void gantiUnit(int bookingId, int motorBaruId) {
        db.transaksi(c -> {
            Booking b = Validasi.ada(bookingDao.kunci(c, bookingId), "Booking");
            if (b.status() != StatusBooking.DIPESAN) {
                throw new AturanException("Hanya booking berstatus Dipesan yang bisa diganti unitnya.");
            }
            if (b.motorId() == motorBaruId) {
                throw new AturanException("Pilih unit yang berbeda.");
            }
            Motor lama = Validasi.ada(motorDao.ambil(c, b.motorId()), "Motor");
            Motor baru = Validasi.ada(motorDao.kunci(c, motorBaruId), "Motor");
            baru.pastikanBisaDibooking();
            pastikanJadwalKosong(c, motorBaruId, b.mulai(), b.selesai(), b.id());
            boolean tipeSama = lama.getTipe().id() == baru.getTipe().id();
            BigDecimal tarif = tipeSama ? b.tarifHarian() : baru.getTipe().tarifHarian();
            Rincian r = hitung(baru, tarif, b.mulai(), b.selesai());
            bookingDao.gantiUnit(c, new Booking(b.id(), b.pelangganId(), motorBaruId, b.penggunaId(),
                    b.mulai(), b.selesai(), r.hari(), r.tarifHarian(), r.diskon(), r.total(),
                    b.status(), null, null));
            return null;
        });
    }

    public void batalkan(int bookingId) {
        db.transaksi(c -> {
            Booking b = Validasi.ada(bookingDao.kunci(c, bookingId), "Booking");
            if (b.status() != StatusBooking.DIPESAN) {
                throw new AturanException("Hanya booking berstatus Dipesan yang bisa dibatalkan.");
            }
            bookingDao.setStatus(c, bookingId, StatusBooking.DIBATALKAN);
            return null;
        });
    }

    public List<Booking> cari(String nama, String pelat, StatusBooking status, LocalDate dari,
            LocalDate sampai) {
        if (dari != null && sampai != null && dari.isAfter(sampai)) {
            throw new AturanException("Tanggal awal tidak boleh setelah tanggal akhir.");
        }
        return db.baca(c -> bookingDao.cari(c, nama, pelat, status, dari, sampai));
    }
}
