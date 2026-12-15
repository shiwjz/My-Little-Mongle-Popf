/*
 * 작성: 김예민, 성정헌 (성정헌이 작성한 부분은 "성정헌 작성", 김예민이 작성한 부분은 "김예민 작성" 주석으로 표시)
 * - 수업 코드(소켓·스레드·스윙·이벤트 처리)를 바탕으로 한 부분은 교수님 코드처럼 설명 주석을 달았음
 * - 수업에서 배우지 않은 부분은 "AI 도움을 받았음" 주석으로 표시함
 * - 람다식( -> )은 수업에서 배우지 않아 AI 도움을 받았음 (익명 클래스를 짧게 쓰는 문법)
 */
package server;

import common.Emojis;
import common.Protocol;

import java.io.*;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

public class ClientHandler implements Runnable {

    // 성정헌 작성 (AI 도움을 받았음: 익명 클래스로 Gateway 인터페이스를 구현해서 친구 서비스에 넘김)
    /** 친구 / 1:1 서비스 (모든 접속자가 하나를 같이 쓴다) */
    private static final FriendService FRIENDS = new FriendService(new FriendStore(), new FriendService.Gateway() {
        @Override
        public boolean isOnline(String nick) {
            return ChatServer.findClient(nick) != null;
        }

        @Override
        public void send(String nick, String line) {
            ClientHandler target = ChatServer.findClient(nick);
            if (target != null) {
                target.sendMessage(line);
            }
        }
    });

    private final Socket socket;
    private PrintWriter out;
    private String nickname;

    public ClientHandler(Socket socket) {
        this.socket = socket;
    }

    public void sendMessage(String message) {
        if (out != null) {
            out.println(message);  // 문자열 전송
        }
    }

    // 성정헌 작성: 클라이언트 한 명과 메시지를 주고받는 스레드 (수업 코드의 UserService.run() 과 같은 구조)
    @Override
    public void run() {
        try (
                // 클라이언트(ChatClientGUI, PopfClient)와 맞춰 UTF-8로 고정 (윈도우에서 한글 깨짐 방지)
                BufferedReader in = new BufferedReader(  // 입력 스트림 (한 행씩 읽기)
                        new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
                PrintWriter writer = new PrintWriter(  // 출력 스트림 (한 행씩 보내기)
                        new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true)
        ) {
            out = writer;

            String message;

            while ((message = in.readLine()) != null) {  // 상대로부터 한 행의 문자열 받기

                // 성정헌 작성: 수업 코드의 "/login 이름" 처리를 바탕으로 작성
                // 로그인 처리
                if (message.startsWith("/LOGIN ")) {
                    if (nickname != null) {
                        sendMessage("/LOGIN_FAIL 이미 로그인했습니다.");
                        continue;
                    }

                    String newNickname = message.substring(7).trim();

                    if (newNickname.isEmpty() || newNickname.contains(" ")) {
                        sendMessage("/LOGIN_FAIL 올바른 닉네임을 입력하세요.");
                        continue;
                    }

                    if (ChatServer.addClient(newNickname, this)) {
                        nickname = newNickname;
                        sendMessage("/LOGIN_OK");
                        // 접속 직후에는 HOME: 광장 입장 알림은 /PLAZA에서만 전송
                        // 내 포프 불러오기 (처음이면 랜덤 알 지급) -> /POP
                        PopService.onLogin(this, nickname);
                        // 닉네임 기록 + 친구들에게 "접속중" 알림 (내 목록은 클라이언트가 /FRIEND_LIST 로 요청)
                        FRIENDS.onLogin(nickname);
                    } else {
                        sendMessage("/LOGIN_FAIL 중복된 닉네임입니다.");
                    }

                    continue;
                }

                // 로그인하지 않은 사용자 차단
                if (nickname == null) {
                    sendMessage("먼저 /LOGIN 닉네임을 입력하세요.");
                    continue;
                }

                // 종료 처리
                if (message.equalsIgnoreCase("/BYE")) {
                    break;
                }

                // 김예민 작성: 광장 입장·퇴장·이동 처리
                // 광장 이동 (예민) : /PLAZA, /HOME, /MOVE x 방향
                if (message.equals("/PLAZA")) {
                    boolean joiningPlaza = !PlazaService.isInPlaza(nickname);
                    PlazaService.enter(this, nickname);
                    if (joiningPlaza) {
                        PlazaService.broadcastToPlaza("/ENTER " + nickname);
                    }
                    continue;
                }
                if (message.equals("/HOME")) {
                    if (PlazaService.isInPlaza(nickname)) {
                        PlazaService.broadcastToPlaza("/LEAVE " + nickname);
                    }
                    PlazaService.leave(this, nickname);
                    continue;
                }
                if (message.startsWith("/MOVE ")) {
                    PlazaService.move(nickname, message.substring(6));
                    continue;
                }

                // 김예민 작성
                // 포프 돌보기 (예민) : /CARE FEED|WASH|PET
                if (message.startsWith("/CARE ")) {
                    PopService.onCare(this, nickname, message.substring(6).trim());
                    continue;
                }
                // 테스트용: 바로 성체로 (예민)
                if (message.equals(Protocol.TEST_ADULT)) {
                    PopService.onTestAdult(this, nickname);
                    continue;
                }
                // 김예민 작성 (15주차) 테스트용: 상태 내리기
                if (message.equals(Protocol.TEST_LOW)) {
                    PopService.onTestLow(this, nickname);
                    continue;
                }

                // 김예민 작성: 청혼 처리는 BreedService 에서 함
                // 청혼 (예민) : /PROPOSE 상대, /PROPOSE_ACCEPT 신청자, /PROPOSE_REJECT 신청자
                if (message.startsWith(Protocol.PROPOSE_ACCEPT + " ")) {
                    BreedService.accept(this, nickname, message.substring(Protocol.PROPOSE_ACCEPT.length() + 1));
                    continue;
                }
                if (message.startsWith(Protocol.PROPOSE_REJECT + " ")) {
                    BreedService.reject(this, nickname, message.substring(Protocol.PROPOSE_REJECT.length() + 1));
                    continue;
                }
                if (message.startsWith(Protocol.PROPOSE + " ")) {
                    BreedService.request(this, nickname, message.substring(Protocol.PROPOSE.length() + 1));
                    continue;
                }

                // 김예민 작성 (15주차): 친구 집 놀러가기 (/VISIT, /VISIT_PET, /VISIT_END)
                if (Protocol.is(message, Protocol.VISIT)) {
                    String friend = Protocol.body(message, Protocol.VISIT);
                    VisitService.visit(this, nickname, friend, FRIENDS.areFriends(nickname, friend));
                    continue;
                }
                if (Protocol.is(message, Protocol.VISIT_PET)) {
                    VisitService.pet(this, nickname, Protocol.body(message, Protocol.VISIT_PET));
                    continue;
                }
                if (Protocol.is(message, Protocol.VISIT_END)) {
                    VisitService.end(nickname, Protocol.body(message, Protocol.VISIT_END));
                    continue;
                }

                // 성정헌 작성
                // 친구 신청/수락/거절/목록, 1:1 메시지 (/FRIEND_REQ, /FRIEND_OK, /FRIEND_NO, /FRIEND_LIST, /DM)
                if (FRIENDS.handle(nickname, message)) {
                    continue;
                }

                // 성정헌 작성
                // 이모티콘: /EMOJI 코드  (전체 채팅과 같은 범위: 광장이면 광장 전체, 집이면 나에게만)
                if (message.startsWith("/EMOJI ")) {
                    String code = message.substring("/EMOJI ".length()).trim();
                    if (Emojis.get(code) == null) {
                        sendMessage("[시스템] 없는 이모티콘이에요. /이모티콘 으로 목록을 확인하세요.");
                        continue;
                    }
                    String line = Protocol.EMOJI + " " + nickname + " " + code;
                    if (PlazaService.isInPlaza(nickname)) {
                        PlazaService.broadcastToPlaza(line);
                    } else {
                        sendMessage(line);
                    }
                    continue;
                }

                // 성정헌 작성: 수업 코드의 /to 귓속말을 바탕으로 작성
                // 귓속말: /귓속말 닉네임 내용 또는 /WHISPER 닉네임 내용
                if (message.startsWith("/귓속말 ") || message.startsWith("/WHISPER ")
                        || message.equals("/귓속말") || message.equals("/WHISPER")) {
                    String command = message.startsWith("/WHISPER") ? "/WHISPER" : "/귓속말";
                    String body = message.substring(command.length()).trim();
                    String[] parts = body.split("\\s+", 2);  // 공백을 기준으로 나누기
                    if (parts.length < 2 || parts[1].isBlank()) {
                        sendMessage("[시스템] 사용법: /귓속말 닉네임 내용");
                        continue;
                    }
                    String targetName = parts[0];
                    String content = parts[1];

                    // 성정헌 작성: 자기 자신에게 귓속말 보내기 방지
                    if (nickname.equals(targetName)) {
                        sendMessage("[시스템] 자기 자신에게는 귓속말할 수 없어요.");
                        continue;
                    }
                    ClientHandler target = ChatServer.findClient(targetName);
                    if (target == null) {
                        sendMessage("[시스템] 존재하지 않는 닉네임입니다: " + targetName);
                        continue;
                    }
                    // 김예민 수정: 1:1 채팅 기록과 같은 파일에 저장되므로 [귓속말] 표시를 붙여서 구분
                    ChatServer.saveWhisper(nickname, targetName, Protocol.WHISPER_TAG + content);
                    target.sendMessage(Protocol.WHISPER_FROM + " " + nickname + " " + content);
                    sendMessage(Protocol.WHISPER_TO + " " + targetName + " " + content);
                    continue;
                }

                // 성정헌 작성
                // 1:1 대화 내역 조회 (현재 서버 세션 내 기록)
                if (message.startsWith(Protocol.WHISPER_HISTORY + " ")) {
                    String targetName = Protocol.body(message, Protocol.WHISPER_HISTORY);
                    if (targetName.isEmpty()) {
                        sendMessage("[시스템] 사용법: /WHISPER_HISTORY 닉네임");
                        continue;
                    }
                    sendMessage("[1:1 기록] " + targetName);
                    for (String entry : ChatServer.getWhisperHistory(nickname, targetName)) {
                        sendMessage("[1:1] " + entry);
                    }
                    continue;
                }

                // 성정헌 작성: 수업 코드의 WriteAll() 처럼 채팅 전달 (광장이면 광장 사람에게만, 집이면 나에게만)
                // 전체 채팅
                if (message.startsWith("/CHAT ")) {
                    String content = message.substring(6);

                    if (!content.isBlank()) {
                        if (PlazaService.isInPlaza(nickname)) {
                            PlazaService.broadcastToPlaza("/CHAT " + nickname + ": " + content);
                        } else {
                            sendMessage("/CHAT " + nickname + ": " + content);
                        }
                    }
                } else {
                    sendMessage("알 수 없는 명령어입니다.");
                }
            }

        } catch (IOException e) {
            System.out.println("클라이언트 연결 오류: "
                    + e.getMessage());

        } finally {
            // 성정헌 작성: 연결이 끊기면 수업 코드의 logout() 처럼 정리 (광장·육성·청혼 정리는 김예민 작성)
            if (nickname != null) {
                ChatServer.removeClient(nickname, this);
                if (PlazaService.isInPlaza(nickname)) {
                    PlazaService.broadcastToPlaza("/LEAVE " + nickname);
                }
                BreedService.onLogout(nickname);
                VisitService.onLogout(nickname);   // 김예민 작성 (15주차): 놀러가기 정리
                PlazaService.onLogout(nickname);
                PopService.onLogout(nickname);
                FRIENDS.onLogout(nickname); // 접속자에서 빠진 뒤에 호출해야 친구들 목록에 오프라인으로 보임
            }

            try {
                socket.close();  // 소켓 닫기
            } catch (IOException e) {
                e.printStackTrace();
            }

            System.out.println("클라이언트 연결 종료");
        }
    }
}