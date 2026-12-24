/*
 * Neptune Shader
 * woldan wno91x xafterman xaeonn
 * Copyright 2026. All rights reserved.
 */
package woldan.neptuneaudio;

import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.language.I18n;
//? if >=26.1
//~ import net.minecraft.client.gui.GuiGraphicsExtractor;
//? elif >=1.20
import net.minecraft.client.gui.GuiGraphics;
//? elif >=1.16
//~ import com.mojang.blaze3d.vertex.PoseStack;
//? end

/** Switches and volumes, opened from the music and sound options of the game. */
public final class SettingsScreen extends Screen {
    private static final int WIDE = 150;
    private static final int ROW = 21;

    private final Screen before;

    private SettingsScreen(Screen before) {
        super(Compat.title("NeptuneAudio"));
        this.before = before;
    }

    /** Opened by the button that ScreenMixin adds to the music and sound options. */
    public static Screen open(Screen before) {
        return new SettingsScreen(before);
    }

    @Override
    protected void init() {
        int i = 0;
        for (Config.Toggle toggle : Config.Toggle.values()) {
            add(Compat.button(x(i), y(i), WIDE, 20, label(toggle), b -> {
                toggle.set(!toggle.on());
                Compat.label(b, label(toggle));
            }));
            i++;
        }
        for (Config.Dial dial : Config.Dial.values()) {
            add(new Slider(x(i), y(i), dial));
            i++;
        }
        add(Compat.button(width / 2 - 100, Math.min(first() + rows() * row() + 6, height - 22), 200, 20, I18n.get("gui.done"), b -> onClose()));
    }

    private void add(Button button) {
        //? if >=1.17
        addRenderableWidget(button);
        //? else
        //~ addButton(button);
        //? end
    }

    private void add(Slider slider) {
        //? if >=1.17
        addRenderableWidget(slider);
        //? else
        //~ addButton(slider);
        //? end
    }

    private static String label(Config.Toggle toggle) {
        return name(toggle.key) + ": " + I18n.get(toggle.on() ? "options.on" : "options.off");
    }

    // Three columns where they fit, two on a narrow window
    private int columns() {
        return width >= 3 * WIDE + 20 ? 3 : 2;
    }

    private int rows() {
        int all = Config.Toggle.values().length + Config.Dial.values().length;
        return (all + columns() - 1) / columns();
    }

    private int x(int i) {
        int n = columns();
        return width / 2 - (n * WIDE + (n - 1) * 6) / 2 + i % n * (WIDE + 6);
    }

    private int y(int i) {
        return first() + i / columns() * row();
    }

    private int first() {
        return Math.max(24, height / 2 - (rows() * row() + 28) / 2);
    }

    // Rows move closer together on a low window, so the button below stays free
    private int row() {
        return Math.max(16, Math.min(ROW, (height - 50) / rows()));
    }

    private int top() {
        return first() - 14;
    }

    private static String name(String key) {
        return I18n.get("options.neptuneaudio." + key);
    }

    //? if >=26.4
    //~ @Override
    //~ public void extractRenderState(GuiGraphicsExtractor graphics) {
    //~     super.extractRenderState(graphics);
    //~     graphics.centeredText(font, title, width / 2, top(), 0xFFFFFFFF);
    //~ }
    //? elif >=26.1
    //~ @Override
    //~ public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
    //~     super.extractRenderState(graphics, mouseX, mouseY, delta);
    //~     graphics.centeredText(font, title, width / 2, top(), 0xFFFFFFFF);
    //~ }
    //? elif >=1.20
    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        //? if <1.20.2
        //~ renderBackground(graphics);
        //? end
        super.render(graphics, mouseX, mouseY, delta);
        graphics.drawCenteredString(font, title, width / 2, top(), 0xFFFFFFFF);
    }
    //? elif >=1.16
    //~ @Override
    //~ public void render(PoseStack stack, int mouseX, int mouseY, float delta) {
    //~     renderBackground(stack);
    //~     super.render(stack, mouseX, mouseY, delta);
    //~     drawCenteredString(stack, font, title, width / 2, top(), 0xFFFFFF);
    //~ }
    //? else
    //~ @Override
    //~ public void render(int mouseX, int mouseY, float delta) {
    //~     renderBackground();
    //~     super.render(mouseX, mouseY, delta);
    //~     drawCenteredString(font, "NeptuneAudio", width / 2, top(), 0xFFFFFF);
    //~ }
    //? end

    @Override
    public void onClose() {
        Compat.open(before);
    }

    @Override
    public void removed() {
        Config.save();
    }

    private static final class Slider extends AbstractSliderButton {
        private final Config.Dial dial;

        private Slider(int x, int y, Config.Dial dial) {
            //? if >=1.16
            super(x, y, WIDE, 20, Compat.text(""), (dial.get() - dial.min) / (dial.max - dial.min));
            //? else
            //~ super(x, y, WIDE, 20, (dial.get() - dial.min) / (dial.max - dial.min));
            //? end
            this.dial = dial;
            updateMessage();
        }

        @Override
        protected void updateMessage() {
            String text = dial == Config.Dial.PRINTS ? Math.round(dial.get()) + " s"
                    : Math.round(dial.get() * 100.0F) + " %";
            setMessage(Compat.text(name(dial.key) + ": " + text));
        }

        @Override
        protected void applyValue() {
            float raw = dial.min + (float) value * (dial.max - dial.min);
            // Whole seconds and steps of five percent
            dial.set(dial == Config.Dial.PRINTS ? Math.round(raw) : Math.round(raw * 20.0F) / 20.0F);
        }
    }
}
