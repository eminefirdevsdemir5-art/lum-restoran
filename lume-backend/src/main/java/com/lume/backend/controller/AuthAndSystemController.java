package com.lume.backend.controller;

import com.lume.backend.security.SecurityUtils;
import com.lume.backend.service.AuthService;
import com.lume.backend.service.MenuService;
import com.lume.common.dto.ApiResponse;
import com.lume.common.dto.AuthDtos.*;
import jakarta.validation.Valid;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

@RestController
@RequestMapping("/api/v1")
public class AuthAndSystemController {

    private final AuthService authService;
    private final MenuService menuService;

    public AuthAndSystemController(AuthService authService, MenuService menuService) {
        this.authService = authService;
        this.menuService = menuService;
    }

    @GetMapping("/system/health")
    public ApiResponse<Map<String, Object>> health() {
        return ApiResponse.ok(Map.of(
                "status", "UP",
                "application", "Lumé Restaurant Backend",
                "version", "1.0.0",
                "demoMode", authService.isDemoMode()
        ));
    }

    @GetMapping("/system/demo-info")
    public ApiResponse<Map<String, Object>> demoInfo() {
        return ApiResponse.ok(Map.of("demoMode", authService.isDemoMode()));
    }

    @PostMapping("/auth/login")
    public ApiResponse<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return ApiResponse.ok("Giriş başarılı", authService.login(request));
    }

    @PostMapping("/auth/register")
    public ApiResponse<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ApiResponse.ok("Kayıt başarıyla tamamlandı", authService.registerCustomer(request));
    }

    @PostMapping("/auth/password-reset/request")
    public ApiResponse<PasswordResetTokenResponse> requestReset(@Valid @RequestBody PasswordResetRequestDto req) {
        return ApiResponse.ok(authService.requestPasswordReset(req));
    }

    @PostMapping("/auth/password-reset/confirm")
    public ApiResponse<Void> confirmReset(@Valid @RequestBody PasswordResetConfirmDto req) {
        authService.confirmPasswordReset(req);
        return ApiResponse.ok("Şifreniz başarıyla güncellendi", null);
    }

    @GetMapping("/profile")
    public ApiResponse<UserProfileDto> myProfile() {
        return ApiResponse.ok(authService.getProfile(SecurityUtils.currentUser().getUserId()));
    }

    @PutMapping("/profile")
    public ApiResponse<UserProfileDto> updateProfile(@Valid @RequestBody UpdateProfileRequest req) {
        return ApiResponse.ok("Profil güncellendi",
                authService.updateProfile(SecurityUtils.currentUser().getUserId(), req));
    }

    @PostMapping("/profile/change-password")
    public ApiResponse<Void> changePassword(@Valid @RequestBody ChangePasswordRequest req) {
        authService.changePassword(SecurityUtils.currentUser().getUserId(), req);
        return ApiResponse.ok("Şifreniz değiştirildi", null);
    }

    @GetMapping("/files/{folder}/{filename:.+}")
    public ResponseEntity<Resource> serveFile(@PathVariable String folder, @PathVariable String filename) {
        try {
            Path p = menuService.resolveUploadedFile(folder, filename);
            String ct = Files.probeContentType(p);
            return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType(ct != null ? ct : "application/octet-stream"))
                    .body(new FileSystemResource(p));
        } catch (Exception ex) {
            return ResponseEntity.notFound().build();
        }
    }
}
