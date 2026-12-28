package id.lancarjaya.model;

public enum Kategori {
    MATIC("Matic"), MANUAL("Manual");

    private final String label;

    Kategori(String label) {
        this.label = label;
    }

    @Override
    public String toString() {
        return label;
    }
}
