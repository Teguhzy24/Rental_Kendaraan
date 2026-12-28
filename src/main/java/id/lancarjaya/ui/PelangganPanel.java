package id.lancarjaya.ui;

import id.lancarjaya.model.Pelanggan;
import id.lancarjaya.service.Layanan;

import javax.swing.*;
import java.awt.*;

class PelangganPanel extends JPanel {

    private final Layanan layanan;
    private final JTextField kata = new JTextField(24);
    private final PelangganForm form = new PelangganForm();
    private final Ui.Tabel<Pelanggan> tabel = new Ui.Tabel<>(p -> new Object[]{p.nama(), p.nik(), p.noSim(),
            p.telepon(), p.alamat(), p.aktif() ? "Aktif" : "Nonaktif"},
            "Nama", "NIK", "No. SIM", "Telepon", "Alamat", "Status");
    private final JButton simpan = Ui.tombolUtama("Simpan", this::simpan);
    private final JButton hapus = Ui.tombol("Hapus / Nonaktifkan", this::hapus);
    private final JButton aktifkan = Ui.tombol("Aktifkan kembali", this::aktifkan);
    private final JButton cari = Ui.tombol("Cari", this::muat);

    PelangganPanel(Layanan layanan) {
        this.layanan = layanan;
        kata.putClientProperty("JTextField.placeholderText", "Nama, NIK, atau nomor SIM");
        kata.addActionListener(e -> muat());
        tabel.saatDipilih(form::isi);

        JPanel tengah = new JPanel(new BorderLayout(0, 8));
        tengah.add(Ui.baris(kata, cari), BorderLayout.NORTH);
        tengah.add(tabel, BorderLayout.CENTER);

        JPanel isi = new JPanel(new BorderLayout(14, 0));
        isi.add(tengah, BorderLayout.CENTER);
        isi.add(Ui.samping("Data pelanggan", form.panel, simpan,
                Ui.tombol("Baru (kosongkan)", this::kosongkan), hapus, aktifkan), BorderLayout.EAST);
        Ui.halaman(this, "Pelanggan", "Pilih baris untuk mengubah, atau isi form untuk menambah.", isi);
        muat();
    }

    private void kosongkan() {
        tabel.tabel.clearSelection();
        form.isi(null);
    }

    private void muat() {
        String k = kata.getText();
        Tugas.jalankan(this, cari, () -> layanan.pelanggan.cari(k, false), tabel::isi);
    }

    private void simpan() {
        Pelanggan p = form.baca();
        Tugas.jalankan(this, simpan, () -> layanan.pelanggan.simpan(p), id -> {
            Ui.sukses(this, "Data pelanggan tersimpan.");
            kosongkan();
            muat();
        });
    }

    private void hapus() {
        Ui.periksa(this, () -> {
            Pelanggan p = Ui.wajibPilih(tabel, "pelanggan");
            if (Ui.konfirmasi(this, "Hapus atau nonaktifkan " + p.nama() + "?")) {
                Tugas.jalankan(this, hapus, () -> layanan.pelanggan.hapus(p.id()), pesan -> {
                    Ui.sukses(this, pesan);
                    kosongkan();
                    muat();
                });
            }
        });
    }

    private void aktifkan() {
        Ui.periksa(this, () -> {
            Pelanggan p = Ui.wajibPilih(tabel, "pelanggan");
            Tugas.jalankan(this, aktifkan, () -> {
                layanan.pelanggan.aktifkan(p.id());
                return true;
            }, ok -> muat());
        });
    }
}
