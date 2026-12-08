package cplus;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;

/** 注入代码的异常兜底：界面线程上未捕获的异常会被 Charles 弹窗并收进它自己的日志，这里改为写进本包日志。 */
public final class Guard {
    private static final int FRAMES = 5;
    private static final Set<String> REPORTED = Collections.newSetFromMap(new IdentityHashMap<>());

    private Guard() {
    }

    public static void run(String what, Runnable action) {
        try {
            action.run();
        } catch (Throwable error) {
            report(what, error);
        }
    }

    public static synchronized void report(String what, Throwable error) {
        Throwable cause = error.getCause() == null ? error : error.getCause();
        String key = what + " | " + cause.getClass().getName();
        if (!REPORTED.add(key)) {
            return;
        }
        StringBuilder message = new StringBuilder(what).append(" 失败: ").append(cause);
        StackTraceElement[] frames = cause.getStackTrace();
        for (int i = 0; i < Math.min(FRAMES, frames.length); i++) {
            message.append("\n    at ").append(frames[i]);
        }
        Log.err(message.toString());
    }
}
