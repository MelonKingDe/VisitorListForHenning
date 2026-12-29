package de.melonking.visitorlist.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

import net.minecraft.client.gui.screens.inventory.AbstractSignEditScreen;

@Mixin(AbstractSignEditScreen.class)
public interface SignWriteAccessor {
	@Invoker("setMessage")
	void visitorlist$setMessage(int line, String message);
}
