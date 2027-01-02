package id.lancarjaya.model;

public enum StatusBooking {
    DIPESAN("Dipesan"), BERJALAN("Berjalan"), SELESAI("Selesai"), DIBATALKAN("Dibatalkan");

    private final String label;

    StatusBooking(String label) {
        this.label = label;
    }

    @Override
    public String toString() {
        return label;
    }
}
