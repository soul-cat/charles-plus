package cplus;

import javax.swing.SwingUtilities;

/** 启动汉化层；功能层由扫描器在需要时通过反射进入，两层互不引用。 */
public final class Bootstrap {
    private static boolean started;

    private Bootstrap() {
    }

    public static synchronized void start() {
        if (started) {
            return;
        }
        started = true;
        SwingUtilities.invokeLater(() -> Guard.run("汉化层启动", Scanner::start));
    }
}
