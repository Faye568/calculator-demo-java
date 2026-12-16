package com.example.calc;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.math.RoundingMode;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Calculator 四则运算测试")
class CalculatorTest {

    /** BigDecimal 断言：只比数值，忽略小数位数（1.0 与 1.00 视为相等） */
    private static void assertValue(String expected, BigDecimal actual) {
        assertEquals(0, new BigDecimal(expected).compareTo(actual),
                () -> "期望值=" + expected + ", 实际值=" + actual.toPlainString());
    }

    // ---------------------------------------------------------------- 加法
    @Nested
    @DisplayName("加法")
    class AddTest {

        @ParameterizedTest(name = "[{index}] {0} + {1} = {2}")
        @CsvSource({
                "1, 2, 3",
                "0.1, 0.2, 0.3",                       // 经典浮点精度场景
                "-1, 1, 0",
                "-2.5, -2.5, -5.0",
                "0, 0, 0",
                "1.03, 0.42, 1.45",
                "99999999999999999999, 1, 100000000000000000000"  // 超出 long 范围
        })
        @DisplayName("字符串入参：结果精确")
        void addStrings(String a, String b, String expected) {
            assertValue(expected, Calculator.add(a, b));
        }

        @Test
        @DisplayName("BigDecimal 入参与字符串入参结果一致")
        void addBigDecimal() {
            assertValue("0.3", Calculator.add(new BigDecimal("0.1"), new BigDecimal("0.2")));
        }

        @Test
        @DisplayName("对照：double 相加会丢精度，BigDecimal 不会")
        void compareWithDouble() {
            assertNotEquals(0.3, 0.1 + 0.2);                       // double 的坑
            assertEquals("0.3", Calculator.add("0.1", "0.2").toPlainString());
        }

        @Test
        @DisplayName("int 相加正常")
        void addInt() {
            assertEquals(5, Calculator.add(2, 3));
            assertEquals(-1, Calculator.add(2, -3));
        }

        @Test
        @DisplayName("int 相加溢出抛 ArithmeticException")
        void addIntOverflow() {
            assertThrows(ArithmeticException.class, () -> Calculator.add(Integer.MAX_VALUE, 1));
            assertThrows(ArithmeticException.class, () -> Calculator.add(Integer.MIN_VALUE, -1));
        }
    }

    // ---------------------------------------------------------------- 减法
    @Nested
    @DisplayName("减法")
    class SubtractTest {

        @ParameterizedTest(name = "[{index}] {0} - {1} = {2}")
        @CsvSource({
                "5, 3, 2",
                "3, 5, -2",
                "1.03, 0.42, 0.61",       // double 下会得到 0.6100000000000001
                "0.3, 0.1, 0.2",
                "-1, -1, 0",
                "1.00, 0.99, 0.01"
        })
        void subtractStrings(String a, String b, String expected) {
            assertValue(expected, Calculator.subtract(a, b));
        }

        @Test
        @DisplayName("任何数减自身等于 0")
        void subtractSelf() {
            BigDecimal x = new BigDecimal("123.456");
            assertValue("0", Calculator.subtract(x, x));
        }

        @Test
        @DisplayName("int 相减溢出抛异常")
        void subtractIntOverflow() {
            assertEquals(1, Calculator.subtract(3, 2));
            assertThrows(ArithmeticException.class,
                    () -> Calculator.subtract(Integer.MIN_VALUE, 1));
        }
    }

    // ---------------------------------------------------------------- 乘法
    @Nested
    @DisplayName("乘法")
    class MultiplyTest {

        @ParameterizedTest(name = "[{index}] {0} * {1} = {2}")
        @CsvSource({
                "3, 4, 12",
                "1.15, 3, 3.45",
                "0.1, 0.1, 0.01",
                "-3, 4, -12",
                "-3, -4, 12",
                "12345.6789, 0, 0",
                "0.0001, 0.0001, 0.00000001"
        })
        void multiplyStrings(String a, String b, String expected) {
            assertValue(expected, Calculator.multiply(a, b));
        }

        @Test
        @DisplayName("乘法满足交换律")
        void commutative() {
            BigDecimal a = new BigDecimal("12.34");
            BigDecimal b = new BigDecimal("5.67");
            assertValue(Calculator.multiply(a, b).toPlainString(), Calculator.multiply(b, a));
        }

        @Test
        @DisplayName("int 相乘溢出抛异常")
        void multiplyIntOverflow() {
            assertEquals(12, Calculator.multiply(3, 4));
            assertThrows(ArithmeticException.class, () -> Calculator.multiply(100000, 100000));
        }
    }

    // ---------------------------------------------------------------- 除法
    @Nested
    @DisplayName("除法")
    class DivideTest {

        @Test
        @DisplayName("整除：10 / 4 = 2.5")
        void exactDivision() {
            assertValue("2.5", Calculator.divide("10", "4"));
        }

        @Test
        @DisplayName("无限循环小数：默认保留 10 位，不抛异常")
        void nonTerminatingDecimal() {
            BigDecimal result = Calculator.divide("10", "3");
            assertEquals(Calculator.DEFAULT_SCALE, result.scale());
            assertEquals("3.3333333333", result.toPlainString());
        }

        @ParameterizedTest(name = "[{index}] {0} / {1} 保留{2}位 {3} = {4}")
        @CsvSource({
                "10, 3, 2, HALF_UP, 3.33",
                "2, 3, 2, HALF_UP, 0.67",
                "2, 3, 2, DOWN, 0.66",
                "1, 8, 3, HALF_UP, 0.125",
                "100, 7, 2, DOWN, 14.28",
                "-10, 3, 2, HALF_UP, -3.33",
                "10, 3, 0, HALF_UP, 3"
        })
        @DisplayName("自定义精度与舍入模式")
        void divideWithScale(String a, String b, int scale, RoundingMode mode, String expected) {
            assertValue(expected, Calculator.divide(a, b, scale, mode));
        }

        @ParameterizedTest(name = "除数为 {0} 时抛异常")
        @ValueSource(strings = {"0", "0.0", "0.00", "-0.00"})
        @DisplayName("除数为 0（含 0.00）统一抛 IllegalArgumentException")
        void divideByZero(String zero) {
            IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                    () -> Calculator.divide("1", zero));
            assertEquals("除数不能为 0", ex.getMessage());
        }

        @Test
        @DisplayName("0 除以非 0 等于 0")
        void zeroDividend() {
            assertValue("0", Calculator.divide("0", "5"));
        }

        @Test
        @DisplayName("负数相除符号正确")
        void signRules() {
            assertValue("-2", Calculator.divide("-10", "5"));
            assertValue("2", Calculator.divide("-10", "-5"));
        }

        @Test
        @DisplayName("非法 scale / null 舍入模式")
        void invalidArguments() {
            assertThrows(IllegalArgumentException.class,
                    () -> Calculator.divide("1", "3", -1, RoundingMode.HALF_UP));
            assertThrows(IllegalArgumentException.class,
                    () -> Calculator.divide("1", "3", 2, null));
        }

        @Test
        @DisplayName("int 除法返回 double，不截断")
        void intDivision() {
            assertEquals(3.5, Calculator.divide(7, 2), 1e-9);
            assertEquals(3, Calculator.divideToInt(7, 2));
            assertEquals(1, Calculator.mod(7, 2));
        }

        @Test
        @DisplayName("int 除数为 0 抛 IllegalArgumentException")
        void intDivideByZero() {
            assertThrows(IllegalArgumentException.class, () -> Calculator.divide(1, 0));
            assertThrows(IllegalArgumentException.class, () -> Calculator.divideToInt(1, 0));
            assertThrows(IllegalArgumentException.class, () -> Calculator.mod(1, 0));
        }
    }

    // ---------------------------------------------------------------- 参数校验与综合
    @Nested
    @DisplayName("参数校验与综合场景")
    class ValidationTest {

        @ParameterizedTest
        @NullAndEmptySource
        @ValueSource(strings = {"   ", "abc", "1.2.3", "12a"})
        @DisplayName("非法字符串入参抛 IllegalArgumentException")
        void invalidString(String bad) {
            assertThrows(IllegalArgumentException.class, () -> Calculator.add(bad, "1"));
            assertThrows(IllegalArgumentException.class, () -> Calculator.multiply("1", bad));
        }

        @Test
        @DisplayName("null BigDecimal 抛 IllegalArgumentException")
        void nullBigDecimal() {
            BigDecimal one = BigDecimal.ONE;
            assertThrows(IllegalArgumentException.class, () -> Calculator.add(null, one));
            assertThrows(IllegalArgumentException.class, () -> Calculator.subtract(one, null));
            assertThrows(IllegalArgumentException.class, () -> Calculator.multiply(null, null));
            assertThrows(IllegalArgumentException.class, () -> Calculator.divide(one, null));
        }

        @Test
        @DisplayName("字符串两端空格可容忍")
        void trimInput() {
            assertValue("3", Calculator.add(" 1 ", " 2 "));
        }

        @Test
        @DisplayName("round：四舍五入到 2 位")
        void round() {
            assertValue("1.01", Calculator.round(new BigDecimal("1.005"), 2));
            assertValue("3.33", Calculator.round(Calculator.divide("10", "3"), 2));
            assertThrows(IllegalArgumentException.class,
                    () -> Calculator.round(BigDecimal.ONE, -1));
        }

        @Test
        @DisplayName("综合：购物金额 = 单价 * 数量 + 运费 - 优惠")
        void businessScenario() {
            BigDecimal price = new BigDecimal("19.99");
            BigDecimal qty = new BigDecimal("3");
            BigDecimal freight = new BigDecimal("8.00");
            BigDecimal coupon = new BigDecimal("5.50");

            BigDecimal total = Calculator.subtract(
                    Calculator.add(Calculator.multiply(price, qty), freight), coupon);

            assertEquals("62.47", total.toPlainString());
        }

        @Test
        @DisplayName("综合：(a + b) * c / d 链式运算")
        void chained() {
            BigDecimal r = Calculator.divide(
                    Calculator.multiply(Calculator.add("2", "3"), "4"), "8");
            assertValue("2.5", r);
        }
    }
}
