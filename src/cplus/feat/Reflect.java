package cplus.feat;

import cplus.Log;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.function.Predicate;

/** 反射调用与“按特征找方法”的小工具：混淆名每个版本都会变，参数和返回类型相对稳定。 */
final class Reflect {
    private Reflect() {
    }

    interface Thunk<T> {
        T run() throws Exception;
    }

    static <T> T call(Thunk<T> thunk) {
        try {
            return thunk.run();
        } catch (InvocationTargetException e) {
            throw new IllegalStateException(String.valueOf(e.getCause()), e.getCause());
        } catch (Exception e) {
            throw new IllegalStateException(e.getMessage(), e);
        }
    }

    /** 在公开方法里找出唯一符合特征的一个；没有或不唯一都返回 null。 */
    static Method unique(Class<?> type, Predicate<Method> feature) {
        Method found = null;
        for (Method method : type.getMethods()) {
            if (!feature.test(method)) {
                continue;
            }
            if (found != null) {
                Log.out("特征不唯一，放弃：" + found.getName() + " / " + method.getName());
                return null;
            }
            found = method;
        }
        return found;
    }

    static boolean takes(Method method, Class<?>... parameters) {
        return Arrays.equals(method.getParameterTypes(), parameters);
    }
}
