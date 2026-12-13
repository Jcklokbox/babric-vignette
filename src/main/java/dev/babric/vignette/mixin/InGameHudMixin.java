package dev.babric.vignette.mixin;

import dev.babric.vignette.VignetteSettings;
import net.minecraft.client.gui.hud.InGameHud;
import org.lwjgl.opengl.GL11;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(InGameHud.class)
public abstract class InGameHudMixin {
    @Redirect(
            method = "renderVingette(FII)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lorg/lwjgl/opengl/GL11;glColor4f(FFFF)V",
                    ordinal = 0
            )
    )
    private void vignette$scaleVanillaColor(float red, float green, float blue, float alpha) {
        float scale = VignetteSettings.getScale();
        GL11.glColor4f(red * scale, green * scale, blue * scale, alpha);
    }
}
