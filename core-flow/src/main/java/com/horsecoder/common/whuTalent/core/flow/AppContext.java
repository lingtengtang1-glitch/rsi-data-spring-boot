package com.horsecoder.common.whuTalent.core.flow;

import org.springframework.beans.BeansException;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;
import org.springframework.stereotype.Component;

/**
 * 静态持有 Spring 上下文。
 * <p>
 * 为什么需要：{@code @FlowComponent} 的流程代码类由流程引擎实例化，
 * 不走普通的依赖注入，拿不到 {@code LlmClient} 之类的 Bean。
 * 这里提供一个静态入口。
 */
@Component
public class AppContext implements ApplicationContextAware {

    private static volatile ApplicationContext context;

    @Override
    public void setApplicationContext(ApplicationContext applicationContext) throws BeansException {
        context = applicationContext;
    }

    public static <T> T getBean(Class<T> type) {
        ApplicationContext ctx = context;
        if (ctx == null) {
            throw new IllegalStateException("Spring 上下文尚未初始化");
        }
        return ctx.getBean(type);
    }

    public static boolean ready() {
        return context != null;
    }
}
