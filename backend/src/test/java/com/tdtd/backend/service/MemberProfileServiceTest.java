package com.tdtd.backend.service;

import com.tdtd.backend.client.KakaoAuthClient;
import com.tdtd.backend.domain.Member;
import com.tdtd.backend.mapper.MemberMapper;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class MemberProfileServiceTest {
    private final KakaoAuthClient kakao = mock(KakaoAuthClient.class);
    private final MemberMapper mapper = mock(MemberMapper.class);
    private final AuthService service = new AuthService(kakao, mapper, mock(PlatformTransactionManager.class));

    @Test
    void savesTrimmedDisplayNameForSignedInMember() {
        when(mapper.findByIdForUpdate(7L)).thenReturn(new Member(7L, 111L, null));
        assertEquals(new Member(7L, 111L, "Jelly"), service.changeDisplayName(7L, " Jelly "));
        verify(mapper).updateDisplayName(7L, "Jelly");
    }

    @Test
    void rejectsInvalidDisplayNamesWithoutWriting() {
        for (String name : new String[] { null, "   ", "a".repeat(31), "a\nb" }) {
            var error = assertThrows(ResponseStatusException.class, () -> service.changeDisplayName(7L, name));
            assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
        }
        verifyNoInteractions(mapper);
    }

    @Test
    void requiresAnExistingMemberToChangeName() {
        var error = assertThrows(ResponseStatusException.class, () -> service.changeDisplayName(7L, "Jelly"));
        assertEquals(HttpStatus.UNAUTHORIZED, error.getStatusCode());
        verify(mapper, never()).updateDisplayName(anyLong(), anyString());
    }

    @Test
    void unlinksKakaoBeforeDeletingTheMember() {
        when(mapper.lockForWithdrawal(7L)).thenReturn(new Member(7L, 111L, "Jelly"));
        when(kakao.hasAdminKey()).thenReturn(true);
        when(mapper.deleteById(7L)).thenReturn(1);
        when(mapper.withdrawalState(7L)).thenReturn(null, false, true);
        assertTrue(service.withdraw(7L));
        var order = inOrder(mapper, kakao);
        order.verify(mapper).lockForWithdrawal(7L);
        order.verify(mapper).enqueueWithdrawal(7L);
        order.verify(kakao).unlink(111L);
        order.verify(mapper).markUnlinked(7L);
        order.verify(mapper).deleteById(7L);
    }

    @Test
    void doesNotDeleteTheMemberIfKakaoFails() {
        when(mapper.lockForWithdrawal(7L)).thenReturn(new Member(7L, 111L, "Jelly"));
        when(kakao.hasAdminKey()).thenReturn(true);
        doThrow(new RestClientException("simulated failure")).when(kakao).unlink(111L);
        when(mapper.withdrawalState(7L)).thenReturn(null, false);
        assertFalse(service.withdraw(7L));
        verify(mapper).deferWithdrawal(7L);
        verify(mapper, never()).deleteById(anyLong());
    }

    @Test
    void doesNotDeleteTheMemberWhenAdminKeyIsMissing() {
        when(mapper.withdrawalState(7L)).thenReturn(null);
        when(mapper.lockForWithdrawal(7L)).thenReturn(new Member(7L, 111L, null));
        var error = assertThrows(ResponseStatusException.class, () -> service.withdraw(7L));
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, error.getStatusCode());
        verify(kakao, never()).unlink(anyLong());
        verify(mapper, never()).deleteById(anyLong());
    }

    @Test
    void retriesDeletionWithoutRepeatingUnlink() {
        when(mapper.lockForWithdrawal(7L)).thenReturn(new Member(7L, 111L, null));
        when(kakao.hasAdminKey()).thenReturn(true);
        when(mapper.withdrawalState(7L)).thenReturn(null, false, true);
        when(mapper.deleteById(7L)).thenReturn(0, 1);
        assertFalse(service.withdraw(7L));
        when(mapper.dueWithdrawals()).thenReturn(java.util.List.of(7L));
        service.retryWithdrawals();
        verify(kakao, times(1)).unlink(111L);
        verify(mapper, times(2)).deleteById(7L);
    }
}
