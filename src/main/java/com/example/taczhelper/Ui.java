package com.example.taczhelper;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

/** 独自デザインの画面パーツ（バニラのボタン画像は一切使わず、全部コードで描く） */
public final class Ui {
    public static final int TEXT = 0xFFEAF0FF;
    public static final int SUB = 0xFF8C96B8;
    public static final int ACCENT = 0xFFFF6A3D;
    public static final int ACCENT2 = 0xFF8A5CFF;
    public static final int GOOD = 0xFF3DDC84;
    public static final int BAD = 0xFFFF4D6A;
    public static final int INK = 0xFF0B0E1C;
    public static final int PANEL2 = 0xFF1E2548;
    public static final int LINE = 0xFF2D3766;

    public static int mix(int a, int b, float t) {
        t = Math.max(0f, Math.min(1f, t));
        int ar = (a >> 16) & 255, ag = (a >> 8) & 255, ab = a & 255;
        int br = (b >> 16) & 255, bg = (b >> 8) & 255, bb = b & 255;
        int r = (int) (ar + (br - ar) * t), g = (int) (ag + (bg - ag) * t), bl = (int) (ab + (bb - ab) * t);
        return 0xFF000000 | (r << 16) | (g << 8) | bl;
    }

    /** 横方向のグラデーション */
    public static void hGradient(GuiGraphics g, int x, int y, int w, int h, int c1, int c2) {
        for (int i = 0; i < w; i += 2) {
            g.fill(x + i, y, Math.min(x + w, x + i + 2), y + h, mix(c1, c2, i / (float) w));
        }
    }

    // ---------------- ボタン ----------------
    public static class Button extends AbstractWidget {
        private final String label;
        private final int color;
        private final Runnable action;
        private float hover = 0f;

        public Button(int x, int y, int w, int h, String label, int color, Runnable action) {
            super(x, y, w, h, Component.literal(label));
            this.label = label;
            this.color = color;
            this.action = action;
        }

        @Override
        public void renderWidget(GuiGraphics g, int mx, int my, float pt) {
            hover += ((isHoveredOrFocused() ? 1f : 0f) - hover) * 0.35f;
            int x = getX(), y = getY(), w = getWidth(), h = getHeight();
            g.fill(x, y, x + w, y + h, mix(INK, color, 0.35f + 0.35f * hover));
            g.fill(x + 1, y + 1, x + w - 1, y + h - 1, mix(PANEL2, color, 0.20f + 0.45f * hover));
            g.fill(x + 1, y + 1, x + 4, y + h - 1, color);
            Font f = Minecraft.getInstance().font;
            g.drawCenteredString(f, label, x + w / 2 + 2, y + (h - 8) / 2, TEXT);
        }

        @Override
        public void onClick(double mx, double my) {
            action.run();
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput out) {
            this.defaultButtonNarrationText(out);
        }
    }

    // ---------------- 左のタブ ----------------
    public static class TabButton extends AbstractWidget {
        private final String label;
        private final boolean selected;
        private final Runnable action;
        private float hover = 0f;

        public TabButton(int x, int y, int w, int h, String label, boolean selected, Runnable action) {
            super(x, y, w, h, Component.literal(label));
            this.label = label;
            this.selected = selected;
            this.action = action;
        }

        @Override
        public void renderWidget(GuiGraphics g, int mx, int my, float pt) {
            hover += ((isHoveredOrFocused() ? 1f : 0f) - hover) * 0.35f;
            int x = getX(), y = getY(), w = getWidth(), h = getHeight();
            int bg = selected ? mix(PANEL2, ACCENT2, 0.55f) : mix(0xFF10142A, PANEL2, hover);
            g.fill(x, y, x + w, y + h, bg);
            if (selected) {
                g.fill(x, y, x + 3, y + h, ACCENT);
            }
            Font f = Minecraft.getInstance().font;
            g.drawString(f, label, x + 10 + (int) (hover * 2), y + (h - 8) / 2, selected ? 0xFFFFFFFF : mix(SUB, TEXT, hover), false);
        }

        @Override
        public void onClick(double mx, double my) {
            if (!selected) action.run();
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput out) {
            this.defaultButtonNarrationText(out);
        }
    }

    // ---------------- ON/OFF ----------------
    public static class Toggle extends AbstractWidget {
        private final BooleanSupplier get;
        private final Consumer<Boolean> set;
        private float anim;

        public Toggle(int x, int y, int w, int h, BooleanSupplier get, Consumer<Boolean> set) {
            super(x, y, w, h, Component.empty());
            this.get = get;
            this.set = set;
            this.anim = get.getAsBoolean() ? 1f : 0f;
        }

        @Override
        public void renderWidget(GuiGraphics g, int mx, int my, float pt) {
            boolean on = get.getAsBoolean();
            anim += ((on ? 1f : 0f) - anim) * 0.35f;
            int x = getX(), y = getY(), w = getWidth(), h = getHeight();
            g.fill(x, y, x + w, y + h, INK);
            g.fill(x + 1, y + 1, x + w - 1, y + h - 1, mix(PANEL2, GOOD, anim * 0.8f));
            int knob = h - 6;
            int kx = x + 3 + (int) ((w - knob - 6) * anim);
            g.fill(kx, y + 3, kx + knob, y + 3 + knob, 0xFFFFFFFF);
            Font f = Minecraft.getInstance().font;
            g.drawString(f, on ? "ON" : "OFF", on ? x + 6 : x + w - 20, y + (h - 8) / 2, on ? 0xFF062B16 : SUB, false);
        }

        @Override
        public void onClick(double mx, double my) {
            set.accept(!get.getAsBoolean());
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput out) {
            this.defaultButtonNarrationText(out);
        }
    }

    // ---------------- 選択肢（< 名前 >）----------------
    public static class Choice extends AbstractWidget {
        private final String[] options;
        private final IntSupplier get;
        private final IntConsumer set;

        public Choice(int x, int y, int w, int h, String[] options, IntSupplier get, IntConsumer set) {
            super(x, y, w, h, Component.empty());
            this.options = options;
            this.get = get;
            this.set = set;
        }

        @Override
        public void renderWidget(GuiGraphics g, int mx, int my, float pt) {
            int x = getX(), y = getY(), w = getWidth(), h = getHeight();
            boolean hov = isHoveredOrFocused();
            g.fill(x, y, x + w, y + h, hov ? ACCENT2 : LINE);
            g.fill(x + 1, y + 1, x + w - 1, y + h - 1, INK);
            Font f = Minecraft.getInstance().font;
            int ty = y + (h - 8) / 2;
            g.drawString(f, "<", x + 6, ty, ACCENT, false);
            g.drawString(f, ">", x + w - 12, ty, ACCENT, false);
            int idx = Math.max(0, Math.min(options.length - 1, get.getAsInt()));
            String text = f.plainSubstrByWidth(options[idx], w - 30);
            g.drawCenteredString(f, text, x + w / 2, ty, TEXT);
        }

        @Override
        public void onClick(double mx, double my) {
            int n = options.length;
            int idx = get.getAsInt();
            idx = (mx < getX() + getWidth() / 2.0) ? (idx - 1 + n) % n : (idx + 1) % n;
            set.accept(idx);
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput out) {
            this.defaultButtonNarrationText(out);
        }
    }

    // ---------------- 数字の入力欄 ----------------
    public static class NumberBox extends EditBox {
        private final int bx, by, bw, bh;

        public NumberBox(Font font, int x, int y, int w, int h, int value, int min, int max, IntConsumer onChange) {
            super(font, x + 6, y + (h - 8) / 2, w - 12, 8, Component.empty());
            this.bx = x;
            this.by = y;
            this.bw = w;
            this.bh = h;
            this.setBordered(false);
            this.setMaxLength(9);
            this.setValue(String.valueOf(value));
            this.setTextColor(TEXT);
            this.setFilter(s -> s.isEmpty() || s.matches("-?\\d{0,9}"));
            this.setResponder(s -> {
                try {
                    int v = Integer.parseInt(s);
                    onChange.accept(Math.max(min, Math.min(max, v)));
                } catch (NumberFormatException ignored) {
                }
            });
        }

        private boolean inBox(double mx, double my) {
            return mx >= bx && mx < bx + bw && my >= by && my < by + bh;
        }

        @Override
        public void renderWidget(GuiGraphics g, int mx, int my, float pt) {
            g.fill(bx, by, bx + bw, by + bh, isFocused() ? ACCENT : (inBox(mx, my) ? ACCENT2 : LINE));
            g.fill(bx + 1, by + 1, bx + bw - 1, by + bh - 1, INK);
            super.renderWidget(g, mx, my, pt);
        }

        @Override
        public boolean mouseClicked(double mx, double my, int button) {
            if (!inBox(mx, my)) {
                this.setFocused(false);
                return false;
            }
            double cx = Math.max(getX(), Math.min(getX() + getWidth() - 1, mx));
            super.mouseClicked(cx, getY() + 1.0, button);
            this.setFocused(true);
            return true;
        }

        @Override
        public boolean isMouseOver(double mx, double my) {
            return inBox(mx, my);
        }
    }

    private Ui() {}
}
