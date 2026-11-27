package com.pki.ca.service;

import cn.hutool.core.util.HexUtil;
import cn.hutool.crypto.SmUtil;
import cn.hutool.crypto.asymmetric.SM2;
import com.pki.ca.common.BusinessException;
import com.pki.ca.config.AppProperties;
import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;

@Service
public class Sm2SignService {
    private final AppProperties appProperties;
    private SM2 sm2;

    public Sm2SignService(AppProperties appProperties) {
        this.appProperties = appProperties;
    }

    @PostConstruct
    public void init() {
        String privateKey = appProperties.getSm2().getPrivateKey();
        String publicKey = appProperties.getSm2().getPublicKey();
        if (privateKey == null || privateKey.isBlank() || publicKey == null || publicKey.isBlank()) {
            sm2 = SmUtil.sm2();
            appProperties.getSm2().setPrivateKey(sm2.getPrivateKeyBase64());
            appProperties.getSm2().setPublicKey(sm2.getPublicKeyBase64());
        } else {
            sm2 = SmUtil.sm2(privateKey, publicKey);
        }
    }

    private SM2 sm2() {
        if (sm2 == null) throw new BusinessException("SM2 未初始化");
        return sm2;
    }

    public String sign(byte[] data) {
        try {
            return HexUtil.encodeHexStr(sm2().sign(data));
        } catch (Exception e) {
            throw new BusinessException("SM2 签名失败: " + e.getMessage());
        }
    }

    public String signText(String text) {
        return sign(text.getBytes(StandardCharsets.UTF_8));
    }

    public boolean verify(byte[] data, String signatureHex) {
        try {
            return sm2().verify(data, HexUtil.decodeHex(signatureHex));
        } catch (Exception e) {
            return false;
        }
    }

    public boolean verifyText(String text, String signatureHex) {
        return verify(text.getBytes(StandardCharsets.UTF_8), signatureHex);
    }
}
