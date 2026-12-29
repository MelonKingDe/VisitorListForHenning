package de.melonking.visitorlist;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;

import de.melonking.visitorlist.compat.Compat;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractSignEditScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Builds, draws and handles clicks on the list. Layout follows SkyHanni's visitor shopping list. */
public final class ListView {
	private static final int LINE_HEIGHT = 11;
	private static final int ICON_SPACE = 12;

	/** Text before an optional icon, text after it. Click is null for plain lines. */
	private record Line(Component before, ItemStack icon, Component after, Consumer<Screen> click) {
		static Line text(Component text) {
			return new Line(text, ItemStack.EMPTY, Component.empty(), null);
		}

		int clickStart(Font font) {
			return font.width(before) + (icon.isEmpty() ? 0 : ICON_SPACE);
		}

		int width(Font font) {
			return clickStart(font) + font.width(after);
		}
	}

	private static List<Line> lines = List.of();

	private ListView() {}

	public static void rebuild() {
		List<Line> out = new ArrayList<>();
		if (Config.get().enabled) {
			addShoppingList(out);
			addVisitors(out, true);
			addVisitors(out, false);
			if (GameState.widgetMissing()) {
				if (!out.isEmpty()) out.add(Line.text(Component.empty()));
				out.add(Line.text(literal("§cVisitors are missing in the tab list!")));
				out.add(Line.text(literal("§7Turn on the Visitors widget in §e/widget§7.")));
			}
		}
		lines = out;
	}

	private static void addShoppingList(List<Line> out) {
		Map<String, Integer> items = Visitors.shoppingList();
		if (items.isEmpty()) return;
		Config config = Config.get();
		if (config.showPrice) Prices.updateIfNeeded();

		double total = 0;
		List<Line> itemLines = new ArrayList<>();
		for (Map.Entry<String, Integer> entry : items.entrySet()) {
			String item = entry.getKey();
			int amount = entry.getValue();
			StringBuilder text = new StringBuilder("§f" + item + " §ex" + number(amount));
			Double price = config.showPrice ? Prices.get(item) : null;
			if (price != null) {
				total += price * amount;
				text.append(" §7(§6").append(Parsers.shortNumber(price * amount)).append("§7)");
			}
			Integer stored = config.showSackCount ? Sacks.get(item) : null;
			if (stored != null) {
				text.append(" §7(").append(stored >= amount ? "§a" : "§e").append("x").append(number(stored)).append(" §7in sacks)");
			}
			itemLines.add(new Line(literal(" §7- "), Icons.get(item), literal(text.toString()), screen -> clickItem(screen, item, amount)));
		}
		out.add(Line.text(literal(total > 0
				? "§7Visitor Shopping List: §7(§6" + Parsers.shortNumber(total) + "§7)"
				: "§7Visitor Shopping List:")));
		out.addAll(itemLines);
	}

	private static void addVisitors(List<Line> out, boolean isNew) {
		List<Visitor> visitors = Visitors.all().stream()
				.filter(visitor -> visitor.status != Visitor.Status.DONE && visitor.required.isEmpty() == isNew)
				.toList();
		if (visitors.isEmpty()) return;
		if (!out.isEmpty()) out.add(Line.text(Component.empty()));
		out.add(Line.text(literal("§e" + visitors.size() + " §7" + (isNew ? "New " : "") + "Visitor" + (visitors.size() == 1 ? "" : "s") + ":")));
		for (Visitor visitor : visitors) {
			if (isNew) addNewVisitor(out, visitor);
			else addOpenedVisitor(out, visitor);
		}
	}

	private static void addNewVisitor(List<Line> out, Visitor visitor) {
		Component name = literal(" §7- ").copy().append(colored(visitor));
		if (!Config.get().showTabItem) {
			out.add(Line.text(name));
			return;
		}
		if (visitor.tabItem == null) {
			out.add(Line.text(name.copy().append(literal(" §7(§f?§7)"))));
			return;
		}
		out.add(new Line(name.copy().append(" "), Icons.get(visitor.tabItem), literal("§f" + visitor.tabItem), null));
	}

	private static void addOpenedVisitor(List<Line> out, Visitor visitor) {
		boolean ignored = Config.get().ignoredVisitors.contains(visitor.name);
		Component name = ignored ? literal("§7§m" + visitor.name) : colored(visitor);
		out.add(new Line(literal(" §7- "), ItemStack.EMPTY, name, screen -> {
			if (!Config.get().ignoredVisitors.remove(visitor.name)) Config.get().ignoredVisitors.add(visitor.name);
			Config.markDirty();
			rebuild();
		}));
	}

	/** Same as SkyHanni: writes the amount into an open sign, otherwise opens the bazaar and copies the amount. */
	private static void clickItem(Screen screen, String item, int amount) {
		if (screen instanceof AbstractSignEditScreen) {
			Compat.writeSign(screen, String.valueOf(amount));
			return;
		}
		Minecraft client = Minecraft.getInstance();
		if (client.player == null) return;
		client.keyboardHandler.setClipboard(String.valueOf(amount));
		client.player.connection.sendCommand("bz " + item);
	}

	public static boolean visible(Minecraft client, Screen screen) {
		if (!Config.get().enabled || lines.isEmpty() || client.player == null) return false;
		if (MenuReader.inVisitorMenu()) return true;
		if (!GameState.locationAllowed(client)) return false;
		return screen == null || screen instanceof ChatScreen || screen instanceof InventoryScreen
				|| MenuReader.inBazaar() || MenuReader.isAmountSign(screen);
	}

	public static int width() {
		Font font = Minecraft.getInstance().font;
		int width = 0;
		for (Line line : lines) width = Math.max(width, line.width(font));
		return Math.round(width * Config.get().scale);
	}

	public static int height() {
		return Math.round(lines.size() * LINE_HEIGHT * Config.get().scale);
	}

	/** Mouse coordinates are only used to underline what can be clicked. */
	public static void draw(GuiGraphicsExtractor graphics, double mouseX, double mouseY) {
		Font font = Minecraft.getInstance().font;
		Config config = Config.get();
		Line hovered = lineAt(mouseX, mouseY);
		graphics.pose().pushMatrix();
		graphics.pose().translate(config.x, config.y);
		graphics.pose().scale(config.scale, config.scale);
		int y = 0;
		for (Line line : lines) {
			graphics.text(font, line.before(), 0, y + 1, 0xFFFFFFFF, true);
			int x = line.clickStart(font);
			if (!line.icon().isEmpty()) {
				graphics.pose().pushMatrix();
				graphics.pose().translate(x - ICON_SPACE, y);
				graphics.pose().scale(0.625f, 0.625f);
				graphics.item(line.icon(), 0, 0);
				graphics.pose().popMatrix();
			}
			graphics.text(font, line.after(), x, y + 1, 0xFFFFFFFF, true);
			if (line == hovered) graphics.fill(x, y + 10, line.width(font), y + 11, 0xFFFFFFFF);
			y += LINE_HEIGHT;
		}
		graphics.pose().popMatrix();
	}

	private static Line lineAt(double mouseX, double mouseY) {
		Config config = Config.get();
		double x = (mouseX - config.x) / config.scale;
		double y = (mouseY - config.y) / config.scale;
		if (y < 0) return null;
		int index = (int) (y / LINE_HEIGHT);
		if (index >= lines.size()) return null;
		Line line = lines.get(index);
		Font font = Minecraft.getInstance().font;
		return line.click() != null && x >= line.clickStart(font) && x <= line.width(font) ? line : null;
	}

	public static boolean canClick(double mouseX, double mouseY) {
		return lineAt(mouseX, mouseY) != null;
	}

	public static void click(Screen screen, double mouseX, double mouseY) {
		Line line = lineAt(mouseX, mouseY);
		if (line != null) line.click().accept(screen);
	}

	private static Component colored(Visitor visitor) {
		return Component.literal(visitor.name).withColor(visitor.color);
	}

	private static Component literal(String text) {
		return Component.literal(text);
	}

	private static String number(int value) {
		return String.format(Locale.US, "%,d", value);
	}
}
