package com.example.pay_scope.controllers;

import com.example.pay_scope.controllers.dto.ApiRequests.ChangePasswordRequest;
import com.example.pay_scope.controllers.dto.ApiRequests.LoginRequest;
import com.example.pay_scope.controllers.dto.ApiRequests.LoginResponse;
import com.example.pay_scope.security.AuthUser;
import com.example.pay_scope.security.TokenService;
import com.example.pay_scope.service.AuthService;
import com.example.pay_scope.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/** UC-01 «Войти в систему», смена пароля (NFR-10). */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final UserService userService;
    private final TokenService tokenService;

    @PostMapping("/login")
    public LoginResponse login(@RequestBody LoginRequest request) {
        AuthUser user = authService.authenticate(request.login(), request.password());
        return new LoginResponse(tokenService.issue(user), user.login(), user.role(),
                user.role().getField(), user.clientId());
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(@AuthenticationPrincipal AuthUser actor) {
        authService.logout(actor);
    }

    @PostMapping("/change-password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changePassword(@AuthenticationPrincipal AuthUser actor, @RequestBody ChangePasswordRequest request) {
        userService.changePassword(actor, request.oldPassword(), request.newPassword());
    }
}