package com.rengar.module.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 密码加密公钥响应
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AuthPublicKeyResponse {

    @Schema(description = "RSA 公钥（PEM 格式）")
    private String publicKey;
}
