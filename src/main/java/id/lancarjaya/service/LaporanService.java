package id.lancarjaya.service;

import id.lancarjaya.config.Database;
import id.lancarjaya.dao.LaporanDao;
import id.lancarjaya.model.Kategori;
import id.lancarjaya.util.Format;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** L1 Pendapatan sewa dan L2 Pemakaian unit. */
public class LaporanService {

    /** Isi laporan siap tampil: judul, parameter, tabel, dan baris total. */
    public record Laporan(String judul, List<String> parameter, List<String> kolom,
                          List<List<String>> baris, List<String> total) {
        public boolean kosong() {
            return baris.isEmpty();
        }
    }

    private final Database db;
    private final LaporanDao dao;
    private final Clock jam;

    public LaporanService(Database db, LaporanDao dao, Clock jam) {
        this.db = db;
        this.dao = dao;
        this.jam = jam;
    }

    private static List<String> parameter(LocalDate awal, LocalDate akhir, Kategori k) {
        if (awal.isAfter(akhir)) {
            throw new AturanException("Tanggal awal tidak boleh setelah tanggal akhir.");
        }
        return List.of("Periode: " + Format.tanggal(awal) + " s.d. " + Format.tanggal(akhir),
                "Tipe: " + (k == null ? "Semua" : k.toString()));
    }

    public Laporan pendapatan(LocalDate awal, LocalDate akhir, Kategori kategori) {
        List<String> param = parameter(awal, akhir, kategori);
        var data = db.baca(c -> dao.pendapatan(c, awal, akhir, kategori));
        List<List<String>> baris = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;
        for (var b : data) {
            total = total.add(b.jumlah());
            baris.add(List.of(String.format("BK-%05d", b.bookingId()), Format.tanggal(b.tanggalLunas()),
                    b.pelanggan(), b.motor(), Format.rupiah(b.sewa()), Format.rupiah(b.denda()),
                    Format.rupiah(b.jumlah())));
        }
        return new Laporan("Laporan Pendapatan Sewa", param,
                List.of("No. Booking", "Tgl Lunas", "Pelanggan", "Motor", "Sewa", "Denda", "Jumlah"), baris,
                List.of("Total transaksi: " + data.size(), "Total pendapatan: " + Format.rupiah(total)));
    }

    public Laporan pemakaian(LocalDate awal, LocalDate akhir, Kategori kategori) {
        List<String> param = parameter(awal, akhir, kategori);
        var data = db.baca(c -> dao.masaSewa(c, awal, akhir, kategori));
        LocalDate hariIni = LocalDate.now(jam);
        long periode = ChronoUnit.DAYS.between(awal, akhir) + 1;

        Map<Integer, String> nama = new LinkedHashMap<>();
        // Himpunan tanggal mencegah satu hari dihitung dua kali.
        Map<Integer, Set<LocalDate>> hari = new LinkedHashMap<>();
        for (var s : data) {
            nama.put(s.motorId(), s.motor());
            Set<LocalDate> set = hari.computeIfAbsent(s.motorId(), k -> new HashSet<>());
            if (s.serah() == null) {
                continue;
            }
            LocalDate dari = s.serah().isBefore(awal) ? awal : s.serah();
            LocalDate ujung = s.kembali() != null ? s.kembali() : hariIni;
            LocalDate sampai = ujung.isAfter(akhir) ? akhir : ujung;
            for (LocalDate t = dari; !t.isAfter(sampai); t = t.plusDays(1)) {
                set.add(t);
            }
        }

        List<List<String>> baris = new ArrayList<>();
        long totalHari = 0;
        for (var e : nama.entrySet()) {
            int disewa = hari.get(e.getKey()).size();
            totalHari += disewa;
            baris.add(List.of(e.getValue(), String.valueOf(disewa), String.valueOf(periode),
                    persen(disewa * 100.0 / periode)));
        }
        double rata = nama.isEmpty() ? 0 : totalHari * 100.0 / periode / nama.size();
        return new Laporan("Laporan Pemakaian Unit", param,
                List.of("Unit Motor", "Hari Disewa", "Hari Periode", "Persentase"), baris,
                List.of("Total hari disewa: " + totalHari, "Rata-rata pemakaian: " + persen(rata)));
    }

    private static String persen(double nilai) {
        return String.format(Locale.forLanguageTag("id-ID"), "%.2f%%", nilai);
    }
}
