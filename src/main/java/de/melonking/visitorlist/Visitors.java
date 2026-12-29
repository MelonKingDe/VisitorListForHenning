package de.melonking.visitorlist;

import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import de.melonking.visitorlist.Parsers.TabVisitor;

/** All visitors that are currently known. */
public final class Visitors {
	/** If a visitor is still in the tab list this long after accepting, the click did not go through. */
	private static final long DONE_TIMEOUT = 10_000;

	private static final Map<String, Visitor> VISITORS = new LinkedHashMap<>();

	private Visitors() {}

	public static Collection<Visitor> all() {
		return VISITORS.values();
	}

	public static void clear() {
		VISITORS.clear();
	}

	public static Visitor getOrCreate(String name, int color) {
		return VISITORS.computeIfAbsent(name, key -> new Visitor(key, color));
	}

	public static void updateFromTab(List<TabVisitor> tab, boolean mayRemove) {
		Set<String> names = new HashSet<>();
		for (TabVisitor entry : tab) {
			names.add(entry.name());
			Visitor visitor = getOrCreate(entry.name(), entry.color());
			visitor.color = entry.color();
			if (entry.item() != null) visitor.tabItem = entry.item();
			if (visitor.status == Visitor.Status.DONE && System.currentTimeMillis() - visitor.doneAt > DONE_TIMEOUT) {
				visitor.status = visitor.required.isEmpty() ? Visitor.Status.NEW : Visitor.Status.OPENED;
			}
		}
		if (mayRemove) VISITORS.keySet().removeIf(name -> !names.contains(name));
	}

	/** Adds up the items of all opened visitors, except ignored ones. */
	public static Map<String, Integer> shoppingList() {
		Map<String, Integer> out = new LinkedHashMap<>();
		for (Visitor visitor : VISITORS.values()) {
			if (visitor.status == Visitor.Status.DONE || Config.get().ignoredVisitors.contains(visitor.name)) continue;
			visitor.required.forEach((item, amount) -> out.merge(item, amount, Integer::sum));
		}
		return out;
	}
}
