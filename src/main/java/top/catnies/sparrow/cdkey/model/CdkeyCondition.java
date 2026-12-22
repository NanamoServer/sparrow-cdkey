package top.catnies.sparrow.cdkey.model;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.math.BigDecimal;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public record CdkeyCondition(@NotNull String left, @NotNull Operator operator, @NotNull String right, @Nullable String reason) {
    // 先匹配完整变量, 变量内部的符号就不会被当成运算符或原因分隔符
    private static final Pattern TOKEN = Pattern.compile("%[^%\\s][^%]*%|\\s(==|!=|>=|<=|>|<|\\|)(?=\\s|$)");

    @NotNull
    public static CdkeyCondition parse(@NotNull String line) {
        Matcher matcher = TOKEN.matcher(line);
        Operator operator = null;
        int operatorStart = 0;
        int rightStart = 0;
        int rightEnd = line.length();
        String reason = null;
        while (matcher.find()) {
            String symbol = matcher.group(1);
            if (symbol == null) continue;
            if (symbol.equals("|")) {
                rightEnd = matcher.start();
                reason = line.substring(matcher.end()).strip();
                break;
            }
            // 只有第一个运算符生效, 后面的留在右值里
            if (operator == null) {
                operator = Operator.fromSymbol(symbol);
                operatorStart = matcher.start();
                rightStart = matcher.end();
            }
        }
        if (operator == null) throw new IllegalArgumentException("Condition has no operator: " + line);

        String left = line.substring(0, operatorStart).strip();
        String right = line.substring(rightStart, rightEnd).strip();
        if (left.isEmpty() || right.isEmpty()) throw new IllegalArgumentException("Condition is missing a value: " + line);
        return new CdkeyCondition(left, operator, right, reason == null || reason.isEmpty() ? null : reason);
    }

    @NotNull
    public String text() {
        String expression = this.left + " " + this.operator.symbol + " " + this.right;
        return this.reason == null ? expression : expression + " | " + this.reason;
    }

    public boolean test(@NotNull String left, @NotNull String right) {
        BigDecimal leftNumber = number(left);
        BigDecimal rightNumber = number(right);
        // 两边都是数字时 10 和 10.0 相等
        if (leftNumber != null && rightNumber != null) {
            int order = leftNumber.compareTo(rightNumber);
            return switch (this.operator) {
                case EQUAL -> order == 0;
                case NOT_EQUAL -> order != 0;
                case GREATER -> order > 0;
                case GREATER_OR_EQUAL -> order >= 0;
                case LESS -> order < 0;
                case LESS_OR_EQUAL -> order <= 0;
            };
        }
        // 文本没有大小关系, 大小比较一律不满足
        return switch (this.operator) {
            case EQUAL -> left.equals(right);
            case NOT_EQUAL -> !left.equals(right);
            case GREATER, GREATER_OR_EQUAL, LESS, LESS_OR_EQUAL -> false;
        };
    }

    @Nullable
    private static BigDecimal number(@NotNull String value) {
        try {
            return new BigDecimal(value.strip());
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    public enum Operator {
        EQUAL("=="),
        NOT_EQUAL("!="),
        GREATER(">"),
        GREATER_OR_EQUAL(">="),
        LESS("<"),
        LESS_OR_EQUAL("<=");

        private final String symbol;

        Operator(@NotNull String symbol) {
            this.symbol = symbol;
        }

        @NotNull
        private static Operator fromSymbol(@NotNull String symbol) {
            for (Operator operator : values()) {
                if (operator.symbol.equals(symbol)) return operator;
            }
            throw new IllegalArgumentException("Unknown operator: " + symbol);
        }
    }
}