package com.tdtd.backend.ai;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * AI 답에서 안전 규칙을 어긴 문장을 지운다. (지시문과 별개로 한 번 더 막는 장치)
 * - 언제나 지우는 표현: "괜찮아요", "안전해요", "문제없어요" 같은 안심 표현
 * - 설명서 인용이 아닐 때 지우는 표현: "드세요", "중단하세요" 같은 복용·중단 지시
 * 줄 앞의 칸 이름("핵심:" 등)은 그대로 둔다. 다 지워져서 남는 글이 없으면 기본 안내를 돌려준다.
 */
public final class AnswerGuard {

    static final String FALLBACK =
        "지금은 이 내용에 맞는 안내를 만들지 못했어요. 약 이름과 마지막으로 먹은 시간, 양을 약사에게 알려 확인해 주세요.";

    private static final Pattern ALWAYS = Pattern.compile(
        "괜찮아요|괜찮습니다|안전해요|안전합니다|안전한 조합|문제없|문제 없어요|문제가 없어요|먹어도 돼요|드셔도 돼요|드셔도 됩니다|먹어도 됩니다");
    private static final Pattern INSTRUCTION = Pattern.compile(
        "드세요|드십시오|복용하세요|복용하십시오|드시면 돼요|먹으면 돼요|중단하세요|끊으세요|줄이세요|늘리세요|그만 드");
    private static final Pattern QUOTE = Pattern.compile("설명서|적혀 있|되어 있");
    private static final Pattern LABEL = Pattern.compile("^\\s*(핵심|지금 할 수 있는 일|약과 관련된 추가 내용)\\s*[:：]\\s*");

    private AnswerGuard() {}

    public static String clean(String text) {
        if (text == null || text.isBlank()) {
            return FALLBACK;
        }
        List<String> out = new ArrayList<>();
        boolean anyContent = false;
        for (String line : text.split("\\R")) {
            var m = LABEL.matcher(line);
            String label = m.find() ? line.substring(0, m.end()) : "";
            String body = line.substring(label.length());
            String kept = keepSafe(body);
            if (!kept.isBlank()) {
                anyContent = true;
            }
            if (!label.isEmpty() || !kept.isBlank()) {
                out.add(label + kept);
            }
        }
        return anyContent ? String.join("\n", out).trim() : FALLBACK;
    }

    /** 문장 단위로 나눠 규칙을 어긴 문장만 뺀다. */
    static String keepSafe(String body) {
        List<String> kept = new ArrayList<>();
        for (String sentence : body.split("(?<=[.!?。])\\s+")) {
            if (sentence.isBlank()) {
                continue;
            }
            boolean bad = ALWAYS.matcher(sentence).find()
                || (INSTRUCTION.matcher(sentence).find() && !QUOTE.matcher(sentence).find());
            if (!bad) {
                kept.add(sentence.trim());
            }
        }
        return String.join(" ", kept);
    }

    /** 지워진 문장이 있었는지 (로그용) */
    public static boolean changed(String before, String after) {
        return before == null || !before.trim().equals(after);
    }
}
