package autofarma;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

class Menu extends Screen {
    private static final int W = 220, H = 90;
    private static final int ACCENT = 0xFF4ADE80;
    private final Autofarma mod;

    Menu(Autofarma mod) {
        super(Text.literal("Autofarma"));
        this.mod = mod;
    }

    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        super.render(c, mx, my, delta);
        int l = (width - W) / 2, t = (height - H) / 2;
        c.fill(l, t, l + W, t + H, 0xF2101215);
        c.fill(l, t, l + W, t + 3, ACCENT);
        c.drawTextWithShadow(textRenderer, "Autofarma", l + 12, t + 14, ACCENT);
        c.fill(l + 10, t + 40, l + W - 10, t + 68, 0xFF1F2329);
        c.drawTextWithShadow(textRenderer, "Auto sprint", l + 18, t + 50, 0xFFFFFFFF);
        c.fill(l + W - 40, t + 49, l + W - 18, t + 59, mod.autoSprint ? ACCENT : 0xFF3A404A);
        int knob = l + W - (mod.autoSprint ? 26 : 38);
        c.fill(knob, t + 51, knob + 6, t + 57, 0xFFFFFFFF);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int l = (width - W) / 2, t = (height - H) / 2;
        if (button == 0 && mx >= l + 10 && mx < l + W - 10 && my >= t + 40 && my < t + 68) {
            mod.autoSprint = !mod.autoSprint;
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean shouldPause() { return false; }
}
