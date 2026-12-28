package id.lancarjaya.service;

import java.util.ArrayList;
import java.util.List;

final class Validasi {

    private Validasi() {
    }

    /** Argumen berpasangan: nama field, nilai. Semua field kosong disebut sekaligus. */
    static void wajib(String... pasangan) {
        List<String> kosong = new ArrayList<>();
        for (int i = 0; i < pasangan.length; i += 2) {
            if (pasangan[i + 1] == null || pasangan[i + 1].isBlank()) {
                kosong.add(pasangan[i]);
            }
        }
        if (!kosong.isEmpty()) {
            throw new AturanException("Field wajib diisi: " + String.join(", ", kosong) + ".");
        }
    }

    static void panjang(String nama, String nilai, int maks) {
        if (nilai != null && nilai.length() > maks) {
            throw new AturanException(nama + " maksimal " + maks + " karakter.");
        }
    }

    static <T> T ada(T objek, String nama) {
        if (objek == null) {
            throw new AturanException(nama + " tidak ditemukan. Muat ulang data.");
        }
        return objek;
    }
}
