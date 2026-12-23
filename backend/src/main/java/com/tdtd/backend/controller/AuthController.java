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

//로그인 유지
import com.tdtd.backend.service.RememberLoginService;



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
    
    private static final String REMEMBER_REQUEST = "REMEMBER_LOGIN_REQUEST";
    private final RememberLoginService rememberLogin;


    
    public AuthController(
            KakaoAuthClient kakaoClient,
            AuthService authService,
            @Value("${app.frontend-url}") String frontendUrl, RememberLoginService rememberLogin) {
        this.kakaoClient = kakaoClient;
        this.authService = authService;
        this.frontendUrl = frontendUrl;
        this.rememberLogin = rememberLogin;
        
    }

    // 요청 확인값을 세션에 저장
    //로그인
    @GetMapping("/kakao")
    public void start(
            HttpServletRequest request,
            HttpServletResponse response,
            @RequestParam(name = "remember", defaultValue = "false") boolean remember) throws IOException {

        HttpSession session = request.getSession();
        String state = UUID.randomUUID().toString();

        session.setAttribute(STATE, state);
        session.setAttribute(STATE_TIME, System.currentTimeMillis());
        session.setAttribute(REMEMBER_REQUEST, remember); //로그인 하는 동안 체크 여부를 세션에 잠시 저장

        response.sendRedirect(kakaoClient.authorizeUrl(state));
    }

    // 카카오 인증 후 로그인 세션 생성
    //로그인 성공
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
            //기존 쿠키가 있으면 폐기하고, 이번에 체크한 경우에만 쿠키 새로 발급
            boolean remember = Boolean.TRUE.equals(session.getAttribute(REMEMBER_REQUEST));
            session.removeAttribute(REMEMBER_REQUEST);
            rememberLogin.revoke(request);
            if (remember) {
                rememberLogin.issue(member.id(), response);
            } else {
                rememberLogin.clearCookie(response);
            }
            session.setAttribute(MEMBER_ID, member.id());
            session.setMaxInactiveInterval(30 * 60);
        } catch (RuntimeException exception) {
            response.sendRedirect(callbackUrl(true));
            return;
        }

        response.sendRedirect(callbackUrl(false));
    }

    // 새로고침 시 서버 로그인 상태 확인
    //다시 접속했을 때
    @GetMapping("/me")
    public LoginMemberResponse me(HttpServletRequest request, HttpServletResponse response) {
        response.setHeader("Cache-Control", "no-store");
        HttpSession session = request.getSession(false);
        Long memberId = session != null && session.getAttribute(MEMBER_ID) instanceof Long id
            ? id : null;
        boolean restoring = memberId == null;

        if (restoring) memberId = rememberLogin.findMemberId(request);

        if (memberId == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);

        var member = authService.findMember(memberId);

        if (member == null) {
            if (session != null) session.invalidate();
            rememberLogin.clearCookie(response);
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        if (restoring) {
            if (session != null) session.invalidate();
            request.getSession(true).setAttribute(MEMBER_ID, member.id());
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
    public void withdraw(
            @RequestHeader(value = "Origin", required = false) String origin,
            HttpServletRequest request, HttpServletResponse response) {
        requireFrontendOrigin(origin);
        HttpSession session = request.getSession(false);
        boolean complete = authService.withdraw(requireMemberId(session));
        rememberLogin.clearCookie(response);
        endSession(session);
        response.setStatus(complete ? 204 : 202);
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
            HttpServletRequest request, HttpServletResponse response) {

        requireFrontendOrigin(origin);
        //로그아웃·탈퇴: 유지 쿠키도 같이 끊기        
        try {
            rememberLogin.revoke(request);
            rememberLogin.clearCookie(response);
        } finally {
            endSession(request.getSession(false));
        }
    }

    private void endSession(HttpSession session) {
        if (session == null) return;
        try {
            session.removeAttribute(MEMBER_ID);
            session.invalidate();
        } catch (IllegalStateException alreadyInvalidated) {
            // 다른 요청에서 이미 종료된 세션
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