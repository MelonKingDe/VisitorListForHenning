package de.melonking.visitorlist.mixin;

import java.util.Comparator;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;

@Mixin(PlayerTabOverlay.class)
public interface PlayerTabOverlayAccessor {
	/** The order vanilla uses for the tab list. */
	@Accessor("PLAYER_COMPARATOR")
	static Comparator<PlayerInfo> visitorlist$getOrdering() {
		throw new AssertionError();
	}
}
