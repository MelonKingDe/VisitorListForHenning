package de.melonking.visitorlist;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import de.melonking.visitorlist.Parsers.Segment;
import de.melonking.visitorlist.Parsers.TabResult;
import de.melonking.visitorlist.Parsers.TabVisitor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ParsersTest {
	private static final int GREEN = 0x55FF55;

	private static List<Segment> legacy(String text) {
		return Parsers.splitLegacy(text, Parsers.WHITE);
	}

	@Test
	void readsVisitorsAndCropsFromTab() {
		TabResult result = Parsers.readTab(List.of(
				legacy("§3§lInfo"),
				legacy("§b§lArea: §7Garden"),
				legacy("§b§lVisitors: §r§f(3)"),
				legacy(" §r§aOld Man Duke §r§fCarrot"),
				legacy(" §r§aGuy§r§f Brown Mushroom"),
				legacy(" §r§aLift Operator §fCocoa Beans"),
				legacy(" Next Visitor: §b5m 10s"),
				legacy("§e§lPests:")));
		assertTrue(result.widgetFound());
		assertEquals(List.of(
				new TabVisitor("Old Man Duke", GREEN, "Carrot"),
				new TabVisitor("Guy", GREEN, "Brown Mushroom"),
				new TabVisitor("Lift Operator", GREEN, "Cocoa Beans")), result.visitors());
	}

	@Test
	void readsComponentSegments() {
		TabVisitor visitor = Parsers.readVisitorLine(List.of(
				new Segment(" ", Parsers.WHITE), new Segment("Lift Operator", GREEN),
				new Segment(" ", Parsers.WHITE), new Segment("Cocoa ", Parsers.WHITE), new Segment("Beans", Parsers.WHITE)));
		assertEquals(new TabVisitor("Lift Operator", GREEN, "Cocoa Beans"), visitor);
	}

	@Test
	void visitorWithoutItem() {
		assertNull(Parsers.readVisitorLine(legacy(" §r§6Madame Eleanor Q. Goldsworth III")).item());
	}

	@Test
	void whiteVisitorNameUsesCropFallback() {
		assertEquals(new TabVisitor("Jacob", Parsers.WHITE, "Red Mushroom"), Parsers.readVisitorLine(legacy(" Jacob Red Mushroom")));
	}

	@Test
	void widgetContinuesInNextColumn() {
		TabResult result = Parsers.readTab(List.of(legacy("Visitors: (2)"), legacy(" §aGuy §fWheat"), legacy("  §3§lInfo"), legacy(" §9Beth §fMelon")));
		assertEquals(2, result.visitors().size());
	}

	@Test
	void missingAndEmptyWidget() {
		assertFalse(Parsers.readTab(List.of(legacy("Area: Garden"))).widgetFound());
		TabResult empty = Parsers.readTab(List.of(legacy("Visitors: (0)"), legacy(" Next Visitor: 5m")));
		assertTrue(empty.widgetFound());
		assertTrue(empty.visitors().isEmpty());
	}

	@Test
	void readsRequiredItems() {
		assertEquals(Map.of("Enchanted Carrot", 1234, "Hay Bale", 1), Parsers.readRequiredItems(List.of(
				"§7Items Required:", " §aEnchanted Carrot §8x1,234", " §fHay Bale", "", "§7Rewards:", " §8+§35k §7Farming XP")));
	}

	@Test
	void readsSacks() {
		assertEquals(28183, Parsers.readSackStored(List.of("§8Agronomy", "§7Stored: §e28,183§7/60.5k")));
		assertNull(Parsers.readSackStored(List.of("§7Click to open")));
		assertEquals(Map.of("Carrot", 1200, "Fish Bait", -11), Parsers.readSackChanges(
				"§aAdded items:\n  §a+1,200 §fCarrot §8(Agronomy Sack)\n  §c-11 §fFish Bait §8(Bait Sack)\n\n§7This message can be disabled"));
	}

	@Test
	void formatsNumbers() {
		assertEquals("950", Parsers.shortNumber(950));
		assertEquals("1.5k", Parsers.shortNumber(1500));
		assertEquals(20500, Parsers.parseNumber("20.5k"));
	}
}
