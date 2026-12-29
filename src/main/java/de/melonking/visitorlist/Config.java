package de.melonking.visitorlist;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;

import net.fabricmc.loader.api.FabricLoader;

public final class Config {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("visitorlist.json");

	public boolean enabled = true;
	public boolean onlyWhenClose = false;
	public boolean inBazaarAlley = true;
	public boolean inFarmingAreas = false;
	public boolean showPrice = true;
	public boolean showSackCount = true;
	public boolean showTabItem = true;
	public int x = 10;
	public int y = 80;
	public float scale = 1f;
	public Set<String> ignoredVisitors = new HashSet<>();
	/** Sack contents by profile name, then by item name. */
	public Map<String, Map<String, Integer>> sacks = new HashMap<>();

	private static Config instance = new Config();
	private static boolean dirty;

	public static Config get() {
		return instance;
	}

	public static void load() {
		if (!Files.exists(FILE)) return;
		try {
			Config loaded = GSON.fromJson(Files.readString(FILE), Config.class);
			if (loaded == null) return;
			if (loaded.ignoredVisitors == null) loaded.ignoredVisitors = new HashSet<>();
			if (loaded.sacks == null) loaded.sacks = new HashMap<>();
			loaded.scale = Math.clamp(loaded.scale, 0.5f, 3f);
			instance = loaded;
		} catch (IOException | JsonParseException e) {
			VisitorListMod.LOGGER.error("Could not read {}", FILE, e);
		}
	}

	public static void markDirty() {
		dirty = true;
	}

	public static void saveIfDirty() {
		if (!dirty) return;
		dirty = false;
		try {
			Path temp = FILE.resolveSibling("visitorlist.json.tmp");
			Files.writeString(temp, GSON.toJson(instance));
			Files.move(temp, FILE, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
		} catch (IOException e) {
			VisitorListMod.LOGGER.error("Could not save {}", FILE, e);
		}
	}
}
