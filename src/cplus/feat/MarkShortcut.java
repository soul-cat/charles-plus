package cplus.feat;

import cplus.Guard;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.KeyboardFocusManager;
import java.awt.Window;
import java.awt.event.ActionEvent;
import javax.swing.AbstractAction;
import javax.swing.InputMap;
import javax.swing.JComponent;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;

/** 标记快捷键（⌥⌘1–7、⌥⌘0）：注册在导航器上，焦点在所在窗口内任意位置都生效。 */
final class MarkShortcut extends AbstractAction {
    private static final String NAME_PREFIX = "charlesplus.mark.";
    private static final String CLEAR = "clear";

    private final Capabilities caps;
    private final Color color;

    private MarkShortcut(Capabilities caps, Color color) {
        super(NAME_PREFIX + (color == null ? CLEAR : String.format("#%06X", color.getRGB() & 0xFFFFFF)));
        this.caps = caps;
        this.color = color;
    }

    static void register(JComponent component, Capabilities caps) {
        KeyStroke[] strokes = Palette.strokes();
        InputMap input = component.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
        for (int i = 0; i < strokes.length; i++) {
            MarkShortcut action = new MarkShortcut(caps, i < Palette.colorCount() ? Palette.colorAt(i) : null);
            input.put(strokes[i], action.getValue(NAME));
            component.getActionMap().put(action.getValue(NAME), action);
        }
    }

    @Override
    public void actionPerformed(ActionEvent event) {
        Guard.run("快捷键 " + getValue(NAME), () -> mark(event.getSource()));
    }

    private void mark(Object source) {
        if (!(source instanceof Component invoker)) {
            return;
        }
        Component active = activeNavigator(SwingUtilities.getWindowAncestor(invoker));
        if (active != null) {
            Marks.applyAll(Marks.capsOf(active), selectionOf(active), color);
        }
    }

    /** 同一窗口里可能有两个导航器（结构、序列），取有选中项的那个；都有则取包含焦点的。 */
    static Component activeNavigator(Window window) {
        Component focused = KeyboardFocusManager.getCurrentKeyboardFocusManager().getFocusOwner();
        Component fallback = null;
        for (Component component : Marks.components()) {
            boolean inWindow = component.isShowing() && SwingUtilities.getWindowAncestor(component) == window;
            if (!inWindow || selectionOf(component).length == 0) {
                continue;
            }
            boolean ownsFocus = focused != null && (component == focused
                    || component instanceof Container container && container.isAncestorOf(focused));
            if (ownsFocus) {
                return component;
            }
            if (fallback == null) {
                fallback = component;
            }
        }
        return fallback;
    }

    static Object[] selectionOf(Component component) {
        Capabilities caps = Marks.capsOf(component);
        Object navigator = Navigator.navigatorOf(component);
        return caps.usable() && navigator != null ? caps.selection(navigator) : new Object[0];
    }
}
