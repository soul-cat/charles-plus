package cplus;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalTime;

/** 极简文件日志。Charles 的标准输出不可见，排查全靠它。 */
public final class Log {
    private static final Path FILE = Path.of("/tmp/charles-plus.log");

    private Log() {
    }

    public static void out(String line) {
        write("INFO ", line);
    }

    public static void err(String line) {
        write("ERROR", line);
    }

    private static void write(String level, String line) {
        try {
            Files.writeString(FILE, LocalTime.now() + " " + level + " " + line + "\n",
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException ignored) {
        }
    }
}
