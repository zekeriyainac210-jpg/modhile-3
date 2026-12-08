package eglence;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.level.block.entity.EnderChestBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.phys.AABB;
import org.lwjgl.glfw.GLFW;

public class EglenceMod implements ClientModInitializer {
    private static final int EN_FAZLA = 1500; // ekranda en fazla cevher kutusu
    private static final Identifier HIZ_ID = Identifier.fromNamespaceAndPath("eglencemod", "hiz");

    private record Bulunan(BlockPos pos, int renk) {}

    private final List<Bulunan> cevherler = new ArrayList<>();
    private final List<Bulunan> kutular = new ArrayList<>();
    private KeyMapping menuTusu, xrayTusu, espTusu, ucmaTusu, esyaTusu, scaffoldTusu, freecamTusu;
    private boolean ucmaUygulandi, geceUygulandi;
    private int sayac;
    private BlockPos olumYeri;
    private ResourceKey<Level> olumBoyutu;

    @Override
    public void onInitializeClient() {
        Ayarlar.yukle();
        KeyMapping.Category kategori = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath("eglencemod", "genel"));
        menuTusu = tus("key.eglencemod.menu", GLFW.GLFW_KEY_M, kategori);
        xrayTusu = tus("key.eglencemod.xray", GLFW.GLFW_KEY_R, kategori);
        espTusu = tus("key.eglencemod.sandik", GLFW.GLFW_KEY_B, kategori);
        ucmaTusu = tus("key.eglencemod.ucma", GLFW.GLFW_KEY_V, kategori);
        esyaTusu = tus("key.eglencemod.esya", GLFW.GLFW_KEY_N, kategori);
        scaffoldTusu = tus("key.eglencemod.scaffold", GLFW.GLFW_KEY_G, kategori);
        freecamTusu = tus("key.eglencemod.freecam", GLFW.GLFW_KEY_H, kategori);
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("eglencemod", "hud"),
                (g, delta) -> hudCiz(g));
    }

    private KeyMapping tus(String ad, int kod, KeyMapping.Category kategori) {
        return KeyBindingHelper.registerKeyBinding(
                new KeyMapping(ad, InputConstants.Type.KEYSYM, kod, kategori));
    }

    private void tick(Minecraft mc) {
        if (mc.player == null || mc.level == null) {
            cevherler.clear();
            kutular.clear();
            ucmaUygulandi = false;
            geceUygulandi = false;
            Freecam.acik = false;
            return;
        }
        while (menuTusu.consumeClick()) mc.setScreen(new MenuScreen());
        while (xrayTusu.consumeClick()) degistir(mc, "X-ray", "xray");
        while (espTusu.consumeClick()) degistir(mc, "Sandik ESP", "esp");
        while (ucmaTusu.consumeClick()) degistir(mc, "Ucma", "ucma");

        while (esyaTusu.consumeClick()) mc.setScreen(new EsyaScreen());
        while (scaffoldTusu.consumeClick()) degistir(mc, "Scaffold", "scaffold");

        while (freecamTusu.consumeClick()) Freecam.cevir(mc);
        Freecam.tick(mc);
        Yardimcilar.tick(mc);
        hareket(mc);
        ekstra(mc);

        boolean xray = Ayarlar.acik("xray", false);
        boolean esp = Ayarlar.acik("esp", false);
        if (!xray && !esp) {
            sayac = 0;
            return;
        }
        if (sayac-- <= 0) {
            sayac = 20; // saniyede bir tara
            cevherler.clear();
            kutular.clear();
            if (xray) cevherTara(mc);
            if (esp) kutuTara(mc);
        }
        try (var ignored = mc.collectPerTickGizmos()) {
            if (xray) ciz(cevherler, false);
            if (esp) ciz(kutular, Ayarlar.acik("dolgu", true));
        }
    }

    private void ekstra(Minecraft mc) {
        var player = mc.player;
        nitelik(player.getAttribute(Attributes.JUMP_STRENGTH), "zipla", 0.25);
        nitelik(player.getAttribute(Attributes.STEP_HEIGHT), "adim", 0.6);

        if (player.isDeadOrDying()) {
            olumYeri = player.blockPosition();
            olumBoyutu = mc.level.dimension();
        }

        try (var ignored = mc.collectPerTickGizmos()) {
            for (Entity e : mc.level.entitiesForRendering()) {
                int renk = 0;
                if (e instanceof Enemy) renk = sec("canavar", false, 0xFFFF3333);
                else if (e instanceof Animal) renk = sec("hayvan", false, 0xFF55FF55);
                else if (e instanceof ItemEntity) renk = sec("esya", false, 0xFFFFFFFF);
                if (renk != 0) Gizmos.cuboid(e.getBoundingBox(), GizmoStyle.stroke(renk)).setAlwaysOnTop();
            }
            if (olumGorunur(mc)) {
                Gizmos.cuboid(new AABB(olumYeri), GizmoStyle.stroke(0xFFFF0000)).setAlwaysOnTop();
            }
        }
    }

    private void nitelik(AttributeInstance a, String ayar, double ek) {
        if (a == null) return;
        Identifier id = Identifier.fromNamespaceAndPath("eglencemod", ayar);
        if (Ayarlar.acik(ayar, false)) {
            a.addOrUpdateTransientModifier(new AttributeModifier(id, ek, AttributeModifier.Operation.ADD_VALUE));
        } else {
            a.removeModifier(id);
        }
    }

    private boolean olumGorunur(Minecraft mc) {
        return Ayarlar.acik("olum", true) && olumYeri != null && mc.level.dimension() == olumBoyutu;
    }

    private void hudCiz(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.options.hideGui || !Ayarlar.acik("hud", true)) return;
        BlockPos p = mc.player.blockPosition();
        List<String> satirlar = new ArrayList<>();
        satirlar.add("XYZ: " + p.getX() + " " + p.getY() + " " + p.getZ()
                + " (" + mc.player.getDirection().getName() + ")");
        satirlar.add("FPS: " + mc.getFps());
        if (olumGorunur(mc)) {
            satirlar.add("Olum yeri: " + olumYeri.getX() + " " + olumYeri.getY() + " " + olumYeri.getZ()
                    + " - " + (int) Math.sqrt(olumYeri.distSqr(p)) + " blok");
        }
        if (Ayarlar.acik("xray", false)) satirlar.add("X-ray");
        if (Ayarlar.acik("esp", false)) satirlar.add("Sandik ESP: " + kutular.size());
        if (Ayarlar.acik("ucma", false)) satirlar.add("Ucma");
        if (Ayarlar.acik("hiz", false)) satirlar.add("Hizli kosma");
        if (Ayarlar.acik("totem", false)) satirlar.add("Otomatik totem");
        if (Ayarlar.acik("scaffold", false)) satirlar.add("Scaffold");
        if (Ayarlar.acik("hizlikoy", false)) satirlar.add("Hizli blok koyma");
        if (Freecam.acik) satirlar.add("Freecam");
        int y = 4;
        for (String s : satirlar) {
            g.drawString(mc.font, s, 4, y, 0xFFFFFFFF);
            y += 10;
        }
    }

    private void degistir(Minecraft mc, String ad, String ayar) {
        Ayarlar.cevir(ayar, false);
        Ayarlar.kaydet();
        sayac = 0;
        mc.player.displayClientMessage(
                Component.literal(ad + (Ayarlar.acik(ayar, false) ? ": ACIK" : ": KAPALI")), true);
    }

    private void hareket(Minecraft mc) {
        var player = mc.player;

        // Ucma: iki kez zipla
        if (Ayarlar.acik("ucma", false)) {
            player.getAbilities().mayfly = true;
            player.getAbilities().setFlyingSpeed(0.05f * Ayarlar.sayi("ucmaKat", 100) / 100f);
            ucmaUygulandi = true;
        } else if (ucmaUygulandi) {
            player.getAbilities().setFlyingSpeed(0.05f);
            if (!player.isCreative() && !player.isSpectator()) {
                player.getAbilities().mayfly = false;
                player.getAbilities().flying = false;
            }
            ucmaUygulandi = false;
        }

        AttributeInstance hiz = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (hiz != null) {
            if (Ayarlar.acik("hiz", false)) {
                hiz.addOrUpdateTransientModifier(new AttributeModifier(HIZ_ID,
                        Ayarlar.sayi("hizKat", 150) / 100.0 - 1.0,
                        AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
            } else {
                hiz.removeModifier(HIZ_ID);
            }
        }

        if (Ayarlar.acik("sprint", false) && !Freecam.acik && mc.options.keyUp.isDown() && !player.isShiftKeyDown()) {
            player.setSprinting(true);
        }

        if (Ayarlar.acik("gece", false)) {
            player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 400, 0, false, false, false));
            geceUygulandi = true;
        } else if (geceUygulandi) {
            player.removeEffect(MobEffects.NIGHT_VISION);
            geceUygulandi = false;
        }
    }

    private void ciz(List<Bulunan> liste, boolean dolgu) {
        for (Bulunan b : liste) {
            GizmoStyle stil = dolgu
                    ? GizmoStyle.strokeAndFill(b.renk(), 2.5f, (b.renk() & 0x00FFFFFF) | 0x40000000)
                    : GizmoStyle.stroke(b.renk());
            Gizmos.cuboid(new AABB(b.pos()), stil).setAlwaysOnTop();
        }
    }

    // Yuklu tum chunklardaki kutulari bulur (gorus mesafesi kadar uzak).
    private void kutuTara(Minecraft mc) {
        int cx = mc.player.blockPosition().getX() >> 4;
        int cz = mc.player.blockPosition().getZ() >> 4;
        int r = mc.options.getEffectiveRenderDistance();
        for (int x = cx - r; x <= cx + r; x++) {
            for (int z = cz - r; z <= cz + r; z++) {
                if (!(mc.level.getChunkSource().getChunk(x, z, ChunkStatus.FULL, false) instanceof LevelChunk chunk)) {
                    continue;
                }
                for (BlockEntity be : chunk.getBlockEntities().values()) {
                    int renk = kutuRengi(be);
                    if (renk != 0) kutular.add(new Bulunan(be.getBlockPos(), renk));
                }
            }
        }
    }

    private int kutuRengi(BlockEntity be) {
        if (be instanceof ChestBlockEntity) return sec("k_sandik", true, 0xFFFFA500);
        if (be instanceof BarrelBlockEntity) return sec("k_fici", true, 0xFFB5651D);
        if (be instanceof EnderChestBlockEntity) return sec("k_ender", true, 0xFFAA00FF);
        if (be instanceof ShulkerBoxBlockEntity) return sec("k_shulker", true, 0xFFFF55AA);
        if (be instanceof AbstractFurnaceBlockEntity) return sec("k_firin", false, 0xFFAAAAAA);
        if (be instanceof HopperBlockEntity || be instanceof DispenserBlockEntity) {
            return sec("k_huni", false, 0xFF5577AA);
        }
        if (be instanceof SpawnerBlockEntity) return sec("k_spawner", true, 0xFFFF3333);
        return 0;
    }

    private int sec(String ayar, boolean varsayilan, int renk) {
        return Ayarlar.acik(ayar, varsayilan) ? renk : 0;
    }

    private Map<Block, Integer> arananBloklar() {
        Map<Block, Integer> m = new HashMap<>();
        if (Ayarlar.acik("elmas", true)) koy(m, 0xFF00FFFF, Blocks.DIAMOND_ORE, Blocks.DEEPSLATE_DIAMOND_ORE);
        if (Ayarlar.acik("zumrut", true)) koy(m, 0xFF00FF00, Blocks.EMERALD_ORE, Blocks.DEEPSLATE_EMERALD_ORE);
        if (Ayarlar.acik("altin", true)) {
            koy(m, 0xFFFFFF00, Blocks.GOLD_ORE, Blocks.DEEPSLATE_GOLD_ORE, Blocks.NETHER_GOLD_ORE);
        }
        if (Ayarlar.acik("demir", false)) koy(m, 0xFFD8AF93, Blocks.IRON_ORE, Blocks.DEEPSLATE_IRON_ORE);
        if (Ayarlar.acik("kizil", false)) koy(m, 0xFFFF0000, Blocks.REDSTONE_ORE, Blocks.DEEPSLATE_REDSTONE_ORE);
        if (Ayarlar.acik("lapis", false)) koy(m, 0xFF3060FF, Blocks.LAPIS_ORE, Blocks.DEEPSLATE_LAPIS_ORE);
        if (Ayarlar.acik("kalinti", true)) koy(m, 0xFFFF00FF, Blocks.ANCIENT_DEBRIS);
        for (String ad : Ayarlar.yaziOku("ozel").split(",")) {
            Identifier id = ad.isEmpty() ? null : Identifier.tryParse(ad);
            if (id != null) BuiltInRegistries.BLOCK.getOptional(id).ifPresent(b -> koy(m, 0xFFFFFFFF, b));
        }
        m.remove(Blocks.AIR);
        return m;
    }

    private void koy(Map<Block, Integer> m, int renk, Block... bloklar) {
        for (Block b : bloklar) m.put(b, renk);
    }

    // Icinde aranan blok olmayan 16x16x16 parcalar atlanir, bu yuzden hizlidir.
    private void cevherTara(Minecraft mc) {
        Map<Block, Integer> aranan = arananBloklar();
        if (aranan.isEmpty()) return;
        BlockPos ben = mc.player.blockPosition();
        int m = Ayarlar.sayi("mesafe", 24);
        for (int cx = (ben.getX() - m) >> 4; cx <= (ben.getX() + m) >> 4; cx++) {
            for (int cz = (ben.getZ() - m) >> 4; cz <= (ben.getZ() + m) >> 4; cz++) {
                if (!(mc.level.getChunkSource().getChunk(cx, cz, ChunkStatus.FULL, false) instanceof LevelChunk chunk)) {
                    continue;
                }
                LevelChunkSection[] parcalar = chunk.getSections();
                for (int i = 0; i < parcalar.length; i++) {
                    int tabanY = (mc.level.getMinSectionY() + i) << 4;
                    if (tabanY + 15 < ben.getY() - m || tabanY > ben.getY() + m) continue;
                    LevelChunkSection p = parcalar[i];
                    if (p.hasOnlyAir() || !p.maybeHas(s -> aranan.containsKey(s.getBlock()))) continue;
                    for (int x = 0; x < 16; x++) {
                        for (int y = 0; y < 16; y++) {
                            for (int z = 0; z < 16; z++) {
                                BlockState s = p.getBlockState(x, y, z);
                                Integer renk = aranan.get(s.getBlock());
                                if (renk != null) {
                                    cevherler.add(new Bulunan(
                                            new BlockPos((cx << 4) + x, tabanY + y, (cz << 4) + z), renk));
                                }
                            }
                        }
                    }
                }
            }
        }
        if (cevherler.size() > EN_FAZLA) {
            cevherler.sort(Comparator.comparingDouble(b -> b.pos().distSqr(ben)));
            cevherler.subList(EN_FAZLA, cevherler.size()).clear();
        }
    }
}
