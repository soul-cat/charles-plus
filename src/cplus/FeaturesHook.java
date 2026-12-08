package cplus;

import java.awt.Component;
import java.lang.reflect.Method;

/** 核心层进入功能层的唯一通道：按反射调用，功能层缺失或关闭时什么都不发生。 */
final class FeaturesHook {
    private static Method entry;
    private static boolean resolved;

    private FeaturesHook() {
    }

    static void navigator(Component component) {
        resolve();
        if (entry == null) {
            return;
        }
        try {
            entry.invoke(null, component);
        } catch (ReflectiveOperationException e) {
            Guard.report("功能层", e);
        }
    }

    private static synchronized void resolve() {
        if (resolved) {
            return;
        }
        resolved = true;
        try {
            entry = Class.forName("cplus.feat.Features").getMethod("navigator", Component.class);
        } catch (ReflectiveOperationException e) {
            Log.err("功能层不可用: " + e);
        }
    }
}
