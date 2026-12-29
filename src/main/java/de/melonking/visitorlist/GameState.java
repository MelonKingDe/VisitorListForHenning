package de.melonking.visitorlist;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import de.melonking.visitorlist.Parsers.Segment;
import de.melonking.visitorlist.Parsers.TabResult;
import de.melonking.visitorlist.mixin.PlayerTabOverlayAccessor;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.ScoreHolder;
import net.minecraft.world.scores.Scoreboard;

/** Reads island, profile and visitors from the tab list, and the area from the sidebar. */
public final class GameState {
	private static final long TAB_LOAD_TIME = 2_000;
	private static final long WIDGET_MISSING_TIME = 5_000;

	private static String island = "";
	private static String profile = "";
	private static String area = "";
	private static long worldJoined;
	private static boolean widgetFound;

	private GameState() {}

	public static void onWorldJoin() {
		worldJoined = System.currentTimeMillis();
		island = "";
		area = "";
		widgetFound = false;
	}

	public static void update(Minecraft client) {
		if (client.getConnection() == null || client.level == null) return;
		List<List<Segment>> lines = readTabLines(client);

		String newIsland = "";
		for (List<Segment> line : lines) {
			String text = Parsers.plain(line).strip();
			if (text.startsWith("Area: ")) newIsland = text.substring("Area: ".length()).strip();
			else if (text.startsWith("Profile: ")) setProfile(text.substring("Profile: ".length()).strip());
		}
		island = newIsland;
		area = readSidebarArea(client);

		if (!inGarden()) return;
		TabResult result = Parsers.readTab(lines);
		widgetFound = result.widgetFound();
		if (widgetFound) Visitors.updateFromTab(result.visitors(), timeInWorld() > TAB_LOAD_TIME);
	}

	private static void setProfile(String newProfile) {
		if (newProfile.isEmpty() || newProfile.equals(profile)) return;
		if (!profile.isEmpty()) Visitors.clear();
		profile = newProfile;
	}

	private static List<List<Segment>> readTabLines(Minecraft client) {
		List<List<Segment>> lines = new ArrayList<>();
		client.getConnection().getOnlinePlayers().stream()
				.sorted(PlayerTabOverlayAccessor.visitorlist$getOrdering())
				.map(PlayerInfo::getTabListDisplayName)
				.forEach(name -> {
					if (name != null) lines.add(toSegments(name));
				});
		return lines;
	}

	public static List<Segment> toSegments(Component component) {
		List<Segment> segments = new ArrayList<>();
		component.visit((style, text) -> {
			TextColor color = style.getColor();
			segments.addAll(Parsers.splitLegacy(text, color == null ? Parsers.WHITE : color.getValue()));
			return Optional.empty();
		}, Style.EMPTY);
		return segments;
	}

	private static String readSidebarArea(Minecraft client) {
		Scoreboard scoreboard = client.level.getScoreboard();
		Objective objective = scoreboard.getDisplayObjective(DisplaySlot.SIDEBAR);
		if (objective == null) return "";
		for (ScoreHolder holder : scoreboard.getTrackedPlayers()) {
			if (!scoreboard.listPlayerScores(holder).containsKey(objective)) continue;
			PlayerTeam team = scoreboard.getPlayersTeam(holder.getScoreboardName());
			if (team == null) continue;
			String line = Parsers.strip(team.getPlayerPrefix().getString() + team.getPlayerSuffix().getString());
			if (line.startsWith("⏣")) return line.substring(1).strip();
		}
		return "";
	}

	private static long timeInWorld() {
		return System.currentTimeMillis() - worldJoined;
	}

	public static boolean inGarden() {
		return island.equals("Garden");
	}

	public static String profile() {
		return profile;
	}

	public static boolean widgetMissing() {
		return inGarden() && !widgetFound && timeInWorld() > WIDGET_MISSING_TIME;
	}

	/** Whether the list should be visible at the current location. */
	public static boolean locationAllowed(Minecraft client) {
		Config config = Config.get();
		if (inGarden()) return !config.onlyWhenClose || nearBarn(client);
		if (island.equals("Hub")) {
			return config.inBazaarAlley && area.equals("Bazaar Alley") || config.inFarmingAreas && area.equals("Farm");
		}
		return config.inFarmingAreas && island.equals("The Farming Islands");
	}

	/** The area around the visitors, same box as in SkyHanni. */
	private static boolean nearBarn(Minecraft client) {
		if (client.player == null) return false;
		double x = client.player.getX();
		double y = client.player.getY();
		double z = client.player.getZ();
		return x >= -32.5 && x <= 35.5 && y >= 70 && y <= 100 && z >= -46.5 && z <= -4.5;
	}
}
