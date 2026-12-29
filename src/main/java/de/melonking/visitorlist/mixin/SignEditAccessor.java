package de.melonking.visitorlist.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

import net.minecraft.client.gui.screens.inventory.AbstractSignEditScreen;

@Mixin(AbstractSignEditScreen.class)
public interface SignEditAccessor {
	@Accessor("messages")
	String[] visitorlist$getMessages();

	@Accessor("line")
	int visitorlist$getLine();

	@Accessor("line")
	void visitorlist$setLine(int line);

	@Invoker("setMessage")
	void visitorlist$setMessage(String message);
}
