package com.tdtd.backend.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.Base64;
import java.util.HexFormat;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import com.tdtd.backend.mapper.RememberLoginMapper;



@Service
public class RememberLoginService {
    private static final String COOKIE_NAME = "TDTD_REMEMBER";
    private static final int DAYS = 30;
    private final SecureRandom random = new SecureRandom();
    private final boolean secure;
    private final RememberLoginMapper rememberLoginMapper;

    public RememberLoginService(
        RememberLoginMapper rememberLoginMapper,
        @Value("${app.remember-cookie-secure:true}") boolean secure
        ) {
        this.rememberLoginMapper = rememberLoginMapper;
        this.secure = secure;
    }

    public void issue(long memberId, HttpServletResponse response) {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        rememberLoginMapper.insert(hash(token), memberId, DAYS);
        writeCookie(response, token, Duration.ofDays(DAYS));
    }

    public Long findMemberId(HttpServletRequest request) {
        String token = readCookie(request);
        if (token == null) return null;
        return rememberLoginMapper.findMemberId(hash(token));
    }

    public void revoke(HttpServletRequest request) {
        String token = readCookie(request);
        if (token != null) {
            rememberLoginMapper.deleteByTokenHash(hash(token));
        }
    }

    public void clearCookie(HttpServletResponse response) {
        writeCookie(response, "", Duration.ZERO);
    }

    private void writeCookie(HttpServletResponse response, String token, Duration age) {
        var cookie = ResponseCookie.from(COOKIE_NAME, token)
                .httpOnly(true).secure(secure).sameSite("Lax")
                .path("/api/auth").maxAge(age).build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    private static String readCookie(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) return null;
        for (Cookie cookie : cookies) {
            if (COOKIE_NAME.equals(cookie.getName())
                    && cookie.getValue().matches("[A-Za-z0-9_-]{43}")) {
                return cookie.getValue();
            }
        }
        return null;
    }

    private static String hash(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.US_ASCII));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}