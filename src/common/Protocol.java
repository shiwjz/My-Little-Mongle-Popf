
/*
 * 작성: 김예민, 성정헌
 * - 수업 코드(소켓·스레드·스윙·이벤트 처리)를 바탕으로 작성
 * - 수업에서 배우지 않은 부분은 "AI 도움을 받았음"으로 표시
 */
package common;

public final class Protocol {

    private Protocol() {
    }

    public static final int PORT = 9999;
    public static final String DEFAULT_HOST = "localhost";

    // 1주차: 로그인 및 채팅
    public static final String LOGIN = "/LOGIN";
    public static final String LOGIN_OK = "/LOGIN_OK";
    public static final String LOGIN_FAIL = "/LOGIN_FAIL";
    public static final String ENTER = "/ENTER";
    public static final String LEAVE = "/LEAVE";
    public static final String CHAT = "/CHAT";
    public static final String BYE = "/BYE";

    // 2주차: 포프 육성
    public static final String POP = "/POP";
    public static final String CARE = "/CARE";
    public static final String GROW = "/GROW";

    // 김예민 작성: 광장
    public static final String PLAZA = "/PLAZA";
    public static final String PLAZA_OK = "/PLAZA_OK";
    public static final String PLAZA_IN = "/PLAZA_IN";
    public static final String PLAZA_OUT = "/PLAZA_OUT";
    public static final String HOME = "/HOME";
    public static final String HOME_OK = "/HOME_OK";
    public static final String MOVE = "/MOVE";

    // 김예민 작성: 청혼 및 도감
    public static final String PROPOSE = "/PROPOSE";
    public static final String PROPOSE_SAY = "/PROPOSE_SAY";
    public static final String PROPOSE_ASK = "/PROPOSE_ASK";
    public static final String PROPOSE_ACCEPT = "/PROPOSE_ACCEPT";
    public static final String PROPOSE_REJECT = "/PROPOSE_REJECT";
    public static final String PROPOSE_ANSWER = "/PROPOSE_ANSWER";
    public static final String PROPOSE_FAIL = "/PROPOSE_FAIL";
    public static final String EGG = "/EGG";
    public static final String DEX = "/DEX";

    // 성정헌 작성: 귓속말
    public static final String WHISPER = "/WHISPER";

    // 성정헌 작성: 친구 관리
    public static final String FRIEND_REQ = "/FRIEND_REQ";
    public static final String FRIEND_OK = "/FRIEND_OK";
    public static final String FRIEND_NO = "/FRIEND_NO";
    public static final String FRIEND_FAIL = "/FRIEND_FAIL";
    public static final String FRIEND_LIST = "/FRIEND_LIST";

    // 성정헌 작성: 1:1 채팅
    public static final String DM = "/DM";
    public static final String DM_FAIL = "/DM_FAIL";

    // 성정헌 작성 - AI 도움을 받았음
    // 4주차: 채팅 기록 저장 및 복원
    public static final String DM_HISTORY = "/DM_HISTORY";
    public static final String DM_HISTORY_FAIL = "/DM_HISTORY_FAIL";

    // 1:1 메시지 전송 성공 응답
    public static final String DM_SENT = "/DM_SENT";

    // 성정헌 작성: 이모티콘
    public static final String EMOJI = "/EMOJI";

    // AI 도움을 받았음: 명령어 뒤의 값 추출
    public static String body(String message, String command) {

        if (message.length() <= command.length()) {
            return "";
        }

        return message.substring(command.length()).trim();
    }

    // 명령어 일치 여부 확인
    public static boolean is(String message, String command) {

        return message.equals(command)
                || message.startsWith(command + " ");
    }
}
