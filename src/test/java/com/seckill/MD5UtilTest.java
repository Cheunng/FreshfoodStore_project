package com.seckill;

import com.seckill.util.MD5Util;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

public class MD5UtilTest {
    @Test
    public void testMD5AndVerify(){
        String rawPassword = "123456";
        String salt = MD5Util.generateSalt();

        String encrypted= MD5Util.md5(rawPassword,salt);

        Assertions.assertTrue(MD5Util.verify(rawPassword, salt, encrypted));
        Assertions.assertFalse(MD5Util.verify("wrong",salt,encrypted));

    }
    @Test
    public void testSaltIsRandom(){
        String salt1 = MD5Util.generateSalt();
        String salt2 = MD5Util.generateSalt();
        Assertions.assertFalse(salt1.equals(salt2));
    }
}
