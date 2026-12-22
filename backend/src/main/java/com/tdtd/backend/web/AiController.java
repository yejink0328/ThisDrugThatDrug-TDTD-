package com.tdtd.backend.web;

import com.tdtd.backend.ai.AiExplainService;
import com.tdtd.backend.common.ApiExceptionHandler.ErrorBody;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/ai")
public class AiController {

    public record ExplainRequest(
        @NotBlank @Pattern(regexp = "\\d{1,20}") String newId,
        @Size(max = 15) List<@Pattern(regexp = "\\d{1,20}") String> existingIds) {}

    /** cached = true 이면 이미 만들어 둔 설명을 다시 보여 준 것이다. */
    public record ExplainResponse(String explanation, boolean cached) {}

    private final AiExplainService service;

    public AiController(AiExplainService service) {
        this.service = service;
    }

    @PostMapping("/explain")
    public ExplainResponse explain(@Valid @RequestBody ExplainRequest request) {
        var result = service.explain(request.newId(), request.existingIds());
        return new ExplainResponse(result.text(), result.cached());
    }

    /** AI를 쓸 수 없어도 화면은 기본 안내를 보여 줄 수 있게 503 과 짧은 메시지만 돌려준다. */
    @ExceptionHandler(AiExplainService.AiUnavailableException.class)
    public ResponseEntity<ErrorBody> unavailable(AiExplainService.AiUnavailableException e) {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
            .body(new ErrorBody("AI 설명을 지금은 만들 수 없어요. 아래 기본 안내를 확인해 주세요."));
    }
}
