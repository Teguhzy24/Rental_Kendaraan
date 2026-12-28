package id.lancarjaya.model;

public enum StatusPerawatan {
    TERJADWAL("Terjadwal"), BERJALAN("Berjalan"), SELESAI("Selesai");

    private final String label;

    StatusPerawatan(String label) {
        this.label = label;
    }

    @Override
    public String toString() {
        return label;
    }
}
