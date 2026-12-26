package autofarma;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

import java.util.List;

class Menu extends Screen {
    private static final int W = 380, H = 200, SIDE = 100, CARD_W = 268, CARD_H = 34;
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
    private int cardX(int i) { return left() + SIDE + 6; }
    private int cardY(int i) { return top() + 40 + i * (CARD_H + 6); }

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
        box(c, l - 1, t - 1, W + 2, H + 2, 0x884ADE80);   // zielona ramka
        box(c, l, t, W, H, BG);
        box(c, l + 4, t + 4, SIDE - 6, H - 8, PANEL);
        c.fillGradient(l + SIDE + 4, t + 4, l + W - 4, t + 32, 0x664ADE80, 0x004ADE80);
        c.drawTextWithShadow(textRenderer, "AUTOFARMA", l + 18, t + 13, ACCENT);
        c.drawTextWithShadow(textRenderer, TABS[tab], l + SIDE + 14, t + 13, WHITE);

        for (int i = 0; i < TABS.length; i++) {
            int y = t + 36 + i * 24;
            boolean hover = inside(mx, my, l + 8, y, SIDE - 14, 20);
            if (i == tab || hover) box(c, l + 8, y, SIDE - 14, 20, i == tab ? HOVER : CARD);
            if (i == tab) c.fill(l + 8, y + 4, l + 11, y + 16, ACCENT);
            c.drawTextWithShadow(textRenderer, TABS[i], l + 17, y + 6, i == tab ? WHITE : GRAY);
        }

        List<Card> cards = cards();
        for (int i = 0; i < cards.size(); i++) {
            Card card = cards.get(i);
            int x = cardX(i), y = cardY(i);
            box(c, x, y, CARD_W, CARD_H, inside(mx, my, x, y, CARD_W, CARD_H) ? HOVER : CARD);
            c.drawTextWithShadow(textRenderer, card.name(), x + 10, y + 7, WHITE);
            c.drawTextWithShadow(textRenderer, describe(card.name()), x + 10, y + 20, GRAY);
            if (card.on() != null) {
                box(c, x + CARD_W - 36, y + 11, 26, 12, card.on() ? ACCENT : 0xFF3A404A);
                box(c, x + CARD_W - (card.on() ? 20 : 34), y + 13, 8, 8, WHITE);
            } else {
                c.drawTextWithShadow(textRenderer, ">", x + CARD_W - 18, y + 13, ACCENT);
            }
        }

        c.fill(l + SIDE + 8, t + H - 24, l + W - 8, t + H - 23, 0xFF2A2F37);
        c.fill(l + SIDE + 10, t + H - 15, l + SIDE + 16, t + H - 9, mod.bot ? ACCENT : 0xFFF87171);
        c.drawTextWithShadow(textRenderer, mod.bot ? "Bot działa" : "Bot wyłączony",
                l + SIDE + 22, t + H - 16, GRAY);
    }

    private static String describe(String name) {
        return switch (name) {
            case "Bot" -> "Klawisz K";
            case "Zbieranie dropu" -> "Podnosi przedmioty z ziemi";
            case "Auto sprint" -> "Biega, gdy idziesz do przodu";
            case "Auto jedzenie" -> "Je z paska, gdy jesteś głodny";
            case "Odłóż teraz" -> "Ender chest: J, ten przycisk: L";
            case "Ustaw punkt" -> "Zapisuje miejsce, w którym stoisz (B)";
            default -> "";
        };
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button != 0) return false;
        for (int i = 0; i < TABS.length; i++) {
            if (inside(mx, my, left() + 8, top() + 36 + i * 24, SIDE - 14, 20)) {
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
