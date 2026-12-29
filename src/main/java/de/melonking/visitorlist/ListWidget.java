package de.melonking.visitorlist;

import com.mojang.blaze3d.platform.InputConstants;

import de.melonking.visitorlist.compat.CompatWidget;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** The list inside of open screens, where it can be clicked. */
public final class ListWidget extends CompatWidget {
	private final Screen screen;

	public ListWidget(Screen screen) {
		super(Component.literal("Visitor List"));
		this.screen = screen;
	}

	@Override
	protected void draw(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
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
		if (event.button() != InputConstants.MOUSE_BUTTON_LEFT || !isMouseOver(event.x(), event.y())) return false;
		playDownSound(Minecraft.getInstance().getSoundManager());
		ListView.click(screen, event.x(), event.y());
		return true;
	}

	/** Keeps the keyboard focus on the sign or search field after a click on the list. */
	@Override
	public boolean shouldTakeFocusAfterInteraction() {
		return false;
	}

	@Override
	protected void updateWidgetNarration(NarrationElementOutput output) {}
}
