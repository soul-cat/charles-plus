package cplus.feat;

import cplus.Guard;
import cplus.Log;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics2D;
import java.awt.Window;
import java.awt.event.ActionEvent;
import java.awt.event.MouseListener;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import javax.imageio.ImageIO;
import javax.swing.InputMap;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.JTable;
import javax.swing.JTree;
import javax.swing.KeyStroke;
import javax.swing.Timer;
import javax.swing.table.TableCellRenderer;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.TreePath;

/** 文件命令通道（仅调试模式）：往 /tmp/charles-plus.cmd 写一行命令，结果写到 .done。用于不点界面做自检。 */
final class DebugChannel {
    private static final Path COMMAND = Path.of("/tmp/charles-plus.cmd");
    private static final Path RESULT = Path.of("/tmp/charles-plus.cmd.done");
    private static final Path SHOT = Path.of("/tmp/charles-plus-shot.png");
    private static final Path TREE_SHOT = Path.of("/tmp/charles-plus-tree.png");
    private static final int POLL_MS = 400;
    private static final int SELECT_X = 5;

    static boolean requested() {
        String flag = System.getProperty("charlesplus.debug");
        return "1".equals(flag) || "true".equalsIgnoreCase(flag);
    }

    void start() {
        new Timer(POLL_MS, event -> Guard.run("调试通道", this::poll)).start();
        Log.out("调试通道已开启");
    }

    private void poll() {
        if (!Files.isRegularFile(COMMAND)) {
            return;
        }
        String reply;
        try {
            reply = run(Files.readString(COMMAND).strip());
        } catch (Exception e) {
            reply = "ERR " + e;
        }
        try {
            Files.writeString(RESULT, reply + "\n");
            Files.deleteIfExists(COMMAND);
        } catch (IOException e) {
            Log.err("调试通道写入失败: " + e);
        }
    }

    private String run(String command) throws Exception {
        String[] parts = command.split("\\s+");
        return switch (parts[0]) {
            case "caps" -> capabilities();
            case "dump" -> dump();
            case "mark" -> mark(first(JTable.class), Integer.parseInt(parts[1]), color(parts[2]));
            case "tree" -> markTree(Integer.parseInt(parts[1]), color(parts[2]));
            case "menu" -> menu();
            case "keys" -> keys();
            case "key" -> key(Integer.parseInt(parts[1]));
            case "shot" -> paint(largestWindow(), SHOT, true);
            case "tshot" -> paint(first(JTree.class).orElse(null), TREE_SHOT, false);
            default -> "未知命令 " + parts[0];
        };
    }

    private static Color color(String hex) {
        return "none".equals(hex) ? null : Color.decode("0x" + hex);
    }

    private static <T extends Component> Optional<T> first(Class<T> type) {
        for (Component component : Marks.components()) {
            if (type.isInstance(component)) {
                return Optional.of(type.cast(component));
            }
        }
        return Optional.empty();
    }

    private static String capabilities() {
        return first(JComponent.class).map(DebugChannel::describe).orElse("没有已接管的导航器");
    }

    private static String describe(JComponent component) {
        Capabilities caps = Marks.capsOf(component);
        int nativeLeft = 0;
        for (MouseListener listener : component.getMouseListeners()) {
            if (Navigator.isNativeAdapter(listener.getClass())) {
                nativeLeft++;
            }
        }
        return "usable=" + caps.usable() + " nativeAdapterLeft=" + nativeLeft + " " + caps.describe();
    }

    private String mark(Optional<JTable> found, int row, Color color) {
        if (found.isEmpty() || found.get().getRowCount() <= row) {
            return "表格没有第 " + row + " 行";
        }
        JTable table = found.get();
        Marks.applyAll(Marks.capsOf(table), new Object[]{table.getValueAt(row, -1)}, color);
        return "ok rows=" + table.getRowCount();
    }

    private String markTree(int row, Color color) {
        Optional<JTree> found = first(JTree.class);
        if (found.isEmpty()) {
            return "没有已接管的树";
        }
        TreePath path = found.get().getPathForRow(row);
        Object leaf = path == null ? null : path.getLastPathComponent();
        Object node = leaf instanceof DefaultMutableTreeNode n ? n.getUserObject() : leaf;
        Marks.applyAll(Marks.capsOf(found.get()), new Object[]{node}, color);
        return "ok";
    }

    /** 不弹出菜单，只构造第 0 行的右键菜单并列出条目文本。 */
    private String menu() {
        Optional<JTable> found = first(JTable.class);
        if (found.isEmpty() || found.get().getRowCount() == 0) {
            return "表格没有数据";
        }
        JTable table = found.get();
        Capabilities caps = Marks.capsOf(table);
        Object navigator = Navigator.navigatorOf(table);
        int row = Math.min(1, table.getRowCount() - 1);
        Reflect.call(() -> caps.selectAt.invoke(navigator, SELECT_X, row * table.getRowHeight() + 2));
        Object[] nodes = caps.selection(navigator);
        StringBuilder out = new StringBuilder();
        for (Component item : Popup.build(table, caps, navigator, nodes).getComponents()) {
            describe(item, out);
        }
        return out.toString();
    }

    private static void describe(Component item, StringBuilder out) {
        if (item instanceof JMenu menu) {
            out.append(menu.getText()).append("⟨");
            for (Component child : menu.getMenuComponents()) {
                describe(child, out);
                out.append(';');
            }
            out.append("⟩");
        } else {
            out.append(item instanceof JMenuItem menuItem ? menuItem.getText() : "-");
        }
        out.append(" | ");
    }

    private String keys() {
        return first(JComponent.class).map(component -> {
            InputMap input = component.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
            StringBuilder out = new StringBuilder();
            for (KeyStroke stroke : input.keys()) {
                if (String.valueOf(input.get(stroke)).startsWith("charlesplus.")) {
                    out.append(stroke).append(" => ").append(input.get(stroke)).append("; ");
                }
            }
            return out.length() == 0 ? "未注册" : out.toString();
        }).orElse("没有已接管的导航器");
    }

    /** 选中一行并直接触发第 n 个快捷键绑定的动作（不经过系统按键）。n=0 清除，1–7 颜色。 */
    private String key(int n) {
        Optional<JTable> found = first(JTable.class);
        if (found.isEmpty() || found.get().getRowCount() == 0) {
            return "表格没有数据";
        }
        JTable table = found.get();
        Capabilities caps = Marks.capsOf(table);
        int row = Math.min(n + 1, table.getRowCount() - 1);
        Reflect.call(() -> caps.selectAt.invoke(Navigator.navigatorOf(table), SELECT_X, row * table.getRowHeight() + 2));
        KeyStroke stroke = Palette.strokes()[n];
        InputMap input = table.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
        Object name = input.get(stroke);
        javax.swing.Action action = table.getActionMap().get(name);
        if (action == null) {
            return "第 " + n + " 个快捷键未注册";
        }
        action.actionPerformed(new ActionEvent(table, 0, String.valueOf(name)));
        return "已触发 " + stroke + "，选中行 " + row;
    }

    private String dump() {
        StringBuilder out = new StringBuilder();
        for (Component component : Marks.components()) {
            if (component instanceof JTable table) {
                out.append(table.getClass().getName()).append(" rows=").append(table.getRowCount()).append('\n');
                out.append("  col0=").append(chain(table, 0)).append('\n');
                out.append("  defaultString=").append(name(table.getDefaultRenderer(String.class))).append('\n');
            } else {
                out.append(component.getClass().getName()).append(" renderer=").append(name(((JTree) component).getCellRenderer())).append('\n');
            }
        }
        return out.toString().strip();
    }

    private static String chain(JTable table, int column) {
        TableCellRenderer renderer = table.getCellRenderer(0, column);
        StringBuilder names = new StringBuilder();
        for (Class<?> type = renderer.getClass(); type != Object.class; type = type.getSuperclass()) {
            names.append(type.getSimpleName()).append(" < ");
        }
        return names.toString();
    }

    private static String name(Object value) {
        return value == null ? "null" : value.getClass().getName();
    }

    private static Window largestWindow() {
        Window best = null;
        for (Window window : Window.getWindows()) {
            if (window.isShowing() && (best == null || area(window) > area(best))) {
                best = window;
            }
        }
        return best;
    }

    private static long area(Window window) {
        return (long) window.getWidth() * window.getHeight();
    }

    private String paint(Component component, Path target, boolean rootPane) throws IOException {
        if (component == null) {
            return "没有可渲染的组件";
        }
        if (component.getWidth() <= 0 || component.getHeight() <= 0) {
            return "组件不可见，尺寸 " + component.getWidth() + "x" + component.getHeight();
        }
        BufferedImage image = new BufferedImage(component.getWidth(), component.getHeight(), BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = image.createGraphics();
        if (rootPane && component instanceof JFrame frame) {
            frame.getRootPane().paint(graphics);
        } else {
            component.paint(graphics);
        }
        graphics.dispose();
        ImageIO.write(image, "png", target.toFile());
        return "ok " + component.getWidth() + "x" + component.getHeight() + " -> " + target;
    }
}
