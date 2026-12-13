package dev.babric.vignette.client;

import dev.babric.vignette.VignetteSettings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.widget.ButtonWidget;
import org.lwjgl.opengl.GL11;

/**
 * Vanilla Beta 1.7.3-style slider.
 *
 * ButtonWidget renders the normal Minecraft button background and centered
 * label. method_1188 is the same rendering hook used by the vanilla slider
 * for its 8x20 thumb, so this control uses no custom textures or UI skin.
 */
public final class VignetteSliderWidget extends ButtonWidget {
    private float value;
    private boolean dragging;

    public VignetteSliderWidget(int id, int x, int y) {
        super(id, x, y, 150, 20, label(VignetteSettings.getPercent()));
        this.value = VignetteSettings.getScale();
    }

    /**
     * Vanilla GuiSlider always uses button background state 0 instead of the
     * normal/hovered button states. This is what gives sliders their dark
     * recessed background in Beta 1.7.3.
     */
    @Override
    protected int method_1187(boolean hovered) {
        return 0;
    }

    @Override
    protected void method_1188(Minecraft minecraft, int mouseX, int mouseY) {
        if (!this.visible) {
            return;
        }

        if (this.dragging) {
            updateFromMouse(mouseX);
        }

        // These are the exact GUI atlas regions used by Beta 1.7.3's
        // vanilla slider thumb: two 4x20 halves from /gui/gui.png.
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        int thumbX = this.x + (int) (this.value * (float) (this.width - 8));
        this.drawTexture(thumbX, this.y, 0, 66, 4, 20);
        this.drawTexture(thumbX + 4, this.y, 196, 66, 4, 20);
    }

    @Override
    public boolean isMouseOver(Minecraft minecraft, int mouseX, int mouseY) {
        if (!this.active
                || mouseX < this.x
                || mouseY < this.y
                || mouseX >= this.x + this.width
                || mouseY >= this.y + this.height) {
            return false;
        }

        updateFromMouse(mouseX);
        this.dragging = true;
        return true;
    }

    @Override
    public void mouseReleased(int mouseX, int mouseY) {
        if (this.dragging) {
            this.dragging = false;
            VignetteSettings.save();
        }
    }

    private void updateFromMouse(int mouseX) {
        float next = (float) (mouseX - (this.x + 4)) / (float) (this.width - 8);
        this.value = Math.max(0.0F, Math.min(1.0F, next));

        int percent = Math.round(this.value * 100.0F);
        VignetteSettings.setPercent(percent);
        this.text = label(percent);
    }

    private static String label(int percent) {
        return "Vignette: " + percent + "%";
    }
}
