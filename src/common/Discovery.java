/*
 * 작성: 김예민
 * - 수업 코드(19주차 UDP 소켓 프로그래밍)를 바탕으로 한 부분은 교수님 코드처럼 설명 주석을 달았음
 * - 수업에서 배우지 않은 부분은 "AI 도움을 받았음" 주석으로 표시함
 */
package common;

/**
 * 같은 와이파이(같은 네트워크)에서 서버를 자동으로 찾기 위한 UDP 약속 (예민 담당).
 *
 * 1) 클라이언트가 브로드캐스트 주소(255.255.255.255)로 "KIMONGPO_FIND" 를 UDP 로 보낸다.
 * 2) 서버(ServerFrame 의 DiscoveryService)가 받으면 보낸 사람에게 "KIMONGPO_HERE 게임포트" 로 답한다.
 * 3) 클라이언트는 답장을 보낸 컴퓨터의 IP 와 게임 포트를 로그인 창에 채운다.
 *
 * 채팅·게임 메시지는 그대로 TCP(포트 9999)로 주고받고, 서버 찾기만 UDP(포트 9998)를 쓴다.
 * UDP 는 연결 없이 한 번 보내고 끝나서, "누구 있어요?" 하고 여러 컴퓨터에 한 번에 물어보기에 알맞다.
 */
public final class Discovery {

    private Discovery() {
    }

    /** 서버 찾기용 UDP 포트 (게임은 TCP 9999) */
    public static final int PORT = 9998;
    /** 클라이언트 -> 모두(브로드캐스트): 서버 있어요? */
    public static final String ASK = "KIMONGPO_FIND";
    /** 서버 -> 물어본 클라이언트: KIMONGPO_HERE 게임포트 */
    public static final String ANSWER = "KIMONGPO_HERE";
    /** 답장을 기다리는 시간 */
    public static final int WAIT_MS = 1500;
}
