package eglence;

import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public class MenuScreen extends Screen {
    private static final String[] SEKMELER = {"Hareket", "Yardimci", "Goruntu", "X-ray", "Sandik"};
    private static int sayfa = 0;
    private int sira;
    private String bilgi = "";

    public MenuScreen() {
        super(Component.literal("EGLENCE MOD"));
    }

    private int sol() {
        return width / 2 - 185;
    }

    @Override
    protected void init() {
        sira = 0;
        for (int i = 0; i < SEKMELER.length; i++) {
            final int hedef = i;
            addRenderableWidget(new SikDugme(sol() + 6, 34 + i * 24, 76, 20,
                    () -> (sayfa == hedef ? "§b" : "§7") + SEKMELER[hedef], null, () -> {
                sayfa = hedef;
                bilgi = "";
                rebuildWidgets();
            }));
        }

        if (sayfa == 0) {
            anahtar("Ucma (V)", "ucma", false);
            secenek("Ucma hizi", "ucmaKat", new int[] {100, 200, 400}, 100, "%");
            anahtar("Hizli kosma", "hiz", false);
            secenek("Kosma hizi", "hizKat", new int[] {150, 200, 300}, 150, "%");
            anahtar("Otomatik kosma", "sprint", false);
            anahtar("Yuksek ziplama", "zipla", false);
            anahtar("Blok tirmanma", "adim", false);
        } else if (sayfa == 1) {
            anahtar("Scaffold (G)", "scaffold", false);
            anahtar("Hizli blok koyma", "hizlikoy", false);
            anahtar("Otomatik totem", "totem", false);
            ekleDugme(() -> "Freecam (H)", () -> Freecam.acik, () -> Freecam.cevir(minecraft));
        } else if (sayfa == 2) {
            anahtar("X-ray (R)", "xray", false);
            anahtar("Sandik ESP (B)", "esp", false);
            anahtar("Ekran bilgisi", "hud", true);
            anahtar("Gece gorusu", "gece", false);
            anahtar("Canavar", "canavar", false);
            anahtar("Hayvan", "hayvan", false);
            anahtar("Esya", "esya", false);
            anahtar("Olum yeri", "olum", true);
        } else if (sayfa == 3) {
            anahtar("Elmas", "elmas", true);
            anahtar("Zumrut", "zumrut", true);
            anahtar("Altin", "altin", true);
            anahtar("Demir", "demir", false);
            anahtar("Kiziltas", "kizil", false);
            anahtar("Lapis", "lapis", false);
            anahtar("Antik kalinti", "kalinti", true);
            secenek("Mesafe", "mesafe", new int[] {24, 48, 64}, 24, " blok");

            EditBox kutu = new EditBox(font, sol() + 90, 134, 136, 20, Component.literal("Blok adi"));
            kutu.setMaxLength(80);
            kutu.setHint(Component.literal("ornek: obsidian"));
            addRenderableWidget(kutu);
            addRenderableWidget(new SikDugme(sol() + 230, 134, 66, 20, () -> "Ekle", null,
                    () -> ekle(kutu.getValue())));
            addRenderableWidget(new SikDugme(sol() + 300, 134, 66, 20, () -> "Temizle", null, () -> {
                Ayarlar.yazi("ozel", "");
                bilgi = "Eklenen bloklar silindi";
            }));
        } else {
            anahtar("Sandik", "k_sandik", true);
            anahtar("Fici", "k_fici", true);
            anahtar("Ender sandigi", "k_ender", true);
            anahtar("Shulker", "k_shulker", true);
            anahtar("Firin", "k_firin", false);
            anahtar("Huni / firlatici", "k_huni", false);
            anahtar("Spawner", "k_spawner", true);
            anahtar("Icini boya", "dolgu", true);
        }

        addRenderableWidget(new SikDugme(sol() + 90, 170, 136, 20, () -> "§cHepsini kapat", null,
                this::hepsiniKapat));
        addRenderableWidget(new SikDugme(sol() + 230, 170, 136, 20, () -> "§bEsya listesi (N)", null,
                () -> minecraft.setScreen(new EsyaScreen())));
    }

    private void hepsiniKapat() {
        for (String ayar : new String[] {"xray", "esp", "ucma", "hiz", "sprint", "gece", "canavar",
                "hayvan", "esya", "zipla", "adim", "totem", "scaffold", "hizlikoy"}) {
            Ayarlar.yazi(ayar, "false");
        }
        Freecam.kapat(minecraft);
        bilgi = "Tum hileler kapatildi";
    }

    private void ekle(String girdi) {
        Identifier id = Identifier.tryParse(girdi.trim().toLowerCase(Locale.ROOT));
        if (id == null || girdi.isBlank() || BuiltInRegistries.BLOCK.getOptional(id).isEmpty()) {
            bilgi = "Boyle bir blok yok (Ingilizce adini yaz)";
            return;
        }
        String eski = Ayarlar.yaziOku("ozel");
        Ayarlar.yazi("ozel", eski.isEmpty() ? id.toString() : eski + "," + id);
        bilgi = "Eklendi: " + id;
    }

    private void anahtar(String ad, String ayar, boolean varsayilan) {
        ekleDugme(() -> ad, () -> Ayarlar.acik(ayar, varsayilan), () -> Ayarlar.cevir(ayar, varsayilan));
    }

    private void secenek(String ad, String ayar, int[] degerler, int varsayilan, String birim) {
        ekleDugme(() -> ad + ": §e" + Ayarlar.sayi(ayar, varsayilan) + birim, null, () -> {
            int simdi = Ayarlar.sayi(ayar, varsayilan);
            int sonraki = degerler[0];
            for (int i = 0; i < degerler.length - 1; i++) {
                if (degerler[i] == simdi) sonraki = degerler[i + 1];
            }
            Ayarlar.yazi(ayar, String.valueOf(sonraki));
        });
    }

    private void ekleDugme(java.util.function.Supplier<String> yazi,
                           java.util.function.BooleanSupplier durum, Runnable tiklayinca) {
        int x = sol() + 90 + (sira % 2) * 140;
        int y = 34 + (sira / 2) * 24;
        sira++;
        addRenderableWidget(new SikDugme(x, y, 136, 20, yazi, durum, tiklayinca));
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.renderBackground(g, mouseX, mouseY, delta);
        int s = sol();
        g.fill(s - 1, 5, s + 373, 211, 0xFF00C8FF);     // cerceve
        g.fill(s, 6, s + 372, 210, 0xF50E1220);         // govde
        g.fill(s, 6, s + 372, 28, 0xFF16324A);          // baslik
        g.fill(s + 85, 28, s + 86, 210, 0xFF263052);    // yan menu cizgisi
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        g.drawCenteredString(font, "§l" + title.getString(), width / 2, 13, 0xFF00E5FF);
        g.drawCenteredString(font, bilgi, sol() + 228, 196, 0xFFFFFF55);
    }

    @Override
    public void removed() {
        Ayarlar.kaydet();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
