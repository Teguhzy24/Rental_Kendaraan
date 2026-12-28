package id.lancarjaya.ui;

import id.lancarjaya.model.Kategori;
import id.lancarjaya.model.Motor;
import id.lancarjaya.model.TipeMotor;
import id.lancarjaya.service.ArmadaService;
import id.lancarjaya.service.Layanan;
import id.lancarjaya.util.Format;

import javax.swing.*;
import java.awt.*;
import java.math.BigDecimal;
import java.util.List;

/** Kelola tipe motor dan unit motor (Admin). */
class ArmadaPanel extends JPanel {

    private final Layanan layanan;

    // Tipe
    private final Ui.Tabel<TipeMotor> tabelTipe = new Ui.Tabel<>(t -> new Object[]{t.nama(), t.kategori(),
            Format.rupiah(t.tarifHarian()), t.batasKmServis(), t.aktif() ? "Aktif" : "Nonaktif"},
            "Nama tipe", "Kategori", "Tarif harian", "Batas km servis", "Status");
    private final JTextField namaTipe = new JTextField(16);
    private final JComboBox<Kategori> kategori = new JComboBox<>(Kategori.values());
    private final JTextField tarif = new JTextField(16);
    private final JLabel batas = new JLabel();
    private int tipeId;

    // Unit
    private final Ui.Tabel<Motor> tabelMotor = new Ui.Tabel<>(m -> new Object[]{m.getPelat(), m.getNama(),
            m.getTipe().nama(), m.getKmTerakhir(), m.getKmServisTerakhir(), m.getStatus(),
            m.isAktif() ? "Ya" : "Tidak"},
            "Pelat", "Nama unit", "Tipe", "Km terakhir", "Km servis", "Status", "Aktif");
    private final JComboBox<TipeMotor> tipeUnit = new JComboBox<>();
    private final JTextField pelat = new JTextField(16);
    private final JTextField namaUnit = new JTextField(16);
    private final JTextField km = new JTextField(16);
    private final JTextField kmServis = new JTextField(16);
    private int motorId;

    private final JButton simpanTipe = Ui.tombolUtama("Simpan tipe", this::simpanTipe);
    private final JButton simpanMotor = Ui.tombolUtama("Simpan unit", this::simpanMotor);

    ArmadaPanel(Layanan layanan) {
        this.layanan = layanan;
        kategori.addActionListener(e -> tampilkanBatas());
        tampilkanBatas();

        tabelTipe.saatDipilih(t -> {
            tipeId = t.id();
            namaTipe.setText(t.nama());
            kategori.setSelectedItem(t.kategori());
            tarif.setText(t.tarifHarian().toPlainString());
        });
        tabelMotor.saatDipilih(m -> {
            motorId = m.getId();
            pilihTipe(m.getTipe().id());
            pelat.setText(m.getPelat());
            namaUnit.setText(m.getNama());
            km.setText(String.valueOf(m.getKmTerakhir()));
            kmServis.setText(String.valueOf(m.getKmServisTerakhir()));
            // Km hanya berubah lewat serah terima, pengembalian, dan perawatan.
            km.setEditable(false);
            kmServis.setEditable(false);
        });

        JTabbedPane tab = new JTabbedPane();
        tab.addTab("Unit motor", halamanUnit());
        tab.addTab("Tipe motor", halamanTipe());
        Ui.halaman(this, "Tipe & Unit Motor", "Status dan kilometer unit tidak dapat diubah manual.", tab);
        muat();
    }

    private JComponent halamanTipe() {
        JPanel p = new JPanel(new BorderLayout(14, 0));
        p.setBorder(BorderFactory.createEmptyBorder(10, 0, 0, 0));
        p.add(tabelTipe, BorderLayout.CENTER);
        p.add(Ui.samping("Data tipe",
                Ui.form("Nama tipe", namaTipe, "Kategori", kategori, "Tarif harian", tarif,
                        "Batas km servis", batas),
                simpanTipe, Ui.tombol("Baru (kosongkan)", this::kosongTipe),
                Ui.tombol("Hapus / Nonaktifkan", this::hapusTipe),
                Ui.tombol("Aktifkan kembali", () -> Ui.periksa(this, () -> {
                    int id = Ui.wajibPilih(tabelTipe, "tipe").id();
                    aksi(() -> layanan.armada.aktifkanTipe(id), "Tipe diaktifkan.");
                }))), BorderLayout.EAST);
        return p;
    }

    private JComponent halamanUnit() {
        JPanel p = new JPanel(new BorderLayout(14, 0));
        p.setBorder(BorderFactory.createEmptyBorder(10, 0, 0, 0));
        p.add(tabelMotor, BorderLayout.CENTER);
        p.add(Ui.samping("Data unit",
                Ui.form("Tipe", tipeUnit, "Pelat nomor", pelat, "Nama unit", namaUnit,
                        "Km terakhir", km, "Km servis terakhir", kmServis),
                simpanMotor, Ui.tombol("Baru (kosongkan)", this::kosongMotor),
                Ui.tombol("Hapus / Nonaktifkan", this::hapusMotor),
                Ui.tombol("Aktifkan kembali", () -> Ui.periksa(this, () -> {
                    int id = Ui.wajibPilih(tabelMotor, "unit").getId();
                    aksi(() -> layanan.armada.aktifkanMotor(id), "Unit diaktifkan.");
                }))), BorderLayout.EAST);
        return p;
    }

    private void tampilkanBatas() {
        batas.setText(ArmadaService.batasServis((Kategori) kategori.getSelectedItem()) + " km (otomatis)");
    }

    private void pilihTipe(int id) {
        for (int i = 0; i < tipeUnit.getItemCount(); i++) {
            if (tipeUnit.getItemAt(i).id() == id) {
                tipeUnit.setSelectedIndex(i);
            }
        }
    }

    private void kosongTipe() {
        tabelTipe.tabel.clearSelection();
        tipeId = 0;
        namaTipe.setText("");
        tarif.setText("");
    }

    private void kosongMotor() {
        tabelMotor.tabel.clearSelection();
        motorId = 0;
        tipeUnit.setSelectedIndex(-1);
        pelat.setText("");
        namaUnit.setText("");
        km.setText("");
        kmServis.setText("");
        km.setEditable(true);
        kmServis.setEditable(true);
    }

    private record Data(List<TipeMotor> tipe, List<Motor> motor) {
    }

    private void muat() {
        Tugas.jalankan(this, null, () -> new Data(layanan.armada.semuaTipe(),
                layanan.armada.cariMotor("", null, null, null, false)), d -> {
            tabelTipe.isi(d.tipe());
            tabelMotor.isi(d.motor());
            Ui.isiCombo(tipeUnit, d.tipe().stream().filter(TipeMotor::aktif).toList());
            kosongTipe();
            kosongMotor();
        });
    }

    private void aksi(Runnable kerja, String pesan) {
        Tugas.jalankan(this, null, () -> {
            kerja.run();
            return pesan;
        }, p -> {
            Ui.sukses(this, p);
            muat();
        });
    }

    private void simpanTipe() {
        Ui.periksa(this, () -> {
            BigDecimal nilai = Format.uang(tarif.getText(), "Tarif harian");
            String nama = namaTipe.getText();
            Kategori k = (Kategori) kategori.getSelectedItem();
            int id = tipeId;
            Tugas.jalankan(this, simpanTipe, () -> {
                layanan.armada.simpanTipe(id, nama, k, nilai);
                return true;
            }, ok -> {
                Ui.sukses(this, "Tipe motor tersimpan.");
                muat();
            });
        });
    }

    private void hapusTipe() {
        Ui.periksa(this, () -> {
            TipeMotor t = Ui.wajibPilih(tabelTipe, "tipe");
            if (Ui.konfirmasi(this, "Hapus atau nonaktifkan tipe " + t.nama() + "?")) {
                Tugas.jalankan(this, null, () -> layanan.armada.hapusTipe(t.id()), pesan -> {
                    Ui.sukses(this, pesan);
                    muat();
                });
            }
        });
    }

    private void simpanMotor() {
        Ui.periksa(this, () -> {
            int tipe = Ui.wajibPilih(tipeUnit, "Tipe").id();
            String p = pelat.getText();
            String n = namaUnit.getText();
            int id = motorId;
            int a = id == 0 ? Format.bulat(km.getText(), "Km terakhir") : 0;
            int b = id == 0 ? Format.bulat(kmServis.getText(), "Km servis terakhir") : 0;
            Tugas.jalankan(this, simpanMotor, () -> {
                if (id == 0) {
                    layanan.armada.tambahMotor(tipe, p, n, a, b);
                } else {
                    layanan.armada.ubahMotor(id, tipe, p, n);
                }
                return true;
            }, ok -> {
                Ui.sukses(this, "Unit motor tersimpan.");
                muat();
            });
        });
    }

    private void hapusMotor() {
        Ui.periksa(this, () -> {
            Motor m = Ui.wajibPilih(tabelMotor, "unit");
            if (Ui.konfirmasi(this, "Hapus atau nonaktifkan unit " + m.getPelat() + "?")) {
                Tugas.jalankan(this, null, () -> layanan.armada.hapusMotor(m.getId()), pesan -> {
                    Ui.sukses(this, pesan);
                    muat();
                });
            }
        });
    }
}
