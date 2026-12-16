package com.example.calc;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * 四则运算工具类。
 *
 * 设计约定：
 * 1. BigDecimal 系列方法用于金额等精确计算，null 操作数抛 IllegalArgumentException；
 * 2. 除法默认保留 10 位小数、四舍五入（避免无限循环小数抛异常）；
 * 3. 除数为 0 统一抛 IllegalArgumentException（用 compareTo 判零，"0.00" 也能识别）；
 * 4. int 系列方法用 Math.xxxExact，溢出即抛 ArithmeticException，绝不返回错误结果。
 */
public final class Calculator {

    /** 除法默认小数位 */
    public static final int DEFAULT_SCALE = 10;
    /** 默认舍入模式 */
    public static final RoundingMode DEFAULT_ROUNDING = RoundingMode.HALF_UP;

    private static final String ZERO_DIVISOR_MSG = "除数不能为 0";
    private static final String NULL_OPERAND_MSG = "操作数不能为 null";

    private Calculator() {
        throw new AssertionError("工具类不允许实例化");
    }

    // ==================== BigDecimal 精确运算 ====================

    public static BigDecimal add(BigDecimal a, BigDecimal b) {
        return check(a).add(check(b));
    }

    public static BigDecimal subtract(BigDecimal a, BigDecimal b) {
        return check(a).subtract(check(b));
    }

    public static BigDecimal multiply(BigDecimal a, BigDecimal b) {
        return check(a).multiply(check(b));
    }

    public static BigDecimal divide(BigDecimal a, BigDecimal b) {
        return divide(a, b, DEFAULT_SCALE, DEFAULT_ROUNDING);
    }

    /**
     * 除法，自定义精度与舍入模式。
     *
     * @param scale 保留小数位，必须 >= 0
     * @param mode  舍入模式，不能为 null
     */
    public static BigDecimal divide(BigDecimal a, BigDecimal b, int scale, RoundingMode mode) {
        BigDecimal dividend = check(a);
        BigDecimal divisor = check(b);
        if (mode == null) {
            throw new IllegalArgumentException("舍入模式不能为 null");
        }
        if (scale < 0) {
            throw new IllegalArgumentException("小数位数不能为负数: " + scale);
        }
        if (divisor.compareTo(BigDecimal.ZERO) == 0) {
            throw new IllegalArgumentException(ZERO_DIVISOR_MSG);
        }
        return dividend.divide(divisor, scale, mode);
    }

    // ==================== String 重载（推荐入口，规避 double 构造陷阱） ====================

    public static BigDecimal add(String a, String b)      { return add(parse(a), parse(b)); }
    public static BigDecimal subtract(String a, String b) { return subtract(parse(a), parse(b)); }
    public static BigDecimal multiply(String a, String b) { return multiply(parse(a), parse(b)); }
    public static BigDecimal divide(String a, String b)   { return divide(parse(a), parse(b)); }

    public static BigDecimal divide(String a, String b, int scale, RoundingMode mode) {
        return divide(parse(a), parse(b), scale, mode);
    }

    /** 按指定精度四舍五入 */
    public static BigDecimal round(BigDecimal value, int scale) {
        if (scale < 0) {
            throw new IllegalArgumentException("小数位数不能为负数: " + scale);
        }
        return check(value).setScale(scale, DEFAULT_ROUNDING);
    }

    // ==================== int 快捷运算（溢出安全） ====================

    public static int add(int a, int b)      { return Math.addExact(a, b); }
    public static int subtract(int a, int b) { return Math.subtractExact(a, b); }
    public static int multiply(int a, int b) { return Math.multiplyExact(a, b); }

    /** 整数相除返回 double，避免 7 / 2 == 3 的截断问题 */
    public static double divide(int a, int b) {
        if (b == 0) {
            throw new IllegalArgumentException(ZERO_DIVISOR_MSG);
        }
        return (double) a / b;
    }

    /** 整除（向零取整），明确需要整数结果时使用 */
    public static int divideToInt(int a, int b) {
        if (b == 0) {
            throw new IllegalArgumentException(ZERO_DIVISOR_MSG);
        }
        return a / b;
    }

    /** 取余 */
    public static int mod(int a, int b) {
        if (b == 0) {
            throw new IllegalArgumentException(ZERO_DIVISOR_MSG);
        }
        return a % b;
    }

    // ==================== 私有辅助 ====================

    private static BigDecimal check(BigDecimal v) {
        if (v == null) {
            throw new IllegalArgumentException(NULL_OPERAND_MSG);
        }
        return v;
    }

    private static BigDecimal parse(String s) {
        if (s == null || s.trim().isEmpty()) {
            throw new IllegalArgumentException("操作数不能为空");
        }
        try {
            return new BigDecimal(s.trim());   // 字符串构造，精确
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("非法数字: " + s, e);
        }
    }
}
