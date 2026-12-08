package org.example.takeout.common;

import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.validation.BindException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * 全局异常处理
 *
 * 三种异常在这里被「翻译」成统一的 Result：
 *   1. BusinessException        —— 业务规则不满足（验证码错、密码错、账号禁用），返回 4001
 *   2. 参数校验异常              —— @Valid 不通过（用户名/手机号为空、格式不对），返回 400
 *   3. DuplicateKeyException    —— 数据库唯一索引冲突（并发注册同一手机号），返回 4001
 *
 * 注意第 3 条：这就是「数据库兜底」真正生效的地方。
 * 应用层查重没拦住，最终由唯一索引拦住，这里把异常转成一句人话。
 *
 * ★【本次修改说明】★
 *   原来：所有错误一律 code = 0，前端分不出「参数没填」和「业务失败」。
 *   现在：
 *     - 业务错误 → 4001
 *     - 参数校验失败（含「空用户名」这种必填项为空）→ 400
 *     - 未登录仍然走拦截器里的 401，不经过这里
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    /** 业务异常：直接把消息和异常自带的 code 返回给前端（默认 4001，参数类为 400） */
    @ExceptionHandler(BusinessException.class)
    public Result<Void> handleBusiness(BusinessException e) {
        log.warn("业务异常: {} (code={})", e.getMessage(), e.getCode());
        // ★【本次修改】原来固定 Result.error(msg)（即 0），现在带上异常里的状态码：
        //    普通业务错误 = 4001，参数为空一类 = 400
        return Result.error(e.getCode(), e.getMessage());
    }

    /**
     * 参数校验失败：取出第一条校验消息，比如「请输入账号」「手机号格式不正确」
     *
     * ★【本次修改】这一类统一返回 400（参数错误）。
     *   例如管理端登录时用户名为空：AdminLoginDTO 上的 @NotBlank(message = "请输入账号") 不通过，
     *   就会走到这里，前端收到 { "code": 400, "msg": "请输入账号" }。
     */
    @ExceptionHandler({MethodArgumentNotValidException.class, BindException.class})
    public Result<Void> handleValid(Exception e) {
        String msg = "参数校验失败";
        if (e instanceof MethodArgumentNotValidException ex && ex.getBindingResult().getFieldError() != null) {
            msg = ex.getBindingResult().getFieldError().getDefaultMessage();
        } else if (e instanceof BindException ex && ex.getFieldError() != null) {
            msg = ex.getFieldError().getDefaultMessage();
        }
        // ★【本次修改】原来 Result.error(msg) 返回 0，现在显式返回 400，表示「请求参数不合法」
        return Result.error(Result.CODE_PARAM_ERROR, msg);
    }

    /** 唯一索引冲突：并发注册同一手机号时，第二条 insert 会走到这里（业务冲突，4001） */
    @ExceptionHandler(DuplicateKeyException.class)
    public Result<Void> handleDuplicate(DuplicateKeyException e) {
        log.warn("唯一约束冲突: {}", e.getMessage());
        // ★【本次修改】原来返回 0，现在返回 4001
        return Result.error(Result.CODE_ERROR, "该手机号已注册，请直接登录");
    }

    /** 兜底：任何没预料到的异常（服务端异常，按业务错误 4001 返回） */
    @ExceptionHandler(Exception.class)
    public Result<Void> handleOther(Exception e) {
        log.error("系统异常", e);
        // ★【本次修改】原来返回 0，现在返回 4001
        return Result.error(Result.CODE_ERROR, "服务器开小差了：" + e.getMessage());
    }
}