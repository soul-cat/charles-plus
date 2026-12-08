package cplus.feat;

import cplus.Log;
import java.lang.reflect.GenericArrayType;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** 运行时发现的功能层依赖：导航器取选中项/定位、节点属性读写、原生菜单类。对不上就整体停用功能层。 */
final class Capabilities {
    static final Capabilities NONE = new Capabilities(null, null, null, null, new PopupKind[0]);
    private static final Map<Class<?>, Capabilities> CACHE = new ConcurrentHashMap<>();

    final Method selectAt;
    final Method selection;
    final Method getAttribute;
    final Method setAttribute;
    final PopupKind[] popups;

    private Capabilities(Method selectAt, Method selection, Method getAttribute, Method setAttribute, PopupKind[] popups) {
        this.selectAt = selectAt;
        this.selection = selection;
        this.getAttribute = getAttribute;
        this.setAttribute = setAttribute;
        this.popups = popups;
    }

    static Capabilities of(Object navigator) {
        return navigator == null ? NONE : CACHE.computeIfAbsent(navigator.getClass(), Capabilities::discover);
    }

    boolean usable() {
        return selectAt != null;
    }

    private static Capabilities discover(Class<?> type) {
        Log.out("分析导航器 " + type.getName());
        Method selection = Reflect.unique(type, Capabilities::isSelection);
        if (selection == null) {
            return reject("找不到唯一的“返回节点数组”方法");
        }
        PopupKind[] popups = PopupKind.discover();
        Class<?> nodeClass = PopupKind.nodeClass(popups);
        Method selectAt = Reflect.unique(type, m -> Reflect.takes(m, int.class, int.class));
        Method get = nodeClass == null ? null
                : Reflect.unique(nodeClass, m -> Reflect.takes(m, String.class) && m.getReturnType() == Object.class);
        Method set = nodeClass == null ? null
                : Reflect.unique(nodeClass, m -> Reflect.takes(m, String.class, Object.class, boolean.class));
        if (nodeClass == null || selectAt == null || get == null || set == null) {
            return reject("节点类型或访问方法不匹配");
        }
        return new Capabilities(selectAt, selection, get, set, popups);
    }

    /** 取选中项的方法声明为泛型 T[]，字节码里擦除为 Object[]，所以按“返回泛型数组”识别。 */
    private static boolean isSelection(Method method) {
        return method.getParameterCount() == 0 && method.getReturnType() == Object[].class
                && method.getGenericReturnType() instanceof GenericArrayType;
    }

    private static Capabilities reject(String reason) {
        Log.err("导航器结构不匹配，功能层将停用：" + reason);
        return NONE;
    }

    Object[] selection(Object navigator) {
        Object[] nodes = (Object[]) Reflect.call(() -> selection.invoke(navigator));
        return nodes == null ? new Object[0] : nodes;
    }

    PopupKind popupFor(Object[] nodes) {
        for (PopupKind kind : popups) {
            if (kind != null && kind.accepts(nodes)) {
                return kind;
            }
        }
        return null;
    }

    String describe() {
        return "selectAt=" + name(selectAt) + " selection=" + name(selection) + " get=" + name(getAttribute)
                + " set=" + name(setAttribute) + " popups=" + Arrays.toString(popups);
    }

    private static String name(Method method) {
        return method == null ? "-" : method.getName() + Arrays.toString(method.getParameterTypes());
    }
}
