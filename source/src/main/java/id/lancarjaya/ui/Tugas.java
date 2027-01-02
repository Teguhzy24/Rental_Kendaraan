package id.lancarjaya.ui;

import java.awt.Component;
import java.awt.Cursor;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;

import javax.swing.JButton;
import javax.swing.SwingWorker;

import id.lancarjaya.service.AturanException;

/**
 * Menjalankan akses basis data di luar EDT (SwingWorker). Isian form harus dibaca sebelum
 * memanggil kelas ini; hasilnya diterima kembali di EDT.
 */
final class Tugas {

    private Tugas() {
    }

    static <T> void jalankan(Component induk, JButton tombol, Callable<T> kerja, Consumer<T> selesai) {
        if (tombol != null) {
            tombol.setEnabled(false); // mencegah simpan ganda
        }
        induk.setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() throws Exception {
                return kerja.call();
            }

            @Override
            protected void done() {
                induk.setCursor(Cursor.getDefaultCursor());
                if (tombol != null) {
                    tombol.setEnabled(true);
                }
                // Halaman sudah diganti atau pengguna sudah logout: jangan tampilkan apa pun.
                if (!induk.isDisplayable()) {
                    return;
                }
                try {
                    selesai.accept(get());
                } catch (ExecutionException e) {
                    if (e.getCause() instanceof AturanException a) {
                        Ui.gagal(induk, a.getMessage());
                    } else {
                        Logger.getLogger(Tugas.class.getName()).log(Level.SEVERE, "Kesalahan", e.getCause());
                        Ui.gagal(induk, "Terjadi kesalahan tak terduga. Silakan coba lagi.");
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }.execute();
    }
}
