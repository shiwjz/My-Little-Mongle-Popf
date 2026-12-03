/*
 * 작성: 성정헌
 * - 이 파일은 수업에서 배우지 않은 내용(static 블록과 LinkedHashMap 으로 이모티콘 표 만들기, 유니코드 이모지)이 대부분이라 AI 도움을 받았음
 * - 그중 수업에서 배운 문법(클래스, 조건문, 반복문, 예외 처리)은 그대로 사용함
 * - 람다식( -> )은 수업에서 배우지 않아 AI 도움을 받았음 (익명 클래스를 짧게 쓰는 문법)
 */
package common;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/** 이모티콘 코드 -> 표시할 글자. 서버는 검증, 클라이언트는 표시에 쓴다. */
public final class Emojis {

    private static final Map<String, String> MAP = new LinkedHashMap<>();

    static {
        MAP.put("heart", "\u2764\uFE0F");
        MAP.put("smile", "\uD83D\uDE04");
        MAP.put("cry", "\uD83D\uDE2D");
        MAP.put("angry", "\uD83D\uDE21");
        MAP.put("like", "\uD83D\uDC4D");
        MAP.put("star", "\u2B50");
    }

    private Emojis() {
    }

    /** 없는 코드면 null */
    public static String get(String code) {
        return MAP.get(code);
    }

    public static Set<String> codes() {
        return MAP.keySet();
    }
}