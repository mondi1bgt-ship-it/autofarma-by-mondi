package autofarma.ec;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.glfw.GLFW;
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

public class EnderChestMod implements ClientModInitializer {
    private BlockPos ec;
    private Vec3d stand;
    private boolean running;
    private int time, wait, slot;

    @Override
    public void onInitializeClient() {
        KeyBinding set = KeyBindingHelper.registerKeyBinding(
                new KeyBinding("key.autofarma.ec_set", GLFW.GLFW_KEY_J, "category.autofarma"));
        KeyBinding go = KeyBindingHelper.registerKeyBinding(
                new KeyBinding("key.autofarma.ec_go", GLFW.GLFW_KEY_L, "category.autofarma"));

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (mc.player == null || mc.world == null) return;
            while (set.wasPressed()) {
                if (mc.crosshairTarget instanceof BlockHitResult hit
                        && mc.world.getBlockEntity(hit.getBlockPos()) instanceof EnderChestBlockEntity) {
                    ec = hit.getBlockPos();
                    stand = mc.player.getPos();
                    say(mc, "zapisano ender chest");
                } else say(mc, "popatrz z bliska na ender chest");
            }
            while (go.wasPressed()) {
                if (ec == null) say(mc, "najpierw ustaw ender chest (J)");
                else {
                    running = !running;
                    time = wait = 0;
                    slot = -1;
                    release(mc);
                    say(mc, running ? "ide odlozyc" : "przerwane");
                }
            }
            if (screenTick(mc) || !running || mc.currentScreen != null) return;
            walkAndOpen(mc);
        });
    }

    private void walkAndOpen(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        if (++time > 20 * 45) {
            running = false;
            release(mc);
            say(mc, "nie udalo sie dojsc lub otworzyc");
            return;
        }
        Vec3d center = Vec3d.ofCenter(ec);
        if (p.getEyePos().distanceTo(center) > 3.5) {
            float diff = look(p, new Vec3d(stand.x, p.getEyeY(), stand.z));
            mc.options.forwardKey.setPressed(Math.abs(diff) < 35);
            mc.options.jumpKey.setPressed(p.horizontalCollision || p.isTouchingWater());
            return;
        }
        release(mc);
        float diff = look(p, center);
        if (Math.abs(diff) < 10 && wait++ % 20 == 5) {
            Vec3d out = p.getEyePos().subtract(center);
            mc.interactionManager.interactBlock(p, Hand.MAIN_HAND, new BlockHitResult(
                    center, Direction.getFacing(out.x, out.y, out.z), ec, false));
            p.swingHand(Hand.MAIN_HAND);
        }
    }

    private boolean screenTick(MinecraftClient mc) {
        if (!running || !(mc.currentScreen instanceof HandledScreen<?> screen)
                || !(screen.getScreenHandler() instanceof GenericContainerScreenHandler handler)) return false;
        if (slot < 0) {
            slot = handler.getRows() * 9;  // pierwszy slot gracza
            wait = 10;
        }
        if (wait-- > 0) return true;
        wait = 4;

        while (slot < handler.slots.size()) {
            int i = slot++;
            ItemStack stack = handler.getSlot(i).getStack();
            // jedzenie, miecz, narzedzia i zbroja zostaja
            if (stack.isEmpty() || stack.get(DataComponentTypes.FOOD) != null || stack.isDamageable()) continue;
            mc.interactionManager.clickSlot(handler.syncId, i, 0, SlotActionType.QUICK_MOVE, mc.player);
            return true;
        }
        mc.player.closeHandledScreen();
        say(mc, "odlozone");
        running = false;
        return true;
    }

    private static float look(ClientPlayerEntity p, Vec3d target) {
        Vec3d d = target.subtract(p.getEyePos());
        float yaw = (float) Math.toDegrees(Math.atan2(d.z, d.x)) - 90f;
        float pitch = (float) -Math.toDegrees(Math.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)));
        float diff = MathHelper.wrapDegrees(yaw - p.getYaw());
        p.setYaw(p.getYaw() + MathHelper.clamp(diff * 0.5f, -30f, 30f));
        p.setPitch(p.getPitch() + (pitch - p.getPitch()) * 0.4f);
        return diff;
    }

    private static void release(MinecraftClient mc) {
        mc.options.forwardKey.setPressed(false);
        mc.options.jumpKey.setPressed(false);
    }

    private static void say(MinecraftClient mc, String text) {
        mc.player.sendMessage(Text.literal("Autofarma: " + text), false);
    }
}
