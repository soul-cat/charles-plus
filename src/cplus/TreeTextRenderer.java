package cplus;

import java.awt.Component;
import java.util.Objects;
import javax.swing.JTree;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.TreeCellRenderer;

/** 节点值是代码里写死的英文标签时（如概览、计时面板）译成中文。节点的 toString() 可能为 null，原样跳过。 */
final class TreeTextRenderer implements TreeCellRenderer {
    private final TreeCellRenderer delegate;

    TreeTextRenderer(TreeCellRenderer delegate) {
        this.delegate = delegate;
    }

    @Override
    public Component getTreeCellRendererComponent(JTree tree, Object value, boolean selected, boolean expanded,
                                                  boolean leaf, int row, boolean hasFocus) {
        try {
            return delegate.getTreeCellRendererComponent(tree, localized(value), selected, expanded, leaf, row, hasFocus);
        } catch (RuntimeException | Error error) {
            Guard.report("树文本翻译", error);
            return delegate.getTreeCellRendererComponent(tree, value, selected, expanded, leaf, row, hasFocus);
        }
    }

    private static Object localized(Object value) {
        if (!(value instanceof DefaultMutableTreeNode node)) {
            return value;
        }
        String text = node.toString();
        if (text == null) {
            return value;
        }
        String hit = Localize.tr(text);
        if (Objects.equals(text, hit)) {
            return value;
        }
        DefaultMutableTreeNode standIn = new DefaultMutableTreeNode(hit);
        standIn.setAllowsChildren(node.getAllowsChildren());
        return standIn;
    }
}
