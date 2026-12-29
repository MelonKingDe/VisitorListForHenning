package de.melonking.visitorlist;

import java.util.Locale;
import java.util.function.BooleanSupplier;

import com.mojang.blaze3d.platform.InputConstants;

import de.melonking.visitorlist.compat.CompatScreen;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Toggles, plus dragging and scaling the list. Opened with /visitorlist. */
public final class SettingsScreen extends CompatScreen {
	private static final int MIN_WIDTH = 120;
	private static final int MIN_HEIGHT = 40;

	private boolean dragging;
	private int row;

	public SettingsScreen() {
		super(Component.literal("Visitor List"));
	}

	@Override
	protected void init() {
		row = 0;
		Config config = Config.get();
		toggle("Enabled", () -> config.enabled, () -> config.enabled = !config.enabled);
		toggle("Crop from Tab List", () -> config.showTabItem, () -> config.showTabItem = !config.showTabItem);
		toggle("Show Price", () -> config.showPrice, () -> config.showPrice = !config.showPrice);
		toggle("Show Sack Count", () -> config.showSackCount, () -> config.showSackCount = !config.showSackCount);
		toggle("Only when Close", () -> config.onlyWhenClose, () -> config.onlyWhenClose = !config.onlyWhenClose);
		toggle("Bazaar Alley", () -> config.inBazaarAlley, () -> config.inBazaarAlley = !config.inBazaarAlley);
		toggle("Farming Areas", () -> config.inFarmingAreas, () -> config.inFarmingAreas = !config.inFarmingAreas);
		addRenderableWidget(Button.builder(Component.literal("Done"), button -> onClose())
				.bounds(width / 2 - 80, 40 + row * 22 + 6, 160, 20).build());
	}

	private void toggle(String name, BooleanSupplier value, Runnable change) {
		addRenderableWidget(Button.builder(label(name, value), button -> {
			change.run();
			button.setMessage(label(name, value));
			Config.markDirty();
			ListView.rebuild();
		}).bounds(width / 2 - 80, 40 + row++ * 22, 160, 20).build());
	}

	private static Component label(String name, BooleanSupplier value) {
		return Component.literal(name + ": " + (value.getAsBoolean() ? "§aON" : "§cOFF"));
	}

	private int boxWidth() {
		return Math.max(MIN_WIDTH, ListView.width() + 4);
	}

	private int boxHeight() {
		return Math.max(MIN_HEIGHT, ListView.height() + 4);
	}

	private boolean overBox(double x, double y) {
		Config config = Config.get();
		return x >= config.x - 2 && x <= config.x - 2 + boxWidth() && y >= config.y - 2 && y <= config.y - 2 + boxHeight();
	}

	@Override
	protected void draw(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
		Config config = Config.get();
		int left = config.x - 2;
		int top = config.y - 2;
		graphics.fill(left, top, left + boxWidth(), top + boxHeight(), overBox(mouseX, mouseY) ? 0x80404040 : 0x60202020);
		ListView.draw(graphics, -1, -1);
		graphics.centeredText(font, title, width / 2, 14, 0xFFFFFFFF);
		graphics.centeredText(font, Component.literal(String.format(Locale.ROOT,
				"§7Drag the box to move the list, scroll over it to resize (%.1fx)", config.scale)), width / 2, 26, 0xFFFFFFFF);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
		if (super.mouseClicked(event, doubled)) return true;
		dragging = event.button() == InputConstants.MOUSE_BUTTON_LEFT && overBox(event.x(), event.y());
		return dragging;
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
		if (!dragging) return super.mouseDragged(event, dragX, dragY);
		moveX += dragX;
		moveY += dragY;
		int stepX = (int) moveX;
		int stepY = (int) moveY;
		moveX -= stepX;
		moveY -= stepY;
		Config config = Config.get();
		config.x = Math.clamp(config.x + stepX, 0, Math.max(0, width - 20));
		config.y = Math.clamp(config.y + stepY, 0, Math.max(0, height - 20));
		Config.markDirty();
		return true;
	}

	/** Drag distances can be smaller than one pixel, so the rest is kept. */
	private double moveX;
	private double moveY;

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		dragging = false;
		return super.mouseReleased(event);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		if (!overBox(mouseX, mouseY)) return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
		Config config = Config.get();
		config.scale = Math.clamp(Math.round((config.scale + Math.signum(scrollY) * 0.1) * 10) / 10f, 0.5f, 3f);
		Config.markDirty();
		return true;
	}

	@Override
	public void onClose() {
		Config.saveIfDirty();
		super.onClose();
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
