package cplus.feat;

import cplus.Guard;
import java.awt.Color;
import java.awt.Component;
import javax.swing.JTree;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeCellRenderer;
import javax.swing.tree.TreeCellRenderer;

/** 结构树的标记色：包在原生树渲染器外层。 */
final class TreeMarks {
    private TreeMarks() {
    }

    static void wrap(JTree tree, Capabilities caps) {
        if (!(tree.getCellRenderer() instanceof MarkRenderer)) {
            tree.setCellRenderer(new MarkRenderer(caps, tree.getCellRenderer()));
        }
    }

    static final class MarkRenderer implements TreeCellRenderer {
        private final Capabilities caps;
        private final TreeCellRenderer delegate;

        MarkRenderer(Capabilities caps, TreeCellRenderer delegate) {
            this.caps = caps;
            this.delegate = delegate;
        }

        @Override
        public Component getTreeCellRendererComponent(JTree tree, Object value, boolean selected, boolean expanded,
                                                      boolean leaf, int row, boolean hasFocus) {
            try {
                return render(tree, value, selected, expanded, leaf, row, hasFocus);
            } catch (RuntimeException | Error error) {
                Guard.report("树标记色", error);
                return delegate.getTreeCellRendererComponent(tree, value, selected, expanded, leaf, row, hasFocus);
            }
        }

        private Component render(JTree tree, Object value, boolean selected, boolean expanded,
                                 boolean leaf, int row, boolean hasFocus) {
            Component component = delegate.getTreeCellRendererComponent(tree, value, selected, expanded, leaf, row, hasFocus);
            Color mark = Marks.colorOf(caps, userObject(value));
            if (mark != null && component instanceof DefaultTreeCellRenderer renderer) {
                renderer.setBackgroundNonSelectionColor(mark);
            }
            return component;
        }
    }

    private static Object userObject(Object value) {
        return value instanceof DefaultMutableTreeNode node ? node.getUserObject() : value;
    }
}
