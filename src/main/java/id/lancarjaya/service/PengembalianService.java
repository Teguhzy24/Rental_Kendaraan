package id.lancarjaya.service;

import id.lancarjaya.config.Database;
import id.lancarjaya.dao.BookingDao;
import id.lancarjaya.dao.MotorDao;
import id.lancarjaya.dao.PengembalianDao;
import id.lancarjaya.dao.SerahTerimaDao;
import id.lancarjaya.model.Booking;
import id.lancarjaya.model.Denda;
import id.lancarjaya.model.Motor;
import id.lancarjaya.model.Pengembalian;
import id.lancarjaya.model.SerahTerima;
import id.lancarjaya.model.StatusBooking;
import id.lancarjaya.model.StatusMotor;
import id.lancarjaya.util.Format;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

/** P3 Pengembalian, denda, dan pembayaran. */
public class PengembalianService {

    /** Keadaan sebuah booking Berjalan. pengembalian null bila motor belum dikembalikan. */
    public record Tagihan(Booking booking, SerahTerima serahTerima, Pengembalian pengembalian,
                          List<Denda> denda, BigDecimal totalDenda, BigDecimal dibayar) {
        public BigDecimal total() {
            return booking.total().add(totalDenda);
        }

        public BigDecimal sisa() {
            return total().subtract(dibayar);
        }
    }

    public record HasilBayar(BigDecimal sisa, boolean lunas, StatusMotor statusMotor) {
    }

    private final Database db;
    private final BookingDao bookingDao;
    private final MotorDao motorDao;
    private final SerahTerimaDao serahDao;
    private final PengembalianDao kembaliDao;
    private final Clock jam;

    public PengembalianService(Database db, BookingDao bookingDao, MotorDao motorDao,
                               SerahTerimaDao serahDao, PengembalianDao kembaliDao, Clock jam) {
        this.db = db;
        this.bookingDao = bookingDao;
        this.motorDao = motorDao;
        this.serahDao = serahDao;
        this.kembaliDao = kembaliDao;
        this.jam = jam;
    }

    public Tagihan tagihan(int bookingId) {
        return db.baca(c -> muat(c, Validasi.ada(bookingDao.ambil(c, bookingId), "Booking")));
    }

    private Tagihan muat(Connection c, Booking b) throws SQLException {
        SerahTerima s = serahDao.ambil(c, b.id());
        Pengembalian k = kembaliDao.ambil(c, b.id());
        List<Denda> denda = k == null ? new ArrayList<>() : kembaliDao.denda(c, k.id());
        BigDecimal totalDenda = denda.stream().map(Denda::jumlah).reduce(BigDecimal.ZERO, BigDecimal::add);
        return new Tagihan(b, s, k, denda, totalDenda, kembaliDao.totalBayar(c, b.id()));
    }

    /**
     * Mencatat pengembalian beserta dendanya.
     * @return peringatan bila keterlambatan mengganggu booking berikutnya (AB-07), atau null
     */
    public String kembalikan(int bookingId, int penggunaId, LocalDateTime waktuMentah, int kmAkhir,
                             boolean rusak, BigDecimal dendaRusak, String keteranganRusak) {
        LocalDateTime waktu = waktuMentah.truncatedTo(ChronoUnit.MINUTES);
        BigDecimal kerusakan = dendaRusak == null ? BigDecimal.ZERO : dendaRusak;
        if (kerusakan.signum() < 0) {
            throw new AturanException("Denda kerusakan tidak boleh negatif.");
        }
        if (kerusakan.signum() > 0 && !rusak) {
            throw new AturanException("Denda kerusakan hanya untuk kondisi akhir Rusak.");
        }
        if (rusak) {
            Validasi.wajib("Keterangan kerusakan", keteranganRusak);
            Validasi.panjang("Keterangan kerusakan", keteranganRusak.trim(), 255);
        }
        if (waktu.isAfter(LocalDateTime.now(jam))) {
            throw new AturanException("Waktu kembali tidak boleh di masa depan.");
        }
        return db.transaksi(c -> {
            Booking b = Validasi.ada(bookingDao.kunci(c, bookingId), "Booking");
            if (b.status() != StatusBooking.BERJALAN) {
                throw new AturanException("Hanya booking berstatus Berjalan yang bisa dikembalikan.");
            }
            if (kembaliDao.ambil(c, bookingId) != null) {
                throw new AturanException("Booking ini sudah punya pengembalian. Lanjutkan pembayaran.");
            }
            SerahTerima s = Validasi.ada(serahDao.ambil(c, bookingId), "Serah terima");
            if (waktu.isBefore(s.waktu())) {
                throw new AturanException("Waktu kembali tidak boleh sebelum serah terima ("
                        + Format.waktu(s.waktu()) + ").");
            }
            if (kmAkhir < s.kmAwal()) {
                throw new AturanException("Km akhir tidak boleh lebih kecil dari km awal (" + s.kmAwal() + ").");
            }
            int id = kembaliDao.tambah(c, new Pengembalian(0, bookingId, penggunaId, waktu, kmAkhir, rusak));
            long telat = AturanBisnis.menitTelat(b.selesai(), waktu);
            BigDecimal dendaTelat = AturanBisnis.dendaTelat(b.tarifHarian(), telat);
            if (dendaTelat.signum() > 0) {
                kembaliDao.tambahDenda(c, id, new Denda("TELAT", dendaTelat,
                        "Terlambat " + telat / 60 + " jam " + telat % 60 + " menit"));
            }
            if (rusak) {
                kembaliDao.tambahDenda(c, id, new Denda("KERUSAKAN", kerusakan, keteranganRusak.trim()));
            }
            if (telat == 0) {
                return null;
            }
            Booking next = bookingDao.berikutnyaSebelum(c, b.motorId(), waktu, b.id());
            return next == null ? null : "Keterlambatan mengganggu booking berikutnya " + next.nomor()
                    + " (" + next.namaPelanggan() + ", mulai " + Format.waktu(next.mulai())
                    + ").\nGanti unit pada booking tersebut.";
        });
    }

    /** Pembayaran boleh bertahap. Saat lunas: booking Selesai dan status motor ditentukan (AB-05). */
    public HasilBayar bayar(int bookingId, int penggunaId, BigDecimal jumlah) {
        return db.transaksi(c -> {
            Booking b = Validasi.ada(bookingDao.kunci(c, bookingId), "Booking");
            if (b.status() != StatusBooking.BERJALAN) {
                throw new AturanException("Booking ini tidak sedang menunggu pembayaran.");
            }
            Tagihan t = muat(c, b);
            if (t.pengembalian() == null) {
                throw new AturanException("Catat pengembalian motor terlebih dahulu.");
            }
            if (jumlah == null || jumlah.signum() <= 0 || jumlah.compareTo(t.sisa()) > 0) {
                throw new AturanException("Jumlah bayar harus lebih dari 0 dan tidak melebihi sisa tagihan "
                        + Format.rupiah(t.sisa()) + ".");
            }
            kembaliDao.tambahPembayaran(c, bookingId, penggunaId,
                    LocalDateTime.now(jam).truncatedTo(ChronoUnit.SECONDS), jumlah);
            BigDecimal sisa = t.sisa().subtract(jumlah);
            if (sisa.signum() > 0) {
                return new HasilBayar(sisa, false, null);
            }
            Motor motor = Validasi.ada(motorDao.kunci(c, b.motorId()), "Motor");
            motor.kembalikan(t.pengembalian().kmAkhir(), t.pengembalian().rusak());
            motorDao.simpanKeadaan(c, motor);
            bookingDao.setStatus(c, bookingId, StatusBooking.SELESAI);
            return new HasilBayar(sisa, true, motor.getStatus());
        });
    }
}
