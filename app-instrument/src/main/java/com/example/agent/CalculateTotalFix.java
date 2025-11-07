package com.example.agent;

/**
 * MethodDelegation 目标：替换 public calculateTotal 实现。
 */
public class CalculateTotalFix {
    public static double calculateTotal(double price) {
        // 正确逻辑：10% 折扣
        return price - price * 0.1;
    }
}
