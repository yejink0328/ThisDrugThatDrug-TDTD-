package com.tdtd.backend.controller;

import com.tdtd.backend.service.SavedCombinationService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import com.tdtd.backend.domain.SavedMedicine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import org.springframework.http.ResponseEntity;

@RestController
@RequestMapping("/api/saved-combinations")
public class SavedCombinationController {
    private final SavedCombinationService service;
    private final String frontendUrl;

    public SavedCombinationController(SavedCombinationService service,
            @Value("${app.frontend-url}") String frontendUrl) {
        this.service = service;
        this.frontendUrl = frontendUrl;
    }

    public record SaveRequest(String name, List<String> drugIds) {}
        // 저장 결과와 기존 저장 여부를 함께 반환합니다.
    public record SaveResponse(
            Long id,
            String name,
            LocalDateTime savedAt,
            List<SavedMedicine> medicines,
            boolean alreadySaved
    ) {}

    // 중복 오류의 종류를 프론트엔드에 전달합니다.
    public record DuplicateResponse(
            String code
    ) {}

    @GetMapping
    public List<SavedCombinationService.CombinationResponse> list(HttpServletRequest request,
            HttpServletResponse response) {
        response.setHeader("Cache-Control", "no-store");
        return service.list(requireMemberId(request));
    }

    // 로그인 회원의 저장 조합 단건 조회
    @GetMapping("/{id}")
    public SavedCombinationService.CombinationResponse get(
            HttpServletRequest request,
            HttpServletResponse response,
            @PathVariable Long id
    ) {
        response.setHeader("Cache-Control", "no-store");

        Long memberId = requireMemberId(request);

        return service.get(memberId, id);
    }
    @PostMapping
    public SaveResponse save(
            HttpServletRequest request,
            @RequestHeader(value = "Origin", required = false) String origin,
            @RequestBody SaveRequest body
    ) {
        Long memberId = requireMemberId(request);
        requireOrigin(origin);

        try {
            var result = service.save(
                    memberId,
                    body.name(),
                    body.drugIds()
            );

            var combination = service.get(
                    memberId,
                    result.combination().getId()
            );

            return new SaveResponse(
                    combination.id(),
                    combination.name(),
                    combination.savedAt(),
                    combination.medicines(),
                    result.alreadySaved()
            );

        } catch (SavedCombinationService.DuplicateCombinationException e) {
            throw e;

        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    e.getMessage()
            );
        }
    }

    @ExceptionHandler(SavedCombinationService.DuplicateCombinationException.class)
    public ResponseEntity<DuplicateResponse> handleDuplicate(
            SavedCombinationService.DuplicateCombinationException e
    ) {
        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(new DuplicateResponse(e.getKind().name()));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(HttpServletRequest request,
            @RequestHeader(value = "Origin", required = false) String origin,
            @PathVariable Long id) {
        Long memberId = requireMemberId(request);
        requireOrigin(origin);
        if (!service.delete(memberId, id)) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
    }

    private Long requireMemberId(HttpServletRequest request) {
        var session = request.getSession(false);
        if (session == null || !(session.getAttribute("LOGIN_MEMBER_ID") instanceof Long id)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        return id;
    }

    private void requireOrigin(String origin) {
        if (!frontendUrl.equals(origin)) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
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
