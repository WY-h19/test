package org.example.takeout.service;

import org.example.takeout.common.BusinessException;
import org.example.takeout.common.JwtUtil;
import org.example.takeout.common.LoginLimitManager;
import org.example.takeout.common.PasswordValidator;
import org.example.takeout.dto.AdminLoginDTO;
import org.example.takeout.dto.PasswordDTO;
import org.example.takeout.entity.Employee;
import org.example.takeout.mapper.EmployeeMapper;
import org.example.takeout.vo.AdminLoginVO;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * 管理端账号业务：登录、新增账号、改密码
 */
@Service
@RequiredArgsConstructor
public class EmployeeService {

    private final EmployeeMapper employeeMapper;
    private final BCryptPasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final LoginLimitManager loginLimitManager;

    /** 管理端限流 key 前缀，和用户端区分开 */
    private static final String LIMIT_PREFIX = "admin:";

    /**
     * 登录：四道关卡，缺一不可
     *
     * ① 账号存在吗
     * ② 密码对得上吗
     * ③ 账号被停用了吗
     * ④ 签发令牌
     *
     * 注意 ① 和 ② 的报错文案完全一样 —— 这是刻意的。
     * 如果 ① 提示「账号不存在」、② 提示「密码错误」，攻击者就能靠报错差异
     * 一个个试出哪些账号是真实存在的（这叫「账号枚举」）。
     *
     * 另外叠加失败次数限制：同一账号 5 分钟内失败 5 次即锁定（练习 2）。
     */
    public AdminLoginVO login(AdminLoginDTO dto) {
        String key = LIMIT_PREFIX + dto.getUsername().trim();
        // 登录前先看是否已被锁定
        loginLimitManager.checkLocked(key);

        // ① 查账号。trim() 去掉用户误输入的首尾空格
        Employee employee = employeeMapper.getByUsername(dto.getUsername().trim());
        if (employee == null) {
            loginLimitManager.recordFailure(key);
            throw new BusinessException("账号或密码错误");
        }

        // ② 校验密码：不是解密比对，而是把明文再算一遍哈希，比较结果
        if (!passwordEncoder.matches(dto.getPassword(), employee.getPassword())) {
            loginLimitManager.recordFailure(key);
            throw new BusinessException("账号或密码错误");
        }

        // ③ 校验状态：密码对了，但账号可能已被管理员停用
        if (employee.getStatus() != null && employee.getStatus() == 0) {
            throw new BusinessException("该账号已被禁用，请联系管理员");
        }

        // 登录成功：清零失败次数
        loginLimitManager.recordSuccess(key);

        // ④ 签发令牌。用管理端密钥签名，用户端接口验不过
        String token = jwtUtil.createAdminToken(employee.getId(), employee.getUsername(), employee.getName());
        return new AdminLoginVO(token, employee.getId(), employee.getUsername(), employee.getName(), employee.getRole());
    }

    /** 查当前登录人。返回前把密码哈希抹掉，避免跟着响应泄露出去 */
    public Employee getById(Long id) {
        Employee e = employeeMapper.getById(id);
        if (e != null) {
            e.setPassword(null);
        }
        return e;
    }

    /**
     * 新增账号（管理端的「注册」）
     *
     * 三个关键动作：
     *   1. 查重 —— 应用层先挡一次
     *   2. 强度校验 + encode —— 密码必须满足复杂度要求，明文转哈希，绝不明文入库
     *   3. 兜底 —— 数据库唯一索引 uk_employee_username 挡住并发插入
     */
    public void save(Employee employee) {
        if (!StringUtils.hasText(employee.getUsername())) {
            throw new BusinessException("请输入登录账号");
        }
        if (!StringUtils.hasText(employee.getName())) {
            throw new BusinessException("请输入姓名");
        }
        if (!StringUtils.hasText(employee.getPassword())) {
            throw new BusinessException("请输入密码");
        }
        // 密码强度校验：≥8 位，含大写、小写、特殊字符
        if (!PasswordValidator.isValid(employee.getPassword())) {
            throw new BusinessException(PasswordValidator.MESSAGE);
        }
        if (employeeMapper.countByUsername(employee.getUsername().trim(), null) > 0) {
            throw new BusinessException("账号已存在，请更换");
        }

        employee.setUsername(employee.getUsername().trim());
        // ★ 核心：明文 → BCrypt 哈希。同一个密码每次 encode 结果都不同（因为盐随机）
        employee.setPassword(passwordEncoder.encode(employee.getPassword()));
        employee.setRole(StringUtils.hasText(employee.getRole()) ? employee.getRole() : "EMPLOYEE");
        employee.setStatus(employee.getStatus() == null ? 1 : employee.getStatus());

        employeeMapper.insert(employee);
    }

    /**
     * 修改密码
     *
     * 必须先验原密码，否则令牌被盗后攻击者可以直接改密占号。
     * 新密码同样必须满足强度规则。
     */
    public void changePassword(Long id, PasswordDTO dto) {
        Employee employee = employeeMapper.getById(id);
        if (employee == null) {
            throw new BusinessException("账号不存在");
        }
        if (!passwordEncoder.matches(dto.getOldPassword(), employee.getPassword())) {
            throw new BusinessException("原密码不正确");
        }
        if (!PasswordValidator.isValid(dto.getNewPassword())) {
            throw new BusinessException(PasswordValidator.MESSAGE);
        }

        Employee update = new Employee();
        update.setId(id);
        update.setPassword(passwordEncoder.encode(dto.getNewPassword()));
        employeeMapper.update(update);
    }
}
