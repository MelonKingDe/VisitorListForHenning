package de.melonking.visitorlist;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/** Bazaar instant-buy prices from the public Hypixel API. No API key needed. */
public final class Prices {
	private static final String ITEMS_URL = "https://api.hypixel.net/v2/resources/skyblock/items";
	private static final String BAZAAR_URL = "https://api.hypixel.net/v2/skyblock/bazaar";
	private static final long REFRESH = 5 * 60_000;
	private static final long RETRY = 60_000;

	private static final AtomicBoolean RUNNING = new AtomicBoolean();
	private static volatile Map<String, List<String>> idsByName = Map.of();
	private static volatile Map<String, Double> pricesByName = Map.of();
	private static volatile long nextUpdate;

	private Prices() {}

	/** Price of one item, or null if it is unknown or not on the bazaar. */
	public static Double get(String item) {
		return pricesByName.get(item);
	}

	public static void updateIfNeeded() {
		if (System.currentTimeMillis() < nextUpdate || !RUNNING.compareAndSet(false, true)) return;
		Thread.ofVirtual().name("visitorlist-prices").start(() -> {
			try (HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build()) {
				if (idsByName.isEmpty()) idsByName = loadIds(client);
				pricesByName = loadPrices(client);
				nextUpdate = System.currentTimeMillis() + REFRESH;
			} catch (Exception e) {
				VisitorListMod.LOGGER.warn("Could not load bazaar prices: {}", e.toString());
				nextUpdate = System.currentTimeMillis() + RETRY;
			} finally {
				RUNNING.set(false);
			}
		});
	}

	private static Map<String, List<String>> loadIds(HttpClient client) throws Exception {
		Map<String, List<String>> out = new HashMap<>();
		for (JsonElement element : fetch(client, ITEMS_URL).getAsJsonArray("items")) {
			JsonObject item = element.getAsJsonObject();
			if (!item.has("id") || !item.has("name")) continue;
			out.computeIfAbsent(Parsers.strip(item.get("name").getAsString()), key -> new ArrayList<>()).add(item.get("id").getAsString());
		}
		return out;
	}

	private static Map<String, Double> loadPrices(HttpClient client) throws Exception {
		JsonObject products = fetch(client, BAZAAR_URL).getAsJsonObject("products");
		Map<String, Double> out = new HashMap<>();
		idsByName.forEach((name, ids) -> {
			for (String id : ids) {
				if (!products.has(id)) continue;
				double price = products.getAsJsonObject(id).getAsJsonObject("quick_status").get("buyPrice").getAsDouble();
				if (price > 0) {
					out.put(name, price);
					break;
				}
			}
		});
		return out;
	}

	private static JsonObject fetch(HttpClient client, String url) throws Exception {
		HttpRequest request = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(20)).header("User-Agent", "VisitorList").build();
		HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
		if (response.statusCode() != 200) throw new IllegalStateException("HTTP " + response.statusCode() + " from " + url);
		return JsonParser.parseString(response.body()).getAsJsonObject();
	}
}
