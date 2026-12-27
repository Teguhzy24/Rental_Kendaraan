package id.lancarjaya.model;

public record Pelanggan(int id, String nama, String nik, String noSim, String telepon,
        String alamat, boolean aktif) {

    @Override
    public String toString() {
        return nama + " - " + nik;
    }
}
