package eglence;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

// Esya listesi. Yaraticida dogrudan verir, hayatta kalmada /give komutu ister (OP gerekir).
public class EsyaScreen extends Screen {
    private static final int SUTUN = 9;
    private static final int SATIR = 5;

    private final List<Item> bulunanlar = new ArrayList<>();
    private final List<Button> dugmeler = new ArrayList<>();
    private String arama = "";
    private String bilgi = "";
    private int sayfa;
    private boolean tekli;

    public EsyaScreen() {
        super(Component.literal("Esyalar"));
    }

    @Override
    protected void init() {
        dugmeler.clear();
        EditBox kutu = new EditBox(font, width / 2 - 90, 24, 180, 20, Component.literal("Ara"));
        kutu.setHint(Component.literal("ara: diamond"));
        kutu.setValue(arama);
        kutu.setResponder(yazi -> {
            arama = yazi;
            sayfa = 0;
            listele();
        });
        addRenderableWidget(kutu);
        setInitialFocus(kutu);

        addRenderableWidget(Button.builder(Component.literal("<"), b -> sayfaDegis(-1))
                .bounds(width / 2 - 90, 158, 30, 20).build());
        addRenderableWidget(Button.builder(Component.literal(adetYazisi()), b -> {
            tekli = !tekli;
            b.setMessage(Component.literal(adetYazisi()));
        }).bounds(width / 2 - 56, 158, 112, 20).build());
        addRenderableWidget(Button.builder(Component.literal(">"), b -> sayfaDegis(1))
                .bounds(width / 2 + 60, 158, 30, 20).build());
        listele();
    }

    private String adetYazisi() {
        return tekli ? "Adet: 1" : "Adet: tam yigin";
    }

    private void sayfaDegis(int yon) {
        int son = Math.max(0, (bulunanlar.size() - 1) / (SUTUN * SATIR));
        sayfa = Math.max(0, Math.min(son, sayfa + yon));
        izgara();
    }

    private void listele() {
        String a = arama.trim().toLowerCase(Locale.ROOT);
        bulunanlar.clear();
        BuiltInRegistries.ITEM.stream()
                .filter(i -> i != Items.AIR)
                .filter(i -> BuiltInRegistries.ITEM.getKey(i).toString().contains(a)
                        || new ItemStack(i).getHoverName().getString().toLowerCase(Locale.ROOT).contains(a))
                .forEach(bulunanlar::add);
        izgara();
    }

    private void izgara() {
        dugmeler.forEach(this::removeWidget);
        dugmeler.clear();
        int ilk = sayfa * SUTUN * SATIR;
        for (int i = ilk; i < Math.min(bulunanlar.size(), ilk + SUTUN * SATIR); i++) {
            Item esya = bulunanlar.get(i);
            int n = i - ilk;
            Button b = Button.builder(Component.empty(), x -> ver(esya))
                    .bounds(width / 2 - 90 + (n % SUTUN) * 20, 50 + (n / SUTUN) * 20, 20, 20)
                    .tooltip(Tooltip.create(new ItemStack(esya).getHoverName()))
                    .build();
            dugmeler.add(b);
            addRenderableWidget(b);
        }
    }

    private void ver(Item esya) {
        if (minecraft.player == null || minecraft.gameMode == null) return;
        ItemStack yigin = new ItemStack(esya);
        yigin.setCount(tekli ? 1 : yigin.getMaxStackSize());
        if (minecraft.player.isCreative()) {
            var envanter = minecraft.player.getInventory();
            int yer = envanter.getSelectedSlot();
            for (int i = 0; i < 9; i++) {
                if (envanter.getItem(i).isEmpty()) {
                    yer = i;
                    break;
                }
            }
            envanter.setItem(yer, yigin.copy());
            minecraft.gameMode.handleCreativeModeItemAdd(yigin, 36 + yer);
            bilgi = "Verildi";
        } else {
            minecraft.player.connection.sendCommand(
                    "give @s " + BuiltInRegistries.ITEM.getKey(esya) + " " + yigin.getCount());
            bilgi = "Komut gonderildi (OP yoksa calismaz)";
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        int ilk = sayfa * SUTUN * SATIR;
        for (int n = 0; n < dugmeler.size(); n++) {
            g.renderItem(new ItemStack(bulunanlar.get(ilk + n)),
                    dugmeler.get(n).getX() + 2, dugmeler.get(n).getY() + 2);
        }
        g.drawCenteredString(font, title, width / 2, 10, 0xFF00E5FF);
        g.drawCenteredString(font, bilgi, width / 2, 184, 0xFFFFFF55);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
