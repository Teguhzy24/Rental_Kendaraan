package id.lancarjaya.model;

import java.math.BigDecimal;

public record TipeMotor(int id, String nama, Kategori kategori, BigDecimal tarifHarian,
                        int batasKmServis, boolean aktif) {
    @Override
    public String toString() {
        return nama + " (" + kategori + ")";
    }
}
