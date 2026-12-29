package de.melonking.visitorlist;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** The list inside of open screens, where it can be clicked. */
public final class ListWidget extends AbstractWidget {
	private final Screen screen;

	public ListWidget(Screen screen) {
		super(0, 0, 0, 0, Component.literal("Visitor List"));
		this.screen = screen;
	}

	@Override
	protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
		if (!ListView.visible(Minecraft.getInstance(), screen)) return;
		ListView.draw(graphics, mouseX, mouseY);
	}

	/** Only clickable text counts, so the list never blocks clicks on slots behind it. */
	@Override
	public boolean isMouseOver(double mouseX, double mouseY) {
		return ListView.visible(Minecraft.getInstance(), screen) && ListView.canClick(mouseX, mouseY);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
		if (event.button() != 0 || !isMouseOver(event.x(), event.y())) return false;
		playDownSound(Minecraft.getInstance().getSoundManager());
		ListView.click(screen, event.x(), event.y());
		return true;
	}

	@Override
	protected void updateWidgetNarration(NarrationElementOutput output) {}
}
