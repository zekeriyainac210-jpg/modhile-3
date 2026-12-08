package eglence;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

// Otomatik totem ve scaffold
public final class Yardimcilar {
    private static int totemBekle;

    private Yardimcilar() {}

    public static void tick(Minecraft mc) {
        if (mc.gameMode == null || mc.screen != null || mc.player.isSpectator()) return;
        if (Ayarlar.acik("totem", false)) totem(mc);
        if (Freecam.acik) return;
        if (Ayarlar.acik("scaffold", false)) scaffold(mc);
        if (Ayarlar.acik("hizlikoy", false)) hizliKoy(mc);
    }

    private static void totem(Minecraft mc) {
        if (totemBekle > 0) {
            totemBekle--;
            return;
        }
        var player = mc.player;
        if (player.containerMenu != player.inventoryMenu) return;
        if (player.getOffhandItem().is(Items.TOTEM_OF_UNDYING)) return;
        Inventory envanter = player.getInventory();
        for (int i = 0; i < 36; i++) {
            if (!envanter.getItem(i).is(Items.TOTEM_OF_UNDYING)) continue;
            int yuva = i < 9 ? 36 + i : i;
            // 40 = sol el
            mc.gameMode.handleInventoryMouseClick(player.inventoryMenu.containerId, yuva, 40, ClickType.SWAP, player);
            totemBekle = 5;
            return;
        }
    }

    // Sag tik basili tutulunca her tikte blok koyar (normalde 4 tikte bir)
    private static void hizliKoy(Minecraft mc) {
        if (!mc.options.keyUse.isDown() || !(mc.player.getMainHandItem().getItem() instanceof BlockItem)) return;
        if (!(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) return;
        mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, hit);
        mc.player.swing(InteractionHand.MAIN_HAND);
    }

    private static void scaffold(Minecraft mc) {
        var player = mc.player;
        BlockPos hedef = BlockPos.containing(player.getX(), player.getY() - 0.5, player.getZ());
        if (!mc.level.getBlockState(hedef).canBeReplaced()) return;

        Inventory envanter = player.getInventory();
        int eski = envanter.getSelectedSlot();
        int yuva = uygunMu(mc, envanter.getItem(eski), hedef) ? eski : -1;
        for (int i = 0; yuva < 0 && i < 9; i++) {
            if (uygunMu(mc, envanter.getItem(i), hedef)) yuva = i;
        }
        if (yuva < 0) return;

        for (Direction yon : Direction.values()) {
            BlockPos komsu = hedef.relative(yon);
            if (mc.level.getBlockState(komsu).canBeReplaced()) continue;
            Direction yuz = yon.getOpposite();
            Vec3 nokta = Vec3.atCenterOf(komsu)
                    .add(yuz.getStepX() * 0.5, yuz.getStepY() * 0.5, yuz.getStepZ() * 0.5);
            envanter.setSelectedSlot(yuva);
            mc.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, new BlockHitResult(nokta, yuz, komsu, false));
            player.swing(InteractionHand.MAIN_HAND);
            envanter.setSelectedSlot(eski);
            return;
        }
    }

    // Sadece tam ve dusmeyen bloklar (kum, cakil olmaz)
    private static boolean uygunMu(Minecraft mc, ItemStack yigin, BlockPos pos) {
        if (!(yigin.getItem() instanceof BlockItem bi) || bi.getBlock() instanceof FallingBlock) return false;
        return bi.getBlock().defaultBlockState().isCollisionShapeFullBlock(mc.level, pos);
    }
}
