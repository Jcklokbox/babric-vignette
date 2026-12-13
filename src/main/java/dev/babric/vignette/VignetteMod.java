package dev.babric.vignette;

import net.fabricmc.api.ModInitializer;

public final class VignetteMod implements ModInitializer {
    @Override
    public void onInitialize() {
        VignetteSettings.load();
    }
}
