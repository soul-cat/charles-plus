package cplus.feat;

import cplus.Guard;
import cplus.Log;
import java.awt.Component;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.swing.Timer;

/**
 * 功能层入口：右键菜单、请求标记色、快捷键。
 * 是否启用由安装脚本决定（jar 旁的 features 文件），核心层只通过反射调用 navigator()。
 * 本层任何失败都只影响自身，不会波及汉化或 Charles 启动。
 */
public final class Features {
    private static final int MAINTAIN_INTERVAL_MS = 1500;
    private static final String FLAG_FILE = "features";
    private static Boolean enabled;
    private static boolean started;

    private Features() {
    }

    public static void navigator(Component component) {
        if (!enabled()) {
            return;
        }
        start();
        Guard.run("接管导航器", () -> Navigator.decorate(component));
    }

    static boolean enabled() {
        if (enabled == null) {
            enabled = System.getProperty("charlesplus.features") != null
                    ? flag(System.getProperty("charlesplus.features")) : flag(readFlagFile());
        }
        return enabled;
    }

    private static String readFlagFile() {
        try {
            Path jar = Path.of(Features.class.getProtectionDomain().getCodeSource().getLocation().toURI());
            return Files.isRegularFile(jar.resolveSibling(FLAG_FILE)) ? Files.readString(jar.resolveSibling(FLAG_FILE)) : "";
        } catch (Exception e) {
            return "";
        }
    }

    private static boolean flag(String value) {
        return "1".equals(value.strip()) || "true".equalsIgnoreCase(value.strip());
    }

    private static synchronized void start() {
        if (started) {
            return;
        }
        started = true;
        new Timer(MAINTAIN_INTERVAL_MS, event -> Marks.maintain()).start();
        if (DebugChannel.requested()) {
            new DebugChannel().start();
        }
        Log.out("功能层已启动");
    }
}
