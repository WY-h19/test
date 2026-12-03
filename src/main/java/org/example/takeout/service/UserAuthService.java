package org.example.takeout.service;

import org.example.takeout.common.BusinessException;
import org.example.takeout.common.JwtUtil;
import org.example.takeout.common.LoginLimitManager;
import org.example.takeout.dto.UserLoginDTO;
import org.example.takeout.entity.User;
import org.example.takeout.mapper.UserMapper;
import org.example.takeout.vo.UserLoginVO;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 用户端登录：手机号 + 短信验证码
 *
 * 这个类是全篇最值得看的一段代码：注册和登录被合并成了同一个方法。
 *
 * 为什么可以合并？
 *   手机号 + 验证码的方式里，「能不能证明这个手机号是你的」这一步，
 *   登录和注册是完全一样的。既然已经验证过了，就没必要再让用户填一次表单。
 *
 * 流程：
 *   验证码对不对 → 按手机号查人 → 查不到就插入 → 签发令牌
 */
@Service
@RequiredArgsConstructor
public class UserAuthService {

    private static final Logger log = LoggerFactory.getLogger(UserAuthService.class);

    /** 验证码有效期：5 分钟（毫秒） */
    private static final long CODE_TTL = 5 * 60_000L;

    /** 用户端限流 key 前缀，和管理端区分开 */
    private static final String LIMIT_PREFIX = "user:";

    private final UserMapper userMapper;
    private final JwtUtil jwtUtil;
    private final LoginLimitManager loginLimitManager;

    /** 手机号 → 验证码记录（练习 1：随机 6 位，内存暂存，不返回前端） */
    private final Map<String, CodeEntry> codeCache = new ConcurrentHashMap<>();

    /** 验证码记录：code 为 6 位随机数，expireAt 为过期时间戳 */
    private static class CodeEntry {
        String code;
        long expireAt;

        CodeEntry(String code, long expireAt) {
            this.code = code;
            this.expireAt = expireAt;
        }
    }

    /**
     * 发送验证码（练习 1）
     *
     * 1. 生成 6 位随机数；
     * 2. 暂存到内存并设 5 分钟过期；
     * 3. 打印到控制台代替发短信，不再把验证码返回给前端。
     *
     * 真实项目应：调用短信服务商接口 → 存 Redis 设过期 → 做发送频率限制。
     */
    public void sendCode(String phone) {
        if (phone == null || !phone.matches("^1[3-9]\\d{9}$")) {
            throw new BusinessException("手机号格式不正确");
        }
        String code = String.format("%06d", ThreadLocalRandom.current().nextInt(1000000));
        codeCache.put(phone, new CodeEntry(code, System.currentTimeMillis() + CODE_TTL));
        // 演示环境：验证码只打印到后端控制台，不通过响应返回
        log.info("【短信验证码】手机号 {} 的验证码：{}（5 分钟内有效）", phone, code);
    }

    /**
     * 登录 / 注册
     */
    public UserLoginVO login(UserLoginDTO dto) {
        String key = LIMIT_PREFIX + dto.getPhone();
        // 登录前先看是否已被锁定（练习 2）
        loginLimitManager.checkLocked(key);

        // ① 校验验证码：必须和刚发送、且未过期的随机验证码一致
        CodeEntry entry = codeCache.get(dto.getPhone());
        long now = System.currentTimeMillis();
        if (entry == null || entry.expireAt < now || !entry.code.equals(dto.getCode())) {
            loginLimitManager.recordFailure(key);
            throw new BusinessException("验证码不正确或已过期");
        }
        // 校验通过：删掉已使用的验证码，清零失败次数
        codeCache.remove(dto.getPhone());
        loginLimitManager.recordSuccess(key);

        // ② 按手机号查人
        User user = userMapper.getByPhone(dto.getPhone());
        boolean isNew = false;

        // ③ 查不到 —— 这就是新用户，就地完成注册
        if (user == null) {
            user = new User();
            user.setPhone(dto.getPhone());
            // 昵称自动生成：食光用户 + 手机后四位，例如「食光用户1111」
            user.setName("食光用户" + dto.getPhone().substring(7));
            userMapper.insert(user);
            isNew = true;
        }

        // ④ 签发用户端令牌（用 user-secret，管理端接口验不过）
        String token = jwtUtil.createUserToken(user.getId());
        return new UserLoginVO(token, user.getId(), user.getPhone(), user.getName(), isNew);
    }

    public User getById(Long id) {
        return userMapper.getById(id);
    }
}
