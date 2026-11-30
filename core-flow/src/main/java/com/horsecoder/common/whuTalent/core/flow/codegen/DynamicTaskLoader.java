package com.horsecoder.common.whuTalent.core.flow.codegen;

import com.horsecoder.common.whuTalent.core.flow.task.TaskOrchestration;

import java.io.File;
import java.net.URL;
import java.net.URLClassLoader;

/**
 * 动态类加载器：从编译产物目录加载并实例化 {@link TaskOrchestration}。
 * <p>
 * 父加载器用 {@code TaskOrchestration} 自己的加载器，保证能访问工程里的类。
 */
public class DynamicTaskLoader {

    /**
     * 加载并实例化。
     *
     * @param classDir  编译产物目录
     * @param className 类名（不含包名）
     */
    public TaskOrchestration load(File classDir, String className) throws Exception {
        if (classDir == null || !classDir.isDirectory()) {
            throw new IllegalStateException("编译产物目录不存在: " + classDir);
        }
        URL url = classDir.toURI().toURL();
        URLClassLoader loader = new URLClassLoader(
                new URL[]{url}, TaskOrchestration.class.getClassLoader());
        try {
            Class<?> clazz = loader.loadClass(className);
            Object instance = clazz.newInstance();
            if (!(instance instanceof TaskOrchestration)) {
                throw new IllegalStateException(
                        className + " 没有实现 TaskOrchestration 接口");
            }
            return (TaskOrchestration) instance;
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException("找不到编译后的类: " + className
                    + "（检查 public class 名是否与文件名一致）", e);
        }
    }
}
