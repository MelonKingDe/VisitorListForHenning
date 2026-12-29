package de.melonking.visitorlist;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.platform.InputConstants;

import de.melonking.visitorlist.compat.Compat;
import de.melonking.visitorlist.mixin.SignEditAccessor;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractSignEditScreen;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.block.entity.SignBlockEntity;

/** Starts the real game, fakes Hypixel's tab list and menus, and checks what the mod reads. */
@SuppressWarnings("UnstableApiUsage")
public class VisitorListGameTest implements FabricClientGameTest {
	private static final List<String> TAB = List.of(
			"§3§lInfo", "§b§lArea: §7Garden", "§e§lProfile: §aApple", "§b§lVisitors: §r§f(3)",
			" §r§aOld Man Duke§r§f Carrot", " §r§aGuy§r§f Brown Mushroom", " §r§aLift Operator§r§f Cocoa Beans",
			" Next Visitor: §b5m 10s");

	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			context.waitTicks(20);
			context.runOnClient(VisitorListGameTest::fakeTab);
			context.waitTicks(20);

			context.runOnClient(client -> {
				check(GameState.inGarden(), "Garden not detected");
				check("Carrot".equals(visitor("Old Man Duke").tabItem), "crop of Old Man Duke");
				check("Brown Mushroom".equals(visitor("Guy").tabItem), "crop of Guy");
				check("Cocoa Beans".equals(visitor("Lift Operator").tabItem), "crop of Lift Operator");
				check(ListView.visible(client, null), "list is hidden on the HUD");
			});
			context.takeScreenshot("1_hud_new_visitors");

			openVisitorMenu(world, "Old Man Duke", new ItemStack(Items.CARROT), " §aEnchanted Carrot §8x1,234", "§cMissing items to accept!");
			context.waitTicks(20);
			context.runOnClient(client -> {
				check(Map.of("Enchanted Carrot", 1234).equals(visitor("Old Man Duke").required), "required items: " + visitor("Old Man Duke").required);
				Sacks.set("Enchanted Carrot", 500);
			});
			context.waitTicks(10);
			context.takeScreenshot("2_visitor_menu");

			double[] line = context.computeOnClient(client -> lastClickableLine());
			moveMouse(context, line[0], line[1]);
			context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
			context.waitTicks(2);
			context.runOnClient(client -> {
				check(Config.get().ignoredVisitors.contains("Old Man Duke"), "click on a visitor in the list did nothing");
				check(Visitors.shoppingList().isEmpty(), "ignored visitor is still counted");
				Config.get().ignoredVisitors.clear();
			});
			context.runOnClient(client -> client.player.closeContainer());
			context.waitTicks(10);
			context.takeScreenshot("3_hud_opened_visitor");

			openVisitorMenu(world, "Guy", new ItemStack(Items.BROWN_MUSHROOM), " §fBrown Mushroom §8x64", "§eClick to give!");
			context.waitTicks(20);
			clickSlot(context, 29);
			context.runOnClient(client -> {
				check(visitor("Guy").status == Visitor.Status.DONE, "accept click was not recognised");
				check(!Visitors.shoppingList().containsKey("Brown Mushroom"), "accepted visitor is still in the list");
				client.player.closeContainer();
			});

			world.getServer().runCommand("execute at @p run setblock ~ ~3 ~ minecraft:oak_sign{front_text:{messages:[\"\",\"^^^^^^^^^^^^^^^\",\"Enter amount\",\"to order\"]},back_text:{messages:[\"\",\"^^^^^^^^^^^^^^^\",\"Enter amount\",\"to order\"]}}");
			context.waitTicks(20);
			world.getServer().runOnServer(server -> {
				var player = server.getPlayerList().getPlayers().getFirst();
				openSign(player, (SignBlockEntity) player.level().getBlockEntity(player.blockPosition().above(3)));
			});
			context.waitTicks(10);
			context.runOnClient(client -> {
				check(client.gui.screen() instanceof AbstractSignEditScreen, "sign did not open");
				check(MenuReader.isAmountSign(client.gui.screen()), "amount sign was not recognised: " + String.join("|", ((SignEditAccessor) client.gui.screen()).visitorlist$getMessages()));
				Compat.writeSign(client.gui.screen(), "1234");
				check("1234".equals(((SignEditAccessor) client.gui.screen()).visitorlist$getMessages()[0]), "amount was not written");
			});
			context.waitTicks(2);
			context.takeScreenshot("4_sign");

			context.setScreen(SettingsScreen::new);
			context.waitTicks(5);
			context.takeScreenshot("5_settings");
			int startX = Config.get().x;
			int startY = Config.get().y;
			moveMouse(context, startX + 5, startY + 5);
			context.getInput().holdMouse(InputConstants.MOUSE_BUTTON_LEFT);
			moveMouse(context, startX + 35, startY + 25);
			context.getInput().releaseMouse(InputConstants.MOUSE_BUTTON_LEFT);
			context.waitTicks(2);
			check(Config.get().x > startX + 20 && Config.get().y > startY + 10, "dragging did not move the list: " + Config.get().x + ", " + Config.get().y);
			context.setScreen(() -> null);
		}
	}

	private static void openVisitorMenu(TestSingleplayerContext world, String name, ItemStack icon, String item, String status) {
		world.getServer().runOnServer(server -> {
			SimpleContainer container = new SimpleContainer(54);
			container.setItem(13, named(icon, "§a" + name, "§8Uncommon", "", "§7Times Visited: §a5", "§7Offers Accepted: §a3"));
			container.setItem(29, named(new ItemStack(Items.EMERALD_BLOCK), "§aAccept Offer", "§7Items Required:", item, "", "§7Rewards:", " §8+§35k §7Farming XP", "", status));
			container.setItem(33, named(new ItemStack(Items.REDSTONE_BLOCK), "§cRefuse Offer", "§eClick to refuse!"));
			server.getPlayerList().getPlayers().getFirst().openMenu(new SimpleMenuProvider(
					(id, inventory, player) -> ChestMenu.sixRows(id, inventory, container), Component.literal(name)));
		});
	}

	private static ItemStack named(ItemStack stack, String name, String... lore) {
		stack.set(DataComponents.CUSTOM_NAME, Component.literal(name));
		stack.set(DataComponents.LORE, new ItemLore(java.util.Arrays.stream(lore).<Component>map(Component::literal).toList()));
		return stack;
	}

	private static Visitor visitor(String name) {
		return Visitors.all().stream().filter(visitor -> visitor.name.equals(name)).findFirst()
				.orElseThrow(() -> new AssertionError("Visitor not found: " + name));
	}

	@SuppressWarnings("unchecked")
	private static void fakeTab(Minecraft client) {
		try {
			Field field = ClientPacketListener.class.getDeclaredField("playerInfoMap");
			field.setAccessible(true);
			Map<UUID, PlayerInfo> players = (Map<UUID, PlayerInfo>) field.get(client.getConnection());
			for (int i = TAB.size() - 1; i >= 0; i--) {
				UUID id = UUID.randomUUID();
				PlayerInfo info = new PlayerInfo(new GameProfile(id, "!A-" + (char) ('a' + i)), false);
				info.setTabListDisplayName(Component.literal(TAB.get(i)));
				players.put(id, info);
			}
		} catch (ReflectiveOperationException e) {
			throw new AssertionError(e);
		}
	}

	/** Clicks a slot of a six row chest with the real mouse. */
	private static void clickSlot(ClientGameTestContext context, int index) {
		double[] position = context.computeOnClient(client -> new double[]{
				(client.getWindow().getGuiScaledWidth() - 176) / 2 + 16 + index % 9 * 18,
				(client.getWindow().getGuiScaledHeight() - 222) / 2 + 26 + index / 9 * 18});
		moveMouse(context, position[0], position[1]);
		context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
		context.waitTick();
	}

	private static void moveMouse(ClientGameTestContext context, double guiX, double guiY) {
		double[] position = context.computeOnClient(client -> {
			var window = client.getWindow();
			return new double[]{guiX * window.getScreenWidth() / window.getGuiScaledWidth(), guiY * window.getScreenHeight() / window.getGuiScaledHeight()};
		});
		context.getInput().setCursorPos(position[0], position[1]);
		context.waitTick();
	}

	/** The last clickable line is always a visitor. */
	private static double[] lastClickableLine() {
		Config config = Config.get();
		for (int y = config.y + ListView.height() - 5; y > config.y; y -= 5) {
			for (int x = config.x; x < config.x + ListView.width(); x += 3) {
				if (ListView.canClick(x, y)) return new double[]{x + 3, y};
			}
		}
		throw new AssertionError("nothing to click in the list");
	}

	/** The second parameter is a boolean in 26.2 and an enum since 26.3. */
	private static void openSign(ServerPlayer player, SignBlockEntity sign) {
		try {
			for (Method method : ServerPlayer.class.getMethods()) {
				if (!method.getName().equals("openTextEdit") || method.getParameterCount() != 2) continue;
				Class<?> side = method.getParameterTypes()[1];
				method.invoke(player, sign, side.isEnum() ? side.getEnumConstants()[0] : (Object) true);
				return;
			}
			throw new AssertionError("openTextEdit not found");
		} catch (ReflectiveOperationException e) {
			throw new AssertionError(e);
		}
	}

	private static void check(boolean condition, String message) {
		if (!condition) throw new AssertionError(message);
	}
}
