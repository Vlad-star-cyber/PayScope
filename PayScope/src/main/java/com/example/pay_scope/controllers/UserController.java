package com.example.pay_scope.controllers;

import com.example.pay_scope.controllers.dto.ApiRequests.ResetPasswordRequest;
import com.example.pay_scope.security.AuthUser;
import com.example.pay_scope.service.UserService;
import com.example.pay_scope.service.dto.Commands.CreateUser;
import com.example.pay_scope.service.dto.Views.UserView;
import lombok.RequiredArgsConstructor;
import org.bson.types.ObjectId;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/** UC-02 «Управлять учётными записями» (FR-04, FR-05). */
@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @GetMapping
    public Page<UserView> list(@AuthenticationPrincipal AuthUser actor,
                               @PageableDefault(size = 20) Pageable pageable) {
        return userService.list(actor, pageable);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserView create(@AuthenticationPrincipal AuthUser actor, @RequestBody CreateUser command) {
        return userService.create(actor, command);
    }

    @PatchMapping("/{id}/block")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void block(@AuthenticationPrincipal AuthUser actor, @PathVariable ObjectId id) {
        userService.setBlocked(actor, id, true);
    }

    @PatchMapping("/{id}/unblock")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unblock(@AuthenticationPrincipal AuthUser actor, @PathVariable ObjectId id) {
        userService.setBlocked(actor, id, false);
    }

    @PostMapping("/{id}/reset-password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void resetPassword(@AuthenticationPrincipal AuthUser actor, @PathVariable ObjectId id,
                              @RequestBody ResetPasswordRequest request) {
        userService.resetPassword(actor, id, request.temporaryPassword());
    }
}