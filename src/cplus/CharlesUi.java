package cplus;

import java.util.Objects;
import javax.swing.JComponent;
import javax.swing.JTree;

/**
 * 两处只靠标准 Swing 接口够不着的 Charles 公开控件：自绘占位文字的文本框、把树嵌成第 0 列渲染器的树表。
 * 全部按类名和方法名反射处理，类不存在时静默跳过，不影响其他翻译。
 */
final class CharlesUi {
    private static final String PLACEHOLDER_FIELD = "com.charlesproxy.gui.lib.PlaceholderTextField";
    private static final String TREE_TABLE = "com.charlesproxy.gui.lib.treetable.JTreeTable";

    private CharlesUi() {
    }

    static void apply(JComponent component) {
        if (inherits(component.getClass(), PLACEHOLDER_FIELD)) {
            Guard.run("占位文本", () -> translatePlaceholder(component));
        }
        if (inherits(component.getClass(), TREE_TABLE)) {
            Guard.run("树表内嵌树", () -> wrapEmbeddedTree(component));
        }
    }

    private static boolean inherits(Class<?> type, String name) {
        for (Class<?> current = type; current != null; current = current.getSuperclass()) {
            if (current.getName().equals(name)) {
                return true;
            }
        }
        return false;
    }

    private static void translatePlaceholder(JComponent component) {
        try {
            String placeholder = (String) component.getClass().getMethod("getPlaceholder").invoke(component);
            String localized = Localize.tr(placeholder);
            if (!Objects.equals(placeholder, localized)) {
                component.getClass().getMethod("setPlaceholder", String.class).invoke(component, localized);
            }
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e.getMessage(), e);
        }
    }

    private static void wrapEmbeddedTree(JComponent treeTable) {
        try {
            JTree tree = (JTree) treeTable.getClass().getMethod("getTree").invoke(treeTable);
            Localize.wrapTreeText(tree);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e.getMessage(), e);
        }
    }
}
