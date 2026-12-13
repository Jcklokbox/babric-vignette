package dev.babric.vignette.mixin;

import dev.babric.vignette.client.VignetteSliderWidget;
import net.minecraft.client.gui.screen.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Adds the vignette slider to Minecraft Beta 1.7.3's Video Settings screen.
 *
 * The class is still unnamed in Barn build.8, so its stable Babric
 * intermediary name is used here. In b1.7.3 intermediary mappings
 * net.minecraft.class_486 is the video-options screen.
 */
@Mixin(targets = "net.minecraft.class_486")
public abstract class VideoOptionsScreenMixin extends Screen {
    private static final int VIGNETTE_SLIDER_ID = 201;

    @SuppressWarnings("unchecked")
    @Inject(method = "init()V", at = @At("TAIL"))
    private void vignette$addSlider(CallbackInfo info) {
        // Video Settings creates one widget for every video option and appends
        // its Done button last. UniTweaks extends the video-option array before
        // init(), so buttons.size() - 1 naturally includes its extra options.
        // Continue the same two-column 150x20 / 24px-pitch vanilla grid.
        int optionCount = Math.max(0, this.buttons.size() - 1);
        int x = this.width / 2 - 155 + (optionCount % 2) * 160;
        int y = this.height / 6 + 24 * (optionCount / 2);

        this.buttons.add(new VignetteSliderWidget(VIGNETTE_SLIDER_ID, x, y));
    }
}
