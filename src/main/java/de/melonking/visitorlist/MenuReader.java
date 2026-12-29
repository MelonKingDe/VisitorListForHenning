package de.melonking.visitorlist;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import de.melonking.visitorlist.Parsers.Segment;
import de.melonking.visitorlist.mixin.SignEditAccessor;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.AbstractSignEditScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;

/** Reads visitor, bazaar and sack menus while they are open. */
public final class MenuReader {
	private static final int INFO_SLOT = 13;
	private static final int ACCEPT_SLOT = 29;

	private static Visitor openVisitor;
	private static List<String> lastOffer = List.of();
	private static boolean inBazaar;

	private MenuReader() {}

	public static void onScreenOpen() {
		openVisitor = null;
		lastOffer = List.of();
		inBazaar = false;
	}

	public static void tick(AbstractContainerScreen<?> screen) {
		if (!(screen.getMenu() instanceof ChestMenu menu)) return;
		String title = Parsers.strip(screen.getTitle().getString());
		readVisitor(menu);
		inBazaar = isBazaar(menu, title);
		if (title.endsWith(" Sack")) readSack(menu);
	}

	private static void readVisitor(ChestMenu menu) {
		int size = menu.getRowCount() * 9;
		if (size <= ACCEPT_SLOT) return;
		ItemStack info = menu.getSlot(INFO_SLOT).getItem();
		ItemStack accept = menu.getSlot(ACCEPT_SLOT).getItem();
		if (info.isEmpty() || accept.isEmpty() || !plainName(accept).equals("Accept Offer")) return;
		if (lore(info).stream().noneMatch(line -> line.startsWith("Offers Accepted"))) return;

		List<String> offer = lore(accept);
		if (offer.equals(lastOffer)) return;
		Map<String, Integer> required = Parsers.readRequiredItems(offer);
		if (required.isEmpty()) return;
		lastOffer = offer;

		int color = Parsers.WHITE;
		for (Segment segment : GameState.toSegments(info.getHoverName())) {
			if (!segment.text().isBlank()) {
				color = segment.color();
				break;
			}
		}
		openVisitor = Visitors.getOrCreate(plainName(info), color);
		openVisitor.required.clear();
		openVisitor.required.putAll(required);
		openVisitor.status = Visitor.Status.OPENED;
	}

	public static void onSlotClick(Slot slot) {
		if (openVisitor == null || !slot.hasItem()) return;
		String name = plainName(slot.getItem());
		boolean refused = name.equals("Refuse Offer");
		boolean accepted = name.equals("Accept Offer") && lore(slot.getItem()).contains("Click to give!");
		if (!refused && !accepted) return;
		openVisitor.status = Visitor.Status.DONE;
		openVisitor.doneAt = System.currentTimeMillis();
	}

	private static boolean isBazaar(ChestMenu menu, String title) {
		if (title.startsWith("Bazaar") || title.endsWith("Bazaar Orders")) return true;
		int size = menu.getRowCount() * 9;
		for (int index : new int[]{size - 5, size - 6}) {
			ItemStack stack = menu.getSlot(index).getItem();
			if (plainName(stack).equals("Go Back") && lore(stack).contains("To Bazaar")) return true;
		}
		if (size <= 16) return false;
		ItemStack amount = menu.getSlot(16).getItem();
		return plainName(amount).equals("Custom Amount") && lore(amount).contains("Buy Order Quantity");
	}

	private static void readSack(ChestMenu menu) {
		int size = menu.getRowCount() * 9;
		for (int i = 0; i < size; i++) {
			ItemStack stack = menu.getSlot(i).getItem();
			if (stack.isEmpty()) continue;
			Integer stored = Parsers.readSackStored(lore(stack));
			if (stored != null) Sacks.set(plainName(stack), stored);
		}
	}

	public static boolean inVisitorMenu() {
		return openVisitor != null;
	}

	public static boolean inBazaar() {
		return inBazaar;
	}

	/** Bazaar and supercraft signs where an amount can be entered. */
	public static boolean isAmountSign(Screen screen) {
		if (!(screen instanceof AbstractSignEditScreen)) return false;
		String[] lines = ((SignEditAccessor) screen).visitorlist$getMessages();
		if (lines == null || lines.length < 4 || !lines[1].startsWith("^^^^^^") || !lines[2].equals("Enter amount")) return false;
		return lines[3].equals("to order") || lines[3].equals("to sell") || lines[3].equals("of crafts");
	}

	public static void writeSign(Screen screen, String text) {
		SignEditAccessor sign = (SignEditAccessor) screen;
		int oldLine = sign.visitorlist$getLine();
		sign.visitorlist$setLine(0);
		sign.visitorlist$setMessage(text);
		sign.visitorlist$setLine(oldLine);
	}

	private static String plainName(ItemStack stack) {
		return Parsers.strip(stack.getHoverName().getString());
	}

	private static List<String> lore(ItemStack stack) {
		ItemLore lore = stack.get(DataComponents.LORE);
		if (lore == null) return List.of();
		List<String> out = new ArrayList<>();
		for (Component line : lore.lines()) out.add(Parsers.strip(line.getString()));
		return out;
	}
}
