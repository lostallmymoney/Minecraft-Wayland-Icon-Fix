package io.github.lostallmymoney.waylandiconfix.mixin;

import io.github.lostallmymoney.waylandiconfix.IconButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TitleScreen.class)
public abstract class TitleScreenMixin extends Screen {
	protected TitleScreenMixin() {
		super(Component.empty());
	}

	/** Adds the icon button in the bottom-left corner, just above the version text (drawn at height - 10). */
	@Inject(method = "init", at = @At("TAIL"))
	private void waylandIconFix$addIconButton(CallbackInfo ci) {
		this.addRenderableWidget(new IconButton(2, this.height - 32));
	}
}
