package de.melonking.visitorlist;

import java.util.LinkedHashMap;
import java.util.Map;

public final class Visitor {
	public enum Status { NEW, OPENED, DONE }

	public final String name;
	public int color;
	/** What the tab list shows, for example "Carrot". Has no amount. */
	public String tabItem;
	/** Exact items and amounts from the visitor menu. Empty until the menu was opened. */
	public final Map<String, Integer> required = new LinkedHashMap<>();
	public Status status = Status.NEW;
	public long doneAt;

	public Visitor(String name, int color) {
		this.name = name;
		this.color = color;
	}
}
