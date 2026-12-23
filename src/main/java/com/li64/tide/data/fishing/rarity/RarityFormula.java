package com.li64.tide.data.fishing.rarity;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.chat.Component;

import java.util.Locale;
import java.util.Optional;
import java.util.function.Function;

public record RarityFormula(int priority, String name, int color, int stars, Optional<CompiledFormula> formula, Optional<String> translationKey) {
    private static final Codec<Integer> COLOR_CODEC = Codec.STRING.comapFlatMap(color -> {
        if (!color.matches("#[0-9a-fA-F]{6}")) return DataResult.error(() -> "Expected color in #RRGGBB format");
        return DataResult.success(Integer.parseInt(color.substring(1), 16));
    }, color -> String.format(Locale.ROOT, "#%06X", color));

    public static final Codec<RarityFormula> CODEC = RecordCodecBuilder.<RarityFormula>create(instance -> instance.group(
            Codec.intRange(0, Integer.MAX_VALUE).fieldOf("priority").forGetter(RarityFormula::priority),
            Codec.STRING.fieldOf("name").forGetter(RarityFormula::name),
            COLOR_CODEC.fieldOf("color").forGetter(RarityFormula::color),
            Codec.intRange(0, Integer.MAX_VALUE).fieldOf("stars").forGetter(RarityFormula::stars),
            CompiledFormula.CODEC.optionalFieldOf("formula").forGetter(RarityFormula::formula),
            Codec.STRING.optionalFieldOf("translation_key").forGetter(RarityFormula::translationKey)
    ).apply(instance, RarityFormula::new)).comapFlatMap(rarity -> rarity.name().isBlank() ? DataResult.error(() -> "Rarity name cannot be blank") : DataResult.success(rarity), Function.identity());

    public Component displayName() {
        return translationKey.<Component>map(key -> Component.translatableWithFallback(key, name)).orElseGet(() -> Component.literal(name));
    }

    public double evaluate(double luck, Function<String, Double> attributes) {
        return formula.map(value -> value.expression().evaluate(luck, attributes)).orElse(0.0);
    }

    public record CompiledFormula(String source, RarityExpression expression) {
        private static final Codec<CompiledFormula> CODEC = Codec.STRING.comapFlatMap(source -> {
            try { return DataResult.success(new CompiledFormula(source, RarityExpression.compile(source))); }
            catch (IllegalArgumentException e) { return DataResult.error(e::getMessage); }
        }, CompiledFormula::source);
    }
}
