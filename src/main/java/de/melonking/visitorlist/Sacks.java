package de.melonking.visitorlist;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;

/** Remembers sack contents per profile. */
public final class Sacks {
	private Sacks() {}

	private static Map<String, Integer> current() {
		return Config.get().sacks.computeIfAbsent(GameState.profile(), key -> new HashMap<>());
	}

	/** The known amount, or null if the sack was never opened. */
	public static Integer get(String item) {
		Map<String, Integer> sacks = Config.get().sacks.get(GameState.profile());
		return sacks == null ? null : sacks.get(item);
	}

	public static void set(String item, int amount) {
		Integer old = current().put(item, amount);
		if (old == null || old != amount) Config.markDirty();
	}

	public static void onChat(Component message) {
		if (Parsers.strip(message.getString()).startsWith("[Sacks]")) readHover(message, new java.util.HashSet<>());
	}

	/** Several parts of the message can carry the same hover text, so each text is only counted once. */
	private static void readHover(Component component, java.util.Set<String> seen) {
		if (component.getStyle().getHoverEvent() instanceof HoverEvent.ShowText showText) {
			String text = showText.value().getString();
			if (seen.add(text)) {
				Parsers.readSackChanges(text).forEach((item, delta) -> {
					Integer known = get(item);
					// Without a known start value the change alone says nothing.
					if (known != null) set(item, Math.max(0, known + delta));
				});
			}
		}
		for (Component sibling : component.getSiblings()) readHover(sibling, seen);
	}
}
