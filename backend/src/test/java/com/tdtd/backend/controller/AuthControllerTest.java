package com.tdtd.backend.controller;

import com.tdtd.backend.service.AuthService;
import com.tdtd.backend.service.RememberLoginService;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AuthControllerTest {
    private final AuthService auth = mock(AuthService.class);
    private final RememberLoginService remember = mock(RememberLoginService.class);
    private final AuthController controller = new AuthController(null, auth, "https://test.invalid", remember);
    private final MockHttpServletRequest request = new MockHttpServletRequest();
    private final MockHttpServletResponse response = new MockHttpServletResponse();

    @Test
    void invalidatesSessionEvenWhenRevocationFails() {
        request.getSession().setAttribute("LOGIN_MEMBER_ID", 7L);
        doThrow(new IllegalStateException()).when(remember).revoke(request);
        assertThrows(IllegalStateException.class, () -> controller.logout("https://test.invalid", request, response));
        assertNull(request.getSession(false));
        verify(remember, never()).clearCookie(response);
    }

    @Test
    void pendingWithdrawalEndsSessionWithoutClaimingCompletion() {
        request.getSession().setAttribute("LOGIN_MEMBER_ID", 7L);
        when(auth.withdraw(7L)).thenReturn(false);
        controller.withdraw("https://test.invalid", request, response);
        assertEquals(202, response.getStatus());
        assertNull(request.getSession(false));
        verify(remember).clearCookie(response);
    }
}
