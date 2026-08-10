package com.project.demo.utils;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

/**
 * 密码加密工具类
 * - BCrypt 加密（新版）
 * - MD5 兼容（旧版）
 * - 自动识别密码格式
 */
public class PasswordUtil {

    private static final BCryptPasswordEncoder ENCODER = new BCryptPasswordEncoder();

    /**
     * BCrypt 加密
     */
    public static String encode(String rawPassword) {
        return ENCODER.encode(rawPassword);
    }

    /**
     * BCrypt 校验
     */
    public static boolean matches(String rawPassword, String encodedPassword) {
        if (rawPassword == null || encodedPassword == null) {
            return false;
        }
        try {
            return ENCODER.matches(rawPassword, encodedPassword);
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * 判断是否为 BCrypt 格式
     * BCrypt 格式：$2a$XX$ 或 $2b$XX$ 开头
     */
    public static boolean isBCrypt(String password) {
        if (password == null) return false;
        return password.startsWith("$2a$") || password.startsWith("$2b$");
    }
}
