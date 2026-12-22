package com.tdtd.backend.controller;

import com.tdtd.backend.service.SavedCombinationService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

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

    @GetMapping
    public List<SavedCombinationService.CombinationResponse> list(HttpServletRequest request,
            HttpServletResponse response) {
        response.setHeader("Cache-Control", "no-store");
        return service.list(requireMemberId(request));
    }

    @PostMapping
    public SavedCombinationService.CombinationResponse save(HttpServletRequest request,
            @RequestHeader(value = "Origin", required = false) String origin,
            @RequestBody SaveRequest body) {
        Long memberId = requireMemberId(request);
        requireOrigin(origin);
        try {
            var result = service.save(memberId, body.name(), body.drugIds());
            return service.get(memberId, result.combination().getId());
        } catch (SavedCombinationService.DuplicateCombinationException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, e.getKind().name());
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage());
        }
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
}
