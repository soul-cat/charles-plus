package cplus.feat;

import cplus.Guard;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.SwingUtilities;

/** 接管右键（右键按下 / 触控板双指点按 / Control-点击）。 */
final class Adapter extends MouseAdapter {
    private static final long DEDUPE_MS = 400;

    private final Capabilities caps;
    private final Object navigator;
    private long lastShown;

    Adapter(Capabilities caps, Object navigator) {
        this.caps = caps;
        this.navigator = navigator;
    }

    @Override
    public void mousePressed(MouseEvent event) {
        handle(event);
    }

    @Override
    public void mouseReleased(MouseEvent event) {
        handle(event);
    }

    private void handle(MouseEvent event) {
        Guard.run("右键菜单", () -> popup(event));
    }

    private void popup(MouseEvent event) {
        if (!isTrigger(event)) {
            return;
        }
        Reflect.call(() -> caps.selectAt.invoke(navigator, event.getX(), event.getY()));
        Object[] nodes = caps.selection(navigator);
        if (nodes.length == 0 || System.currentTimeMillis() - lastShown < DEDUPE_MS) {
            event.consume();
            return;
        }
        lastShown = System.currentTimeMillis();
        Popup.show(event, caps, navigator, nodes);
        event.consume();
    }

    private static boolean isTrigger(MouseEvent event) {
        return event.isPopupTrigger() || SwingUtilities.isRightMouseButton(event);
    }
}
