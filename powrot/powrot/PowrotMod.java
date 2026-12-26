package autofarma.powrot;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.glfw.GLFW;

public class PowrotMod implements ClientModInitializer {
    private Vec3d point;
    private boolean running;
    private int time;

    @Override
    public void onInitializeClient() {
        KeyBinding set = KeyBindingHelper.registerKeyBinding(
                new KeyBinding("key.autofarma.point_set", GLFW.GLFW_KEY_B, "category.autofarma"));
        KeyBinding go = KeyBindingHelper.registerKeyBinding(
                new KeyBinding("key.autofarma.point_go", GLFW.GLFW_KEY_V, "category.autofarma"));

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (mc.player == null) return;
            while (set.wasPressed()) {
                point = mc.player.getPos();
                say(mc, "zapisano punkt powrotu");
            }
            while (go.wasPressed()) {
                if (point == null) say(mc, "najpierw ustaw punkt (B)");
                else {
                    running = !running;
                    time = 0;
                    release(mc);
                    say(mc, running ? "wracam" : "przerwane");
                }
            }
            if (running && mc.currentScreen == null) walk(mc);
        });
    }

    private void walk(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        double dx = point.x - p.getX(), dz = point.z - p.getZ();
        if (dx * dx + dz * dz <= 0.6 || ++time > 20 * 45) {
            running = false;
            release(mc);
            say(mc, dx * dx + dz * dz <= 0.6 ? "jestem na punkcie" : "nie moge dojsc");
            return;
        }
        float yaw = (float) Math.toDegrees(Math.atan2(dz, dx)) - 90f;
        float diff = MathHelper.wrapDegrees(yaw - p.getYaw());
        p.setYaw(p.getYaw() + MathHelper.clamp(diff * 0.5f, -30f, 30f));
        mc.options.forwardKey.setPressed(Math.abs(diff) < 35);
        mc.options.jumpKey.setPressed(p.horizontalCollision || p.isTouchingWater());
    }

    private static void release(MinecraftClient mc) {
        mc.options.forwardKey.setPressed(false);
        mc.options.jumpKey.setPressed(false);
    }

    private static void say(MinecraftClient mc, String text) {
        mc.player.sendMessage(Text.literal("Autofarma: " + text), false);
    }
}
