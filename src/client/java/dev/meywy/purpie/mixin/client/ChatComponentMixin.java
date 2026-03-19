package dev.meywy.purpie.mixin.client;

import dev.meywy.purpie.handlers.AutoKickHandler;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Mixin to intercept incoming chat messages for AutoKick module.
 * Injects at the HEAD of addMessage to catch all chat before display.
 */
@Mixin(ChatComponent.class)
public class ChatComponentMixin {
	
	@Inject(
		method = "addMessage(Lnet/minecraft/network/chat/Component;)V",
		at = @At("HEAD"),
		cancellable = true
	)
	private void onChatMessage(Component message, CallbackInfo ci) {
		// Dispatch to AutoKickHandler for processing
		boolean cancelled = AutoKickHandler.INSTANCE.handleChatMessage(message);
		
		// Cancel message display if handler requests it
		if (cancelled) {
			ci.cancel();
		}
	}
}
