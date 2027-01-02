package id.lancarjaya.ui;

import java.awt.BorderLayout;
import java.awt.Font;
import java.util.Arrays;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingConstants;

import id.lancarjaya.service.Layanan;

public class LoginFrame extends JFrame {

    public LoginFrame(Layanan layanan) {
        super("Lancar Jaya - Masuk");
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        JTextField username = new JTextField(20);
        JPasswordField sandi = new JPasswordField(20);
        JButton masuk = Ui.tombolUtama("Masuk", () -> { });
        masuk.addActionListener(e -> {
            String u = username.getText();
            char[] s = sandi.getPassword();
            Tugas.jalankan(this, masuk, () -> {
                try {
                    return layanan.auth.login(u, s);
                } finally {
                    Arrays.fill(s, '\0');
                }
            }, pengguna -> {
                dispose();
                new MainFrame(layanan, pengguna).setVisible(true);
            });
        });
        getRootPane().setDefaultButton(masuk);

        JLabel judul = new JLabel("Rental Motor Lancar Jaya", SwingConstants.CENTER);
        judul.setFont(judul.getFont().deriveFont(Font.BOLD, 20f));
        judul.setForeground(Tema.UTAMA);

        JPanel isi = new JPanel(new BorderLayout(0, 18));
        isi.setBorder(BorderFactory.createEmptyBorder(30, 36, 30, 36));
        isi.add(judul, BorderLayout.NORTH);
        isi.add(Ui.form("Username", username, "Kata sandi", sandi), BorderLayout.CENTER);
        isi.add(masuk, BorderLayout.SOUTH);
        setContentPane(isi);
        pack();
        setResizable(false);
        setLocationRelativeTo(null);
    }
}
