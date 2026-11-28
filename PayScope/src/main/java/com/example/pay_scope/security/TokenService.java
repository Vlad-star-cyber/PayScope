package com.example.pay_scope.security;

public interface TokenService {
    String issue(AuthUser user);
}
