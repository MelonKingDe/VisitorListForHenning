package de.melonking.visitorlist;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Pure text parsing without any Minecraft classes, so it can be unit tested. */
public final class Parsers {
	public static final int WHITE = 0xFFFFFF;

	private static final int[] LEGACY_COLORS = {
			0x000000, 0x0000AA, 0x00AA00, 0x00AAAA, 0xAA0000, 0xAA00AA, 0xFFAA00, 0xAAAAAA,
			0x555555, 0x5555FF, 0x55FF55, 0x55FFFF, 0xFF5555, 0xFF55FF, 0xFFFF55, 0xFFFFFF
	};

	private static final Pattern VISITORS_HEADER = Pattern.compile("\\s*Visitors: \\((?<count>\\d+)\\)\\s*");
	private static final Pattern AMOUNT_BEHIND = Pattern.compile("(?<name>.+?) x(?<amount>[\\d,.]+[kKmM]?)");
	private static final Pattern AMOUNT_FRONT = Pattern.compile("(?<amount>[\\d,.]+[kKmM]?)x (?<name>.+)");
	private static final Pattern SACK_STORED = Pattern.compile("Stored: (?<stored>[\\d,.]+[kKmMbB]?)/.*");
	private static final Pattern SACK_CHANGE = Pattern.compile(" *(?<delta>[+-][\\d,]+) (?<item>.+?) \\([^()]+\\)");

	/** Only used when visitor name and crop have the same color. Longer names come first. */
	private static final List<String> CROPS = List.of(
			"Brown Mushroom", "Red Mushroom", "Cocoa Beans", "Nether Wart", "Melon Slice", "Sugar Cane", "Wild Rose",
			"Sunflower", "Moonflower", "Mushroom", "Pumpkin", "Carrot", "Potato", "Cactus", "Wheat", "Melon");

	private Parsers() {}

	/** A piece of text in one color (RGB). */
	public record Segment(String text, int color) {}

	/** One visitor line of the tab list. {@code item} is null if the tab list does not show one. */
	public record TabVisitor(String name, int color, String item) {}

	public record TabResult(boolean widgetFound, List<TabVisitor> visitors) {}

	public record ItemAmount(String name, int amount) {}

	/** Splits legacy color codes inside a text into separate segments. */
	public static List<Segment> splitLegacy(String text, int baseColor) {
		List<Segment> out = new ArrayList<>();
		int color = baseColor;
		StringBuilder current = new StringBuilder();
		for (int i = 0; i < text.length(); i++) {
			char c = text.charAt(i);
			if (c != '§' || i + 1 >= text.length()) {
				current.append(c);
				continue;
			}
			char code = Character.toLowerCase(text.charAt(++i));
			int index = "0123456789abcdef".indexOf(code);
			int next = index >= 0 ? LEGACY_COLORS[index] : code == 'r' ? baseColor : color;
			if (next != color) {
				if (!current.isEmpty()) out.add(new Segment(current.toString(), color));
				current.setLength(0);
				color = next;
			}
		}
		if (!current.isEmpty()) out.add(new Segment(current.toString(), color));
		return out;
	}

	public static String plain(List<Segment> line) {
		StringBuilder out = new StringBuilder();
		for (Segment segment : line) out.append(segment.text());
		return out.toString();
	}

	/** Finds the visitors widget in the full tab list. */
	public static TabResult readTab(List<List<Segment>> lines) {
		List<TabVisitor> visitors = new ArrayList<>();
		boolean found = false;
		int remaining = 0;
		for (List<Segment> line : lines) {
			String text = plain(line);
			if (!found) {
				Matcher matcher = VISITORS_HEADER.matcher(text);
				if (matcher.matches()) {
					found = true;
					remaining = Integer.parseInt(matcher.group("count"));
				}
				continue;
			}
			if (remaining <= 0) break;
			// A widget can continue in the next column, which starts with another "Info" header.
			if (text.isBlank() || text.strip().equals("Info")) continue;
			// Lines of a widget are indented, a new widget is not.
			if (!text.startsWith(" ") || text.contains("Next Visitor")) break;
			TabVisitor visitor = readVisitorLine(line);
			if (visitor != null) visitors.add(visitor);
			remaining--;
		}
		return new TabResult(found, visitors);
	}

	/** The first color is the visitor name, everything after it is the wanted item. */
	public static TabVisitor readVisitorLine(List<Segment> line) {
		StringBuilder name = new StringBuilder();
		StringBuilder item = new StringBuilder();
		Integer nameColor = null;
		for (Segment segment : line) {
			boolean blank = segment.text().isBlank();
			if (nameColor == null) {
				if (blank) continue;
				nameColor = segment.color();
			}
			boolean toName = item.isEmpty() && (blank || segment.color() == nameColor);
			(toName ? name : item).append(segment.text());
		}
		if (nameColor == null) return null;

		String nameText = name.toString().strip();
		String itemText = item.toString().strip();
		if (itemText.isEmpty()) {
			for (String crop : CROPS) {
				if (nameText.endsWith(" " + crop)) {
					itemText = crop;
					nameText = nameText.substring(0, nameText.length() - crop.length()).strip();
					break;
				}
			}
		}
		return new TabVisitor(nameText, nameColor, itemText.isEmpty() ? null : itemText);
	}

	/** Reads "Items Required" from the lore of the Accept Offer button. */
	public static Map<String, Integer> readRequiredItems(List<String> lore) {
		Map<String, Integer> out = new LinkedHashMap<>();
		boolean started = false;
		for (String raw : lore) {
			String line = strip(raw);
			if (!started) {
				started = line.startsWith("Items Required");
				continue;
			}
			if (line.isEmpty() || line.startsWith("Rewards")) break;
			ItemAmount item = readItemAmount(line);
			out.merge(item.name(), item.amount(), Integer::sum);
		}
		return out;
	}

	public static ItemAmount readItemAmount(String line) {
		String text = strip(line);
		for (Pattern pattern : List.of(AMOUNT_BEHIND, AMOUNT_FRONT)) {
			Matcher matcher = pattern.matcher(text);
			if (matcher.matches()) return new ItemAmount(matcher.group("name").strip(), parseNumber(matcher.group("amount")));
		}
		return new ItemAmount(text, 1);
	}

	/** Reads the stored amount of a sack item, or null if the lore has none. */
	public static Integer readSackStored(List<String> lore) {
		for (String line : lore) {
			Matcher matcher = SACK_STORED.matcher(strip(line));
			if (matcher.matches()) return parseNumber(matcher.group("stored"));
		}
		return null;
	}

	/** Reads the hover text of a [Sacks] chat message. */
	public static Map<String, Integer> readSackChanges(String hover) {
		Map<String, Integer> out = new LinkedHashMap<>();
		for (String line : removeCodes(hover).split("\n")) {
			Matcher matcher = SACK_CHANGE.matcher(line.stripTrailing());
			if (matcher.matches()) {
				out.merge(matcher.group("item").strip(), parseNumber(matcher.group("delta").replace("+", "")), Integer::sum);
			}
		}
		return out;
	}

	public static int parseNumber(String text) {
		String clean = text.replace(",", "").toLowerCase(Locale.ROOT);
		double factor = 1;
		if (clean.endsWith("k")) factor = 1_000;
		else if (clean.endsWith("m")) factor = 1_000_000;
		else if (clean.endsWith("b")) factor = 1_000_000_000;
		if (factor != 1) clean = clean.substring(0, clean.length() - 1);
		try {
			return (int) Math.round(Double.parseDouble(clean) * factor);
		} catch (NumberFormatException e) {
			return 0;
		}
	}

	public static String shortNumber(double value) {
		if (value >= 1_000_000_000) return String.format(Locale.ROOT, "%.1fB", value / 1_000_000_000);
		if (value >= 1_000_000) return String.format(Locale.ROOT, "%.1fM", value / 1_000_000);
		if (value >= 1_000) return String.format(Locale.ROOT, "%.1fk", value / 1_000);
		return String.format(Locale.ROOT, "%.0f", value);
	}

	public static String removeCodes(String text) {
		return text.replaceAll("§.", "");
	}

	public static String strip(String text) {
		return removeCodes(text).strip();
	}
}
