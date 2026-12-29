package de.melonking.visitorlist.compat;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.network.chat.Component;

/** Version for Minecraft 26.2 and 26.3. */
public abstract class CompatWidget extends AbstractWidget {
	protected CompatWidget(Component message) {
		super(0, 0, 0, 0, message);
	}

	protected abstract void draw(GuiGraphicsExtractor graphics, int mouseX, int mouseY);

	@Override
	protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
		draw(graphics, mouseX, mouseY);
	}
}
