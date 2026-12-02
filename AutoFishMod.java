package com.example.autofish;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.projectile.FishingBobberEntity;
import net.minecraft.item.Items;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import org.lwjgl.glfw.GLFW;

/**
 * Auto Fish: press G to turn on/off.
 * Hold a fishing rod in your main hand. The mod casts, waits for a bite,
 * reels in, and casts again.
 */
public class AutoFishMod implements ClientModInitializer {

    private static final double BITE_SPEED = -0.04; // bobber dips down when a fish bites
    private static final int MIN_TICKS_IN_WATER = 30; // ignore the splash right after the cast
    private static final int RECAST_DELAY = 15; // ticks between reel-in and next cast

    private static KeyBinding toggleKey;
    private boolean enabled = false;
    private int delay = 0;
    private int hookAge = 0;

    @Override
    public void onInitializeClient() {
        toggleKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.autofish.toggle",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_G,
                KeyBinding.Category.MISC));

        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
    }

    private void tick(MinecraftClient client) {
        if (client.player == null || client.interactionManager == null) return;

        while (toggleKey.wasPressed()) {
            enabled = !enabled;
            delay = 0;
            hookAge = 0;
            client.player.sendMessage(
                    Text.literal("Auto Fish: " + (enabled ? "ВКЛ" : "ВЫКЛ")), true);
        }

        if (!enabled) return;
        if (client.currentScreen != null) return;
        if (!client.player.getMainHandStack().isOf(Items.FISHING_ROD)) return;

        if (delay > 0) {
            delay--;
            return;
        }

        FishingBobberEntity hook = client.player.fishHook;

        if (hook == null) {
            // no bobber in the water: cast
            hookAge = 0;
            client.interactionManager.interactItem(client.player, Hand.MAIN_HAND);
            delay = 10;
            return;
        }

        hookAge++;
        if (hookAge > MIN_TICKS_IN_WATER
                && hook.isTouchingWater()
                && hook.getVelocity().y < BITE_SPEED) {
            // bite: reel in
            client.interactionManager.interactItem(client.player, Hand.MAIN_HAND);
            hookAge = 0;
            delay = RECAST_DELAY;
        }
    }
}
