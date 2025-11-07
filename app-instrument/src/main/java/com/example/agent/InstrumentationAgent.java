package com.example.agent;

import net.bytebuddy.ByteBuddy;
import net.bytebuddy.asm.Advice;
import net.bytebuddy.implementation.MethodDelegation;
import net.bytebuddy.matcher.ElementMatchers;
import java.lang.instrument.ClassDefinition;

import java.lang.instrument.Instrumentation;

import static net.bytebuddy.matcher.ElementMatchers.named;
import static net.bytebuddy.matcher.ElementMatchers.none;

/**
 * Java Agent：支持 premain 与 agentmain，两种策略：修复 private 方法 或 拦截 public 方法。
 */
public class InstrumentationAgent {

    private static volatile boolean ACTIVE = false;
    public static boolean isActive() { return ACTIVE; }

    public static void premain(String agentArgs, Instrumentation inst) {
        install(agentArgs, inst);
    }

    public static void agentmain(String agentArgs, Instrumentation inst) {
        install(agentArgs, inst);
    }

    private static void install(String agentArgs, Instrumentation inst) {
        String strategy = System.getProperty("strategy", "private"); // default strategy
        System.out.println("[Agent] Installing. strategy=" + strategy);

        try {
            Class<?> target = Class.forName("com.example.thirdparty.FinalPriceCalculator");
            byte[] newBytes;
            if ("private".equalsIgnoreCase(strategy)) {
                newBytes = new ByteBuddy()
                        .redefine(target)
                        .visit(Advice.to(DiscountAdvice.class).on(named("computeDiscount")))
                        .make()
                        .getBytes();
            } else {
                newBytes = new ByteBuddy()
                        .redefine(target)
                        .method(named("calculateTotal"))
                        .intercept(MethodDelegation.to(CalculateTotalFix.class))
                        .make()
                        .getBytes();
            }
            inst.redefineClasses(new ClassDefinition(target, newBytes));
            System.out.println("[Agent] Class redefined successfully: " + target.getName());
            ACTIVE = true;
        } catch (Exception e) {
            System.err.println("[Agent] Failed to redefine target class: " + e);
        }
    }

    /**
     * Advice 方式：修改 private 方法返回值。
     */
    public static class DiscountAdvice {
        @Advice.OnMethodExit
        static void exit(@Advice.Argument(0) double price, @Advice.Return(readOnly = false) double returned) {
            returned = price * 0.1; // 修复成 10% 折扣
        }
    }
}
