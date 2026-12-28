package id.lancarjaya.model;

public class MotorMatic extends Motor {

    public static final int BATAS_KM = 3000;

    MotorMatic(int id, TipeMotor tipe, String pelat, String nama, int kmTerakhir,
               int kmServisTerakhir, StatusMotor status, boolean aktif) {
        super(id, tipe, pelat, nama, kmTerakhir, kmServisTerakhir, status, aktif);
    }

    @Override
    public int persenDiskon() {
        return 5;
    }

    @Override
    public int batasKmServis() {
        return BATAS_KM;
    }
}
