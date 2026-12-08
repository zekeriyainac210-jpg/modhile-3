package eglence;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import net.fabricmc.loader.api.FabricLoader;

// Ayarlar config/eglencemod.properties dosyasinda saklanir.
public final class Ayarlar {
    private static final Properties P = new Properties();
    private static final Path DOSYA = FabricLoader.getInstance().getConfigDir().resolve("eglencemod.properties");

    private Ayarlar() {}

    public static void yukle() {
        if (!Files.exists(DOSYA)) return;
        try (Reader r = Files.newBufferedReader(DOSYA)) {
            P.load(r);
        } catch (IOException e) {
            System.err.println("Ayarlar okunamadi: " + e);
        }
    }

    public static void kaydet() {
        try (Writer w = Files.newBufferedWriter(DOSYA)) {
            P.store(w, "Eglence Mod");
        } catch (IOException e) {
            System.err.println("Ayarlar yazilamadi: " + e);
        }
    }

    public static boolean acik(String ad, boolean varsayilan) {
        return Boolean.parseBoolean(P.getProperty(ad, String.valueOf(varsayilan)));
    }

    public static void cevir(String ad, boolean varsayilan) {
        P.setProperty(ad, String.valueOf(!acik(ad, varsayilan)));
    }

    public static int sayi(String ad, int varsayilan) {
        try {
            return Integer.parseInt(P.getProperty(ad, String.valueOf(varsayilan)));
        } catch (NumberFormatException e) {
            return varsayilan;
        }
    }

    public static void yazi(String ad, String deger) {
        P.setProperty(ad, deger);
    }

    public static String yaziOku(String ad) {
        return P.getProperty(ad, "");
    }
}
