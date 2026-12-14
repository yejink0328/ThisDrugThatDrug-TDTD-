package com.tdtd.backend.web;

import com.tdtd.backend.judgment.CheckResult;
import com.tdtd.backend.judgment.JudgmentService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class CheckController {

    public record CheckRequest(
        @NotBlank @Pattern(regexp = "\\d{1,20}") String newId,
        @Size(max = 15) List<@Pattern(regexp = "\\d{1,20}") String> existingIds) {}

    private final JudgmentService service;

    public CheckController(JudgmentService service) {
        this.service = service;
    }

    @PostMapping("/check")
    public CheckResult check(@Valid @RequestBody CheckRequest request) {
        return service.check(request.newId(), request.existingIds());
    }
}