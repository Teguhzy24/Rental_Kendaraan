package id.lancarjaya.model;

import java.util.EnumSet;
import java.util.Set;

/** Daftar menu beserta peran yang berhak (PRD bagian 4). */
public enum Menu {
    PELANGGAN("Pelanggan", Peran.ADMIN, Peran.PETUGAS),
    ARMADA("Tipe & Unit Motor", Peran.ADMIN),
    BOOKING("Booking", Peran.PETUGAS),
    SERAH_TERIMA("Serah Terima", Peran.PETUGAS),
    PENGEMBALIAN("Pengembalian & Bayar", Peran.PETUGAS),
    PERAWATAN("Perawatan", Peran.ADMIN),
    CARI_MOTOR("Cari Unit Motor", Peran.ADMIN, Peran.PETUGAS),
    CARI_BOOKING("Cari Booking", Peran.PETUGAS),
    LAPORAN("Laporan", Peran.PEMILIK);

    private final String judul;
    private final Set<Peran> peran;

    Menu(String judul, Peran pertama, Peran... lain) {
        this.judul = judul;
        this.peran = EnumSet.of(pertama, lain);
    }

    public String judul() {
        return judul;
    }

    public boolean bolehDiakses(Peran p) {
        return peran.contains(p);
    }
}
