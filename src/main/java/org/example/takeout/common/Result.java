package org.example.takeout.common;

import lombok.Data;

import java.io.Serializable;

/**
 * 统一响应结果
 *
 * 约定四个状态码，全项目通用（注意：这里放的是响应体里的 code 字段，不是 HTTP 状态码）：
 *   code = 200    成功
 *   code = 4001   业务失败（验证码错、密码错、账号禁用……），msg 里放给用户看的原因
 *   code = 400    参数校验失败（用户名/手机号/密码为空、格式不对）
 *   code = 401    未登录 / 登录已失效，前端据此跳回登录页
 *
 * 为什么要统一？前端只需要判断 code，不用为每个接口写一套错误处理。
 *
 * ★【本次修改说明】★
 *   原来：成功写死 1、失败写死 0，和常见约定不直观（1 表示成功，容易和布尔 true 混淆）。
 *   现在：改成 成功=200、业务错误=4001、参数为空/不合法=400，并抽成常量，
 *        以后所有 new 出来的 Result 都从这里取值，前端只需认这几个数字。
 *   401（未登录）保持原样不动，因为前端跳登录页的逻辑依赖它。
 */
@Data
public class Result<T> implements Serializable {

    // ★【本次修改】把状态码定义成常量，避免散落在各处写魔法数字
    /** 成功 */
    public static final Integer CODE_SUCCESS = 200;
    /** 业务错误（有业务规则没通过） */
    public static final Integer CODE_ERROR = 4001;
    /** 参数错误（必填项为空、格式不合法，例如空用户名） */
    public static final Integer CODE_PARAM_ERROR = 400;
    /** 未登录 / 令牌失效 */
    public static final Integer CODE_UNAUTHORIZED = 401;

    private Integer code;
    private String msg;
    private T data;

    public static <T> Result<T> success() {
        Result<T> r = new Result<>();
        // ★【本次修改】原为 r.code = 1（成功），现统一返回 200
        r.code = CODE_SUCCESS;
        r.msg = "操作成功";
        return r;
    }

    public static <T> Result<T> success(T data) {
        Result<T> r = new Result<>();
        // ★【本次修改】原为 r.code = 1（成功），现统一返回 200
        r.code = CODE_SUCCESS;
        r.msg = "操作成功";
        r.data = data;
        return r;
    }

    public static <T> Result<T> success(String msg, T data) {
        Result<T> r = new Result<>();
        // ★【本次修改】原为 r.code = 1（成功），现统一返回 200
        r.code = CODE_SUCCESS;
        r.msg = msg;
        r.data = data;
        return r;
    }

    /** 业务失败：默认返回 4001 */
    public static <T> Result<T> error(String msg) {
        Result<T> r = new Result<>();
        // ★【本次修改】原为 r.code = 0（失败），现改为 4001
        //    约定：4001 专指「业务逻辑上的错误」，如账号或密码错误、验证码过期
        r.code = CODE_ERROR;
        r.msg = msg;
        return r;
    }

    /** 指定状态码：参数校验失败用 400，未登录用 401 */
    public static <T> Result<T> error(Integer code, String msg) {
        Result<T> r = new Result<>();
        r.code = code;
        r.msg = msg;
        return r;
    }
}