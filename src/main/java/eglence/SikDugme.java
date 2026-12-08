package eglence;

import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

// Duz tasarimli dugme. "durum" verilirse sagda acma/kapama anahtari cizilir.
public class SikDugme extends AbstractWidget {
    private final Supplier<String> yazi;
    private final BooleanSupplier durum;
    private final Runnable tiklayinca;

    public SikDugme(int x, int y, int w, int h, Supplier<String> yazi, BooleanSupplier durum, Runnable tiklayinca) {
        super(x, y, w, h, Component.literal(yazi.get()));
        this.yazi = yazi;
        this.durum = durum;
        this.tiklayinca = tiklayinca;
    }

    @Override
    protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float delta) {
        int x = getX();
        int y = getY();
        boolean acik = durum != null && durum.getAsBoolean();
        g.fill(x, y, x + width, y + height, isHovered() ? 0xFF2A3350 : 0xFF1A2033);
        g.fill(x, y, x + 2, y + height, acik ? 0xFF00E5FF : 0xFF3A4262);
        g.drawString(Minecraft.getInstance().font, yazi.get(), x + 7, y + (height - 8) / 2, 0xFFFFFFFF);
        if (durum == null) return;
        int sx = x + width - 25;
        int sy = y + (height - 10) / 2;
        g.fill(sx, sy, sx + 20, sy + 10, acik ? 0xFF00B894 : 0xFF555B70);
        int top = acik ? sx + 11 : sx + 1;
        g.fill(top, sy + 1, top + 8, sy + 9, 0xFFFFFFFF);
    }

    @Override
    public void onClick(MouseButtonEvent olay, boolean cift) {
        tiklayinca.run();
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput cikti) {
        defaultButtonNarrationText(cikti);
    }
}
