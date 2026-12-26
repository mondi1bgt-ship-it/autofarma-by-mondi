package autofarma;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

import java.util.List;

class Menu extends Screen {
    private static final int W = 360, H = 180, SIDE = 90, CARD_W = 126, CARD_H = 26;
    private static final int ACCENT = 0xFF4ADE80, BG = 0xF2101215, PANEL = 0xFF181B1F,
            CARD = 0xFF1F2329, HOVER = 0xFF2A2F37, GRAY = 0xFF8B929C, WHITE = 0xFFFFFFFF;
    private static final String[] TABS = {"Walka", "Gracz", "Ender chest", "Powrót"};
    private static int tab = 0;
    private final Autofarma mod;

    // on == null oznacza zwykly przycisk bez przelacznika
    private record Card(String name, Boolean on, Runnable click) {}

    Menu(Autofarma mod) {
        super(Text.literal("Autofarma"));
        this.mod = mod;
    }

    private List<Card> cards() {
        return switch (tab) {
            case 0 -> List.of(
                    new Card("Bot", mod.bot, () -> mod.toggleBot(client)),
                    new Card("Zbieranie dropu", mod.collectDrops, () -> mod.collectDrops = !mod.collectDrops));
            case 1 -> List.of(
                    new Card("Auto sprint", mod.autoSprint, () -> mod.autoSprint = !mod.autoSprint),
                    new Card("Auto jedzenie", mod.autoEat, () -> mod.autoEat = !mod.autoEat));
            case 2 -> List.of(
                    new Card("Odłóż teraz", null, () -> {
                        mod.bot = true;
                        mod.trip.start(client);
                        close();
                    }));
            default -> List.of(
                    new Card("Ustaw punkt", null, () -> mod.trip.setPoint(client)));
        };
    }

    private int left() { return (width - W) / 2; }
    private int top() { return (height - H) / 2; }
    private int cardX(int i) { return left() + SIDE + 6 + (i % 2) * (CARD_W + 6); }
    private int cardY(int i) { return top() + 30 + (i / 2) * (CARD_H + 6); }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private static void box(DrawContext c, int x, int y, int w, int h, int color) {
        c.fill(x + 2, y, x + w - 2, y + h, color);
        c.fill(x, y + 2, x + 2, y + h - 2, color);
        c.fill(x + w - 2, y + 2, x + w, y + h - 2, color);
    }

    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        super.render(c, mx, my, delta);
        int l = left(), t = top();
        box(c, l, t, W, H, BG);
        box(c, l + 4, t + 4, SIDE - 6, H - 8, PANEL);
        c.drawTextWithShadow(textRenderer, "Autofarma", l + 14, t + 12, ACCENT);

        for (int i = 0; i < TABS.length; i++) {
            int y = t + 30 + i * 20;
            if (i == tab) box(c, l + 8, y, SIDE - 14, 17, HOVER);
            c.drawTextWithShadow(textRenderer, TABS[i], l + 14, y + 5, i == tab ? WHITE : GRAY);
        }
        c.drawTextWithShadow(textRenderer, TABS[tab], l + SIDE + 8, t + 12, WHITE);

        List<Card> cards = cards();
        for (int i = 0; i < cards.size(); i++) {
            Card card = cards.get(i);
            int x = cardX(i), y = cardY(i);
            box(c, x, y, CARD_W, CARD_H, inside(mx, my, x, y, CARD_W, CARD_H) ? HOVER : CARD);
            c.drawTextWithShadow(textRenderer, card.name(), x + 7, y + 9, Boolean.FALSE.equals(card.on()) ? GRAY : WHITE);
            if (card.on() != null) {
                box(c, x + CARD_W - 24, y + 8, 18, 10, card.on() ? ACCENT : 0xFF3A404A);
                box(c, x + CARD_W - (card.on() ? 14 : 22), y + 10, 6, 6, WHITE);
            }
        }

        if (tab == 2) c.drawTextWithShadow(textRenderer, "J: zapisz ender chest", l + SIDE + 8, t + 66, GRAY);
        c.drawTextWithShadow(textRenderer, "K: bot   L: odłóż   B: punkt", l + SIDE + 8, t + H - 16, GRAY);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button != 0) return false;
        for (int i = 0; i < TABS.length; i++) {
            if (inside(mx, my, left() + 8, top() + 30 + i * 20, SIDE - 14, 17)) {
                tab = i;
                return true;
            }
        }
        List<Card> cards = cards();
        for (int i = 0; i < cards.size(); i++) {
            if (inside(mx, my, cardX(i), cardY(i), CARD_W, CARD_H)) {
                cards.get(i).click().run();
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean shouldPause() { return false; }
}
