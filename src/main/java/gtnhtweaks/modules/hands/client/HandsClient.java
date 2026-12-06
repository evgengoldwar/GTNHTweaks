package gtnhtweaks.modules.hands.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.KeyBinding;

import org.lwjgl.input.Keyboard;

import cpw.mods.fml.client.registry.ClientRegistry;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/** Follows the player every tick for {@link HandAnimator} and watches the key that looks at the held item. */
public final class HandsClient {

    private final KeyBinding inspectKey = new KeyBinding(
        "key.gtnhtweaks.inspect",
        Keyboard.KEY_I,
        "key.categories.gtnhtweaks");

    private HandsClient() {}

    public static void register() {
        HandsClient client = new HandsClient();
        ClientRegistry.registerKeyBinding(client.inspectKey);
        FMLCommonHandler.instance()
            .bus()
            .register(client);
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        while (inspectKey.isPressed()) {
            if (Minecraft.getMinecraft().currentScreen == null) HandAnimator.INSTANCE.inspect();
        }
        HandAnimator.INSTANCE.tick();
    }
}
