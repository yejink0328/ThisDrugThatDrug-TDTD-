package com.tdtd.backend.controller;

import com.tdtd.backend.service.SavedCombinationService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SavedCombinationControllerTest {
    private final SavedCombinationService service = mock(SavedCombinationService.class);
    private final SavedCombinationController controller = new SavedCombinationController(service, "http://localhost:5173");

    private MockHttpServletRequest signedIn(long memberId) {
        var request = new MockHttpServletRequest();
        request.getSession().setAttribute("LOGIN_MEMBER_ID", memberId);
        return request;
    }

    @Test
    void rejectsAllAnonymousOperations() {
        var request = new MockHttpServletRequest();
        assertEquals(HttpStatus.UNAUTHORIZED, assertThrows(ResponseStatusException.class,
                () -> controller.list(request, new MockHttpServletResponse())).getStatusCode());
        assertEquals(HttpStatus.UNAUTHORIZED, assertThrows(ResponseStatusException.class,
                () -> controller.save(request, "http://localhost:5173",
                        new SavedCombinationController.SaveRequest("test", List.of("drug")))).getStatusCode());
        assertEquals(HttpStatus.UNAUTHORIZED, assertThrows(ResponseStatusException.class,
                () -> controller.delete(request, "http://localhost:5173", 1L)).getStatusCode());
        verifyNoInteractions(service);
    }

    @Test
    void listsOnlySessionMemberAndDisablesCaching() {
        when(service.list(7L)).thenReturn(List.of());
        var response = new MockHttpServletResponse();
        controller.list(signedIn(7L), response);
        verify(service).list(7L);
        assertEquals("no-store", response.getHeader("Cache-Control"));
    }

     @Test
    void savesUsingSessionMember() {
        var combination = new com.tdtd.backend.domain.SavedCombination();
        combination.setId(3L);

        when(service.save(7L, "test", List.of("drug")))
                .thenReturn(
                        new SavedCombinationService.SaveResult(
                                combination,
                                false
                        )
                );

        when(service.get(7L, 3L))
                .thenReturn(
                        new SavedCombinationService.CombinationResponse(
                                3L,
                                "test",
                                java.time.LocalDateTime.now(),
                                List.of()
                        )
                );

        var response = controller.save(
                signedIn(7L),
                "http://localhost:5173",
                new SavedCombinationController.SaveRequest(
                        "test",
                        List.of("drug")
                )
        );

        assertEquals(3L, response.id());
        assertEquals("test", response.name());
        assertFalse(response.alreadySaved());

        verify(service).save(7L, "test", List.of("drug"));
        verify(service).get(7L, 3L);
    }

        @Test
    void returnsAlreadySavedForExistingCombination() {
        var combination = new com.tdtd.backend.domain.SavedCombination();
        combination.setId(3L);

        when(service.save(7L, "test", List.of("drug")))
                .thenReturn(
                        new SavedCombinationService.SaveResult(
                                combination,
                                true
                        )
                );

        when(service.get(7L, 3L))
                .thenReturn(
                        new SavedCombinationService.CombinationResponse(
                                3L,
                                "test",
                                java.time.LocalDateTime.now(),
                                List.of()
                        )
                );

        var response = controller.save(
                signedIn(7L),
                "http://localhost:5173",
                new SavedCombinationController.SaveRequest(
                        "test",
                        List.of("drug")
                )
        );

        assertEquals(3L, response.id());
        assertTrue(response.alreadySaved());
    }

    @Test
    void returnsNameDuplicateCode() {
        var exception =
                new SavedCombinationService.DuplicateCombinationException(
                        SavedCombinationService.DuplicateKind.NAME
                );

        var response = controller.handleDuplicate(exception);

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("NAME", response.getBody().code());
    }

    @Test
    void returnsCompositionDuplicateCode() {
        var exception =
                new SavedCombinationService.DuplicateCombinationException(
                        SavedCombinationService.DuplicateKind.COMPOSITION
                );

        var response = controller.handleDuplicate(exception);

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("COMPOSITION", response.getBody().code());
    }

    @Test
    void cannotDeleteAnotherMembersRecord() {
        when(service.delete(8L, 3L)).thenReturn(false);
        var error = assertThrows(ResponseStatusException.class,
                () -> controller.delete(signedIn(8L), "http://localhost:5173", 3L));
        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
        verify(service).delete(8L, 3L);
    }

    @Test
    void rejectsWritesFromOtherOrigins() {
        assertEquals(HttpStatus.FORBIDDEN, assertThrows(ResponseStatusException.class,
                () -> controller.delete(signedIn(7L), "https://other.example", 3L)).getStatusCode());
        assertEquals(HttpStatus.FORBIDDEN, assertThrows(ResponseStatusException.class,
                () -> controller.save(signedIn(7L), null,
                        new SavedCombinationController.SaveRequest("test", List.of("drug")))).getStatusCode());
        verifyNoInteractions(service);
    }
        @Test
    void deletesCombinationUsingSessionMember() {
        when(service.delete(7L, 3L))
                .thenReturn(true);

        assertDoesNotThrow(
                () -> controller.delete(
                        signedIn(7L),
                        "http://localhost:5173",
                        3L
                )
        );

        verify(service).delete(7L, 3L);
    }

    @Test
    void doesNotReturnSuccessWhenDeleteFails() {
        when(service.delete(7L, 3L))
                .thenThrow(
                        new IllegalStateException("DB delete failed")
                );

        assertThrows(
                IllegalStateException.class,
                () -> controller.delete(
                        signedIn(7L),
                        "http://localhost:5173",
                        3L
                )
        );

        verify(service).delete(7L, 3L);
    }
        @Test
    void getsCombinationUsingSessionMember() {
        var combination =
                new SavedCombinationService.CombinationResponse(
                        3L,
                        "아침약",
                        java.time.LocalDateTime.now(),
                        List.of()
                );

        when(service.get(7L, 3L))
                .thenReturn(combination);

        var response = new MockHttpServletResponse();

        var result = controller.get(
                signedIn(7L),
                response,
                3L
        );

        assertEquals(3L, result.id());
        assertEquals("아침약", result.name());
        assertEquals("no-store", response.getHeader("Cache-Control"));

        verify(service).get(7L, 3L);
    }

    @Test
    void rejectsAnonymousCombinationLookup() {
        var request = new MockHttpServletRequest();
        var response = new MockHttpServletResponse();

        var error = assertThrows(
                ResponseStatusException.class,
                () -> controller.get(request, response, 3L)
        );

        assertEquals(
                HttpStatus.UNAUTHORIZED,
                error.getStatusCode()
        );

        verifyNoInteractions(service);
    }

    @Test
    void cannotGetAnotherMembersCombination() {
        when(service.get(8L, 3L))
                .thenThrow(
                        new ResponseStatusException(HttpStatus.NOT_FOUND)
                );

        var error = assertThrows(
                ResponseStatusException.class,
                () -> controller.get(
                        signedIn(8L),
                        new MockHttpServletResponse(),
                        3L
                )
        );

        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());

        verify(service).get(8L, 3L);
    }
}
