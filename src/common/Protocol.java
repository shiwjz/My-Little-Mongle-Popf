/*
 * 작성: 김예민, 성정헌 (성정헌이 작성한 부분은 "성정헌 작성", 김예민이 작성한 부분은 "김예민 작성" 주석으로 표시)
 * - 수업 코드(소켓·스레드·스윙·이벤트 처리)를 바탕으로 한 부분은 교수님 코드처럼 설명 주석을 달았음
 * - 수업에서 배우지 않은 부분은 "AI 도움을 받았음" 주석으로 표시함
 * - 람다식( -> )은 수업에서 배우지 않아 AI 도움을 받았음 (익명 클래스를 짧게 쓰는 문법)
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
    /** 서버 -> 본인: /CARE_MSG 내용  (돌보기 결과 안내: 게이지 올랐는지, 몇 분 남았는지, 가득 찼는지) */
    public static final String CARE_MSG = "/CARE_MSG";
    /** 클라이언트 -> 서버: /TEST_ADULT  (테스트용: 지금 포프를 바로 성체로) */
    public static final String TEST_ADULT = "/TEST_ADULT";
    // 김예민 작성 (15주차) 테스트용: 배부름·청결·행복을 낮춰서 시무룩 말풍선을 바로 보기
    public static final String TEST_LOW = "/TEST_LOW";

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
    public static final String WHISPER_FROM = "/WHISPER_FROM";        // 서버 → 받는 사람
    public static final String WHISPER_TO = "/WHISPER_TO";            // 서버 → 보낸 사람
    public static final String WHISPER_HISTORY = "/WHISPER_HISTORY";  // 클라이언트 → 서버 (기록 텍스트로 보기)
    /** 귓속말을 채팅 기록 파일에 저장할 때 내용 앞에 붙이는 표시 (1:1 메시지와 구분) */
    public static final String WHISPER_TAG = "[귓속말] ";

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

    // 김예민 작성 (15주차): 전체 공지 (부화·성장·청혼 성공)
    public static final String NOTICE = "/NOTICE";                    // 서버 → 모두

    // 김예민 작성 (15주차): 친구 집 놀러가기
    public static final String VISIT = "/VISIT";              // 클라이언트 → 서버: /VISIT 친구
    public static final String VISIT_OK = "/VISIT_OK";        // 서버 → 방문자: /VISIT_OK 친구 (친구 포프 정보)
    public static final String VISIT_FAIL = "/VISIT_FAIL";    // 서버 → 방문자: /VISIT_FAIL 이유
    public static final String VISITED = "/VISITED";          // 서버 → 친구: /VISITED 방문자
    public static final String VISIT_PET = "/VISIT_PET";      // 클라이언트 → 서버: /VISIT_PET 친구
    public static final String PETTED = "/PETTED";            // 서버 → 친구: /PETTED 방문자
    public static final String VISIT_END = "/VISIT_END";      // 방문자 → 서버: 돌아가기 / 서버 → 방문자: 친구가 나가서 끝
    public static final String VISIT_LEFT = "/VISIT_LEFT";    // 서버 → 친구: /VISIT_LEFT 방문자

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
