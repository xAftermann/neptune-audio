/*
 * Neptune Shader
 * woldan wno91x xafterman xaeonn
 * Copyright 2026. All rights reserved.
 */
package woldan.neptuneaudio.mixin;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import woldan.neptuneaudio.Compat;
import woldan.neptuneaudio.SettingsScreen;
//? if >=1.21
import net.minecraft.client.gui.screens.options.SoundOptionsScreen;
//? else
//~ import net.minecraft.client.gui.screens.SoundOptionsScreen;
//? end
//? if >=1.19.3
import net.minecraft.client.gui.components.Renderable;
//? elif >=1.17
//~ import net.minecraft.client.gui.components.Widget;
//? end
//? if >=1.17
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
//? end

/** Puts the NeptuneAudio button into the upper right corner of the music and sound options, in every version. */
@Mixin(Screen.class)
abstract class ScreenMixin {
    @Shadow
    public int width;

    //? if >=1.19.3
    @Shadow
    protected abstract <T extends GuiEventListener & Renderable & NarratableEntry> T addRenderableWidget(T widget);
    //? elif >=1.17
    //~ @Shadow
    //~ protected abstract <T extends GuiEventListener & Widget & NarratableEntry> T addRenderableWidget(T widget);
    //? else
    //~ @Shadow
    //~ protected abstract <T extends net.minecraft.client.gui.components.AbstractWidget> T addButton(T widget);
    //? end

    //? if >=1.21.11
    //~ @Inject(method = "init(II)V", at = @At("TAIL"))
    //? else
    @Inject(method = "init(Lnet/minecraft/client/Minecraft;II)V", at = @At("TAIL"))
    //? end
    private void neptune$button(CallbackInfo ci) {
        if (!((Object) this instanceof SoundOptionsScreen)) {
            return;
        }
        Screen screen = (Screen) (Object) this;
        Button button = Compat.button(width - 96, 6, 90, 20, "NeptuneAudio", b -> Compat.open(SettingsScreen.open(screen)));
        //? if >=1.17
        addRenderableWidget(button);
        //? else
        //~ addButton(button);
        //? end
    }
}
