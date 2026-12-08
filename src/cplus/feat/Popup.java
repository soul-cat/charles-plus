package cplus.feat;

import cplus.Log;
import java.awt.Component;
import java.awt.Container;
import java.awt.event.MouseEvent;
import javax.swing.JPopupMenu;
import javax.swing.JSeparator;

/**
 * 右键菜单：用 Charles 自己的菜单类生成原生条目，把条目搬进我们的菜单，末尾追加“标记颜色”。
 * 不继承原生类，因此不需要在编译期知道任何混淆后的类型。
 */
final class Popup {
    private Popup() {
    }

    static void show(MouseEvent event, Capabilities caps, Object navigator, Object[] nodes) {
        Component invoker = event.getComponent();
        JPopupMenu menu = build(invoker, caps, navigator, nodes);
        menu.show(invoker, event.getX(), event.getY());
    }

    static JPopupMenu build(Component invoker, Capabilities caps, Object navigator, Object[] nodes) {
        JPopupMenu menu = new JPopupMenu();
        PopupKind kind = caps.popupFor(nodes);
        Log.out("弹出菜单：" + (kind == null ? "仅标记色" : kind.name) + "，选中 " + nodes.length + " 项");
        if (kind != null) {
            fill(menu, kind, arguments(kind, navigator, nodes, invoker), invoker);
        }
        trimTrailingSeparators(menu);
        if (menu.getComponentCount() > 0) {
            menu.addSeparator();
        }
        menu.add(Palette.menu(caps, nodes));
        return menu;
    }

    private static Object[] arguments(PopupKind kind, Object navigator, Object[] nodes, Component invoker) {
        Object focusManager = Navigator.sessionField(invoker, "hostFocusManager");
        Object findDialog = Navigator.sessionField(invoker, "findDialog");
        Object first = kind.nodes.isArray() ? nodes : nodes[0];
        return new Object[]{first, navigator, focusManager, findDialog};
    }

    private static void fill(JPopupMenu target, PopupKind kind, Object[] arguments, Component invoker) {
        Object nativeMenu = Reflect.call(() -> kind.constructor.newInstance(arguments));
        Reflect.call(() -> kind.prepare.invoke(nativeMenu, invoker, 0, 0));
        for (Component item : ((Container) nativeMenu).getComponents()) {
            target.add(item);
        }
    }

    /** 与原生 show() 一致：去掉末尾连续的分隔线。 */
    private static void trimTrailingSeparators(JPopupMenu menu) {
        while (menu.getComponentCount() > 0 && menu.getComponent(menu.getComponentCount() - 1) instanceof JSeparator) {
            menu.remove(menu.getComponentCount() - 1);
        }
    }
}
