package id.lancarjaya;

import java.nio.file.Path;

import id.lancarjaya.config.Database;

public class Main {
    public static void main(String[] args) {
        Database db = Database.dariBerkas(Path.of("db.properties"));
        db.baca(c -> {
            System.out.println("Terhubung ke: " + c.getCatalog());
            return null;
        });
    }
}