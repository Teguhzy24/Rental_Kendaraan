package id.lancarjaya.model;

public record Pengguna(int id, String username, String hash, String salt, Peran peran, boolean aktif) {
}
