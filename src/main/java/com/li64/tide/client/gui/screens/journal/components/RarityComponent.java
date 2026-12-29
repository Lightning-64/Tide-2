package com.li64.tide.client.gui.screens.journal.components;

import com.li64.tide.Tide;
import com.li64.tide.client.gui.screens.journal.ProfileComponent;
import com.li64.tide.data.journal.FishRarity;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

public class RarityComponent extends ProfileComponent {
    private static final ResourceLocation STAR = Tide.resource("textures/gui/journal/star_note.png");

    private static final int MAX_VISIBLE_STARS = 7;
    private static final float MIN_READABLE_SCALE = 0.9f;
    private static final int STAR_WIDTH = 7;
    private static final int STAR_HEIGHT = 6;
    private static final int JOURNAL_STAR_SPACING = 9;
    private static final int LINE_HEIGHT = 9;

    private final FishRarity rarity;

    public RarityComponent(FishRarity rarity) {
        this.rarity = rarity;
    }

    @Override
    public void render(@NotNull GuiGraphics graphics, Font font, int x, int y, int mouseX, int mouseY, float partialTick) {
        renderRarity(graphics, font, STAR, rarity, x, y, AREA_WIDTH, JOURNAL_STAR_SPACING, true);
    }

    /// Resolve the current rarity once and compact stars when a full row would be hard to read.
    public static void renderRarity(GuiGraphics graphics, Font font, ResourceLocation texture, FishRarity rarity, int x, int y, int maxWidth, int starSpacing, boolean centered) {
        var definition = rarity.definition().orElse(null);
        int stars = definition == null ? 0 : definition.stars();
        int color = definition == null ? 0x969696 : definition.color();
        Component name = definition == null ? Component.literal(rarity.id().toString()) : definition.displayName();
        var prefix = name.copy().withStyle(style -> style.withColor(color));
        if (!centered) prefix = Component.translatable("journal.rarity.title").append(": ").append(prefix);
        if (stars > 0) prefix.append(" (");
        int prefixWidth = font.width(prefix);
        String suffix = stars > 0 ? ")" : "";
        int suffixWidth = font.width(suffix);
        long fullWidth = prefixWidth + (long) stars * starSpacing + suffixWidth;
        boolean compact = stars > 0 && (stars > MAX_VISIBLE_STARS || fullWidth * MIN_READABLE_SCALE > maxWidth);
        String count = compact ? "x" + stars : "";
        int starsWidth = compact ? starSpacing + font.width(count) : stars * starSpacing;
        int totalWidth = prefixWidth + starsWidth + suffixWidth;
        float scale = Math.min(1f, (float) maxWidth / Math.max(1, totalWidth));
        float offset = centered ? (maxWidth - totalWidth * scale) / 2f : 0;

        graphics.pose().pushPose();
        graphics.pose().translate(x + offset, y, 0);
        graphics.pose().scale(scale, scale, 1f);
        graphics.drawString(font, prefix, 0, 0, TEXT_COLOR, false);
        int shownStars = compact ? 1 : stars;
        for (int starIndex = 0; starIndex < shownStars; starIndex++) graphics.blit(texture, prefixWidth + starIndex * starSpacing, 0, 0, 0, STAR_WIDTH, STAR_HEIGHT, STAR_WIDTH, STAR_HEIGHT);
        if (compact) graphics.drawString(font, count, prefixWidth + starSpacing, 0, TEXT_COLOR, false);
        graphics.drawString(font, suffix, prefixWidth + starsWidth, 0, TEXT_COLOR, false);
        graphics.pose().popPose();
    }

    @Override
    public int getRequiredHeight() { return LINE_HEIGHT; }
}
