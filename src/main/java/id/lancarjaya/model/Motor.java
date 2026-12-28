package id.lancarjaya.model;

import id.lancarjaya.service.AturanException;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Unit motor. Abstraksi: diskon dan batas servis ditentukan turunannya.
 * Enkapsulasi: status dan kilometer hanya berubah lewat method yang menjaga aturan.
 */
public abstract class Motor {

    public static final int MINIMAL_HARI_DISKON = 3;

    private final int id;
    private final TipeMotor tipe;
    private final String pelat;
    private final String nama;
    private final boolean aktif;
    private int kmTerakhir;
    private int kmServisTerakhir;
    private StatusMotor status;

    protected Motor(int id, TipeMotor tipe, String pelat, String nama, int kmTerakhir,
                    int kmServisTerakhir, StatusMotor status, boolean aktif) {
        this.id = id;
        this.tipe = tipe;
        this.pelat = pelat;
        this.nama = nama;
        this.kmTerakhir = kmTerakhir;
        this.kmServisTerakhir = kmServisTerakhir;
        this.status = status;
        this.aktif = aktif;
    }

    /** Membuat turunan yang sesuai dengan kategori tipenya. */
    public static Motor buat(int id, TipeMotor tipe, String pelat, String nama, int kmTerakhir,
                             int kmServisTerakhir, StatusMotor status, boolean aktif) {
        return tipe.kategori() == Kategori.MATIC
                ? new MotorMatic(id, tipe, pelat, nama, kmTerakhir, kmServisTerakhir, status, aktif)
                : new MotorManual(id, tipe, pelat, nama, kmTerakhir, kmServisTerakhir, status, aktif);
    }

    /** Persentase diskon untuk sewa 3 hari atau lebih. */
    public abstract int persenDiskon();

    /** Jarak (km) sejak servis terakhir yang membuat motor wajib servis. */
    public abstract int batasKmServis();

    /** Diskon (rupiah penuh) untuk tarif tertentu; tarif diberikan karena booking menyimpan snapshot. */
    public BigDecimal hitungDiskon(BigDecimal tarifHarian, int hari) {
        if (hari < MINIMAL_HARI_DISKON) {
            return BigDecimal.ZERO;
        }
        return tarifHarian.multiply(BigDecimal.valueOf((long) hari * persenDiskon()))
                .divide(BigDecimal.valueOf(100), 0, RoundingMode.HALF_UP);
    }

    public BigDecimal hitungTotalSewa(BigDecimal tarifHarian, int hari) {
        return tarifHarian.multiply(BigDecimal.valueOf(hari))
                .subtract(hitungDiskon(tarifHarian, hari));
    }

    public boolean wajibServis(int km) {
        return km - kmServisTerakhir >= batasKmServis();
    }

    public void sewakan(int kmAwal) {
        if (status != StatusMotor.TERSEDIA) {
            throw new AturanException("Motor " + pelat + " berstatus " + status
                    + ". Ganti unit atau batalkan booking.");
        }
        if (kmAwal < kmTerakhir) {
            throw new AturanException("Km awal tidak boleh lebih kecil dari km terakhir motor ("
                    + kmTerakhir + ").");
        }
        status = StatusMotor.DISEWA;
    }

    public void kembalikan(int kmAkhir, boolean rusak) {
        if (status != StatusMotor.DISEWA) {
            throw new AturanException("Motor " + pelat + " tidak sedang disewa.");
        }
        if (kmAkhir < kmTerakhir) {
            throw new AturanException("Km akhir tidak boleh lebih kecil dari km terakhir motor.");
        }
        status = rusak || wajibServis(kmAkhir) ? StatusMotor.PERLU_SERVIS : StatusMotor.TERSEDIA;
        kmTerakhir = kmAkhir;
    }

    public void mulaiServis() {
        if (status == StatusMotor.DISEWA) {
            throw new AturanException("Motor masih disewa. Tunggu sampai dikembalikan.");
        }
        if (status == StatusMotor.SERVIS) {
            throw new AturanException("Motor sedang diservis.");
        }
        status = StatusMotor.SERVIS;
    }

    public void selesaiServis() {
        if (status != StatusMotor.SERVIS) {
            throw new AturanException("Motor tidak sedang diservis.");
        }
        kmServisTerakhir = kmTerakhir;
        status = StatusMotor.TERSEDIA;
    }

    /** Menolak booking bila unit nonaktif, perlu servis, atau sedang diservis. */
    public void pastikanBisaDibooking() {
        if (!aktif || !tipe.aktif()) {
            throw new AturanException("Motor " + pelat + " sudah dinonaktifkan.");
        }
        if (status == StatusMotor.PERLU_SERVIS || status == StatusMotor.SERVIS) {
            throw new AturanException("Motor " + pelat + " tidak bisa dibooking karena berstatus "
                    + status + ".");
        }
    }

    public int getId() { return id; }
    public TipeMotor getTipe() { return tipe; }
    public String getPelat() { return pelat; }
    public String getNama() { return nama; }
    public int getKmTerakhir() { return kmTerakhir; }
    public int getKmServisTerakhir() { return kmServisTerakhir; }
    public StatusMotor getStatus() { return status; }
    public boolean isAktif() { return aktif; }

    @Override
    public String toString() {
        return pelat + " - " + nama + " (" + tipe.kategori() + ")";
    }
}
