package cplus.feat;

import cplus.Log;
import cplus.Guard;
import java.awt.Color;
import java.awt.Component;
import java.awt.Window;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import javax.swing.JComponent;
import javax.swing.JTable;
import javax.swing.JTree;

/**
 * 请求标记色。自有属性 CharlesPlus.Mark 是唯一事实来源；
 * 同时写一份 HighlightManager.Color（不派发事件），让 Charles 原生的树渲染器也显示颜色。
 */
final class Marks {
    static final String MARK = "CharlesPlus.Mark";
    private static final String HIGHLIGHT = "HighlightManager.Color";
    private static final Map<Component, Capabilities> COMPONENTS = new ConcurrentHashMap<>();

    private Marks() {
    }

    static void remember(Component component, Capabilities caps) {
        COMPONENTS.put(component, caps);
    }

    static Set<Component> components() {
        return COMPONENTS.keySet();
    }

    static Capabilities capsOf(Component component) {
        return COMPONENTS.getOrDefault(component, Capabilities.NONE);
    }

    /** 多选一次上色：只刷新、记日志一次。 */
    static void applyAll(Capabilities caps, Object[] nodes, Color color) {
        int marked = 0;
        for (Object node : nodes) {
            Reflect.call(() -> caps.setAttribute.invoke(node, MARK, color, false));
            Reflect.call(() -> caps.setAttribute.invoke(node, HIGHLIGHT, color, false));
            marked++;
        }
        repaintAll();
        Log.out("标记 " + marked + " 条 = " + (color == null ? "清除" : String.format("#%06X", color.getRGB() & 0xFFFFFF)));
    }

    static Color colorOf(Capabilities caps, Object node) {
        if (node == null) {
            return null;
        }
        Object value = Reflect.call(() -> caps.getAttribute.invoke(node, MARK));
        return value instanceof Color color ? color : null;
    }

    /** 周期巡检：Charles 会在重新布局时重设渲染器，这里把标记色包装补回去。 */
    static void maintain() {
        for (Component component : COMPONENTS.keySet()) {
            Guard.run("标记色维护", () -> maintain(component));
        }
    }

    private static void maintain(Component component) {
        Capabilities caps = capsOf(component);
        if (component instanceof JTable table) {
            CellMarks.wrap(table, caps);
        } else if (component instanceof JTree tree) {
            TreeMarks.wrap(tree, caps);
        }
    }

    static void repaintAll() {
        for (Window window : Window.getWindows()) {
            if (window.isShowing()) {
                window.repaint();
            }
        }
    }
}
