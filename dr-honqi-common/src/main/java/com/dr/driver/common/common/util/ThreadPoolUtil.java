package com.dr.driver.common.common.util;

import lombok.extern.slf4j.Slf4j;
import org.springframework.util.Assert;

import java.util.Collections;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 线程池工具类（单例模式，统一管理线程池）
 * 特性：可自定义核心参数、支持多种任务提交方式、提供线程池状态监控
 */
@Slf4j
public class ThreadPoolUtil {

    // 线程池单例实例
    private static volatile ThreadPoolExecutor threadPool;

    // 私有构造器（防止外部实例化）
    private ThreadPoolUtil() {}

    /**
     * 初始化线程池（默认配置）
     * 核心线程数：CPU核心数 * 2
     * 最大线程数：CPU核心数 * 4
     * 队列容量：1000
     * 空闲线程存活时间：60秒
     */
    public static ThreadPoolExecutor initDefault() {
        int corePoolSize = Runtime.getRuntime().availableProcessors() * 2;
        int maximumPoolSize = Runtime.getRuntime().availableProcessors() * 4;
        return init(corePoolSize, maximumPoolSize, 1000);
    }

    /**
     * 自定义初始化线程池
     * @param corePoolSize 核心线程数（始终保持的线程数）
     * @param maximumPoolSize 最大线程数（允许的最大线程数）
     * @param queueCapacity 任务队列容量
     * @return 线程池实例
     */
    public static ThreadPoolExecutor init(int corePoolSize, int maximumPoolSize, int queueCapacity) {
        Assert.isTrue(corePoolSize > 0, "核心线程数必须大于0");
        Assert.isTrue(maximumPoolSize >= corePoolSize, "最大线程数必须大于等于核心线程数");
        Assert.isTrue(queueCapacity > 0, "队列容量必须大于0");

        if (threadPool == null || threadPool.isShutdown() || threadPool.isTerminated()) {
            synchronized (ThreadPoolUtil.class) {
                if (threadPool == null || threadPool.isShutdown() || threadPool.isTerminated()) {
                    // 线程工厂（自定义线程名称，便于问题排查）
                    ThreadFactory threadFactory = new ThreadFactory() {
                        private final AtomicInteger threadNumber = new AtomicInteger(1);
                        private final String namePrefix = "dragonrise-thread-";

                        @Override
                        public Thread newThread(Runnable r) {
                            Thread thread = new Thread(r, namePrefix + threadNumber.getAndIncrement());
                            // 设置为非守护线程（避免主线程退出时强制终止任务）
                            if (thread.isDaemon()) {
                                thread.setDaemon(false);
                            }
                            // 设置线程优先级为正常
                            if (thread.getPriority() != Thread.NORM_PRIORITY) {
                                thread.setPriority(Thread.NORM_PRIORITY);
                            }
                            return thread;
                        }
                    };

                    // 拒绝策略：当线程池和队列都满时，由提交任务的线程执行（避免任务丢失）
                    RejectedExecutionHandler rejectedHandler = new ThreadPoolExecutor.CallerRunsPolicy();

                    // 创建线程池
                    threadPool = new ThreadPoolExecutor(
                            corePoolSize,
                            maximumPoolSize,
                            60L, // 空闲线程存活时间
                            TimeUnit.SECONDS,
                            new LinkedBlockingQueue<>(queueCapacity), // 任务队列（链表结构，FIFO）
                            threadFactory,
                            rejectedHandler
                    );

                    // 允许核心线程超时关闭（当线程池空闲时释放资源）
                    threadPool.allowCoreThreadTimeOut(true);

                    log.info("线程池初始化完成：核心线程数={}, 最大线程数={}, 队列容量={}",
                            corePoolSize, maximumPoolSize, queueCapacity);
                }
            }
        }
        return threadPool;
    }

    /**
     * 获取线程池实例（需先调用 init 或 initDefault 初始化）
     */
    public static ThreadPoolExecutor getInstance() {
        if (threadPool == null) {
            throw new IllegalStateException("线程池未初始化，请先调用 init 或 initDefault 方法");
        }
        return threadPool;
    }

    // ============================ 任务提交方法 ============================

    /**
     * 提交 Runnable 任务（无返回值）
     */
    public static void execute(Runnable task) {
        Assert.notNull(task, "任务不能为空");
        getInstance().execute(task);
    }

    /**
     * 提交 Callable 任务（有返回值）
     */
    public static <T> Future<T> submit(Callable<T> task) {
        Assert.notNull(task, "任务不能为空");
        return getInstance().submit(task);
    }

    /**
     * 提交 Runnable 任务并指定返回值
     */
    public static <T> Future<T> submit(Runnable task, T result) {
        Assert.notNull(task, "任务不能为空");
        return getInstance().submit(task, result);
    }

    /**
     * 提交任务并指定超时时间（超时后抛出 TimeoutException）
     */
    public static <T> T submitWithTimeout(Callable<T> task, long timeout, TimeUnit unit) throws Exception {
        Future<T> future = submit(task);
        try {
            return future.get(timeout, unit);
        } catch (TimeoutException e) {
            future.cancel(true); // 超时后取消任务
            throw new TimeoutException("任务执行超时：" + timeout + unit);
        }
    }

    // ============================ 线程池监控 ============================

    /**
     * 获取线程池状态信息
     */
    public static String getStatusInfo() {
        ThreadPoolExecutor pool = getInstance();
        return String.format(
                "线程池状态：核心线程数=%d, 活跃线程数=%d, 最大线程数=%d, " +
                        "任务总数=%d, 已完成任务数=%d, 队列任务数=%d, 线程池状态=%s",
                pool.getCorePoolSize(),
                pool.getActiveCount(),
                pool.getMaximumPoolSize(),
                pool.getTaskCount(),
                pool.getCompletedTaskCount(),
                pool.getQueue().size(),
                getPoolStatus(pool)
        );
    }

    /**
     * 解析线程池状态
     */
    private static String getPoolStatus(ThreadPoolExecutor pool) {
        if (pool.isShutdown()) {
            return "已关闭";
        } else if (pool.isTerminating()) {
            return "正在终止";
        } else if (pool.isTerminated()) {
            return "已终止";
        } else {
            return "运行中";
        }
    }

    // ============================ 线程池关闭 ============================

    /**
     * 平缓关闭线程池（等待已提交的任务完成，不接受新任务）
     */
    public static void shutdown() {
        if (threadPool != null && !threadPool.isShutdown()) {
            threadPool.shutdown();
            log.info("线程池已发起平缓关闭");
        }
    }

    /**
     * 立即关闭线程池（尝试中断正在执行的任务，未执行的任务被丢弃）
     */
    public static List<Runnable> shutdownNow() {
        if (threadPool != null && !threadPool.isShutdown()) {
            List<Runnable> remainingTasks = threadPool.shutdownNow();
            log.info("线程池已发起立即关闭，未执行的任务数：{}", remainingTasks.size());
            return remainingTasks;
        }
        return Collections.emptyList();
    }

    /**
     * 等待线程池关闭（最多等待指定时间）
     */
    public static boolean awaitTermination(long timeout, TimeUnit unit) throws InterruptedException {
        if (threadPool == null) {
            return true;
        }
        return threadPool.awaitTermination(timeout, unit);
    }
}
