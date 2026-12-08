package cplus;

import java.awt.Component;
import java.awt.Container;
import java.awt.GraphicsDevice;
import java.awt.GraphicsEnvironment;
import java.awt.Rectangle;
import java.awt.Window;
import javax.swing.JComponent;
import javax.swing.JTree;
import javax.swing.JWindow;
import javax.swing.Timer;

/** 周期扫描界面树：翻译新出现的组件、包装树与树表、把导航器交给功能层、把跑到屏幕外的窗口拉回来。 */
public final class Scanner {
    private static final int SCAN_INTERVAL_MS = 1500;
    public static final String NAVIGATOR_KEY = "charles.Navigator";

    private Scanner() {

    }

    static void start() {
        Localize.install();
        scan();
        new Timer(SCAN_INTERVAL_MS, event -> Guard.run("周期扫描", Scanner::scan)).start();
        Log.out("汉化层已启动，词典 " + Localize.size() + " 条");
    }

    private static void scan() {
        Rectangle virtual = virtualBounds();
        for (Window window : Window.getWindows()) {
            if (!window.isShowing()) {
                continue;
            }
            Guard.run("窗口回位", () -> rescue(window, virtual));
            Guard.run("窗口标题", () -> Localize.translateTitle(window));
            walk(window);
        }
    }

    private static void walk(Component component) {
        if (component instanceof JComponent jc) {
            Guard.run("处理组件 " + jc.getClass().getName(), () -> handle(jc));
        }
        if (component instanceof Container container) {
            for (Component child : container.getComponents()) {
                walk(child);
            }
        }
    }

    private static void handle(JComponent component) {
        boolean navigator = component.getClientProperty(NAVIGATOR_KEY) != null;
        if (navigator) {
            FeaturesHook.navigator(component);
        }
        Localize.translate(component);
        if (!navigator) {
            CharlesUi.apply(component);
        }
    }

    /** 上次退出时窗口可能停在已拔掉的外接屏上，导致看起来“没有窗口”。 */
    private static void rescue(Window window, Rectangle virtual) {
        if (window instanceof JWindow || window.getWidth() == 0 || virtual.intersects(window.getBounds())) {
            return;
        }
        window.setLocationRelativeTo(null);
        Log.out("窗口在屏幕外，已移回主屏: " + window.getClass().getSimpleName());
    }

    private static Rectangle virtualBounds() {
        Rectangle bounds = new Rectangle();
        for (GraphicsDevice device : GraphicsEnvironment.getLocalGraphicsEnvironment().getScreenDevices()) {
            bounds = bounds.union(device.getDefaultConfiguration().getBounds());
        }
        return bounds;
    }
}
