package de.melonking.visitorlist;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/** Vanilla icons for the items visitors ask for. */
public final class Icons {
	/** First match wins, so specific names come before general ones. */
	private static final Map<String, String> ICONS = new LinkedHashMap<>();
	private static final Map<String, ItemStack> CACHE = new HashMap<>();

	static {
		ICONS.put("Golden Carrot", "golden_carrot");
		ICONS.put("Baked Potato", "baked_potato");
		ICONS.put("Poisonous Potato", "poisonous_potato");
		ICONS.put("Hay Bale", "hay_block");
		ICONS.put("Bread", "bread");
		ICONS.put("Cookie", "cookie");
		ICONS.put("Wheat", "wheat");
		ICONS.put("Seeds", "wheat_seeds");
		ICONS.put("Carrot", "carrot");
		ICONS.put("Potato", "potato");
		ICONS.put("Pumpkin", "carved_pumpkin");
		ICONS.put("Melon Block", "melon");
		ICONS.put("Glistering Melon", "glistering_melon_slice");
		ICONS.put("Melon", "melon_slice");
		ICONS.put("Cocoa", "cocoa_beans");
		ICONS.put("Cactus Green", "green_dye");
		ICONS.put("Cactus", "cactus");
		ICONS.put("Sugar Cane", "sugar_cane");
		ICONS.put("Sugar", "sugar");
		ICONS.put("Nether Wart", "nether_wart");
		ICONS.put("Brown Mushroom Block", "brown_mushroom_block");
		ICONS.put("Brown Mushroom", "brown_mushroom");
		ICONS.put("Red Mushroom Block", "red_mushroom_block");
		ICONS.put("Mushroom", "red_mushroom");
		ICONS.put("Sunflower", "sunflower");
		ICONS.put("Moonflower", "blue_orchid");
		ICONS.put("Wild Rose", "rose_bush");
		ICONS.put("Porkchop", "porkchop");
		ICONS.put("Pork", "porkchop");
		ICONS.put("Chicken", "chicken");
		ICONS.put("Beef", "beef");
		ICONS.put("Mutton", "mutton");
		ICONS.put("Rabbit", "rabbit");
		ICONS.put("Leather", "leather");
		ICONS.put("Feather", "feather");
		ICONS.put("Egg", "egg");
	}

	private Icons() {}

	/** The icon, or an empty stack if there is none. */
	public static ItemStack get(String item) {
		return CACHE.computeIfAbsent(item, Icons::create);
	}

	private static ItemStack create(String item) {
		for (Map.Entry<String, String> entry : ICONS.entrySet()) {
			if (!item.contains(entry.getKey())) continue;
			ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.withDefaultNamespace(entry.getValue())));
			if (item.startsWith("Enchanted ")) stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
			return stack;
		}
		return ItemStack.EMPTY;
	}
}
