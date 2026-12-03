package org.example.takeout;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 外卖平台 —— 启动类
 *
 * 只包含认证相关的代码：登录、注册、令牌签发、令牌校验。
 */
@SpringBootApplication
@MapperScan("org.example.takeout.mapper")
public class TakeoutApplication {

    public static void main(String[] args) {
        SpringApplication.run(TakeoutApplication.class, args);
        System.out.println("""

                ============================================================
                  takeout started successfully
                  Base URL : http://localhost:8090

                  Admin login : POST /admin/login
                                {"username":"admin","password":"Abcdef1!"}
                  User  login : POST /user/sendCode?phone=手机号
                                验证码见后端控制台，再调 /user/login
                  Test file   : api.http
                  Front page  : http://localhost:8090/
                ============================================================
                """);
    }
}
