package com.tdtd.backend.web;

import com.tdtd.backend.ai.AiChatService;
import com.tdtd.backend.ai.AiExplainService;
import com.tdtd.backend.common.ApiExceptionHandler.ErrorBody;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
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

    /** 로그인한 사용자의 회원 번호가 들어 있는 세션 키 (AuthController 와 같은 값) */
    private static final String MEMBER_ID = "LOGIN_MEMBER_ID";

    public record ExplainRequest(
        @NotBlank @Pattern(regexp = "\\d{1,20}") String newId,
        @Size(max = 15) List<@Pattern(regexp = "\\d{1,20}") String> existingIds,
        @Size(max = 600) String symptom) {}

    /** cached = true 이면 이미 만들어 둔 설명을 다시 보여 준 것이다. sections = 세 칸으로 나눈 설명(형식을 못 알아보면 null). */
    public record ExplainResponse(String explanation, boolean cached, AiExplainService.Sections sections) {}

    /** 질문은 둘 중 하나만 보낸다: 미리 정한 질문의 questionId, 또는 직접 쓴 question(100자 이내). */
    public record AskRequest(
        @NotBlank @Pattern(regexp = "\\d{1,20}") String newId,
        @Size(max = 15) List<@Pattern(regexp = "\\d{1,20}") String> existingIds,
        @Pattern(regexp = "[a-z]{2,12}") String questionId,
        @Size(max = 300) String question,
        @Size(max = 600) String symptom) {}

    /** remaining = 오늘 이 조합에서 더 할 수 있는 질문 수, limit = 하루 한도 */
    public record AskResponse(String answer, boolean cached, int remaining, int limit) {}

    private final AiExplainService service;
    private final AiChatService chat;

    public AiController(AiExplainService service, AiChatService chat) {
        this.service = service;
        this.chat = chat;
    }

    @PostMapping("/explain")
    public ExplainResponse explain(@Valid @RequestBody ExplainRequest request) {
        var result = service.explain(request.newId(), request.existingIds(), request.symptom());
        return new ExplainResponse(result.text(), result.cached(), AiExplainService.parseSections(result.text()));
    }

    @PostMapping("/ask")
    public AskResponse ask(@Valid @RequestBody AskRequest request, HttpServletRequest http) {
        HttpSession session = http.getSession(true);
        Object memberId = session.getAttribute(MEMBER_ID);
        boolean member = memberId != null;
        String viewerKey = member ? "m" + memberId : "s" + session.getId();
        var answer = chat.ask(request.newId(), request.existingIds(), request.questionId(), request.question(),
            request.symptom(), viewerKey, member);
        return new AskResponse(answer.text(), answer.cached(), answer.remaining(), answer.limit());
    }

    /** AI를 쓸 수 없어도 화면은 기본 안내를 보여 줄 수 있게 503 과 짧은 메시지만 돌려준다. */
    @ExceptionHandler(AiExplainService.AiUnavailableException.class)
    public ResponseEntity<ErrorBody> unavailable(AiExplainService.AiUnavailableException e) {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
            .body(new ErrorBody("AI 설명을 지금은 만들 수 없어요. 아래 기본 안내를 확인해 주세요."));
    }

    @ExceptionHandler(AiChatService.ChatLimitException.class)
    public ResponseEntity<ErrorBody> limit(AiChatService.ChatLimitException e) {
        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
            .body(new ErrorBody("오늘 이 약 조합에 대해 물어볼 수 있는 횟수(" + e.limit() + "번)를 모두 사용했어요."));
    }

    @ExceptionHandler(AiChatService.InvalidQuestionException.class)
    public ResponseEntity<ErrorBody> invalidQuestion(AiChatService.InvalidQuestionException e) {
        return ResponseEntity.badRequest().body(new ErrorBody("질문을 확인해 주세요. 100자 이내로 입력해 주세요."));
    }
}
