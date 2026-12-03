package org.example.takeout.common;

/**
 * 密码强度校验器
 *
 * 规则（同时满足）：
 *   1. 长度不少于 8 位
 *   2. 必须包含大写字母 A-Z
 *   3. 必须包含小写字母 a-z
 *   4. 必须包含特殊字符（非字母、非数字）
 *
 * 数字不做强制要求，但允许出现。
 */
public final class PasswordValidator {

    /** 校验不通过时返回给前端的统一提示 */
    public static final String MESSAGE = "密码长度不少于8位，且必须同时包含大写字母、小写字母和特殊字符";

    private PasswordValidator() {
    }

    public static boolean isValid(String password) {
        if (password == null || password.length() < 8) {
            return false;
        }
        if (!password.matches(".*[A-Z].*")) {
            return false;
        }
        if (!password.matches(".*[a-z].*")) {
            return false;
        }
        // 非字母且非数字，视为特殊字符
        if (!password.matches(".*[^A-Za-z0-9].*")) {
            return false;
        }
        return true;
    }
}
