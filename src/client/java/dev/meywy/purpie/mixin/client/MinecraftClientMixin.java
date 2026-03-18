package dev.meywy.purpie.mixin.client;

import dev.meywy.purpie.module.ModuleManager;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public class MinecraftClientMixin {
	
	@Inject(at = @At("HEAD"), method = "tick")
	private void onClientTick(CallbackInfo ci) {
		// Called every client tick
		ModuleManager.INSTANCE.onTick();
	}
}
