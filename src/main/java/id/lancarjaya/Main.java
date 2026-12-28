package id.lancarjaya;

import id.lancarjaya.config.Database;
import id.lancarjaya.service.AturanException;
import id.lancarjaya.service.Layanan;
import id.lancarjaya.ui.LoginFrame;
import id.lancarjaya.ui.Tema;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import java.nio.file.Path;
import java.time.Clock;

public class Main {
    public static void main(String[] args) {
        Path berkas = Path.of(args.length > 0 ? args[0] : "db.properties");
        SwingUtilities.invokeLater(() -> {
            Tema.pasang();
            try {
                Layanan layanan = new Layanan(Database.dariBerkas(berkas), Clock.systemDefaultZone());
                new LoginFrame(layanan).setVisible(true);
            } catch (AturanException e) {
                JOptionPane.showMessageDialog(null, e.getMessage(), "Lancar Jaya", JOptionPane.ERROR_MESSAGE);
            }
        });
    }
}
