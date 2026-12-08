package cplus.feat;

import cplus.Log;
import java.awt.Component;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;

/** Charles 原生右键菜单类之一的描述：类名是公开可读的，构造参数类型是混淆的，所以全部在运行时取得。 */
final class PopupKind {
    private static final String[] NAMES = {"TransactionPopupMenu", "HostPopupMenu", "MultipleNodePopupMenu"};
    private static final String PACKAGE = "com.charlesproxy.gui.session.popups.";
    private static final int CONSTRUCTOR_PARAMETERS = 4;

    final String name;
    final Constructor<?> constructor;
    final Method prepare;
    final Class<?> nodes;

    private PopupKind(String name, Constructor<?> constructor, Method prepare) {
        this.name = name;
        this.constructor = constructor;
        this.prepare = prepare;
        this.nodes = constructor.getParameterTypes()[0];
    }

    /** 节点类型：多选菜单第一个参数是节点数组，取其元素类型。 */
    static Class<?> nodeClass(PopupKind[] kinds) {
        for (PopupKind kind : kinds) {
            if (kind != null && kind.nodes.isArray()) {
                return kind.nodes.getComponentType();
            }
        }
        return null;
    }

    /** 某一项为 null 表示这个版本的菜单类对不上，调用方退回到只提供标记色。 */
    static PopupKind[] discover() {
        PopupKind[] kinds = new PopupKind[NAMES.length];
        for (int i = 0; i < NAMES.length; i++) {
            kinds[i] = discover(NAMES[i]);
        }
        return kinds;
    }

    private static PopupKind discover(String name) {
        try {
            Class<?> type = Class.forName(PACKAGE + name);
            Constructor<?> constructor = soleConstructor(type);
            Method prepare = type.getDeclaredMethod("prepare", Component.class, int.class, int.class);
            if (constructor == null || !prepare.trySetAccessible()) {
                throw new IllegalStateException("构造方法或 prepare 不符合预期");
            }
            return new PopupKind(name, constructor, prepare);
        } catch (ReflectiveOperationException | RuntimeException e) {
            Log.out("原生菜单类不可用 " + name + "：" + e);
            return null;
        }
    }

    private static Constructor<?> soleConstructor(Class<?> type) {
        Constructor<?> found = null;
        for (Constructor<?> constructor : type.getDeclaredConstructors()) {
            if (constructor.getParameterCount() != CONSTRUCTOR_PARAMETERS) {
                continue;
            }
            if (found != null) {
                return null;
            }
            found = constructor;
        }
        return found;
    }

    boolean accepts(Object[] nodes) {
        return this.nodes.isArray() ? this.nodes == nodes.getClass() : nodes.length == 1 && this.nodes.isInstance(nodes[0]);
    }
}
