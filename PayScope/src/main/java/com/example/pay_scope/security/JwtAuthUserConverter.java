package com.example.pay_scope.security;

import com.example.pay_scope.entities.enums.Role;
import org.bson.types.ObjectId;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;

/** Превращает проверенный JWT в Authentication, у которого principal – AuthUser. */
@Component
public class JwtAuthUserConverter implements Converter<Jwt, AbstractAuthenticationToken> {

    static final String CLAIM_LOGIN = "login";
    static final String CLAIM_ROLE = "role";
    static final String CLAIM_CLIENT_ID = "clientId";

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        Role role = Role.valueOf(jwt.getClaimAsString(CLAIM_ROLE));
        String clientId = jwt.getClaimAsString(CLAIM_CLIENT_ID);
        AuthUser user = new AuthUser(
                new ObjectId(Objects.requireNonNull(jwt.getSubject())),
                jwt.getClaimAsString(CLAIM_LOGIN),
                role,
                clientId == null ? null : new ObjectId(clientId));
        return new UsernamePasswordAuthenticationToken(user, jwt, List.of(new SimpleGrantedAuthority(role.authority())));
    }
}