package com.rengar.module.auth.controller;

import cn.dev33.satoken.annotation.SaIgnore;
import com.rengar.common.response.ApiResponse;
import com.rengar.module.auth.dto.AuthDetailResponse;
import com.rengar.module.auth.dto.AuthLoginRequest;
import com.rengar.module.auth.dto.AuthLoginResponse;
import com.rengar.module.auth.dto.AuthPasswordRequest;
import com.rengar.module.auth.dto.AuthPublicKeyResponse;
import com.rengar.module.auth.service.AuthService;
import com.rengar.security.CurrentUser;
import com.rengar.security.UserInfo;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 授权认证接口
 */
@Tag(name = "授权")
@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @SaIgnore
    @Operation(summary = "获取密码加密公钥")
    @PostMapping("/public-key")
    public ApiResponse<AuthPublicKeyResponse> publicKey() {
        return authService.getPublicKey();
    }

    @SaIgnore
    @Operation(summary = "用户登录")
    @PostMapping("/login")
    public ApiResponse<AuthLoginResponse> login(@Valid @RequestBody AuthLoginRequest request) {
        return authService.login(request);
    }

    @Operation(summary = "根据token获取用户详情")
    @PostMapping("/detail")
    public ApiResponse<AuthDetailResponse> detail(@CurrentUser UserInfo currentUser) {
        return authService.detail(currentUser);
    }

    @Operation(summary = "用户登出")
    @PostMapping("/logout")
    public ApiResponse<Boolean> logout(@CurrentUser UserInfo currentUser) {
        return authService.logout(currentUser);
    }

    @Operation(summary = "修改当前用户密码")
    @PostMapping("/password")
    public ApiResponse<Boolean> changePassword(
            @Valid @RequestBody AuthPasswordRequest request,
            @CurrentUser UserInfo currentUser
    ) {
        return authService.changePassword(request, currentUser);
    }
}
