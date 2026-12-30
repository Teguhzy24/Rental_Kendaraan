package id.lancarjaya;

import id.lancarjaya.config.Database;
import id.lancarjaya.model.*;
import id.lancarjaya.service.AturanException;
import id.lancarjaya.service.LaporanService.Laporan;
import id.lancarjaya.service.Layanan;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import java.io.IOException;
import java.io.Reader;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Properties;
import java.util.concurrent.Executors;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Uji terhadap MySQL (rencana uji PRD bagian 12). Memakai server pada
 * db.properties, tetapi membuat database terpisah "lancarjaya_uji" sehingga
 * data aplikasi tidak tersentuh.
 */
class AlurTest {

    /**
     * Jam yang bisa dimajukan untuk menguji keterlambatan.
     */
    static class JamUji extends Clock {

        private Duration geser = Duration.ZERO;

        void maju(Duration d) {
            geser = geser.plus(d);
        }

        @Override
        public ZoneId getZone() {
            return ZoneId.systemDefault();
        }

        @Override
        public Clock withZone(ZoneId z) {
            return this;
        }

        @Override
        public Instant instant() {
            return Instant.now().plus(geser);
        }
    }

    private static final int PETUGAS = 2;
    private static final int ADMIN = 1;

    private Database db;
    private JamUji jam;
    private Layanan app;

    @BeforeEach
    void siapkan() throws IOException, SQLException {
        Path berkas = Path.of("db.properties");
        Assumptions.assumeTrue(Files.exists(berkas), "db.properties tidak ada: uji basis data dilewati");
        Properties p = new Properties();
        try (Reader r = Files.newBufferedReader(berkas)) {
            p.load(r);
        }
        String server = p.getProperty("db.url").replaceFirst("/lancarjaya.*$", "/");
        String user = p.getProperty("db.user");
        String sandi = p.getProperty("db.password", "");
        try (Connection c = DriverManager.getConnection(server + "?allowMultiQueries=true", user, sandi); Statement s = c.createStatement()) {
            for (String skrip : new String[]{"sql/schema.sql", "sql/data_uji.sql"}) {
                s.execute(Files.readString(Path.of(skrip)).replaceAll("\\blancarjaya\\b", "lancarjaya_uji"));
                while (s.getMoreResults() || s.getUpdateCount() != -1) {
                    // habiskan seluruh hasil agar kesalahan pada pernyataan mana pun terlihat
                }
            }
        }
        db = new Database(server + "lancarjaya_uji", user, sandi);
        jam = new JamUji();
        app = new Layanan(db, jam);
    }

    private LocalDateTime kini() {
        return LocalDateTime.now(jam).truncatedTo(ChronoUnit.MINUTES);
    }

    private static String ditolak(Executable aksi) {
        return assertThrows(AturanException.class, aksi).getMessage();
    }

    private Motor motor(int id) {
        return app.armada.cariMotor("", null, null, null, false).stream()
                .filter(m -> m.getId() == id).findFirst().orElseThrow();
    }

    private Booking booking(int id) {
        return app.booking.cari("", "", null, null, null).stream()
                .filter(b -> b.id() == id).findFirst().orElseThrow();
    }

    private static BigDecimal rp(long n) {
        return BigDecimal.valueOf(n);
    }

    @Test
    void login() {
        assertEquals(Peran.PETUGAS, app.auth.login("petugas", "petugas123".toCharArray()).peran());
        assertEquals("Username atau kata sandi salah",
                ditolak(() -> app.auth.login("petugas", "salah".toCharArray())));
        assertEquals("Username atau kata sandi salah",
                ditolak(() -> app.auth.login("siapa", "petugas123".toCharArray())));
        assertTrue(ditolak(() -> app.auth.login("lama", "lama123".toCharArray())).contains("nonaktif"));
        assertTrue(ditolak(() -> app.auth.login("", new char[0])).contains("wajib"));
        assertFalse(Menu.LAPORAN.bolehDiakses(Peran.PETUGAS));
        assertFalse(Menu.BOOKING.bolehDiakses(Peran.ADMIN));
    }

    @Test
    void dataGandaDanIsianSalah() {
        assertEquals("NIK dan Nomor SIM sudah terdaftar.", ditolak(() -> app.pelanggan.simpan(
                new Pelanggan(0, "X", "3273010101000001", "120012345601", "0812000000", "Y", true))));
        assertTrue(ditolak(() -> app.armada.tambahMotor(1, "d1001lj", "Kembar", 10, 0))
                .contains("Pelat"));
        assertThrows(AturanException.class, () -> app.armada.tambahMotor(1, "D 9 ZZ", "Minus", -1, 0));
        assertThrows(AturanException.class, () -> app.armada.simpanTipe(0, "Nol", Kategori.MATIC, rp(0)));
        assertTrue(ditolak(() -> app.pelanggan.simpan(new Pelanggan(0, "", "", "", "", "", true)))
                .contains("Nama, NIK"));
    }

    @Test
    void jadwalBersentuhanDiterimaTumpangTindihDitolak() {
        LocalDateTime a = kini().plusDays(20);
        app.booking.simpan(1, 7, PETUGAS, a, a.plusDays(1));
        app.booking.simpan(2, 7, PETUGAS, a.plusDays(1), a.plusDays(2));
        assertTrue(ditolak(() -> app.booking.simpan(3, 7, PETUGAS, a.plusDays(2).minusMinutes(1),
                a.plusDays(3))).contains("bentrok"));
        assertTrue(ditolak(() -> app.booking.simpan(3, 7, PETUGAS, kini().minusHours(1), a))
                .contains("sudah lewat"));
        assertThrows(AturanException.class, () -> app.booking.simpan(3, 7, PETUGAS, a, a));
        assertTrue(ditolak(() -> app.booking.simpan(3, 6, PETUGAS, a, a.plusDays(1)))
                .contains("Perlu Servis"));
        // Motor yang sedang Disewa tetap bisa dibooking untuk jadwal lain.
        app.booking.simpan(3, 4, PETUGAS, a, a.plusDays(1));
    }

    @Test
    void duaPemesananBersamaanHanyaSatuBerhasil() throws Exception {
        for (int i = 0; i < 10; i++) {
            LocalDateTime a = kini().plusDays(30 + i * 3);
            var pool = Executors.newFixedThreadPool(2);
            var tugas = List.of(1, 2).stream().<java.util.concurrent.Callable<Boolean>>map(p -> () -> {
                try {
                    app.booking.simpan(p, 7, PETUGAS, a, a.plusDays(1));
                    return true;
                } catch (AturanException e) {
                    return false;
                }
            }).toList();
            long berhasil = 0;
            for (var hasil : pool.invokeAll(tugas)) {
                berhasil += hasil.get() ? 1 : 0;
            }
            pool.shutdown();
            assertEquals(1, berhasil, "percobaan " + i);
        }
    }

    @Test
    void alurP1SampaiP4() {
        // P1: motor 3 (matic, 5999 km, servis 3000) selama 1 hari.
        LocalDateTime mulai = kini().plusMinutes(1);
        int id = app.booking.simpan(1, 3, PETUGAS, mulai, mulai.plusDays(1));
        assertEquals(StatusBooking.DIPESAN, booking(id).status());

        // P2
        assertTrue(ditolak(() -> app.serahTerima.serahkan(id, PETUGAS, false, 5999, "Baik", "Helm"))
                .contains("KTP"));
        assertTrue(ditolak(() -> app.serahTerima.serahkan(id, PETUGAS, true, 5998, "Baik", "Helm"))
                .contains("Km awal"));
        assertEquals(StatusBooking.DIPESAN, booking(id).status());
        app.serahTerima.serahkan(id, PETUGAS, true, 5999, "Baik", "Helm, STNK");
        assertEquals(StatusBooking.BERJALAN, booking(id).status());
        assertEquals(StatusMotor.DISEWA, motor(3).getStatus());
        assertThrows(AturanException.class,
                () -> app.serahTerima.serahkan(id, PETUGAS, true, 5999, "Baik", "Helm"));

        // P3: terlambat 61 menit, km akhir tepat mencapai batas servis (selisih 3000).
        jam.maju(Duration.ofDays(1).plusMinutes(62));
        assertThrows(AturanException.class,
                () -> app.pengembalian.kembalikan(id, PETUGAS, kini(), 5998, false, rp(0), ""));
        app.pengembalian.kembalikan(id, PETUGAS, mulai.plusDays(1).plusMinutes(61), 6000, false, rp(0), "");
        assertEquals(rp(120_000), app.pengembalian.tagihan(id).total());
        assertTrue(ditolak(() -> app.pengembalian.kembalikan(id, PETUGAS, kini(), 6000, false, rp(0), ""))
                .contains("sudah punya"));
        assertThrows(AturanException.class, () -> app.pengembalian.bayar(id, PETUGAS, rp(120_001)));
        assertThrows(AturanException.class, () -> app.pengembalian.bayar(id, PETUGAS, rp(0)));
        assertFalse(app.pengembalian.bayar(id, PETUGAS, rp(50_000)).lunas());
        assertEquals(StatusBooking.BERJALAN, booking(id).status());
        assertEquals(StatusMotor.DISEWA, motor(3).getStatus());
        var lunas = app.pengembalian.bayar(id, PETUGAS, rp(70_000));
        assertTrue(lunas.lunas());
        assertEquals(StatusMotor.PERLU_SERVIS, lunas.statusMotor());
        assertEquals(StatusBooking.SELESAI, booking(id).status());
        assertEquals(6000, motor(3).getKmTerakhir());

        // P4
        LocalDate hari = LocalDate.now(jam);
        assertThrows(AturanException.class, () -> app.perawatan.jadwalkan(3, ADMIN, hari,
                hari.minusDays(1), "Servis", "", rp(0)));
        app.perawatan.jadwalkan(3, ADMIN, hari, hari.plusDays(1), "Servis rutin", "", rp(80_000));
        int servis = app.perawatan.semua().stream().filter(p -> p.motorId() == 3).findFirst()
                .orElseThrow().id();
        assertThrows(AturanException.class, () -> app.perawatan.selesaikan(servis, "", rp(0)));
        app.perawatan.mulai(servis);
        assertEquals(StatusMotor.SERVIS, motor(3).getStatus());
        app.perawatan.selesaikan(servis, "Ganti oli", rp(90_000));
        assertEquals(StatusMotor.TERSEDIA, motor(3).getStatus());
        assertEquals(6000, motor(3).getKmServisTerakhir());
        assertThrows(AturanException.class, () -> app.perawatan.selesaikan(servis, "", rp(0)));

        // Muncul di L1 dan L2, dan tetap ada saat dibaca ulang oleh aplikasi baru.
        Layanan baru = new Layanan(db, jam);
        Laporan l1 = baru.laporan.pendapatan(hari, hari, null);
        assertTrue(l1.baris().stream().anyMatch(b -> b.get(0).equals(String.format("BK-%05d", id))));
        Laporan l2 = baru.laporan.pemakaian(mulai.toLocalDate(), hari, Kategori.MATIC);
        assertTrue(l2.baris().stream().anyMatch(b -> b.get(0).startsWith("D 2001 LJ") && !b.get(1).equals("0")));
    }

    @Test
    void jadwalServisHanyaMemblokirRentangnya() {
        LocalDate d = LocalDate.now(jam).plusDays(10);
        // data uji: motor 5 punya servis terjadwal pada hari ke-10 dan ke-11
        assertTrue(ditolak(() -> app.booking.simpan(1, 5, PETUGAS, d.atTime(9, 0), d.atTime(12, 0)))
                .contains("servis"));
        app.booking.simpan(1, 5, PETUGAS, d.plusDays(5).atTime(9, 0), d.plusDays(6).atTime(9, 0));
        assertTrue(ditolak(() -> app.perawatan.jadwalkan(5, ADMIN, d.plusDays(5), d.plusDays(5), "X", "",
                rp(0))).contains("bentrok"));
        assertEquals(StatusMotor.TERSEDIA, motor(5).getStatus());
        assertTrue(app.armada.cariMotor("D 3001", null, d.atTime(9, 0), d.atTime(10, 0), false).isEmpty());
    }

    @Test
    void terlambatMemberiPeringatanDanGantiUnit() {
        String peringatan = app.pengembalian.kembalikan(7, PETUGAS, kini(), 15500, false, rp(0), "");
        assertNotNull(peringatan);
        assertTrue(peringatan.contains("BK-00008"));
        // Tipe berbeda: tarif dihitung ulang.
        app.booking.gantiUnit(8, 7);
        assertEquals(rp(120_000), booking(8).total());
        // Tipe sama: tarif snapshot tetap walau tarif master berubah.
        app.armada.simpanTipe(1, "Honda Beat", Kategori.MATIC, rp(999_000));
        app.booking.gantiUnit(9, 2);
        assertEquals(rp(213_750), booking(9).total());
        app.booking.batalkan(9);
        assertThrows(AturanException.class, () -> app.booking.batalkan(9));
    }

    @Test
    void pencarian() {
        assertEquals(1, app.armada.cariMotor("D 4001", null, null, null, false).size());
        assertTrue(app.armada.cariMotor("tidak ada", null, null, null, false).isEmpty());
        assertTrue(app.armada.cariMotor("%", null, null, null, false).isEmpty());
        assertTrue(app.booking.cari("' OR '1'='1", "", null, null, null).isEmpty());
        assertEquals(2, app.booking.cari("Andi", "", null, null, null).size());
        assertEquals(3, app.booking.cari("", "", StatusBooking.SELESAI,
                LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30)).size());
    }

    @Test
    void laporanDuaPeriode() {
        Laporan nov = app.laporan.pendapatan(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30), null);
        assertEquals(List.of("Total transaksi: 3", "Total pendapatan: Rp 579.000"), nov.total());
        Laporan des = app.laporan.pendapatan(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 19), null);
        assertEquals(List.of("Total transaksi: 3", "Total pendapatan: Rp 650.000"), des.total());
        Laporan manual = app.laporan.pendapatan(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30),
                Kategori.MANUAL);
        assertEquals("Total pendapatan: Rp 189.000", manual.total().get(1));

        Laporan l2 = app.laporan.pemakaian(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30), null);
        assertEquals(7, l2.baris().size());
        assertEquals(List.of("Total hari disewa: 10", "Rata-rata pemakaian: 4,76%"), l2.total());
        assertThrows(AturanException.class,
                () -> app.laporan.pendapatan(LocalDate.of(2026, 12, 2), LocalDate.of(2026, 12, 1), null));
    }

    @Test
    void transaksiGagalDiRollback() {
        int sebelum = app.pelanggan.cari("", false).size();
        assertThrows(AturanException.class, () -> db.transaksi(c -> {
            try (Statement s = c.createStatement()) {
                s.executeUpdate("INSERT INTO pelanggan (nama,nik,no_sim,telepon,alamat) "
                        + "VALUES ('A','9999999999999999','999999999999','08111111','x')");
            }
            throw new AturanException("gagal di tengah");
        }));
        assertEquals(sebelum, app.pelanggan.cari("", false).size());
    }

    @Test
    void dataDipakaiHanyaDinonaktifkan() {
        assertTrue(app.pelanggan.hapus(5).contains("dinonaktifkan"));
        assertThrows(AturanException.class, () -> app.pelanggan.hapus(1));
        assertThrows(AturanException.class, () -> app.armada.hapusMotor(4));
        app.armada.tambahMotor(1, "D 7777 XY", "Baru", 0, 0);
        int id = app.armada.cariMotor("7777", null, null, null, false).get(0).getId();
        assertTrue(app.armada.hapusMotor(id).contains("dihapus"));
    }
}
