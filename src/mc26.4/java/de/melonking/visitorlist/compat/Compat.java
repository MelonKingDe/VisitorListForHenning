package de.melonking.visitorlist.compat;

import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

import de.melonking.visitorlist.mixin.SignWriteAccessor;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;

/** Version for Minecraft 26.4. */
public final class Compat {
	private Compat() {}

	/** Calls the visitor for every differently styled part of the text. */
	public static void visit(Component component, BiConsumer<Style, String> visitor) {
		component.visitWithoutResult((style, text) -> {
			visitor.accept(style, text);
			return Optional.empty();
		}, Style.EMPTY);
	}

	public static void registerHud(Identifier id, Consumer<GuiGraphicsExtractor> renderer) {
		HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, id, graphics -> renderer.accept(graphics));
	}

	/** Writes into the first line of an open sign. */
	public static void writeSign(Screen screen, String text) {
		for (GuiEventListener child : screen.children()) {
			// Every sign line is a text field here. Changing the first one also updates the sign.
			if (child instanceof EditBox field) {
				field.setValue(text);
				return;
			}
		}
		((SignWriteAccessor) screen).visitorlist$setMessage(0, text);
	}
}
