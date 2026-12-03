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
import java.util.concurrent.ConcurrentHashMap;

public class ChatServer {
	
	

    // AI 도움을 받았음: 여러 스레드가 동시에 쓰는 접속자 목록이라 ConcurrentHashMap 사용 (수업 코드는 Vector)
    // 현재 접속한 사용자 목록
    private static final Map<String, ClientHandler> clients
            = new ConcurrentHashMap<>();

    public static boolean addClient(String nickname, ClientHandler handler) {
        return clients.putIfAbsent(nickname, handler) == null;
    }

    public static void removeClient(String nickname, ClientHandler handler) {
        clients.remove(nickname, handler);
    }

    public static void broadcast(String message) {
        for (ClientHandler client : clients.values()) {
            client.sendMessage(message);
        }
    }

    // 현재 접속자 검색 (귓속말용)
    public static ClientHandler findClient(String nickname) {
        return clients.get(nickname);
    }

    // AI 도움을 받았음: 귓속말 기록 보관 (computeIfAbsent, synchronizedList)
    // 1:1 귓속말 기록: 서버 실행 중 메모리에만 보관 (영구 저장 아님)
    private static final Map<String, java.util.List<String>> whisperHistory
            = new ConcurrentHashMap<>();

    private static String conversationKey(String a, String b) {
        return a.compareTo(b) <= 0 ? a.length() + ":" + a + b : b.length() + ":" + b + a;
    }

    public static void saveWhisper(String sender, String receiver, String content) {
        String key = conversationKey(sender, receiver);
        java.util.List<String> conversation = whisperHistory.computeIfAbsent(
                key, ignored -> java.util.Collections.synchronizedList(new java.util.ArrayList<>()));
        synchronized (conversation) {
            conversation.add(sender + ": " + content);
            // 무제한 메모리 증가 방지
            if (conversation.size() > 200) conversation.remove(0);
        }
    }

    public static java.util.List<String> getWhisperHistory(String a, String b) {
        java.util.List<String> conversation = whisperHistory.get(conversationKey(a, b));
        if (conversation == null) return java.util.Collections.emptyList();
        synchronized (conversation) {
            return new java.util.ArrayList<>(conversation);
        }
    }

    // 수업 코드의 AcceptServer 처럼 접속을 계속 받고, 접속한 클라이언트마다 스레드를 하나씩 만든다
    public static void main(String[] args) {
        try (ServerSocket serverSocket = new ServerSocket(9999)) {  // 서버 소켓 생성

            System.out.println("몽글몽글 포프 서버 시작!");
            System.out.println("클라이언트 접속 대기 중...");

            while (true) {
                Socket socket = serverSocket.accept();  // 클라이언트 접속 대기 (accept가 일어나기 전까지는 무한 대기)

                System.out.println("클라이언트 접속: "
                        + socket.getInetAddress());

                ClientHandler handler = new ClientHandler(socket);
                Thread thread = new Thread(handler);
                thread.start();
            }

        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
