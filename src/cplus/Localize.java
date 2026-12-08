package cplus;

import java.awt.Component;
import java.awt.Container;
import java.awt.Dialog;
import java.awt.Frame;
import java.awt.AWTEvent;
import java.awt.Toolkit;
import java.awt.Window;
import java.awt.event.ContainerEvent;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Properties;
import javax.swing.AbstractButton;
import javax.swing.JComponent;
import javax.swing.JInternalFrame;
import javax.swing.JLabel;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JToolTip;
import javax.swing.JTree;
import javax.swing.border.TitledBorder;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableColumn;
import javax.swing.table.TableModel;

/**
 * 汉化层。只依赖标准 Swing 接口和 Charles 的公开字符串键，不引用任何混淆后的类。
 * 语言包由 Charles 自己的加载器按区域读取；代码里写死的英文靠词典在组件出现时替换。
 */
public final class Localize {
    private static final String RESOURCE = "/cplus/ui_zh_CN.properties";
    private static final String STATE_SEPARATOR = ": ";
    private static final String STATE_COLUMN = "Status";
    private static final Map<String, String> DICTIONARY = new HashMap<>();

    private Localize() {
    }

    public static void install() {
        load();
        Toolkit.getDefaultToolkit().addAWTEventListener(event -> onContainerEvent(event), AWTEvent.CONTAINER_EVENT_MASK);
    }

    public static int size() {
        return DICTIONARY.size();
    }

    private static void load() {
        Properties properties = new Properties();
        try (InputStream in = Localize.class.getResourceAsStream(RESOURCE)) {
            if (in != null) {
                properties.load(new InputStreamReader(in, StandardCharsets.UTF_8));
            }
        } catch (IOException e) {
            Log.err("词典加载失败: " + e);
        }
        for (String name : properties.stringPropertyNames()) {
            DICTIONARY.put(name, properties.getProperty(name));
        }
    }

    private static void onContainerEvent(java.awt.AWTEvent event) {
        if (event instanceof ContainerEvent change
                && change.getID() == ContainerEvent.COMPONENT_ADDED
                && change.getChild() instanceof JComponent component) {
            Guard.run("即时翻译 " + component.getClass().getName(), () -> translate(component));
        }
    }

    /** 序列表“Status”状态列的值来自模型方法（Complete / Sending …），只在渲染时翻译。 */
    public static Object stateValue(JTable table, Object value, int column) {
        if (!(value instanceof String text) || column < 0 || column >= table.getColumnCount()) {
            return value;
        }
        TableModel model = table.getModel();
        int index = table.convertColumnIndexToModel(column);
        boolean state = index >= 0 && index < model.getColumnCount()
                && STATE_COLUMN.equals(model.getColumnName(index)) && model.getColumnClass(index) == String.class;
        return state ? tr(text) : value;
    }

    public static String tr(String text) {
        if (text == null || text.isEmpty() || DICTIONARY.isEmpty()) {
            return text;
        }
        String key = text.strip();
        String hit = DICTIONARY.get(key);
        if (hit != null) {
            return hit;
        }
        int split = key.lastIndexOf(STATE_SEPARATOR);
        if (split <= 0) {
            return text;
        }
        String head = DICTIONARY.get(key.substring(0, split));
        String tail = DICTIONARY.get(key.substring(split + STATE_SEPARATOR.length()));
        return head != null && tail != null ? head + "：" + tail : text;
    }

    static void translate(JComponent component) {
        translateText(component);
        translateStructure(component);
        String tip = component.getToolTipText();
        String localized = tr(tip);
        if (!Objects.equals(tip, localized)) {
            component.setToolTipText(localized);
        }
    }

    private static void translateText(JComponent component) {
        if (component instanceof AbstractButton button) {
            replace(button.getText(), localized -> button.setText(localized));
        } else if (component instanceof JLabel label && !(component instanceof JToolTip)) {
            replace(label.getText(), localized -> label.setText(localized));
        }
        if (component.getBorder() instanceof TitledBorder titled) {
            replace(titled.getTitle(), titled::setTitle);
        }
        if (component instanceof JInternalFrame frame) {
            replace(frame.getTitle(), frame::setTitle);
        }
    }

    private static void replace(String text, java.util.function.Consumer<String> setter) {
        String localized = tr(text);
        if (!Objects.equals(text, localized)) {
            setter.accept(localized);
        }
    }

    private static void translateStructure(JComponent component) {
        if (component instanceof JTabbedPane tabs) {
            for (int i = 0; i < tabs.getTabCount(); i++) {
                tabs.setTitleAt(i, tr(tabs.getTitleAt(i)));
            }
        }
        if (component instanceof JTree tree) {
            wrapTreeText(tree);
        }
        if (component instanceof JTable table) {
            wrapTable(table);
        }
    }

    /** 非会话树的节点文本翻译：节点值是代码里写死的英文标签时（如概览、计时面板）译成中文。 */
    static void wrapTreeText(JTree tree) {
        if (!(tree.getCellRenderer() instanceof TreeTextRenderer)) {
            tree.setCellRenderer(new TreeTextRenderer(tree.getCellRenderer()));
        }
    }

    static void wrapTable(JTable table) {
        wrapHeader(table);
        wrapStateColumn(table);
    }

    /** 表头：数字列等使用列专属渲染器，需要逐列包装；Charles 重新布局时会重设，靠周期扫描补回。 */
    private static void wrapHeader(JTable table) {
        JTableHeader header = table.getTableHeader();
        TableCellRenderer renderer = header == null ? null : header.getDefaultRenderer();
        if (renderer != null && !(renderer instanceof HeaderRenderer)) {
            header.setDefaultRenderer(new HeaderRenderer(renderer));
        }
        for (int i = 0; i < table.getColumnCount(); i++) {
            TableColumn column = table.getColumnModel().getColumn(i);
            TableCellRenderer own = column.getHeaderRenderer();
            if (own != null && !(own instanceof HeaderRenderer)) {
                column.setHeaderRenderer(new HeaderRenderer(own));
            }
        }
    }

    private static void wrapStateColumn(JTable table) {
        int view = stateColumn(table);
        if (view < 0) {
            return;
        }
        TableColumn column = table.getColumnModel().getColumn(view);
        TableCellRenderer own = column.getCellRenderer();
        if (own != null) {
            if (untouched(own)) {
                column.setCellRenderer(new StateRenderer(own));
            }
        } else {
            TableCellRenderer byClass = table.getDefaultRenderer(String.class);
            if (byClass != null && untouched(byClass)) {
                table.setDefaultRenderer(String.class, new StateRenderer(byClass));
            }
        }
    }

    private static boolean untouched(TableCellRenderer renderer) {
        return !(renderer instanceof CellDecorator) && !(renderer instanceof StateRenderer);
    }

    private static int stateColumn(JTable table) {
        TableModel model = table.getModel();
        for (int i = 0; i < model.getColumnCount(); i++) {
            if (STATE_COLUMN.equals(model.getColumnName(i)) && model.getColumnClass(i) == String.class) {
                return table.convertColumnIndexToView(i);
            }
        }
        return -1;
    }

    static void translateTitle(Window window) {
        if (window instanceof Frame frame) {
            replace(frame.getTitle(), frame::setTitle);
        } else if (window instanceof Dialog dialog) {
            replace(dialog.getTitle(), dialog::setTitle);
        }
    }

    static final class HeaderRenderer implements TableCellRenderer {
        private final TableCellRenderer delegate;

        HeaderRenderer(TableCellRenderer delegate) {
            this.delegate = delegate;
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean selected, boolean focus,
                                                       int row, int column) {
            return withText(delegate.getTableCellRendererComponent(table, value, selected, focus, row, column));
        }
    }

    static final class StateRenderer implements TableCellRenderer {
        final TableCellRenderer delegate;

        StateRenderer(TableCellRenderer delegate) {
            this.delegate = delegate;
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean selected, boolean focus,
                                                       int row, int column) {
            return delegate.getTableCellRendererComponent(table, stateValue(table, value, column), selected, focus, row, column);
        }
    }

    static Component withText(Component component) {
        if (component instanceof JLabel label) {
            replace(label.getText(), label::setText);
        }
        return component;
    }
}
