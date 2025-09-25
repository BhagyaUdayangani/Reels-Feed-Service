package com.highlight.post.config;

import com.highlight.post.entity.SpordUser;
import com.highlight.post.enums.AuthProvider;
import com.highlight.post.tokenmapper.objects.Role;
import com.highlight.post.util.AttributesCommon;
import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.Key;
import java.util.*;

@Component
@Slf4j
@RequiredArgsConstructor
public class JwtTokenProvider {
    private static final String DEVICE_ID = "JWT_DEVICE_ID";
    private static final String DEVICE = "DEVICE_NAME";
    private static final String AUTH_PROVIDER = "AUTH_PROVIDER";
    private static final String AUTH_MOBILE = "JWT_MOBILE";
    private static final String AUTH_EMAIL = "JWT_EMAIL";

    @Value("${jwt.secretKey}")
    private String secretKey = "04ca023b39512e46d0c2cf4b48d5aac61d34302994c87ed4eff225dcf3b0a218739f3897051a057f9b846a69ea2927a587044164b7bae5e1306219d50b588cb1";

    public Authentication getAuthentication(String token) {
        SecretKey key = Keys.hmacShaKeyFor(secretKey.getBytes(StandardCharsets.UTF_8));

        Claims claims = Jwts.parserBuilder().setSigningKey(key).build().parseClaimsJws(token).getBody();

        JwsHeader<?> header = Jwts.parserBuilder().setSigningKey(key).build().parseClaimsJws(token).getHeader();

        List<Role> authoritiesClaim = extractRolesFromToken(token);
        String deviceId = (String) header.get(DEVICE_ID);
        String device = (String)header.get(DEVICE);
        String authProvider = (String) header.get(AUTH_PROVIDER);
        String phoneNumber = (String) header.get(AUTH_MOBILE);
        String email = (String) header.get(AUTH_EMAIL);

        String role = "";

        if(!authoritiesClaim.isEmpty()){
            List<Role> filter = authoritiesClaim.stream().filter((r -> !r.getRoleName().equals("ROLE_GUEST"))).toList();
            if(!filter.isEmpty()){
                role = filter.get(0).getRoleName();
            }
        }

        Collection<? extends GrantedAuthority> authorities = authoritiesClaim.isEmpty()
                ? AuthorityUtils.NO_AUTHORITIES
                : AuthorityUtils.commaSeparatedStringToAuthorityList(authoritiesClaim.toString());

        SpordUser principal = new SpordUser.Builder()
                .username(claims.getSubject())
                .password("")
                .authorities(authorities)
                .deviceId(deviceId)
                .device(device)
                .authProvider(AuthProvider.valueOf(authProvider))
                .phoneNumber(phoneNumber)
                .email(email)
                .role(role)
                .build();
        return new UsernamePasswordAuthenticationToken(principal, token, authorities);
    }

    public boolean validateToken(String token) {
        try {
            SecretKey key = Keys.hmacShaKeyFor(secretKey.getBytes(StandardCharsets.UTF_8));

            Claims claims = Jwts.parserBuilder().setSigningKey(key).build().parseClaimsJws(token).getBody();
            // parseClaimsJws will check the expiration date. No need to do here.
            log.info("expiration date: {}", claims.getExpiration());
            return true;
        } catch (JwtException | IllegalArgumentException e) {
            log.info("Invalid JWT token: {}", e.getMessage());
            log.trace("Invalid JWT token trace.", e);
        }
        return false;
    }

    public List<Role> extractRolesFromToken(String token) {
        Key signingKey = new SecretKeySpec(secretKey.getBytes(), SignatureAlgorithm.HS256.getJcaName());
        try {
            JwsHeader<?> header = Jwts.parserBuilder().setSigningKey(signingKey).build().parseClaimsJws(token).getHeader();

            if (header.containsKey(AttributesCommon.JWT_HEADER_AUTH_ROLES)) {
                List<Map<String, String>> roleMaps = (List<Map<String, String>>) header.get(AttributesCommon.JWT_HEADER_AUTH_ROLES);
                List<Role> roles = new ArrayList<>();
                if (roleMaps != null) {  // ✅ Prevents NullPointerException
                    for (Map<String, String> roleMap : roleMaps) {
                        String roleName = roleMap.get("roleName");  // ✅ Directly fetch value
                        if (roleName != null) {  // ✅ Avoids adding null Role
                            roles.add(new Role(roleName));
                        }
                    }
                }
                return roles;
            }
        } catch (JwtException | IllegalArgumentException e) {
            log.error("Invalid JWT token: {}", e.getMessage());
            // Optionally, log the stack trace in debug mode only
            log.debug("Stack trace: ", e);
        }
        return Collections.emptyList(); // Return an empty list if roles cannot be extracted
    }

}
