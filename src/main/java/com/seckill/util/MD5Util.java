package com.seckill.util;

import org.apache.commons.codec.digest.DigestUtils;

public class MD5Util {

    // 生成 8 位随机盐值
    public static String generateSalt() {
        return DigestUtils.md5Hex(String.valueOf(System.nanoTime())).substring(0, 8);
    }

    // MD5(盐值 + 明文 + 盐值)
    public static String md5(String rawPassword, String salt) {
        String input = salt + rawPassword + salt;
        return DigestUtils.md5Hex(input);
    }

    // 验证密码
    public static boolean verify(String rawPassword, String salt, String
            encryptedPassword) {
        return md5(rawPassword, salt).equals(encryptedPassword);
    }
}