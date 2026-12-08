package cplus.feat;

import cplus.Log;
import java.awt.Component;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseListener;
import java.lang.reflect.Field;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;
import javax.swing.JComponent;

/** 接管一个导航器（序列表或结构树）：换掉原生鼠标适配器，注册快捷键，纳入标记色维护。 */
final class Navigator {
    private static final String ADAPTER_PACKAGE = "com.charlesproxy.gui.session.";
    private static final Set<Component> DONE = Collections.newSetFromMap(new IdentityHashMap<>());

    private Navigator() {
    }

    static void decorate(Component component) {
        if (!DONE.add(component)) {
            return;
        }
        Object navigator = navigatorOf(component);
        Capabilities caps = Capabilities.of(navigator);
        if (!caps.usable() || navigator == null) {
            return;
        }
        removeNativeAdapters(component);
        component.addMouseListener(new Adapter(caps, navigator));
        MarkShortcut.register((JComponent) component, caps);
        Marks.remember(component, caps);
        Log.out("已接管导航器 " + component.getClass().getName());
    }

    static Object navigatorOf(Component component) {
        return component instanceof JComponent jc ? jc.getClientProperty(cplus.Scanner.NAVIGATOR_KEY) : null;
    }

    /** 原生的弹出菜单适配器：gui.session 包下直接继承 MouseAdapter 的顶层类。认不出来就不动，右键由我们接管、⌘点击仍是原生行为。 */
    private static void removeNativeAdapters(Component component) {
        for (MouseListener listener : component.getMouseListeners()) {
            if (isNativeAdapter(listener.getClass())) {
                component.removeMouseListener(listener);
            }
        }
    }

    static boolean isNativeAdapter(Class<?> type) {
        return type.getSuperclass() == MouseAdapter.class
                && type.getName().startsWith(ADAPTER_PACKAGE) && !type.getName().contains("$");
    }

    /** 会话窗口里按字段名取对象（聚焦管理器、查找对话框）。字段名是可读的，混淆后可能变化，找不到时返回 null。 */
    static Object sessionField(Component component, String name) {
        for (Component owner = component; owner != null; owner = owner.getParent()) {
            Object value = fieldOf(owner, name);
            if (value != null) {
                return value;
            }
        }
        return null;
    }

    private static Object fieldOf(Object owner, String name) {
        for (Class<?> type = owner.getClass(); type != null && type != Object.class; type = type.getSuperclass()) {
            try {
                Field field = type.getDeclaredField(name);
                return field.trySetAccessible() ? field.get(owner) : null;
            } catch (NoSuchFieldException absent) {
                // 继续向父类找
            } catch (ReflectiveOperationException e) {
                return null;
            }
        }
        return null;
    }
}
