package com.buffy.fortuna;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import org.joml.Matrix4f;

public final class FortunaRender {

    private FortunaRender() {
    }

    public static void roundedRect(GuiGraphics g, int x1, int y1, int x2, int y2, int radius, int top, int bottom) {
        int h = y2 - y1;
        if (h <= 0 || x2 <= x1) {
            return;
        }
        radius = Math.min(radius, Math.min(h / 2, (x2 - x1) / 2));
        for (int y = y1; y < y2; y++) {
            int d = Math.min(y - y1, y2 - 1 - y);
            int inset = d >= radius ? 0 : radius - (int) Math.round(Math.sqrt(radius * radius - (radius - 1 - d) * (radius - 1 - d)));
            int color = lerpColor(top, bottom, (float) (y - y1) / (float) Math.max(1, h - 1));
            g.fill(x1 + inset, y, x2 - inset, y + 1, color);
        }
    }

    public static void roundedRect(GuiGraphics g, int x1, int y1, int x2, int y2, int radius, int color) {
        roundedRect(g, x1, y1, x2, y2, radius, color, color);
    }

    public static void card(GuiGraphics g, int x1, int y1, int x2, int y2, int radius, int border, int top, int bottom) {
        roundedRect(g, x1, y1, x2, y2, radius, border);
        roundedRect(g, x1 + 1, y1 + 1, x2 - 1, y2 - 1, Math.max(1, radius - 1), top, bottom);
    }

    public static void hexGrid(GuiGraphics g, int x1, int y1, int x2, int y2, float size, int color) {
        if (x2 <= x1 || y2 <= y1) {
            return;
        }
        g.enableScissor(x1, y1, x2, y2);
        Matrix4f m = g.pose().last().pose();
        BufferBuilder b = begin(g, VertexFormat.Mode.QUADS);
        float dx = size * 1.5f;
        float dy = (float) (Math.sqrt(3.0) * size);
        int cols = (int) Math.ceil((x2 - x1) / dx) + 2;
        int rows = (int) Math.ceil((y2 - y1) / dy) + 2;
        for (int i = -1; i < cols; i++) {
            for (int j = -1; j < rows; j++) {
                float cx = x1 + i * dx;
                float cy = y1 + j * dy + (i % 2 == 0 ? 0.0f : dy * 0.5f);
                for (int k = 0; k < 6; k++) {
                    double a = Math.toRadians(60.0 * k);
                    double c = Math.toRadians(60.0 * (k + 1));
                    segment(b, m, cx + (float) Math.cos(a) * size, cy + (float) Math.sin(a) * size,
                            cx + (float) Math.cos(c) * size, cy + (float) Math.sin(c) * size, 0.5f, color);
                }
            }
        }
        end();
        g.disableScissor();
    }

    public static void diamondGrid(GuiGraphics g, int x1, int y1, int x2, int y2, int spacing, int color) {
        if (x2 <= x1 || y2 <= y1 || spacing <= 0) {
            return;
        }
        g.enableScissor(x1, y1, x2, y2);
        Matrix4f m = g.pose().last().pose();
        BufferBuilder b = begin(g, VertexFormat.Mode.QUADS);
        int h = y2 - y1;
        for (int x = x1 - h; x < x2; x += spacing) {
            segment(b, m, x, y1, x + h, y2, 0.5f, color);
            segment(b, m, x, y2, x + h, y1, 0.5f, color);
        }
        end();
        g.disableScissor();
    }

    public static void segmentRing(GuiGraphics g, float cx, float cy, float rInner, float rOuter, int segments, float fillFraction, int baseColor, int litColor) {
        if (segments <= 0) {
            return;
        }
        fillFraction = Math.max(0.0f, Math.min(1.0f, fillFraction));
        Matrix4f m = g.pose().last().pose();
        BufferBuilder b = begin(g, VertexFormat.Mode.QUADS);
        float step = 360.0f / segments;
        float gap = Math.min(2.2f, step * 0.35f);
        for (int i = 0; i < segments; i++) {
            float a0 = i * step + gap * 0.5f;
            float a1 = (i + 1) * step - gap * 0.5f;
            int col = ((i + 0.5f) / segments <= fillFraction) ? litColor : baseColor;
            double r0 = Math.toRadians(a0);
            double r1 = Math.toRadians(a1);
            float s0 = (float) Math.sin(r0);
            float c0 = (float) Math.cos(r0);
            float s1 = (float) Math.sin(r1);
            float c1 = (float) Math.cos(r1);
            vertex(b, m, cx + s0 * rOuter, cy - c0 * rOuter, col);
            vertex(b, m, cx + s1 * rOuter, cy - c1 * rOuter, col);
            vertex(b, m, cx + s1 * rInner, cy - c1 * rInner, col);
            vertex(b, m, cx + s0 * rInner, cy - c0 * rInner, col);
        }
        end();
    }

    public static void diamond(GuiGraphics g, float cx, float cy, float r, int color) {
        triangle(g, cx, cy - r, cx + r, cy, cx - r, cy, color);
        triangle(g, cx, cy + r, cx - r, cy, cx + r, cy, color);
    }

    public static void arc(GuiGraphics g, float cx, float cy, float rInner, float rOuter, float startDeg, float sweepDeg, int color) {
        if (sweepDeg <= 0.0f) {
            return;
        }
        sweepDeg = Math.min(sweepDeg, 360.0f);
        int steps = Math.max(2, Math.round(sweepDeg / 2.0f));
        Matrix4f m = g.pose().last().pose();
        BufferBuilder b = begin(g, VertexFormat.Mode.TRIANGLE_STRIP);
        for (int i = 0; i <= steps; i++) {
            float f = (float) i / (float) steps;
            double a = Math.toRadians(startDeg + sweepDeg * f);
            float sx = (float) Math.sin(a);
            float cyv = (float) Math.cos(a);
            vertex(b, m, cx + sx * rOuter, cy - cyv * rOuter, color);
            vertex(b, m, cx + sx * rInner, cy - cyv * rInner, color);
        }
        end();
    }

    public static void disc(GuiGraphics g, float cx, float cy, float r, int color) {
        arc(g, cx, cy, 0.0f, r, 0.0f, 360.0f, color);
    }

    public static void tickRing(GuiGraphics g, float cx, float cy, float rInner, float rOuter, int count, int majorEvery, int color, int majorColor) {
        Matrix4f m = g.pose().last().pose();
        BufferBuilder b = begin(g, VertexFormat.Mode.QUADS);
        for (int i = 0; i < count; i++) {
            boolean major = i % majorEvery == 0;
            int c = major ? majorColor : color;
            float ri = major ? rInner - 1.5f : rInner;
            float ro = major ? rOuter + 1.0f : rOuter;
            float tw = major ? 0.9f : 0.5f;
            double a = Math.toRadians(360.0 * i / (float) count);
            float s = (float) Math.sin(a);
            float co = (float) Math.cos(a);
            float ox = co * tw;
            float oy = s * tw;
            vertex(b, m, cx + s * ro + ox, cy - co * ro + oy, c);
            vertex(b, m, cx + s * ri + ox, cy - co * ri + oy, c);
            vertex(b, m, cx + s * ri - ox, cy - co * ri - oy, c);
            vertex(b, m, cx + s * ro - ox, cy - co * ro - oy, c);
        }
        end();
    }

    public static void pointer(GuiGraphics g, float cx, float cy, float rBase, float rTip, float halfWidth, float angleDeg, int color) {
        double a = Math.toRadians(angleDeg);
        float s = (float) Math.sin(a);
        float co = (float) Math.cos(a);
        float bx = cx + s * rBase;
        float by = cy - co * rBase;
        float tx = cx + s * rTip;
        float ty = cy - co * rTip;
        triangle(g, bx, by, tx + co * halfWidth, ty + s * halfWidth, tx - co * halfWidth, ty - s * halfWidth, color);
    }

    public static void triangle(GuiGraphics g, float x1, float y1, float x2, float y2, float x3, float y3, int color) {
        Matrix4f m = g.pose().last().pose();
        BufferBuilder b = begin(g, VertexFormat.Mode.QUADS);
        vertex(b, m, x1, y1, color);
        vertex(b, m, x2, y2, color);
        vertex(b, m, x3, y3, color);
        vertex(b, m, x3, y3, color);
        end();
    }

    public static int chanceColor(float percent) {
        float t = Math.min(1.0f, (float) Math.sqrt(Math.max(0.0f, percent) / 100.0f));
        int r = (int) (232.0f + -156.0f * t);
        int gg = (int) (59.0f + 158.0f * t);
        int bb = (int) (59.0f + 41.0f * t);
        return 0xFF000000 | r << 16 | gg << 8 | bb;
    }

    public static int lerpColor(int a, int b, float t) {
        if (a == b) {
            return a;
        }
        t = Math.max(0.0f, Math.min(1.0f, t));
        int aa = lerpChannel(a >>> 24, b >>> 24, t);
        int rr = lerpChannel(a >> 16 & 0xFF, b >> 16 & 0xFF, t);
        int gg = lerpChannel(a >> 8 & 0xFF, b >> 8 & 0xFF, t);
        int bb = lerpChannel(a & 0xFF, b & 0xFF, t);
        return aa << 24 | rr << 16 | gg << 8 | bb;
    }

    private static int lerpChannel(int a, int b, float t) {
        return (int) (a + (b - a) * t) & 0xFF;
    }

    private static BufferBuilder begin(GuiGraphics g, VertexFormat.Mode mode) {
        g.flush();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder b = Tesselator.getInstance().getBuilder();
        b.begin(mode, DefaultVertexFormat.POSITION_COLOR);
        return b;
    }

    private static void end() {
        Tesselator.getInstance().end();
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }

    private static void segment(BufferBuilder b, Matrix4f m, float x1, float y1, float x2, float y2, float halfWidth, int color) {
        float dx = x2 - x1;
        float dy = y2 - y1;
        float len = (float) Math.sqrt(dx * dx + dy * dy);
        if (len < 1.0E-4f) {
            return;
        }
        float nx = -dy / len * halfWidth;
        float ny = dx / len * halfWidth;
        vertex(b, m, x1 + nx, y1 + ny, color);
        vertex(b, m, x2 + nx, y2 + ny, color);
        vertex(b, m, x2 - nx, y2 - ny, color);
        vertex(b, m, x1 - nx, y1 - ny, color);
    }

    private static void vertex(BufferBuilder b, Matrix4f m, float x, float y, int argb) {
        b.vertex(m, x, y, 0.0f)
                .color((argb >> 16) & 0xFF, (argb >> 8) & 0xFF, argb & 0xFF, (argb >>> 24) & 0xFF)
                .endVertex();
    }
}
