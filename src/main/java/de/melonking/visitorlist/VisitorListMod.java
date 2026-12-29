package de.melonking.visitorlist;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.AbstractSignEditScreen;
import net.minecraft.resources.Identifier;

public final class VisitorListMod implements ClientModInitializer {
	public static final Logger LOGGER = LoggerFactory.getLogger("Visitor List");
	private static final int UPDATE_TICKS = 5;
	private static final int SAVE_TICKS = 20 * 60;

	private int ticks;
	private boolean openSettings;

	@Override
	public void onInitializeClient() {
		Config.load();

		ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) ->
				dispatcher.register(ClientCommands.literal("visitorlist").executes(context -> {
					// The chat screen closes after the command, so the settings open one tick later.
					openSettings = true;
					return 1;
				})));

		ClientTickEvents.END_CLIENT_TICK.register(this::tick);
		ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> GameState.onWorldJoin());
		ClientLifecycleEvents.CLIENT_STOPPING.register(client -> Config.saveIfDirty());
		ClientReceiveMessageEvents.ALLOW_GAME.register((message, overlay) -> {
			if (!overlay) Sacks.onChat(message);
			return true;
		});

		ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
			if (!(screen instanceof AbstractContainerScreen<?>) && !(screen instanceof AbstractSignEditScreen)) return;
			Screens.getWidgets(screen).add(new ListWidget(screen));
		});

		HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, Identifier.fromNamespaceAndPath("visitorlist", "list"), (graphics, delta) -> {
			Minecraft client = Minecraft.getInstance();
			Screen screen = client.gui.screen();
			if (screen != null && !(screen instanceof ChatScreen)) return;
			if (ListView.visible(client, screen)) ListView.draw(graphics, -1, -1);
		});
	}

	private Screen lastScreen;

	private void tick(Minecraft client) {
		if (openSettings) {
			openSettings = false;
			client.gui.setScreen(new SettingsScreen());
		}
		Screen screen = client.gui.screen();
		if (screen != lastScreen) {
			lastScreen = screen;
			MenuReader.onScreenOpen();
		}
		ticks++;
		if (ticks % SAVE_TICKS == 0) Config.saveIfDirty();
		if (client.player == null || ticks % UPDATE_TICKS != 0) return;
		GameState.update(client);
		if (screen instanceof AbstractContainerScreen<?> container) MenuReader.tick(container);
		ListView.rebuild();
	}
}
