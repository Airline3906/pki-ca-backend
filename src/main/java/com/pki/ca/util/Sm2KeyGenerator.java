package com.pki.ca.util;

import cn.hutool.crypto.SmUtil;
import cn.hutool.crypto.asymmetric.SM2;

/**
 * 运行一次生成 SM2 密钥对，把输出填入环境变量 SM2_PUBLIC_KEY / SM2_PRIVATE_KEY
 * 命令: mvn -q exec:java -Dexec.mainClass=com.pki.ca.util.Sm2KeyGenerator
 */
public class Sm2KeyGenerator {
    public static void main(String[] args) {
        SM2 sm2 = SmUtil.sm2();
        System.out.println("SM2_PUBLIC_KEY=" + sm2.getPublicKeyBase64());
        System.out.println("SM2_PRIVATE_KEY=" + sm2.getPrivateKeyBase64());
    }
}
