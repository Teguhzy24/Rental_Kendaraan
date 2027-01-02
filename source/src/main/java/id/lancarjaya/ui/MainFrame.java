package id.lancarjaya.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Window;

import javax.swing.AbstractButton;
import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JToggleButton;
import javax.swing.SwingConstants;

import id.lancarjaya.model.Menu;
import id.lancarjaya.model.Pengguna;
import id.lancarjaya.service.Layanan;

/** Menu utama. Hanya menu yang boleh diakses peran pengguna yang dibuat. */
public class MainFrame extends JFrame {

    private final Layanan layanan;
    private final Pengguna pengguna;
    private final JPanel isi = new JPanel(new BorderLayout());

    public MainFrame(Layanan layanan, Pengguna pengguna) {
        super("Lancar Jaya - " + pengguna.username() + " (" + pengguna.peran() + ")");
        this.layanan = layanan;
        this.pengguna = pengguna;
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        JPanel menu = new JPanel(new GridLayout(0, 1, 0, 4));
        menu.setOpaque(false);
        ButtonGroup grup = new ButtonGroup();
        JToggleButton pertama = null;
        for (Menu m : Menu.values()) {
            if (!m.bolehDiakses(pengguna.peran())) {
                continue;
            }
            JToggleButton b = tombolSisi(new JToggleButton(m.judul()));
            b.addActionListener(e -> buka(m));
            grup.add(b);
            menu.add(b);
            if (pertama == null) {
                pertama = b;
            }
        }

        JLabel merek = new JLabel("LANCAR JAYA");
        merek.setForeground(Color.WHITE);
        merek.setFont(merek.getFont().deriveFont(Font.BOLD, 18f));
        merek.setBorder(BorderFactory.createEmptyBorder(4, 8, 16, 8));

        JButton keluar = tombolSisi(new JButton("Logout"));
        keluar.addActionListener(e -> logout());

        JPanel atas = new JPanel(new BorderLayout());
        atas.setOpaque(false);
        atas.add(merek, BorderLayout.NORTH);
        atas.add(menu, BorderLayout.CENTER);

        JPanel sisi = new JPanel(new BorderLayout());
        sisi.setBackground(Tema.LATAR_SISI);
        sisi.setBorder(BorderFactory.createEmptyBorder(16, 10, 16, 10));
        sisi.setPreferredSize(new Dimension(210, 0));
        sisi.add(atas, BorderLayout.NORTH);
        sisi.add(keluar, BorderLayout.SOUTH);

        add(sisi, BorderLayout.WEST);
        add(isi, BorderLayout.CENTER);
        setSize(1280, 760);
        setMinimumSize(new Dimension(1100, 660));
        setLocationRelativeTo(null);
        if (pertama != null) {
            pertama.doClick();
        }
    }

    private static <B extends AbstractButton> B tombolSisi(B b) {
        Tema.gayaSisi(b);
        b.setHorizontalAlignment(SwingConstants.LEFT);
        b.addChangeListener(e -> b.setBackground(b.isSelected() ? Tema.UTAMA : Tema.LATAR_SISI));
        return b;
    }

    /** Halaman dibuat ulang setiap dibuka agar datanya selalu terbaru. */
    private void buka(Menu m) {
        JPanel halaman = switch (m) {
            case PELANGGAN -> new PelangganPanel(layanan);
            case ARMADA -> new ArmadaPanel(layanan);
            case BOOKING -> new BookingPanel(layanan, pengguna);
            case SERAH_TERIMA -> new SerahTerimaPanel(layanan, pengguna);
            case PENGEMBALIAN -> new PengembalianPanel(layanan, pengguna);
            case PERAWATAN -> new PerawatanPanel(layanan, pengguna);
            case CARI_MOTOR -> new CariMotorPanel(layanan);
            case CARI_BOOKING -> new CariBookingPanel(layanan);
            case LAPORAN -> new LaporanPanel(layanan);
        };
        isi.removeAll();
        isi.add(halaman);
        isi.revalidate();
        isi.repaint();
    }

    private void logout() {
        if (!Ui.konfirmasi(this, "Keluar dari aplikasi?")) {
            return;
        }
        // Tutup seluruh form dan dialog, lalu kembali ke login.
        for (Window w : Window.getWindows()) {
            w.dispose();
        }
        new LoginFrame(layanan).setVisible(true);
    }
}
