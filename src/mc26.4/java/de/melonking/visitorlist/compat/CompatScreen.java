package de.melonking.visitorlist.compat;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Version for Minecraft 26.4. */
public abstract class CompatScreen extends Screen {
	protected CompatScreen(Component title) {
		super(title);
	}

	/** Drawn below the buttons. */
	protected abstract void draw(GuiGraphicsExtractor graphics, int mouseX, int mouseY);

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		draw(graphics, graphics.mouseX(), graphics.mouseY());
		super.extractRenderState(graphics);
	}
}
