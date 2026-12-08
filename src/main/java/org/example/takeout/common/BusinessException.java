package org.example.takeout.common;

/**
 * 业务异常
 *
 * 用法：service 层发现业务规则不满足时，直接 throw new BusinessException("验证码不正确")。
 * 不用写 try-catch —— 由 GlobalExceptionHandler 统一捕获并转成 Result.error(msg)。
 *
 * 好处：业务代码只关心「什么时候该拦」，不关心「怎么返回给前端」。
 *
 * ★【本次修改说明】★
 *   原来异常里只有 message，状态码一律由异常处理器写成 0（现在为 4001）。
 *   现在给异常加了一个 code 字段：
 *     - 普通业务错误（密码错、验证码过期）不传 code，默认 4001；
 *     - 参数类错误（用户名为空、手机号为空）显式传 400。
 *   这样「哪一类错误对应哪个状态码」由抛出方决定，异常处理器只负责转发。
 */
public class BusinessException extends RuntimeException {

    /** 状态码：默认 4001（业务错误） */
    private final Integer code;

    /** 普通业务错误：默认 4001 */
    public BusinessException(String message) {
        super(message);
        // ★【本次修改】不指定时默认按业务错误 4001 返回
        this.code = Result.CODE_ERROR;
    }

    /** ★【本次修改】新增：指定状态码的构造器，参数类错误传 Result.CODE_PARAM_ERROR(400) */
    public BusinessException(Integer code, String message) {
        super(message);
        this.code = code;
    }

    public Integer getCode() {
        return code;
    }
}