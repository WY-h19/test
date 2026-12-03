package org.example.takeout.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * 根路径重定向：访问 / 直接 302 到用户端登录页。
 *
 * 放在 Controller 而不是静态页里，是为了让浏览器每次都向服务器要新页面，
 * 避免浏览器本地缓存了旧版登录页，出现「改了代码却还是旧页面、登录不跳转」。
 */
@Controller
public class RootRedirectController {

    @GetMapping("/")
    public String root() {
        return "redirect:/front/login.html";
    }
}
