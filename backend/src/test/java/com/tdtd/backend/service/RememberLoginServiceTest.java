package com.tdtd.backend.service;

import com.tdtd.backend.mapper.RememberLoginMapper;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class RememberLoginServiceTest {

    @Test
    void 로그인_유지_토큰과_쿠키는_30일로_발급된다() {
        // 준비: 실제 DB 대신 가짜 Mapper 사용
        RememberLoginMapper mapper = mock(RememberLoginMapper.class);
        RememberLoginService service =
                new RememberLoginService(mapper, false);
        MockHttpServletResponse response =
                new MockHttpServletResponse();

        // 실행: 운영 서비스의 토큰 발급 기능 호출
        service.issue(1L, response);

        // 검증: DB에 전달하는 기간이 30일인지
        verify(mapper).insert(anyString(), eq(1L), eq(30));

        // 검증: 쿠키의 유효기간도 30일인지
        // 30일 × 24시간 × 60분 × 60초 = 2,592,000초
        assertTrue(response.getHeaders("Set-Cookie").stream()
                .anyMatch(header ->
                        header.startsWith("TDTD_REMEMBER=")
                        && header.contains("Max-Age=2592000")));
    }
}