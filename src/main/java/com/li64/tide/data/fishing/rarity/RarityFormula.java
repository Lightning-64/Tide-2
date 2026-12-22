package com.li64.tide.data.fishing.rarity;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;

import java.util.function.Function;

public final class RarityFormula {
    public static final Codec<RarityFormula> CODEC = Codec.STRING.comapFlatMap(RarityFormula::parse, RarityFormula::formula).fieldOf("formula").codec();

    private final String formula;
    private final RarityExpression expression;

    private RarityFormula(String formula) {
        this.formula = formula;
        this.expression = RarityExpression.compile(formula);
    }

    private static DataResult<RarityFormula> parse(String formula) {
        try { return DataResult.success(new RarityFormula(formula)); }
        catch (IllegalArgumentException e) { return DataResult.error(e::getMessage); }
    }

    public String formula() {
        return formula;
    }

    public double evaluate(double luck, Function<String, Double> attributes) {
        return expression.evaluate(luck, attributes);
    }
}
