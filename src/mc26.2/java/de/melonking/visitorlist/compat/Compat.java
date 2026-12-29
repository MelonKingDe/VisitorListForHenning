package de.melonking.visitorlist.compat;

import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

import de.melonking.visitorlist.mixin.SignWriteAccessor;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;

/** Version for Minecraft 26.2 and 26.3. */
public final class Compat {
	private Compat() {}

	/** Calls the visitor for every differently styled part of the text. */
	public static void visit(Component component, BiConsumer<Style, String> visitor) {
		component.visit((style, text) -> {
			visitor.accept(style, text);
			return Optional.empty();
		}, Style.EMPTY);
	}

	public static void registerHud(Identifier id, Consumer<GuiGraphicsExtractor> renderer) {
		HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, id, (graphics, delta) -> renderer.accept(graphics));
	}

	/** Writes into the first line of an open sign. */
	public static void writeSign(Screen screen, String text) {
		SignWriteAccessor sign = (SignWriteAccessor) screen;
		int oldLine = sign.visitorlist$getLine();
		sign.visitorlist$setLine(0);
		sign.visitorlist$setMessage(text);
		sign.visitorlist$setLine(oldLine);
	}
}
