package net.coreloom.gui;

import net.coreloom.Coreloom;
import net.coreloom.config.CoreloomConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.narration.NarrationMessageBuilder;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.sound.SoundManager;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;
import java.util.function.IntConsumer;

public final class CoreloomOptionsScreen extends Screen {
    private static final int MAX_PANEL_WIDTH = 460;
    private static final int MAX_PANEL_HEIGHT = 420;
    private static final int PANEL_PADDING = 12;
    private static final int ROW_HEIGHT = 24;
    private static final int CONTROL_HEIGHT = 20;
    private static final int TAB_HEIGHT = 20;
    private static final int FOOTER_HEIGHT = 20;
    private static final int FOOTER_GAP = 6;
    private static final int DESC_HEIGHT = 36;
    private static final int SCROLLBAR_SPACE = 7;
    private static final int SCROLLBAR_WIDTH = 4;
    private static final int LIST_PADDING = 3;

    private static final int PANEL_BG = 0xCC101014;
    private static final int BORDER = 0xFF2A2A35;
    private static final int TEXT_WHITE = 0xFFFFFFFF;
    private static final int TEXT_MUTED = 0xFFA0A0A0;
    private static final int TEXT_DISABLED = 0xFF888888;
    private static final int CONTROL_BG = Theme.alpha(Theme.CARD, 0xCC);
    private static final int CONTROL_BG_HOVER = Theme.alpha(Theme.CARD_HOVER, 0xCC);
    private static final int CONTROL_BG_DISABLED = 0xCC16161A;
    private static final int CONTROL_BORDER = 0xFF3A3A46;
    private static final int CONTROL_BORDER_HOVER = 0xFF4A4A5A;
    private static final int TAB_BG = 0x3318181F;
    private static final int TAB_HOVER_BG = 0xFF1E1E26;
    private static final int TAB_ACTIVE_BG = 0xFF262630;
    private static final int ROW_HIGHLIGHT = 0x14FFFFFF;
    private static final int ACCENT_HOVER = Theme.mix(Theme.ACCENT, 0xFFFFFFFF, 0.18f);

    private static final String[] TABS = {"render", "memory", "world"};
    private static final String[] HUD_MODES = {
            "coreloom.hud.mode.off", "coreloom.hud.mode.compact", "coreloom.hud.mode.detailed"
    };
    private static final String[] HUD_CORNERS = {
            "coreloom.hud.corner.tl", "coreloom.hud.corner.tr",
            "coreloom.hud.corner.bl", "coreloom.hud.corner.br"
    };

    private final Screen parent;
    private CoreloomConfig draft;
    private int tab;
    private boolean closed;

    private int panelX;
    private int panelY;
    private int panelW;
    private int panelH;
    private int tabY;
    private int contentX;
    private int contentY;
    private int contentW;
    private int contentH;
    private int rowW;
    private int rowLabelW;
    private int controlX;
    private int controlW;
    private int descY;
    private int footerY;

    private final List<RowEntry> rows = new ArrayList<>();
    private float scroll;
    private float scrollTarget;
    private boolean draggingScrollbar;
    private int hoveredRow = -1;
    private float hoverTime;
    private float descFade = 1.0f;

    public CoreloomOptionsScreen() {
        this(null);
    }

    public CoreloomOptionsScreen(Screen parent) {
        super(Text.translatable("coreloom.name"));
        this.parent = parent;
        this.draft = Coreloom.cfg().copy();
    }

    public int tab() {
        return tab;
    }

    public void selectTab(int index) {
        int next = MathHelper.clamp(index, 0, TABS.length - 1);
        if (next == tab) {
            return;
        }
        tab = next;
        resetListState();
        rebuildRows();
    }

    @Override
    protected void init() {
        layout();
        hoveredRow = -1;
        hoverTime = 0f;
        descFade = 1f;
        draggingScrollbar = false;
        clearChildren();
        buildTabs();
        buildFooter();
        rebuildRows();
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public void renderBackground(DrawContext ctx) {
        super.renderBackground(ctx);
        ctx.fill(0, 0, width, height, 0x66000000);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        renderBackground(ctx);
        drawPanel(ctx);
        super.render(ctx, mouseX, mouseY, delta);
        updateScrollAndHover(mouseX, mouseY, delta);
        drawList(ctx, mouseX, mouseY, delta);
        drawScrollbar(ctx, mouseX, mouseY);
        drawDescription(ctx);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double amount) {
        if (maxScroll() > 0 && inside(mouseX, mouseY, contentX, contentY, contentW, contentH)) {
            scrollTarget = MathHelper.clamp(scrollTarget - (float) amount * ROW_HEIGHT, 0f, maxScroll());
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && maxScroll() > 0 && inside(mouseX, mouseY,
                scrollbarX() - 3, contentY, SCROLLBAR_WIDTH + 7, contentH)) {
            draggingScrollbar = true;
            scrollToMouse(mouseY);
            return true;
        }
        if (button == 0 && inside(mouseX, mouseY, contentX, contentY, contentW, contentH)) {
            int index = rowAt(mouseX, mouseY);
            if (index >= 0 && rows.get(index).widget.mouseClicked(mouseX, mouseY, button)) {
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (draggingScrollbar) {
            scrollToMouse(mouseY);
            return true;
        }
        for (RowEntry entry : rows) {
            if (entry.widget.mouseDragged(mouseX, mouseY, button, deltaX, deltaY)) {
                return true;
            }
        }
        return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (draggingScrollbar) {
            draggingScrollbar = false;
            return true;
        }
        for (RowEntry entry : rows) {
            if (entry.widget.mouseReleased(mouseX, mouseY, button)) {
                return true;
            }
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public void close() {
        if (closed) {
            return;
        }
        closed = true;
        applyAndSave();
        if (client != null) {
            client.setScreen(parent);
        }
    }

    private void layout() {
        panelW = Math.max(120, Math.min(width - 32, MAX_PANEL_WIDTH));
        panelH = Math.max(150, Math.min(height - 16, MAX_PANEL_HEIGHT));
        panelX = (width - panelW) / 2;
        panelY = (height - panelH) / 2;

        tabY = panelY + 27;
        contentX = panelX + PANEL_PADDING;
        contentW = panelW - PANEL_PADDING * 2;
        contentY = tabY + TAB_HEIGHT + 5;
        footerY = panelY + panelH - 9 - FOOTER_HEIGHT;
        descY = footerY - 6 - DESC_HEIGHT;
        contentH = Math.max(16, descY - 6 - contentY);

        rowW = contentW - SCROLLBAR_SPACE;
        rowLabelW = Math.round(rowW * 0.62f);
        controlW = Math.max(48, Math.round(rowW * 0.35f));
        controlX = contentX + rowW - controlW;
    }

    private void buildTabs() {
        int optionsW = panelW - PANEL_PADDING * 2;
        int gap = 3;
        int tabW = (optionsW - gap * (TABS.length - 1)) / TABS.length;
        int x = panelX + PANEL_PADDING;
        for (int i = 0; i < TABS.length; i++) {
            int w = (i == TABS.length - 1) ? (panelX + panelW - PANEL_PADDING - x) : tabW;
            addDrawableChild(new TabButton(x, tabY, w, TAB_HEIGHT, i));
            x += w + gap;
        }
    }

    private void buildFooter() {
        int optionsW = panelW - PANEL_PADDING * 2;
        int buttonW = (optionsW - FOOTER_GAP) / 2;
        int x = panelX + PANEL_PADDING;
        addDrawableChild(new FooterButton(x, footerY, buttonW, FOOTER_HEIGHT,
                Text.translatable("coreloom.button.reset"), false, this::resetDraft));
        addDrawableChild(new FooterButton(x + buttonW + FOOTER_GAP, footerY, optionsW - buttonW - FOOTER_GAP,
                FOOTER_HEIGHT, Text.translatable("coreloom.button.done"), true, this::close));
    }

    private void rebuildRows() {
        rows.clear();
        draggingScrollbar = false;
        switch (tab) {
            case 0 -> buildRenderRows();
            case 1 -> buildMemoryRows();
            default -> buildWorldRows();
        }
        refreshEnabled();
        clampScroll();
        layoutRowPositions();
    }

    private void buildRenderRows() {
        toggle("coreloom.opt.occlusion", draft.occlusionCulling, v -> draft.occlusionCulling = v, null);
        toggle("coreloom.opt.entity", draft.entityCulling, v -> draft.entityCulling = v, null);
        toggle("coreloom.opt.blockEntity", draft.blockEntityCulling, v -> draft.blockEntityCulling = v, null);
        toggle("coreloom.opt.particles", draft.particleCulling, v -> draft.particleCulling = v, null);
        slider("coreloom.opt.maxParticles", 200, 4000, draft.maxParticles,
                v -> draft.maxParticles = (int) v, () -> draft.particleCulling);
        slider("coreloom.opt.entityDist", 0, 128, draft.entityRenderDistance,
                v -> draft.entityRenderDistance = (int) v, () -> draft.entityCulling);
        slider("coreloom.opt.particleTickDist", 0, 256, draft.particleTickDistance,
                v -> draft.particleTickDistance = (int) v, null);
        cycle("coreloom.opt.hudMode", draft.hudMode, HUD_MODES, v -> draft.hudMode = v);
        cycle("coreloom.opt.hudCorner", draft.hudCorner, HUD_CORNERS, v -> draft.hudCorner = v);
    }

    private void buildMemoryRows() {
        toggle("coreloom.opt.blockCache", draft.blockCache, v -> draft.blockCache = v, null);
        toggle("coreloom.opt.stringIntern", draft.stringIntern, v -> draft.stringIntern = v, null);
        slider("coreloom.opt.cacheTtl", 20, 600, draft.cacheTtl,
                v -> draft.cacheTtl = (int) v, () -> draft.blockCache);
    }

    private void buildWorldRows() {
        toggle("coreloom.opt.throttle", draft.entityThrottle, v -> draft.entityThrottle = v, null);
        toggle("coreloom.opt.protectBosses", draft.protectBosses, v -> draft.protectBosses = v,
                () -> draft.entityThrottle);
        slider("coreloom.opt.throttleDist", 24, 96, draft.throttleDistance,
                v -> draft.throttleDistance = (int) v, () -> draft.entityThrottle);
        slider("coreloom.opt.nearDist", 8, 48, draft.nearDistance,
                v -> draft.nearDistance = (int) v, () -> draft.entityThrottle);
    }

    private void toggle(String key, boolean value, Consumer<Boolean> sink, BooleanSupplier enabled) {
        ToggleRow widget = new ToggleRow(controlX, 0, controlW, CONTROL_HEIGHT, value, v -> {
            sink.accept(v);
            refreshEnabled();
        });
        rows.add(new RowEntry(key, widget, enabled));
    }

    private void cycle(String key, int value, String[] optionKeys, IntConsumer sink) {
        CycleRow widget = new CycleRow(controlX, 0, controlW, CONTROL_HEIGHT, value, optionKeys, v -> {
            sink.accept(v);
            refreshEnabled();
        });
        rows.add(new RowEntry(key, widget, null));
    }

    private void slider(String key, double min, double max, double value, DoubleConsumer sink,
                        BooleanSupplier enabled) {
        SliderRow widget = new SliderRow(controlX, 0, controlW, CONTROL_HEIGHT, min, max, value, v -> {
            sink.accept(v);
            refreshEnabled();
        });
        rows.add(new RowEntry(key, widget, enabled));
    }

    private void refreshEnabled() {
        for (RowEntry entry : rows) {
            entry.widget.active = entry.enabled == null || entry.enabled.getAsBoolean();
        }
    }

    private void resetDraft() {
        draft = new CoreloomConfig();
        draft.sanitize();
        resetListState();
        rebuildRows();
    }

    private void resetListState() {
        scroll = 0f;
        scrollTarget = 0f;
        hoveredRow = -1;
        hoverTime = 0f;
        descFade = 1f;
        draggingScrollbar = false;
    }

    private void applyAndSave() {
        draft.sanitize();
        CoreloomConfig next = draft.copy();
        Coreloom.setConfig(next);
    }

    private void layoutRowPositions() {
        int base = contentY + LIST_PADDING - Math.round(scroll);
        for (int i = 0; i < rows.size(); i++) {
            RowEntry entry = rows.get(i);
            entry.widget.setX(controlX);
            entry.widget.setY(base + i * ROW_HEIGHT + (ROW_HEIGHT - CONTROL_HEIGHT) / 2);
        }
    }

    private int maxScroll() {
        int total = LIST_PADDING * 2 + rows.size() * ROW_HEIGHT;
        return Math.max(0, total - contentH);
    }

    private void clampScroll() {
        float max = maxScroll();
        scrollTarget = MathHelper.clamp(scrollTarget, 0f, max);
        scroll = MathHelper.clamp(scroll, 0f, max);
    }

    private void updateScrollAndHover(int mouseX, int mouseY, float delta) {
        if (scroll != scrollTarget) {
            float speed = Math.min(1f, delta * 0.35f);
            scroll = MathHelper.lerp(speed, scroll, scrollTarget);
            if (Math.abs(scrollTarget - scroll) < 0.05f) {
                scroll = scrollTarget;
            }
        }
        layoutRowPositions();
        int hover = rowAt(mouseX, mouseY);
        if (hover != hoveredRow) {
            hoveredRow = hover;
            hoverTime = 0f;
            descFade = 0f;
        } else {
            hoverTime += delta;
            descFade = MathHelper.lerp(Math.min(1f, delta * 0.4f), descFade, 1f);
        }
    }

    private int rowAt(double mouseX, double mouseY) {
        if (!inside(mouseX, mouseY, contentX, contentY, rowW, contentH)) {
            return -1;
        }
        float rel = (float) (mouseY - (contentY + LIST_PADDING - scroll));
        if (rel < 0f) {
            return -1;
        }
        int index = (int) (rel / ROW_HEIGHT);
        return index >= 0 && index < rows.size() ? index : -1;
    }

    private void drawPanel(DrawContext ctx) {
        ctx.fill(panelX, panelY, panelX + panelW, panelY + panelH, PANEL_BG);
        ctx.drawBorder(panelX, panelY, panelW, panelH, BORDER);
        ctx.fill(panelX + 8, panelY + 9, panelX + 10, panelY + 20, Theme.ACCENT);
        TextRenderer tr = textRenderer;
        ctx.drawTextWithShadow(tr, title, panelX + 15, panelY + 10, TEXT_WHITE);
        String subtitle = Text.translatable("coreloom.subtitle").getString();
        int subW = tr.getWidth(subtitle);
        int titleEnd = panelX + 15 + tr.getWidth(title) + 10;
        if (panelX + panelW - 12 - subW > titleEnd) {
            ctx.drawTextWithShadow(tr, subtitle, panelX + panelW - 12 - subW, panelY + 11, TEXT_MUTED);
        }
    }

    private void drawList(DrawContext ctx, int mouseX, int mouseY, float delta) {
        boolean inList = inside(mouseX, mouseY, contentX, contentY, contentW, contentH);
        int base = contentY + LIST_PADDING - Math.round(scroll);
        ctx.enableScissor(contentX, contentY, contentX + contentW, contentY + contentH);
        if (hoveredRow >= 0) {
            int top = base + hoveredRow * ROW_HEIGHT;
            ctx.fill(contentX, top, contentX + rowW, top + ROW_HEIGHT, ROW_HIGHLIGHT);
            ctx.fill(contentX, top, contentX + 2, top + ROW_HEIGHT, Theme.ACCENT);
        }
        for (int i = 0; i < rows.size(); i++) {
            int top = base + i * ROW_HEIGHT;
            if (top + ROW_HEIGHT < contentY || top > contentY + contentH) {
                continue;
            }
            drawRowLabel(ctx, rows.get(i), contentX + 4, top + (ROW_HEIGHT - 8) / 2,
                    rowLabelW - 4, hoveredRow == i);
        }
        int mx = inList ? mouseX : -1;
        int my = inList ? mouseY : -1;
        for (int i = 0; i < rows.size(); i++) {
            int top = base + i * ROW_HEIGHT;
            if (top + ROW_HEIGHT < contentY || top > contentY + contentH) {
                continue;
            }
            rows.get(i).widget.render(ctx, mx, my, delta);
        }
        ctx.disableScissor();
    }

    private void drawRowLabel(DrawContext ctx, RowEntry entry, int x, int y, int width, boolean hovered) {
        TextRenderer tr = textRenderer;
        String text = entry.label;
        int color = entry.widget.active ? TEXT_WHITE : TEXT_DISABLED;
        int textW = tr.getWidth(text);
        if (textW <= width) {
            ctx.drawTextWithShadow(tr, text, x, y, color);
            return;
        }
        ctx.enableScissor(x, y - 2, x + width, y + tr.fontHeight + 2);
        if (hovered) {
            int dots = tr.getWidth("...");
            int overflow = textW - width + dots;
            float cycle = overflow * 2f + 28f;
            float phase = (hoverTime * 28f) % cycle;
            float offset;
            if (phase < overflow) {
                offset = phase;
            } else if (phase < overflow + 14f) {
                offset = overflow;
            } else if (phase < overflow * 2f + 14f) {
                offset = overflow - (phase - overflow - 14f);
            } else {
                offset = 0f;
            }
            ctx.drawTextWithShadow(tr, text, x - Math.round(offset), y, color);
        } else {
            int avail = Math.max(0, width - tr.getWidth("..."));
            ctx.drawTextWithShadow(tr, tr.trimToWidth(text, avail) + "...", x, y, color);
        }
        ctx.disableScissor();
    }

    private void drawScrollbar(DrawContext ctx, int mouseX, int mouseY) {
        if (maxScroll() <= 0) {
            return;
        }
        int x = scrollbarX();
        ctx.fill(x, contentY, x + SCROLLBAR_WIDTH, contentY + contentH, 0x55101014);
        int thumbH = thumbHeight();
        int thumbY = thumbY(thumbH);
        boolean hot = draggingScrollbar
                || inside(mouseX, mouseY, x - 2, thumbY, SCROLLBAR_WIDTH + 4, thumbH);
        ctx.fill(x, thumbY, x + SCROLLBAR_WIDTH, thumbY + thumbH, hot ? Theme.ACCENT : 0xFF3A3A46);
    }

    private void drawDescription(DrawContext ctx) {
        TextRenderer tr = textRenderer;
        ctx.fill(contentX, descY, contentX + contentW, descY + DESC_HEIGHT, PANEL_BG);
        ctx.drawBorder(contentX, descY, contentW, DESC_HEIGHT, BORDER);
        ctx.fill(contentX + 6, descY + 7, contentX + 8, descY + DESC_HEIGHT - 7, Theme.ACCENT);
        Text body = Text.translatable("coreloom.gui.hint");
        if (hoveredRow >= 0 && hoveredRow < rows.size()) {
            RowEntry entry = rows.get(hoveredRow);
            boolean truncated = tr.getWidth(entry.label) > rowLabelW - 4;
            body = truncated
                    ? Text.translatable("coreloom.gui.desc.full", entry.label, entry.description)
                    : entry.description;
        }
        int textX = contentX + 14;
        int textW = Math.max(10, contentW - 22);
        List<OrderedText> lines = tr.wrapLines(body, textW);
        int lineStep = tr.fontHeight + 1;
        int maxLines = Math.max(1, (DESC_HEIGHT - 4) / lineStep);
        int shown = Math.min(lines.size(), maxLines);
        int startY = descY + (DESC_HEIGHT - shown * lineStep) / 2;
        int alpha = Math.round(90f + 165f * MathHelper.clamp(descFade, 0f, 1f));
        int color = (alpha << 24) | 0xFFFFFF;
        for (int i = 0; i < shown; i++) {
            ctx.drawTextWithShadow(tr, lines.get(i), textX, startY + i * lineStep, color);
        }
    }

    private int scrollbarX() {
        return contentX + contentW - SCROLLBAR_WIDTH;
    }

    private int thumbHeight() {
        int total = LIST_PADDING * 2 + rows.size() * ROW_HEIGHT;
        if (total <= contentH || contentH <= 0) {
            return contentH;
        }
        return Math.min(contentH, Math.max(18, Math.round(contentH * (contentH / (float) total))));
    }

    private int thumbY(int thumbH) {
        int max = maxScroll();
        if (max <= 0 || contentH <= thumbH) {
            return contentY;
        }
        float progress = MathHelper.clamp(scroll / max, 0f, 1f);
        return contentY + Math.round((contentH - thumbH) * progress);
    }

    private void scrollToMouse(double mouseY) {
        int max = maxScroll();
        if (max <= 0) {
            return;
        }
        int thumbH = thumbHeight();
        float span = Math.max(1f, contentH - thumbH);
        float t = MathHelper.clamp((float) (mouseY - contentY - thumbH * 0.5f) / span, 0f, 1f);
        scrollTarget = t * max;
        scroll = scrollTarget;
        layoutRowPositions();
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && my >= y && mx < x + w && my < y + h;
    }

    private static void chevron(DrawContext ctx, int cx, int cy, boolean left, int color) {
        for (int i = 0; i < 4; i++) {
            int px = left ? cx + i : cx - i;
            ctx.fill(px, cy - 1 - i, px + 1, cy - i, color);
            ctx.fill(px, cy + i, px + 1, cy + 1 + i, color);
        }
    }

    private final class RowEntry {
        private final String label;
        private final Text description;
        private final RowWidget widget;
        private final BooleanSupplier enabled;

        private RowEntry(String optionKey, RowWidget widget, BooleanSupplier enabled) {
            this.label = Text.translatable(optionKey).getString();
            this.description = Text.translatable("coreloom.gui.desc." + optionKey.substring("coreloom.opt.".length()));
            this.widget = widget;
            this.enabled = enabled;
        }
    }

    private abstract class RowWidget extends ClickableWidget {
        RowWidget(int x, int y, int width, int height) {
            super(x, y, width, height, Text.empty());
        }

        @Override
        public void playDownSound(SoundManager manager) {
            MinecraftClient.getInstance().getSoundManager()
                    .play(PositionedSoundInstance.master(SoundEvents.UI_BUTTON_CLICK, 1.0F));
        }

        @Override
        public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
            return false;
        }

        @Override
        protected void appendClickableNarrations(NarrationMessageBuilder builder) {
            appendDefaultNarrations(builder);
        }
    }

    private final class ToggleRow extends RowWidget {
        private final Consumer<Boolean> sink;
        private boolean value;
        private float anim;

        ToggleRow(int x, int y, int width, int height, boolean initial, Consumer<Boolean> sink) {
            super(x, y, width, height);
            this.value = initial;
            this.sink = sink;
        }

        @Override
        public void onClick(double mouseX, double mouseY) {
            value = !value;
            sink.accept(value);
        }

        @Override
        protected void renderButton(DrawContext ctx, int mouseX, int mouseY, float delta) {
            anim = MathHelper.lerp(Math.min(1f, delta * 0.35f), anim, active && isHovered() ? 1f : 0f);
            int bg;
            int border;
            if (!active) {
                bg = CONTROL_BG_DISABLED;
                border = BORDER;
            } else if (value) {
                bg = Theme.mix(Theme.ACCENT, ACCENT_HOVER, anim);
                border = bg;
            } else {
                bg = Theme.mix(CONTROL_BG, CONTROL_BG_HOVER, anim);
                border = Theme.mix(CONTROL_BORDER, CONTROL_BORDER_HOVER, anim);
            }
            ctx.fill(getX(), getY(), getX() + width, getY() + height, bg);
            ctx.drawBorder(getX(), getY(), width, height, border);
            Text label = Text.translatable(value ? "coreloom.value.on" : "coreloom.value.off");
            ctx.drawCenteredTextWithShadow(textRenderer, label, getX() + width / 2,
                    getY() + (height - 8) / 2, active ? TEXT_WHITE : TEXT_DISABLED);
        }
    }

    private final class CycleRow extends RowWidget {
        private final Text[] options;
        private final IntConsumer sink;
        private int value;
        private float anim;

        CycleRow(int x, int y, int width, int height, int initial, String[] keys, IntConsumer sink) {
            super(x, y, width, height);
            this.options = new Text[keys.length];
            for (int i = 0; i < keys.length; i++) {
                this.options[i] = Text.translatable(keys[i]);
            }
            this.value = options.length == 0 ? 0 : Math.floorMod(initial, options.length);
            this.sink = sink;
        }

        @Override
        public void onClick(double mouseX, double mouseY) {
            if (options.length == 0) {
                return;
            }
            value = (value + 1) % options.length;
            sink.accept(value);
        }

        @Override
        protected void renderButton(DrawContext ctx, int mouseX, int mouseY, float delta) {
            anim = MathHelper.lerp(Math.min(1f, delta * 0.35f), anim, isHovered() ? 1f : 0f);
            ctx.fill(getX(), getY(), getX() + width, getY() + height,
                    Theme.mix(CONTROL_BG, CONTROL_BG_HOVER, anim));
            ctx.drawBorder(getX(), getY(), width, height, Theme.mix(CONTROL_BORDER, Theme.ACCENT, anim));
            int arrow = Theme.mix(CONTROL_BORDER_HOVER, Theme.ACCENT, anim);
            chevron(ctx, getX() + 9, getY() + height / 2, true, arrow);
            chevron(ctx, getX() + width - 9, getY() + height / 2, false, arrow);
            String text = options.length == 0 ? "" : options[value].getString();
            int maxW = Math.max(8, width - 28);
            if (textRenderer.getWidth(text) > maxW) {
                text = textRenderer.trimToWidth(text, Math.max(0, maxW - textRenderer.getWidth("..."))) + "...";
            }
            ctx.drawCenteredTextWithShadow(textRenderer, text, getX() + width / 2,
                    getY() + (height - 8) / 2, TEXT_WHITE);
        }
    }

    private final class SliderRow extends RowWidget {
        private final double min;
        private final double max;
        private final DoubleConsumer sink;
        private double value;
        private boolean dragging;
        private float anim;

        SliderRow(int x, int y, int width, int height, double min, double max, double value,
                  DoubleConsumer sink) {
            super(x, y, width, height);
            this.min = min;
            this.max = max;
            this.value = MathHelper.clamp(value, min, max);
            this.sink = sink;
        }

        @Override
        public void onClick(double mouseX, double mouseY) {
            dragging = true;
            setFromMouse(mouseX);
        }

        @Override
        public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
            if (!active || !dragging || button != 0) {
                return false;
            }
            setFromMouse(mouseX);
            return true;
        }

        @Override
        public boolean mouseReleased(double mouseX, double mouseY, int button) {
            if (dragging && button == 0) {
                dragging = false;
                return true;
            }
            return super.mouseReleased(mouseX, mouseY, button);
        }

        private void setFromMouse(double mouseX) {
            int trackX = getX() + 8;
            int trackW = Math.max(1, width - 16);
            double t = MathHelper.clamp((mouseX - trackX) / trackW, 0.0, 1.0);
            double next = MathHelper.clamp(min + Math.round((max - min) * t), min, max);
            if (next != value) {
                value = next;
                sink.accept(value);
            }
        }

        @Override
        protected void renderButton(DrawContext ctx, int mouseX, int mouseY, float delta) {
            anim = MathHelper.lerp(Math.min(1f, delta * 0.35f), anim, active && isHovered() ? 1f : 0f);
            if (active) {
                ctx.fill(getX(), getY(), getX() + width, getY() + height,
                        Theme.mix(CONTROL_BG, CONTROL_BG_HOVER, anim));
                ctx.drawBorder(getX(), getY(), width, height, Theme.mix(CONTROL_BORDER, Theme.ACCENT, anim));
            } else {
                ctx.fill(getX(), getY(), getX() + width, getY() + height, CONTROL_BG_DISABLED);
                ctx.drawBorder(getX(), getY(), width, height, BORDER);
            }
            double norm = max <= min ? 0.0 : (value - min) / (max - min);
            int trackX = getX() + 8;
            int trackW = Math.max(1, width - 16);
            int trackY = getY() + height - 5;
            ctx.fill(trackX, trackY, trackX + trackW, trackY + 2, Theme.TRACK);
            int fillW = (int) Math.round(trackW * norm);
            int fillColor = active ? Theme.ACCENT : TEXT_DISABLED;
            if (fillW > 0) {
                ctx.fill(trackX, trackY, trackX + fillW, trackY + 2, fillColor);
            }
            int knobX = MathHelper.clamp(trackX + fillW - 1, trackX, trackX + trackW - 2);
            ctx.fill(knobX, trackY - 2, knobX + 2, trackY + 4, active ? TEXT_WHITE : TEXT_DISABLED);
            ctx.drawCenteredTextWithShadow(textRenderer, Long.toString(Math.round(value)),
                    getX() + width / 2, getY() + 3, active ? TEXT_WHITE : TEXT_DISABLED);
        }
    }

    private final class TabButton extends ClickableWidget {
        private final int index;
        private float anim;

        TabButton(int x, int y, int width, int height, int index) {
            super(x, y, width, height, Text.translatable("coreloom.tab." + TABS[index]));
            this.index = index;
        }

        @Override
        public void onClick(double mouseX, double mouseY) {
            selectTab(index);
        }

        @Override
        public void playDownSound(SoundManager manager) {
            MinecraftClient.getInstance().getSoundManager()
                    .play(PositionedSoundInstance.master(SoundEvents.UI_BUTTON_CLICK, 1.0F));
        }

        @Override
        protected void renderButton(DrawContext ctx, int mouseX, int mouseY, float delta) {
            boolean selected = tab == index;
            anim = MathHelper.lerp(Math.min(1f, delta * 0.35f), anim, isHovered() ? 1f : 0f);
            int bg = selected ? TAB_ACTIVE_BG : Theme.mix(TAB_BG, TAB_HOVER_BG, anim);
            int fg = selected ? TEXT_WHITE : Theme.mix(TEXT_MUTED, TEXT_WHITE, anim);
            ctx.fill(getX(), getY(), getX() + width, getY() + height, bg);
            ctx.drawBorder(getX(), getY(), width, height, BORDER);
            if (selected) {
                ctx.fill(getX() + 1, getY() + height - 3, getX() + width - 1, getY() + height - 1, Theme.ACCENT);
            }
            int textY = getY() + (height - 8) / 2 - (selected ? 1 : 0);
            ctx.drawCenteredTextWithShadow(textRenderer, getMessage(), getX() + width / 2, textY, fg);
        }

        @Override
        protected void appendClickableNarrations(NarrationMessageBuilder builder) {
            appendDefaultNarrations(builder);
        }
    }

    private final class FooterButton extends ClickableWidget {
        private final boolean primary;
        private final Runnable action;
        private float anim;

        FooterButton(int x, int y, int width, int height, Text message, boolean primary, Runnable action) {
            super(x, y, width, height, message);
            this.primary = primary;
            this.action = action;
        }

        @Override
        public void onClick(double mouseX, double mouseY) {
            action.run();
        }

        @Override
        public void playDownSound(SoundManager manager) {
            MinecraftClient.getInstance().getSoundManager()
                    .play(PositionedSoundInstance.master(SoundEvents.UI_BUTTON_CLICK, 1.0F));
        }

        @Override
        protected void renderButton(DrawContext ctx, int mouseX, int mouseY, float delta) {
            anim = MathHelper.lerp(Math.min(1f, delta * 0.35f), anim, isHovered() ? 1f : 0f);
            int bg = primary
                    ? Theme.mix(Theme.ACCENT, ACCENT_HOVER, anim)
                    : Theme.mix(CONTROL_BG, CONTROL_BG_HOVER, anim);
            int border = primary
                    ? Theme.mix(Theme.ACCENT, ACCENT_HOVER, anim)
                    : Theme.mix(CONTROL_BORDER, Theme.ACCENT, anim);
            ctx.fill(getX(), getY(), getX() + width, getY() + height, bg);
            ctx.drawBorder(getX(), getY(), width, height, border);
            ctx.drawCenteredTextWithShadow(textRenderer, getMessage(), getX() + width / 2,
                    getY() + (height - 8) / 2, TEXT_WHITE);
        }

        @Override
        protected void appendClickableNarrations(NarrationMessageBuilder builder) {
            appendDefaultNarrations(builder);
        }
    }
}
