package com.li64.tide.data.fishing.rarity;

import java.util.function.DoubleBinaryOperator;
import java.util.function.Function;
import java.util.regex.Pattern;

public final class RarityExpression {
    private final Node expression;

    private RarityExpression(Node expression) {
        this.expression = expression;
    }

    public static RarityExpression compile(String formula) {
        if (formula.length() > 512) throw new IllegalArgumentException("Formula is too long");
        Parser parser = new Parser(formula);
        Node expression = parser.parseSum();
        parser.skipSpaces();
        if (parser.position != formula.length()) throw parser.error("Unexpected text");
        return new RarityExpression(expression);
    }

    public double evaluate(double luck, Function<String, Double> attributes) {
        return expression.evaluate(luck, attributes);
    }

    private interface Node {
        double evaluate(double luck, Function<String, Double> attributes);
    }

    private static Node combine(Node left, Node right, DoubleBinaryOperator operation) {
        return (luck, attributes) -> operation.applyAsDouble(left.evaluate(luck, attributes), right.evaluate(luck, attributes));
    }

    private static final class Parser {
        private static final Pattern NUMBER = Pattern.compile("\\d*\\.?\\d+");
        private static final Pattern IDENTIFIER = Pattern.compile("[a-zA-Z_]+");
        private static final Pattern ATTRIBUTE_ID = Pattern.compile("[a-z0-9_.-]+:[a-z0-9_./-]+");

        private final String input;
        private int position;

        private Parser(String input) {
            this.input = input;
        }

        private Node parseSum() {
            Node result = parseProduct();
            while (true) {
                if (consume("+")) {
                    result = combine(result, parseProduct(), Double::sum);
                    continue;
                }
                if (consume("-")) {
                    result = combine(result, parseProduct(), (left, right) -> left - right);
                    continue;
                }
                return result;
            }
        }

        private Node parseProduct() {
            Node result = parseFactor();
            while (true) {
                if (consume("*")) {
                    result = combine(result, parseFactor(), (left, right) -> left * right);
                    continue;
                }
                if (consume("/")) {
                    result = combine(result, parseFactor(), (left, right) -> left / right);
                    continue;
                }
                return result;
            }
        }

        private Node parseFactor() {
            if (consume("+")) return parseFactor();
            if (consume("-")) {
                Node operand = parseFactor();
                return (luck, attributes) -> -operand.evaluate(luck, attributes);
            }

            Node base = parsePrimary();
            if (consume("^")) return combine(base, parseFactor(), Math::pow);
            return base;
        }

        private Node parsePrimary() {
            if (consume("(")) {
                Node value = parseSum();
                require(")");
                return value;
            }

            String literal = read(NUMBER);
            if (literal != null) {
                double number = Double.parseDouble(literal);
                if (!Double.isFinite(number)) throw error("Invalid number");
                return (luck, attributes) -> number;
            }

            String identifier = read(IDENTIFIER);
            if (identifier == null) throw error("Expected a number, variable or function");
            return switch (identifier) {
                case "luck" -> (luck, attributes) -> luck;
                case "attribute" -> parseAttribute();
                case "sqrt" -> {
                    require("(");
                    Node value = parseSum();
                    require(")");
                    yield (luck, attributes) -> Math.sqrt(value.evaluate(luck, attributes));
                }
                case "min" -> parsePair(Math::min);
                case "max" -> parsePair(Math::max);
                case "pow" -> parsePair(Math::pow);
                default -> throw error("Unknown variable or function: " + identifier);
            };
        }

        private Node parsePair(DoubleBinaryOperator operation) {
            require("(");
            Node first = parseSum();
            require(",");
            Node second = parseSum();
            require(")");
            return combine(first, second, operation);
        }

        private Node parseAttribute() {
            require("(");
            require("\"");
            String attributeId = read(ATTRIBUTE_ID);
            if (attributeId == null || !input.startsWith("\"", position)) throw error("Expected an attribute ID such as minecraft:luck");
            position++;
            require(")");
            return (luck, attributes) -> attributes.apply(attributeId);
        }

        private String read(Pattern pattern) {
            var matcher = pattern.matcher(input).region(position, input.length());
            if (!matcher.lookingAt()) return null;
            position = matcher.end();
            return matcher.group();
        }

        private void skipSpaces() {
            while (position < input.length() && Character.isWhitespace(input.charAt(position))) position++;
        }

        private boolean consume(String token) {
            skipSpaces();
            if (!input.startsWith(token, position)) return false;
            position += token.length();
            return true;
        }

        private void require(String token) {
            if (!consume(token)) throw error("Expected '" + token + "'");
        }

        private IllegalArgumentException error(String message) {
            return new IllegalArgumentException(message + " at position " + position);
        }
    }
}
