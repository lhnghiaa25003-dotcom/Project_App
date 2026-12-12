package com.nova.smart.util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;
import java.util.UUID;

/** Shared decimal and validation rules. */
public final class Rules {
    private Rules() {}

    public static BigDecimal decimal(Object value) {
        return value == null ? BigDecimal.ZERO : new BigDecimal(value.toString());
    }

    public static BigDecimal money(BigDecimal value) {
        return value.setScale(0, RoundingMode.HALF_UP);
    }

    public static long id(Map<String, Object> row, String key) {
        return ((Number) row.get(key)).longValue();
    }

    public static String text(Map<String, Object> row, String key) {
        return row.get(key) == null ? "" : row.get(key).toString();
    }

    public static void check(boolean condition, String message) {
        if (!condition) {
            throw new IllegalArgumentException(message);
        }
    }

    public static String required(Object value, String label) {
        String result = value == null ? "" : value.toString().trim();
        check(!result.isEmpty(), "Vui lòng nhập " + label + ".");
        return result;
    }

    public static BigDecimal quantity(Object value, String type) {
        BigDecimal number = decimal(value);
        check(
                number.signum() > 0 && number.stripTrailingZeros().scale() <= 3,
                "Số lượng phải > 0, tối đa 3 số lẻ.");
        check(
                !"INTEGER".equals(type) || number.stripTrailingZeros().scale() <= 0,
                "Đơn vị đếm chỉ chấp nhận số nguyên.");
        return number;
    }

    public static String code(String prefix) {
        return prefix
                + "-"
                + UUID.randomUUID().toString().replace("-", "").substring(0, 20).toUpperCase();
    }
}
