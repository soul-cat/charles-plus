package cplus.feat;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Toolkit;
import java.awt.event.InputEvent;
import java.awt.image.BufferedImage;
import javax.swing.ImageIcon;
import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.KeyStroke;

/** “标记颜色”子菜单、色板与对应快捷键（⌥⌘1–7 上色，⌥⌘0 清除）。 */
final class Palette {
    private static final String[] NAMES = {"红", "橙", "黄", "绿", "蓝", "紫", "灰"};
    private static final Color[] COLORS = {
        new Color(0xF2, 0x8B, 0x82),
        new Color(0xF6, 0xB2, 0x6B),
        new Color(0xF5, 0xE6, 0x6A),
        new Color(0x9B, 0xD9, 0x8A),
        new Color(0x8E, 0xC5, 0xF2),
        new Color(0xC7, 0xA6, 0xE8),
        new Color(0xBF, 0xBF, 0xBF)
    };
    private static final int SWATCH = 12;
    private static final int FIRST_COLOR_KEY = 0x31;
    private static final int CLEAR_KEY = 0x30;
    private static final int MODIFIERS =
            Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx() | InputEvent.ALT_DOWN_MASK;

    private Palette() {
    }

    static int colorCount() {
        return COLORS.length;
    }

    static Color colorAt(int index) {
        return COLORS[index];
    }

    /** 前 N 个是颜色，最后一个是清除。 */
    static KeyStroke[] strokes() {
        KeyStroke[] strokes = new KeyStroke[COLORS.length + 1];
        for (int i = 0; i < COLORS.length; i++) {
            strokes[i] = KeyStroke.getKeyStroke(FIRST_COLOR_KEY + i, MODIFIERS);
        }
        strokes[COLORS.length] = KeyStroke.getKeyStroke(CLEAR_KEY, MODIFIERS);
        return strokes;
    }

    static JMenu menu(Capabilities caps, Object[] nodes) {
        JMenu menu = new JMenu("标记颜色");
        KeyStroke[] strokes = strokes();
        for (int i = 0; i < COLORS.length; i++) {
            Color color = COLORS[i];
            JMenuItem item = new JMenuItem(NAMES[i], icon(color));
            item.setAccelerator(strokes[i]);
            item.addActionListener(e -> Marks.applyAll(caps, nodes, color));
            menu.add(item);
        }
        menu.addSeparator();
        JMenuItem clear = new JMenuItem("清除标记");
        clear.setAccelerator(strokes[COLORS.length]);
        clear.addActionListener(e -> Marks.applyAll(caps, nodes, null));
        menu.add(clear);
        return menu;
    }

    private static ImageIcon icon(Color color) {
        BufferedImage image = new BufferedImage(SWATCH, SWATCH, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        g.setColor(color);
        g.fillRect(0, 0, SWATCH, SWATCH);
        g.setColor(color.darker());
        g.drawRect(0, 0, SWATCH - 1, SWATCH - 1);
        g.dispose();
        return new ImageIcon(image);
    }
}
