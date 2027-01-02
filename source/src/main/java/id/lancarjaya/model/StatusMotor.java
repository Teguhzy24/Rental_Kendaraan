package id.lancarjaya.model;

public enum StatusMotor {
    TERSEDIA("Tersedia"), DISEWA("Disewa"), PERLU_SERVIS("Perlu Servis"), SERVIS("Servis");

    private final String label;

    StatusMotor(String label) {
        this.label = label;
    }

    @Override
    public String toString() {
        return label;
    }
}
