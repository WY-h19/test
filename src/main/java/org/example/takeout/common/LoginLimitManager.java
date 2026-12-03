package org.example.takeout.common;

import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 登录失败次数限制（练习 2）
 *
 * 规则：同一账号 5 分钟内连续失败 5 次就锁定，5 分钟后窗口自动重置；
 *       登录成功后立即清零失败次数。
 *
 * 实现说明：
 *   - 用 ConcurrentHashMap 存「账号 → 失败记录」，线程安全，适合 Tomcat 线程池环境。
 *   - key 区分两端：管理端 "admin:账号"，用户端 "user:手机号"，互不影响。
 *   - 记录里保存第一次失败的时间，超过 5 分钟视为新的一轮，重新计数。
 *
 * 注意：这是内存级限流，重启服务后计数清零；多实例部署时应换成 Redis。
 */
@Component
public class LoginLimitManager {

    /** 窗口内允许的最大失败次数 */
    private static final int MAX_FAILURE = 5;

    /** 统计窗口：5 分钟（毫秒） */
    private static final long WINDOW_MS = 5 * 60_000L;

    /** 账号 → 失败记录 */
    private final Map<String, Attempt> attempts = new ConcurrentHashMap<>();

    /** 失败记录：count 是窗口内已失败次数，firstTime 是本轮第一次失败的时间戳 */
    private static class Attempt {
        int count;
        long firstTime;
    }

    /**
     * 登录前先检查是否已被锁定。
     * 若锁定且仍在 5 分钟窗口内，直接抛业务异常；窗口过期则清掉旧记录。
     */
    public void checkLocked(String key) {
        Attempt a = attempts.get(key);
        if (a == null) {
            return;
        }
        if (System.currentTimeMillis() - a.firstTime >= WINDOW_MS) {
            attempts.remove(key);
            return;
        }
        if (a.count >= MAX_FAILURE) {
            throw new BusinessException("账号已锁定，请5分钟后再试");
        }
    }

    /**
     * 记录一次失败。
     * 若本次失败后达到 5 次，直接抛锁定异常；否则由调用方继续抛「账号或密码错误」。
     */
    public void recordFailure(String key) {
        long now = System.currentTimeMillis();
        Attempt a = attempts.computeIfAbsent(key, k -> new Attempt());
        // 窗口已过：清零重新开始
        if (now - a.firstTime >= WINDOW_MS) {
            a.count = 0;
            a.firstTime = now;
        }
        if (a.firstTime == 0) {
            a.firstTime = now;
        }
        a.count++;
        if (a.count >= MAX_FAILURE) {
            throw new BusinessException("账号已锁定，请5分钟后再试");
        }
    }

    /** 登录成功：清零该账号的失败次数 */
    public void recordSuccess(String key) {
        attempts.remove(key);
    }
}
