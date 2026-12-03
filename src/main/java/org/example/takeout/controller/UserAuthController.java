package org.example.takeout.controller;

import org.example.takeout.common.BaseContext;
import org.example.takeout.common.Result;
import org.example.takeout.dto.UserLoginDTO;
import org.example.takeout.entity.User;
import org.example.takeout.service.UserAuthService;
import org.example.takeout.vo.UserLoginVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * 用户端认证接口（手机号 + 验证码，首次登录自动注册）
 */
@RestController
@RequestMapping("/user")
@RequiredArgsConstructor
public class UserAuthController {

    private final UserAuthService userAuthService;

    /**
     * 发送验证码
     *
     * 验证码为 6 位随机数，只打印到后端控制台（代替发短信），
     * 不再通过响应体返回给前端，避免任何人都能登录任意手机号。
     */
    @PostMapping("/sendCode")
    public Result<Void> sendCode(@RequestParam String phone) {
        userAuthService.sendCode(phone);
        return Result.success("验证码已发送，请注意查收（演示环境请查看后端控制台）", null);
    }

    /**
     * 登录 / 注册
     *
     * 一个接口两件事：
     *   老用户 → 登录成功
     *   新用户 → 自动注册后登录成功（isNewUser = true）
     */
    @PostMapping("/login")
    public Result<UserLoginVO> login(@RequestBody @Valid UserLoginDTO dto) {
        UserLoginVO vo = userAuthService.login(dto);
        return Result.success(vo.getIsNewUser() ? "欢迎新用户，已自动注册" : "登录成功", vo);
    }

    /**
     * 查当前登录用户
     *
     * 这个接口不在 excludePathPatterns 里，所以必须带令牌才能访问。
     * 它是验证「拦截器 + ThreadLocal」是否生效最简单的方式。
     */
    @GetMapping("/info")
    public Result<User> info() {
        return Result.success(userAuthService.getById(BaseContext.getCurrentId()));
    }
}
