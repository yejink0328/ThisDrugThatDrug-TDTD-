// 세션 생성·조회·로그아웃 API

package com.tdtd.backend.controller;

import java.io.IOException;
import java.util.UUID;

import com.tdtd.backend.client.KakaoAuthClient;
import com.tdtd.backend.dto.auth.LoginMemberResponse;
import com.tdtd.backend.domain.Member;
import com.tdtd.backend.service.AuthService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private static final String MEMBER_ID = "LOGIN_MEMBER_ID";
    private static final String STATE = "KAKAO_STATE";
    private static final String STATE_TIME = "KAKAO_STATE_TIME";
    private static final long STATE_TTL = 10 * 60 * 1000L;

    private final KakaoAuthClient kakaoClient;
    private final AuthService authService;
    private final String frontendUrl;

    public AuthController(
            KakaoAuthClient kakaoClient,
            AuthService authService,
            @Value("${app.frontend-url}") String frontendUrl) {
        this.kakaoClient = kakaoClient;
        this.authService = authService;
        this.frontendUrl = frontendUrl;
    }

    // 요청 확인값을 세션에 저장
    @GetMapping("/kakao")
    public void start(
            HttpServletRequest request,
            HttpServletResponse response) throws IOException {

        HttpSession session = request.getSession();
        String state = UUID.randomUUID().toString();

        session.setAttribute(STATE, state);
        session.setAttribute(STATE_TIME, System.currentTimeMillis());

        response.sendRedirect(kakaoClient.authorizeUrl(state));
    }

    // 카카오 인증 후 로그인 세션 생성
    @GetMapping("/kakao/callback")
    public void callback(
            @RequestParam(required = false) String code,
            @RequestParam(required = false) String state,
            @RequestParam(required = false) String error,
            HttpServletRequest request,
            HttpServletResponse response) throws IOException {

        HttpSession session = request.getSession(false);

        if (!consumeState(session, state)
                || error != null
                || code == null
                || code.isBlank()) {
            response.sendRedirect(callbackUrl(true));
            return;
        }

        try {
            var member = authService.login(code);

            // 로그인 전 세션 ID 교체
            request.changeSessionId();
            session.setAttribute(MEMBER_ID, member.id());
            session.setMaxInactiveInterval(30 * 60);
        } catch (RuntimeException exception) {
            response.sendRedirect(callbackUrl(true));
            return;
        }

        response.sendRedirect(callbackUrl(false));
    }

    // 새로고침 시 서버 로그인 상태 확인
    @GetMapping("/me")
    public LoginMemberResponse me(HttpServletRequest request) {
        HttpSession session = request.getSession(false);

        if (session == null
                || !(session.getAttribute(MEMBER_ID) instanceof Long memberId)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }

        var member = authService.findMember(memberId);

        if (member == null) {
            session.invalidate();
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }

        return memberResponse(member);
    }

    @PatchMapping("/me")
    public LoginMemberResponse changeDisplayName(
            @RequestHeader(value = "Origin", required = false) String origin,
            @RequestBody DisplayNameRequest body,
            HttpServletRequest request) {
        requireFrontendOrigin(origin);
        return memberResponse(authService.changeDisplayName(
                requireMemberId(request.getSession(false)), body.displayName()));
    }

    @DeleteMapping("/me")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void withdraw(
            @RequestHeader(value = "Origin", required = false) String origin,
            HttpServletRequest request) {
        requireFrontendOrigin(origin);
        HttpSession session = request.getSession(false);
        authService.withdraw(requireMemberId(session));
        session.invalidate();
    }

    private record DisplayNameRequest(String displayName) {}

    private static Long requireMemberId(HttpSession session) {
        if (session == null || !(session.getAttribute(MEMBER_ID) instanceof Long memberId)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        return memberId;
    }

    private void requireFrontendOrigin(String origin) {
        if (!frontendUrl.equals(origin)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
    }

    private static LoginMemberResponse memberResponse(Member member) {
        return new LoginMemberResponse(member.id(),
                member.kakaoId() == null ? null : member.kakaoId().toString(), member.displayName());
    }

    // 서비스 로그인 세션 종료
    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(
            @RequestHeader(value = "Origin", required = false) String origin,
            HttpServletRequest request) {

        requireFrontendOrigin(origin);

        HttpSession session = request.getSession(false);

        if (session != null) {
            session.invalidate();
        }
    }

    private boolean consumeState(HttpSession session, String state) {
        if (session == null) return false;

        Object expected;
        Object createdAt;

        // 확인값은 한 번만 사용
        synchronized (session) {
            expected = session.getAttribute(STATE);
            createdAt = session.getAttribute(STATE_TIME);
            session.removeAttribute(STATE);
            session.removeAttribute(STATE_TIME);
        }

        if (state == null
                || !state.equals(expected)
                || !(createdAt instanceof Long time)) {
            return false;
        }

        long age = System.currentTimeMillis() - time;
        return age >= 0 && age <= STATE_TTL;
    }

    private String callbackUrl(boolean failed) {
        return frontendUrl + "/auth/kakao/callback"
                + (failed ? "?error=login_failed" : "");
    }
}