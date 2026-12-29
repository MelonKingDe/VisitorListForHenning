package de.melonking.visitorlist.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import de.melonking.visitorlist.MenuReader;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;

@Mixin(AbstractContainerScreen.class)
public abstract class AbstractContainerScreenMixin {
	@Inject(method = "slotClicked(Lnet/minecraft/world/inventory/Slot;IILnet/minecraft/world/inventory/ContainerInput;)V", at = @At("HEAD"))
	private void visitorlist$onSlotClick(Slot slot, int slotId, int button, ContainerInput input, CallbackInfo ci) {
		if (input != ContainerInput.QUICK_MOVE) MenuReader.onSlotClick((AbstractContainerScreen<?>) (Object) this, slotId);
	}
}
