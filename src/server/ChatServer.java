/*
 * 작성: 성정헌
 * - 수업 코드(소켓·스레드·스윙·이벤트 처리)를 바탕으로 한 부분은 교수님 코드처럼 설명 주석을 달았음
 * - 수업에서 배우지 않은 부분은 "AI 도움을 받았음" 주석으로 표시함
 * - 람다식( -> )은 수업에서 배우지 않아 AI 도움을 받았음 (익명 클래스를 짧게 쓰는 문법)
 */
package server;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.Map;
import java.util.List;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Base64;
import java.util.concurrent.ConcurrentHashMap;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.charset.StandardCharsets;

public class ChatServer {

    // AI 도움을 받았음: 스레드 간 접속자 목록 공유
    private static final Map<String, ClientHandler> clients
            = new ConcurrentHashMap<>();

    public static boolean addClient(
            String nickname, ClientHandler handler) {

        return clients.putIfAbsent(nickname, handler) == null;
    }

    public static void removeClient(
            String nickname, ClientHandler handler) {

        clients.remove(nickname, handler);
    }

    // 전체 사용자에게 메시지 전달
    public static void broadcast(String message) {

        for (ClientHandler client : clients.values()) {
            client.sendMessage(message);
        }
    }

    // 현재 접속 중인 사용자 검색
    public static ClientHandler findClient(String nickname) {

        return clients.get(nickname);
    }

    // 성정헌 작성 - AI 도움을 받았음
    // 채팅 기록 저장 경로
    private static final Path HISTORY_DIR =
            Paths.get("data", "chat_history");

    // 대화별 최대 저장 개수
    private static final int MAX_HISTORY = 200;

    // 두 사용자의 순서에 관계없이 같은 대화방 키 생성
    private static String conversationKey(String a, String b) {

        return a.compareTo(b) <= 0
                ? a.length() + ":" + a + b
                : b.length() + ":" + b + a;
    }

    // AI 도움을 받았음
    // 한글이나 특수문자가 포함된 닉네임도
    // 파일 이름으로 사용할 수 있도록 Base64 변환
    private static Path historyFile(String a, String b) {

        String key = conversationKey(a, b);

        String name = Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(
                        key.getBytes(StandardCharsets.UTF_8));

        return HISTORY_DIR.resolve(name + ".txt");
    }

    // 성정헌 작성 - AI 도움을 받았음
    // 귓속말 및 1:1 채팅 기록 파일 저장
    // AI 도움을 받았음: synchronized 로 여러 클라이언트 스레드가 같은 기록 파일을 동시에 쓰지 않게 함
    public static synchronized void saveWhisper(
            String sender, String receiver, String content) {

        Path file = historyFile(sender, receiver);

        try {

            // 저장 폴더 자동 생성
            Files.createDirectories(HISTORY_DIR);

            // 기존 기록 불러오기
            List<String> history;

            if (Files.exists(file)) {

                history = new ArrayList<>(
                        Files.readAllLines(
                                file, StandardCharsets.UTF_8));

            } else {

                history = new ArrayList<>();
            }

            // 새로운 메시지 추가
            history.add(sender + ": " + content);

            // 최근 200개의 메시지만 유지
            while (history.size() > MAX_HISTORY) {
                history.remove(0);
            }

            // 파일 저장
            Files.write(file, history, StandardCharsets.UTF_8);

        } catch (IOException e) {

            System.out.println(
                    "[채팅] 기록 저장 실패: " + e.getMessage());
        }
    }

    // 성정헌 작성 - AI 도움을 받았음
    // 저장된 대화 기록 불러오기
    public static synchronized List<String> getWhisperHistory(
            String a, String b) {

        Path file = historyFile(a, b);

        try {

            if (Files.exists(file)) {

                return Files.readAllLines(
                        file, StandardCharsets.UTF_8);
            }

            return Collections.emptyList();

        } catch (IOException e) {

            System.out.println(
                    "[채팅] 기록 읽기 실패: " + e.getMessage());

            return Collections.emptyList();
        }
    }

    // 수업 코드의 AcceptServer처럼
    // 클라이언트 접속을 계속 받아 스레드 생성
    public static void main(String[] args) {

        try (ServerSocket serverSocket = new ServerSocket(9999)) {  // 서버 소켓 생성

            System.out.println("몽글몽글 포프 서버 시작!");
            System.out.println("클라이언트 접속 대기 중...");

            while (true) {

                Socket socket = serverSocket.accept();  // 클라이언트 접속 대기 (accept가 일어나기 전까지는 무한 대기)

                System.out.println(
                        "클라이언트 접속: "
                                + socket.getInetAddress());

                ClientHandler handler =
                        new ClientHandler(socket);

                Thread thread = new Thread(handler);
                thread.start();
            }

        } catch (IOException e) {

            e.printStackTrace();
        }
    }
}
