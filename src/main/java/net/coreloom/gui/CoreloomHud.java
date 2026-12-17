package net.coreloom.gui;

import net.coreloom.Coreloom;
import net.coreloom.config.CoreloomConfig;
import net.coreloom.memory.OcclusionCache;
import net.coreloom.util.Stats;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;

public final class CoreloomHud {
    private static final int MARGIN = 4;
    private static final int LINE = 11;
    private static final long REBUILD_MS = 250L;

    private static float slide;

    // Текст и ширины пересобираются 10 раз в секунду, а не каждый кадр:
    // в кадре остаются только fill/drawText без строк и аллокаций.
    private static Text[] lines = new Text[0];
    private static int textWidth;
    private static long builtAt;
    private static int builtMode = -1;

    private CoreloomHud() {
    }

    public static void render(DrawContext ctx, float delta) {
        CoreloomConfig cfg = Coreloom.cfg();
        MinecraftClient mc = MinecraftClient.getInstance();
        int mode = cfg.hudMode;
        boolean visible = mode > 0 && mc.player != null && !mc.options.hudHidden;
        slide = MathHelper.lerp(Math.min(1.0f, delta * 0.2f), slide, visible ? 1.0f : 0.0f);
        if (slide < 0.02f || mode == 0) {
            return;
        }
        long now = System.currentTimeMillis();
        if (mode != builtMode || now - builtAt >= REBUILD_MS) {
            rebuild(mc.textRenderer, mode);
            builtMode = mode;
            builtAt = now;
        }
        TextRenderer tr = mc.textRenderer;
        int sw = mc.getWindow().getScaledWidth();
        int sh = mc.getWindow().getScaledHeight();
        int w = Math.min(textWidth + 20, sw - MARGIN * 2);
        int h = lines.length * LINE + 8;
        int corner = cfg.hudCorner & 3;
        int off = Math.round((1.0f - slide) * 10.0f);
        int x = (corner == 1 || corner == 3) ? sw - w - MARGIN + off : MARGIN - off;
        int y = corner >= 2 ? sh - h - MARGIN + off : MARGIN - off;
        x = Math.max(MARGIN, Math.min(x, sw - w - MARGIN));
        y = Math.max(MARGIN, Math.min(y, sh - h - MARGIN));

        ctx.fill(x, y, x + w, y + h, Theme.alpha(0x1E1E24, Math.round(0xD9 * slide)));
        ctx.fill(x, y, x + 2, y + h, Theme.alpha(Theme.ACCENT, accent()));
        int alpha = Math.round(255 * slide);
        int tx = x + 8;
        for (int i = 0; i < lines.length; i++) {
            int color = i == 0 ? Theme.TEXT : (i == 1) ? ramColor() : Theme.TEXT_DIM;
            ctx.drawText(tr, lines[i], tx, y + 4 + i * LINE, Theme.alpha(color, alpha), false);
        }
    }

    private static void rebuild(TextRenderer tr, int mode) {
        String[] raw = mode >= 2 ? detailed() : compact();
        lines = new Text[raw.length];
        int widest = 0;
        for (int i = 0; i < raw.length; i++) {
            lines[i] = Text.literal(raw[i]);
            widest = Math.max(widest, tr.getWidth(raw[i]));
        }
        textWidth = widest;
    }

    private static String[] compact() {
        return new String[]{Stats.fps + " fps · " + Stats.frameCulled() + " culled"};
    }

    private static String[] detailed() {
        return new String[]{
                Stats.fps + " fps · 1% " + Stats.lowFps + " · " + ms(),
                Stats.ramUsedMb + " / " + Stats.ramTotalMb + " MB · " + ramPercent() + "%",
                "culled " + Stats.frameEntities + " ent · " + Stats.frameBlockEntities + " be · "
                        + Stats.frameParticles + " part",
                "throttled " + Stats.THROTTLED_TICKS.get() + " ai · " + OcclusionCache.size() + " cached"
        };
    }

    private static int ramPercent() {
        int total = Stats.ramTotalMb;
        return total <= 0 ? 0 : (int) ((long) Stats.ramUsedMb * 100L / total);
    }

    private static int ramColor() {
        int pct = ramPercent();
        if (pct >= 85) {
            return 0xFFF25C5C;
        }
        return pct >= 75 ? 0xFFF5C24C : Theme.TEXT;
    }

    private static String ms() {
        int tenth = Math.round(Stats.frameMs * 10.0f);
        return (tenth / 10) + "." + Math.abs(tenth % 10) + " ms";
    }

    private static int accent() {
        float pulse = MathHelper.sin((System.currentTimeMillis() % 4000L) / 636.6f);
        return Math.round((150 + 60 * pulse) * slide);
    }
}
