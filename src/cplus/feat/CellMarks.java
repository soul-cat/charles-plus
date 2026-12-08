package cplus.feat;

import cplus.CellDecorator;
import cplus.Guard;
import cplus.Localize;
import java.awt.Color;
import java.awt.Component;
import javax.swing.JComponent;
import javax.swing.JTable;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableColumn;

/** 序列表的标记色：包在列渲染器外层。Charles 的“高亮规则”包装在更外层，规则命中时仍优先。 */
final class CellMarks {
    private static final int NODE_COLUMN = -1;
    private static final int LIGHT = 128;
    private static final double RED = 0.299;
    private static final double GREEN = 0.587;
    private static final double BLUE = 0.114;

    private CellMarks() {
    }

    /** 每列单独设置过渲染器的包列渲染器；否则包该列类型的默认渲染器，避免钉死 Charles 之后的替换。 */
    static void wrap(JTable table, Capabilities caps) {
        for (int i = 0; i < table.getColumnCount(); i++) {
            TableColumn column = table.getColumnModel().getColumn(i);
            TableCellRenderer own = column.getCellRenderer();
            if (own != null) {
                if (!(own instanceof MarkRenderer)) {
                    column.setCellRenderer(new MarkRenderer(caps, own));
                }
            } else {
                wrapDefault(table, caps, table.getColumnClass(i));
            }
        }
    }

    private static void wrapDefault(JTable table, Capabilities caps, Class<?> type) {
        TableCellRenderer renderer = table.getDefaultRenderer(type);
        if (renderer != null && !(renderer instanceof MarkRenderer)) {
            table.setDefaultRenderer(type, new MarkRenderer(caps, renderer));
        }
    }

    static final class MarkRenderer implements TableCellRenderer, CellDecorator {
        private final Capabilities caps;
        private final TableCellRenderer delegate;

        MarkRenderer(Capabilities caps, TableCellRenderer delegate) {
            this.caps = caps;
            this.delegate = delegate;
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean selected, boolean focused,
                                                       int row, int column) {
            try {
                return render(table, value, selected, focused, row, column);
            } catch (RuntimeException | Error error) {
                Guard.report("标记色渲染", error);
                return delegate.getTableCellRendererComponent(table, value, selected, focused, row, column);
            }
        }

        private Component render(JTable table, Object value, boolean selected, boolean focused, int row, int column) {
            Object shown = Localize.stateValue(table, value, column);
            Component cell = delegate.getTableCellRendererComponent(table, shown, selected, focused, row, column);
            Color mark = Marks.colorOf(caps, nodeAt(table, row));
            if (mark == null) {
                return cell;
            }
            Color background = selected ? mark.darker() : mark;
            cell.setBackground(background);
            cell.setForeground(brightness(background) > LIGHT ? Color.black : Color.white);
            if (cell instanceof JComponent jc) {
                jc.setOpaque(true);
            }
            return cell;
        }

        private static Object nodeAt(JTable table, int row) {
            try {
                return table.getValueAt(row, NODE_COLUMN);
            } catch (RuntimeException e) {
                return null;
            }
        }
    }

    private static int brightness(Color color) {
        return (int) (RED * color.getRed() + GREEN * color.getGreen() + BLUE * color.getBlue());
    }
}
