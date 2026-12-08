package cplus;

import java.io.InputStream;
import java.util.logging.LogManager;

/**
 * 入口。通过启动参数 java.util.logging.config.class 指定，JVM 初始化日志系统时构造本类，
 * 因此不需要改写 Charles 的任何类。
 */
public final class Boot {
    private static final String CHARLES_LOGGING = "charles-logging.properties";

    public Boot() {
        configureCharlesLogging();
        Bootstrap.start();
    }

    /** Charles 只在没有设置 config.class 时才读取自己的日志配置，这里替它做同样的事。 */
    private static void configureCharlesLogging() {
        try (InputStream in = ClassLoader.getSystemResourceAsStream(CHARLES_LOGGING)) {
            if (in != null) {
                LogManager.getLogManager().readConfiguration(in);
            }
        } catch (Throwable error) {
            Guard.report("读取 Charles 日志配置", error);
        }
    }
}
