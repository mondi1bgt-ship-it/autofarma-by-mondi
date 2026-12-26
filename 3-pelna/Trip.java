package autofarma;

import net.minecraft.block.entity.EnderChestBlockEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;


// wyprawa: ender chest -> punkt powrotu
class Trip {
    enum Step { NONE, EC, BACK }

    private final Autofarma mod;
    Step step = Step.NONE;
    private BlockPos ec;
    private Vec3d ecStand, point;
    private int time, wait, slot, cooldown, idle;

    Trip(Autofarma mod) { this.mod = mod; }

    void setEnderChest(MinecraftClient mc) {
        if (mc.crosshairTarget instanceof BlockHitResult hit
                && mc.world.getBlockEntity(hit.getBlockPos()) instanceof EnderChestBlockEntity) {
            ec = hit.getBlockPos();
            ecStand = mc.player.getPos();
            mod.say(mc, "zapisano ender chest");
        } else mod.say(mc, "popatrz na ender chest i nacisnij J");
    }

    void setPoint(MinecraftClient mc) {
        point = mc.player.getPos();
        mod.say(mc, "zapisano punkt powrotu");
    }

    // L albo 64 skarpety
    void start(MinecraftClient mc) {
        if (ec != null) go(Step.EC);
        else mod.say(mc, "najpierw ustaw ender chest (J)");
    }

    void cancel() { step = Step.NONE; idle = 0; }

    private void go(Step next) {
        step = next;
        time = wait = 0;
        slot = -1;
    }

    // wolane w kazdym ticku bez otwartego okna; true = wyprawa w toku
    boolean tick(MinecraftClient mc, boolean busy) {
        ClientPlayerEntity p = mc.player;
        if (cooldown > 0) cooldown--;
        if (step == Step.NONE) {
            idle = busy ? 0 : idle + 1;
            if (cooldown == 0 && ec != null && socks(p) >= 64) {
                cooldown = 20 * 60;
                start(mc);
            } else if (idle > 60 && point != null && p.getPos().squaredDistanceTo(point) > 9) {
                go(Step.BACK);
            }
            return step != Step.NONE;
        }

        Vec3d stand = step == Step.EC ? ecStand : point;
        double dx = stand.x - p.getX(), dz = stand.z - p.getZ();
        if (dx * dx + dz * dz > 1.5) {
            mod.status(mc, step == Step.EC ? "ide do ender chesta" : "wracam na punkt");
            float diff = mod.look(p, new Vec3d(stand.x, p.getEyeY(), stand.z));
            mc.options.forwardKey.setPressed(Math.abs(diff) < 40);
            mc.options.jumpKey.setPressed(p.horizontalCollision || p.isTouchingWater());
            if (++time > 20 * 60) fail(mc, "nie moge dojsc");
            return true;
        }
        mc.options.forwardKey.setPressed(false);
        mc.options.jumpKey.setPressed(false);

        if (step == Step.BACK) {
            cancel();
        } else {
            Vec3d center = Vec3d.ofCenter(ec);
            float diff = mod.look(p, center);
            if (Math.abs(diff) < 10 && time % 20 == 10) {
                mc.interactionManager.interactBlock(p, Hand.MAIN_HAND,
                        new BlockHitResult(center, Direction.UP, ec, false));
            }
            if (++time > 120) fail(mc, "ender chest sie nie otwiera");
        }
        return true;
    }

    // otwarte okno sklepu albo ender chesta
    boolean screenTick(MinecraftClient mc) {
        if (step != Step.EC || !(mc.currentScreen instanceof HandledScreen<?> screen)
                || !(screen.getScreenHandler() instanceof GenericContainerScreenHandler handler)) return false;
        time = 0;
        if (wait-- > 0) return true;
        wait = 10;
        store(mc, handler);
        return true;
    }

    private void store(MinecraftClient mc, GenericContainerScreenHandler handler) {
        if (slot < 0) slot = handler.getRows() * 9;
        while (slot < handler.slots.size()) {
            int i = slot++;
            ItemStack stack = handler.getSlot(i).getStack();
            if (stack.isEmpty()) continue;
            // jedzenie, bron, narzedzia i zbroja zostaja
            if (stack.get(DataComponentTypes.FOOD) != null || stack.isDamageable()) continue;
            mc.interactionManager.clickSlot(handler.syncId, i, 0, SlotActionType.QUICK_MOVE, mc.player);
            return;
        }
        mc.player.closeHandledScreen();
        go(back());
    }

    private Step back() { return point != null ? Step.BACK : Step.NONE; }

    private void fail(MinecraftClient mc, String why) {
        mod.say(mc, why + ", sprobuje pozniej");
        cooldown = 20 * 300;
        mc.options.forwardKey.setPressed(false);
        mc.options.jumpKey.setPressed(false);
        if (step == Step.BACK) cancel();
        else go(back());
    }

    private static int socks(ClientPlayerEntity p) {
        int n = 0;
        for (int i = 0; i < 36; i++) {
            ItemStack s = p.getInventory().getStack(i);
            if (s.getName().getString().toLowerCase().contains("skarpe")) n += s.getCount();
        }
        return n;
    }
}
