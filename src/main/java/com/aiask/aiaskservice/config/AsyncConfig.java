package com.aiask.aiaskservice.config;

import org.springframework.web.servlet.config.annotation.AsyncSupportConfigurer;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.security.web.context.request.async.SecurityContextCallableProcessingInterceptor;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.context.annotation.Bean;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.slf4j.MDC;
import org.springframework.core.task.AsyncTaskExecutor;

import java.util.concurrent.Callable;
import java.util.concurrent.Future;



@Configuration
@EnableAsync
public class AsyncConfig implements WebMvcConfigurer {

    @Bean(name = "taskExecutor")
    public AsyncTaskExecutor taskExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(5);
        executor.setMaxPoolSize(10);
        executor.setQueueCapacity(100);
        executor.setThreadNamePrefix("Async-");
        // 传递 MDC
        executor.setTaskDecorator(runnable -> {
            var contextMap = MDC.getCopyOfContextMap();
            return () -> {
                if (contextMap != null) MDC.setContextMap(contextMap);
                try {
                    runnable.run();
                } finally {
                    MDC.clear();
                }
            };
        });

        executor.initialize();
        return new SecurityContextAwareExecutor(executor);
    }

    // 配置异步支持：绑定任务执行器 + 安全上下文传递拦截器
    @Override
    public void configureAsyncSupport(AsyncSupportConfigurer configurer) {
        configurer.setTaskExecutor(taskExecutor());
        configurer.registerCallableInterceptors(new SecurityContextCallableProcessingInterceptor());
    }

    // 包装器类：包装 Spring 的 AsyncTaskExecutor，保证安全上下文传递
    public static class SecurityContextAwareExecutor implements AsyncTaskExecutor {
        private final AsyncTaskExecutor delegate;

        public SecurityContextAwareExecutor(AsyncTaskExecutor delegate) {
            this.delegate = delegate;
        }

        @Override
        public void execute(Runnable task) {
            SecurityContext context = SecurityContextHolder.getContext();
            delegate.execute(() -> {
                SecurityContextHolder.setContext(context);
                try {
                    task.run();
                } finally {
                    SecurityContextHolder.clearContext();
                }
            });
        }

        @Override
        public void execute(Runnable task, long startTimeout) {
            SecurityContext context = SecurityContextHolder.getContext();
            delegate.execute(() -> {
                SecurityContextHolder.setContext(context);
                try {
                    task.run();
                } finally {
                    SecurityContextHolder.clearContext();
                }
            }, startTimeout);
        }

        @Override
        public Future<?> submit(Runnable task) {
            SecurityContext context = SecurityContextHolder.getContext();
            return delegate.submit(() -> {
                SecurityContextHolder.setContext(context);
                try {
                    task.run();
                } finally {
                    SecurityContextHolder.clearContext();
                }
            });
        }

        @Override
        public <T> Future<T> submit(Callable<T> task) {
            SecurityContext context = SecurityContextHolder.getContext();
            return delegate.submit(() -> {
                SecurityContextHolder.setContext(context);
                try {
                    return task.call();
                } finally {
                    SecurityContextHolder.clearContext();
                }
            });
        }
    }
}

