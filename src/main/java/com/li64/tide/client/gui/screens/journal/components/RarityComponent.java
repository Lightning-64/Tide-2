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

    private final FishRarity rarity;

    public RarityComponent(FishRarity rarity) {
        this.rarity = rarity;
    }

    @Override
    public void render(@NotNull GuiGraphics graphics, Font font, int x, int y, int mouseX, int mouseY, float partialTick) {
        Component name = rarity.getName().copy().withStyle(style -> style.withColor(rarity.getColor()));
        renderRarity(graphics, font, STAR, name, rarity.getNumStars(), x, y, AREA_WIDTH, 9, true);
    }

    public static void renderRarity(GuiGraphics graphics, Font font, ResourceLocation texture, Component prefix, int stars, int x, int y, int maxWidth, int starSpacing, boolean centered) {
        if (stars > 0) prefix = prefix.copy().append(" (");
        int prefixWidth = font.width(prefix);
        String suffix = stars > 0 ? ")" : "";
        int suffixWidth = font.width(suffix);
        int fullWidth = prefixWidth + stars * starSpacing + suffixWidth;
        boolean compact = stars > 7 || fullWidth * 0.9f > maxWidth;
        String count = "x" + stars;
        int starsWidth = compact ? starSpacing + font.width(count) : stars * starSpacing;
        int totalWidth = prefixWidth + starsWidth + suffixWidth;
        float scale = Math.min(1f, (float) maxWidth / Math.max(1, totalWidth));
        float offset = centered ? (maxWidth - totalWidth * scale) / 2f : 0;

        graphics.pose().pushPose();
        graphics.pose().translate(x + offset, y, 0);
        graphics.pose().scale(scale, scale, 1f);
        graphics.drawString(font, prefix, 0, 0, TEXT_COLOR, false);
        int shownStars = compact ? 1 : stars;
        for (int i = 0; i < shownStars; i++) graphics.blit(texture, prefixWidth + i * starSpacing, 0, 0, 0, 7, 6, 7, 6);
        if (compact) graphics.drawString(font, count, prefixWidth + starSpacing, 0, TEXT_COLOR, false);
        graphics.drawString(font, suffix, prefixWidth + starsWidth, 0, TEXT_COLOR, false);
        graphics.pose().popPose();
    }

    @Override
    public int getRequiredHeight() {
        return 9;
    }
}
