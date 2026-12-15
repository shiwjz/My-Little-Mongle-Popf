/*
 * 작성: 김예민
 * - 수업 코드(소켓·스레드·스윙·이벤트 처리)를 바탕으로 한 부분은 교수님 코드처럼 설명 주석을 달았음
 * - 수업에서 배우지 않은 부분은 "AI 도움을 받았음" 주석으로 표시함
 * - 람다식( -> )은 수업에서 배우지 않아 AI 도움을 받았음 (익명 클래스를 짧게 쓰는 문법)
 */
package client;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.function.Consumer;

/**
 * 서버와의 연결 하나를 관리한다.
 * - send(): 서버로 한 줄 보내기
 * - 수신 스레드: 서버에서 오는 줄을 계속 읽어서 지금 등록된 listener 에게 넘긴다
 *
 * 로그인 창 -> 메인 창으로 넘어갈 때 연결은 그대로 두고 listener 만 바꿔 끼운다.
 * 한글이 깨지지 않도록 입출력을 모두 UTF-8로 맞춘다 (서버도 UTF-8).
 */
public class ServerConnection {

    private final Socket socket;
    private final BufferedReader in;
    private final PrintWriter out;

    // AI 도움을 받았음: 받은 메시지를 처리할 함수를 바꿔 끼울 수 있게 Consumer 사용
    private volatile Consumer<String> listener = line -> { };
    private volatile Runnable onDisconnect = () -> { };
    private volatile boolean closedByMe = false;   // 내가 close() 로 끊었는지 (창을 닫을 때 등)
    private final String host;
    private final int port;

    public ServerConnection(String host, int port) throws IOException {
        this.host = host;
        this.port = port;
        socket = new Socket(host, port);  // 클라이언트 소켓 생성
        in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));  // 입력 스트림 (한 행씩 읽기)
        out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);  // 출력 스트림 (한 행씩 보내기)

        Thread receiver = new Thread(this::receiveLoop, "server-receiver");
        receiver.setDaemon(true);
        receiver.start();
    }

    // 수업 코드의 Receiver 스레드처럼 서버 메시지를 한 줄씩 계속 받음
    private void receiveLoop() {
        try {
            String line;
            while ((line = in.readLine()) != null) {  // 상대로부터 한 행의 문자열 받기
                try {
                    listener.accept(line);
                } catch (RuntimeException e) {
                    // 메시지 하나를 처리하다 오류가 나도 수신 스레드는 계속 돌게 한다 (예외 처리)
                    System.out.println("메시지 처리 오류: " + line + " (" + e + ")");
                }
            }
        } catch (IOException e) {
            // 소켓을 닫거나 서버가 꺼지면 여기로 온다
        } finally {
            boolean byMe = closedByMe;
            closeSocket();
            if (!byMe) {
                onDisconnect.run();   // 서버 쪽에서 끊긴 경우에만 알림
            }
        }
    }

    public void send(String line) {
        out.println(line);  // 문자열 전송
    }

    /** 서버에서 줄이 올 때마다 호출될 함수 (수신 스레드에서 불린다) */
    public void setListener(Consumer<String> listener) {
        this.listener = listener;
    }

    /** 서버와 연결이 끊겼을 때 호출될 함수 (내가 close() 로 끊은 경우는 호출 안 됨) */
    public void setOnDisconnect(Runnable onDisconnect) {
        this.onDisconnect = onDisconnect;
    }

    public boolean isClosed() {
        return socket.isClosed();
    }

    public String getHost() {
        return host;
    }

    public int getPort() {
        return port;
    }

    /** 내가 연결을 끊는다 (창을 닫을 때, 로그인 실패 때) */
    public void close() {
        closedByMe = true;
        closeSocket();
    }

    private void closeSocket() {
        try {
            if (!socket.isClosed()) {
                socket.close();  // 소켓 닫기
            }
        } catch (IOException ignored) {
            // 이미 끊긴 소켓을 닫다가 난 예외라서 더 할 일이 없다
        }
    }
}
