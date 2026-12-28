package id.lancarjaya.service;

/** Pelanggaran aturan atau kegagalan yang pesannya aman ditampilkan ke pengguna. */
public class AturanException extends RuntimeException {
    public AturanException(String pesan) {
        super(pesan);
    }
}
