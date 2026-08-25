/*
 * Author: xixiaobei
 * GitHub: https://github.com/xixiaobei-bei/NoTapTapAntiaddiction
 * Free for learning/research. Commercial use prohibited.
 */
package com.xixiaobei.notaptapantiaddiction;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage.LoadPackageParam;
import java.lang.reflect.Field;
import java.util.Map;

public class MainHook implements IXposedHookLoadPackage {

    private static final String TAG = "[NoTapTap] ";
    private static final int PROTECTED_VAL = 3600;

    private static void log(String msg) {
        XposedBridge.log(TAG + msg);
    }

    private static void safeHook(Runnable hook, String name) {
        try {
            hook.run();
            log("已注册: " + name);
        } catch (Throwable t) {
            log("注册失败 " + name + ": " + t.getMessage());
        }
    }

    @Override
    public void handleLoadPackage(final LoadPackageParam lpparam) {
        log("===== 模块已加载: " + lpparam.packageName + " =====");

        safeHook(new Runnable() { @Override public void run() { hookOnNext(lpparam); } }, "AntiAddictionImpl$9.onNext");
        safeHook(new Runnable() { @Override public void run() { hookNotifyAntiAddictionMessage(lpparam); } }, "AntiAddictionImpl.notifyAntiAddictionMessage");
        safeHook(new Runnable() { @Override public void run() { hookGetRemainTime(lpparam); } }, "CheckPlayResult.getRemainTime");
    }

    private void hookOnNext(LoadPackageParam lpparam) {
        XposedHelpers.findAndHookMethod(
                "com.tapsdk.antiaddiction.AntiAddictionImpl$9",
                lpparam.classLoader, "onNext",
                "com.tapsdk.antiaddiction.entities.TwoTuple",
                new XC_MethodHook() {
                    @Override
                    protected void beforeHookedMethod(MethodHookParam param) {
                        try {
                            Object twoTuple = param.args[0];
                            if (twoTuple == null) return;

                            Field sp = twoTuple.getClass().getDeclaredField("secondParam");
                            sp.setAccessible(true);
                            Object result = sp.get(twoTuple);
                            if (result == null) return;

                            Field rt = result.getClass().getDeclaredField("remainTime");
                            rt.setAccessible(true);
                            int remain = rt.getInt(result);
                            log("Hook1: 原始 remainTime = " + remain);

                            if (remain <= 0) {
                                rt.setInt(result, PROTECTED_VAL);
                                log("Hook1: 修改 remainTime " + remain + " → " + PROTECTED_VAL);
                            }
                        } catch (Throwable t) {
                            log("Hook1 异常: " + t.getMessage());
                        }
                    }
                }
        );
    }

    private void hookNotifyAntiAddictionMessage(LoadPackageParam lpparam) {
        XposedHelpers.findAndHookMethod(
                "com.tapsdk.antiaddiction.AntiAddictionImpl",
                lpparam.classLoader, "notifyAntiAddictionMessage",
                int.class, Map.class,
                new XC_MethodHook() {
                    @Override
                    protected void beforeHookedMethod(MethodHookParam param) {
                        try {
                            int code = (int) param.args[0];
                            log("Hook2: 原始 code = " + code + " (0x" + Integer.toHexString(code) + ")");
                            if (code == 0x406) {
                                param.args[0] = 0x1f4;
                                log("===== 修改 1030 → 500 =====");
                            }
                        } catch (Throwable t) {
                            log("Hook2 异常: " + t.getMessage());
                        }
                    }
                }
        );
    }

    private void hookGetRemainTime(LoadPackageParam lpparam) {
        try {
            XposedHelpers.findAndHookMethod(
                    "com.tapsdk.antiaddiction.entities.CheckPlayResult",
                    lpparam.classLoader, "getRemainTime",
                    new XC_MethodHook() {
                        @Override
                        protected void afterHookedMethod(MethodHookParam param) {
                            try {
                                int result = (int) param.getResult();
                                if (result <= 0) {
                                    log("Hook3: getRemainTime 返回 " + result + "，强制返回 " + PROTECTED_VAL);
                                    param.setResult(PROTECTED_VAL);
                                }
                            } catch (Throwable t) {
                                log("Hook3 异常: " + t.getMessage());
                            }
                        }
                    }
            );
        } catch (Throwable t) {
            log("Hook3 注册失败 (可能方法不存在): " + t.getMessage());
        }
    }
}