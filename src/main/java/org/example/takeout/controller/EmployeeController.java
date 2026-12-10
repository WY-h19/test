package org.example.takeout.controller;

import org.example.takeout.common.Result;
import org.example.takeout.entity.Employee;
import org.example.takeout.service.EmployeeService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * 管理端账号创建接口
 *
 * 这就是管理端的「注册」入口：由已登录的管理员在后台新增一个员工账号。
 * 和用户端的自助注册不同 —— 管理端不允许自己注册自己，
 * 只能由已有管理员开通，这是权限上的基本要求。
 *
 * 这个接口需要令牌（不在 excludePathPatterns 里），
 * 所以它也顺带演示了「带令牌才能调用受保护接口」。
 */
@RestController
@RequestMapping("/admin")
@RequiredArgsConstructor
public class EmployeeController {

    private final EmployeeService employeeService;

    @PostMapping("/employee")
    public Result<Void> save(@RequestBody Employee employee) {
        employeeService.save(employee);
        return Result.success("账号创建成功", null);
    }


    /**
     * 按编号查账号（TASK 01）
     *
     * 访问地址：GET /admin/employee/3
     * 5 处留空对应：
     *   ① 类上已有 @RestController + @RequestMapping("/admin")
     *   ② @GetMapping("/employee/{id}")  —— 这里的 {id} 是路径变量占位符
     *   ③ @PathVariable                   —— 把 URL 里的 3 取出来赋给形参 id
     *   ④ employeeService.getById(id)      —— 调 Service，Service 里会抹掉密码再返回
     *   ⑤ #{id}                            —— 写在 EmployeeMapper.xml 的 SQL 里
     *
     * 注意：/admin/** 不在 excludePathPatterns 里，所以这个接口必须先登录拿令牌，
     *       请求头带上 token 才能访问，否则被拦截器拦下返回 401。
     */
    @GetMapping("/employee/{id}")
    public Result<Employee> getById(@PathVariable Long id) {
        return Result.success(employeeService.getById(id));
    }
}
