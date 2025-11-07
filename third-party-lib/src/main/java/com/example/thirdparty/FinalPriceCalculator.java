package com.example.thirdparty;

/**
 * 模拟第三方库中的一个无法修改的 final 类。
 * 需求：我们稍后要通过 Java Agent + Byte Buddy 修复其内部逻辑。
 */
public final class FinalPriceCalculator {

    /**
     * 私有的折扣计算逻辑（有 Bug）。
     * 现在错误地返回 50% 折扣，而业务真正需要的是 10%。
     */
    private double computeDiscount(double price) {
        // BUG: 错误折扣逻辑
        return price * 0.5; // 期望: price * 0.1
    }

    /**
     * 公共方法，依赖私有方法导致错误总价。
     */
    public double calculateTotal(double price) {
        return price - computeDiscount(price);
    }

    /**
     * 演示：格式化输出（非必须，可被拦截或保持不变）。
     */
    public String formatTotal(double price) {
        return String.format("Total=%.2f", calculateTotal(price));
    }
}
