package com.kk.business.quantization.utils;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;

/**
 * created with IntelliJ IDEA.
 * description: 用户密码散列工具（PBKDF2-HMAC-SHA256），存储格式 pbkdf2$迭代次数$盐(hex)$散列(hex)，约110字符
 * 兼容历史明文：不带该前缀的存量值按明文等值比对，登录成功后由业务层就地升级为散列
 * auth: kk
 * date: 2026-12-29
 */
public class PasswordUtil {

    /** 散列值前缀，同时用于识别是否为存量明文 */
    private static final String PREFIX = "pbkdf2$";

    private static final String ALGORITHM = "PBKDF2WithHmacSHA256";

    private static final int ITERATIONS = 10000;

    private static final int SALT_BYTES = 16;

    private static final int KEY_BITS = 256;

    private static final SecureRandom RANDOM = new SecureRandom();

    private PasswordUtil() {
    }

    /**
     * 生成密码散列，每次调用因随机盐而结果不同
     * @param rawPassword 明文密码
     * @return 可直接落库的散列串
     */
    public static String encode(String rawPassword) {
        if (rawPassword == null || rawPassword.isEmpty()) {
            throw new IllegalArgumentException("密码不能为空");
        }
        byte[] salt = new byte[SALT_BYTES];
        RANDOM.nextBytes(salt);
        return PREFIX + ITERATIONS + "$" + toHex(salt) + "$" + toHex(pbkdf2(rawPassword, salt, ITERATIONS));
    }

    /**
     * 校验明文与库中密码是否匹配
     * @param rawPassword 待校验明文
     * @param storedPassword 库中密码（散列串或存量明文）
     * @return 是否匹配
     */
    public static boolean matches(String rawPassword, String storedPassword) {
        if (rawPassword == null || rawPassword.isEmpty() || storedPassword == null || storedPassword.isEmpty()) {
            return false;
        }
        // 存量明文：定长比较，避免逐字符短路带来的时序差异
        if (!isHashed(storedPassword)) {
            return MessageDigest.isEqual(storedPassword.getBytes(StandardCharsets.UTF_8),
                    rawPassword.getBytes(StandardCharsets.UTF_8));
        }
        String[] parts = storedPassword.substring(PREFIX.length()).split("\\$");
        if (parts.length != 3) {
            return false;
        }
        int iterations;
        try {
            iterations = Integer.parseInt(parts[0]);
        } catch (NumberFormatException e) {
            return false;
        }
        byte[] salt = fromHex(parts[1]);
        byte[] expected = fromHex(parts[2]);
        if (salt == null || expected == null || iterations <= 0) {
            return false;
        }
        return MessageDigest.isEqual(expected, pbkdf2(rawPassword, salt, iterations));
    }

    /**
     * 是否为本工具生成的散列值，false 表示仍是存量明文
     * @param storedPassword 库中密码
     * @return 是否已散列
     */
    public static boolean isHashed(String storedPassword) {
        return storedPassword != null && storedPassword.startsWith(PREFIX);
    }

    private static byte[] pbkdf2(String rawPassword, byte[] salt, int iterations) {
        PBEKeySpec spec = new PBEKeySpec(rawPassword.toCharArray(), salt, iterations, KEY_BITS);
        try {
            return SecretKeyFactory.getInstance(ALGORITHM).generateSecret(spec).getEncoded();
        } catch (Exception e) {
            throw new IllegalStateException("密码散列计算失败", e);
        } finally {
            spec.clearPassword();
        }
    }

    private static String toHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            sb.append(Character.forDigit((b >> 4) & 0xf, 16)).append(Character.forDigit(b & 0xf, 16));
        }
        return sb.toString();
    }

    private static byte[] fromHex(String hex) {
        if (hex == null || hex.length() % 2 != 0) {
            return null;
        }
        byte[] bytes = new byte[hex.length() / 2];
        for (int i = 0; i < bytes.length; i++) {
            int hi = Character.digit(hex.charAt(i * 2), 16);
            int lo = Character.digit(hex.charAt(i * 2 + 1), 16);
            if (hi < 0 || lo < 0) {
                return null;
            }
            bytes[i] = (byte) ((hi << 4) | lo);
        }
        return bytes;
    }
}
