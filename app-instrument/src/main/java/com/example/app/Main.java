package com.example.app;

import com.example.thirdparty.FinalPriceCalculator;

/**
 * 演示入口：
 * 1. 先显示未修复前的结果。
 * 2. 动态安装 agent（若未通过 -javaagent 启动）。
 * 3. 再次显示修复后的结果。
 */
public class Main {
    public static void main(String[] args) {
        double price = 100.0;
        FinalPriceCalculator calc = new FinalPriceCalculator();

        boolean agentMode = System.getProperty("agentMode", "false").equalsIgnoreCase("true")
                || System.getProperty("strategy") != null; // 仍兼容旧的 -Dstrategy 用法

        if (agentMode) {
            System.out.println("[App] (Agent mode) total (fixed): " + calc.calculateTotal(price));
        } else {
            System.out.println("[App] (Plain mode) total (BUG): " + calc.calculateTotal(price));
        }
    }
}
