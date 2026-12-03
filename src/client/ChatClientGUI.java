/*
 * 작성: 성정헌
 * - 수업 코드(소켓·스레드·스윙·이벤트 처리)를 바탕으로 한 부분은 교수님 코드처럼 설명 주석을 달았음
 * - 수업에서 배우지 않은 부분은 "AI 도움을 받았음" 주석으로 표시함
 * - 람다식( -> )은 수업에서 배우지 않아 AI 도움을 받았음 (익명 클래스를 짧게 쓰는 문법)
 */
package client;

import javax.swing.*;
import java.awt.*;
import java.io.*;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

public class ChatClientGUI {

    private Socket socket;
    private BufferedReader in;
    private PrintWriter out;

    private ChatPanel chatPanel;
    private JFrame frame;

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {  // EDT(이벤트 디스패치 스레드)에서 실행
            new ChatClientGUI().start();
        });
    }

    public void start() {

        String nickname = JOptionPane.showInputDialog(
                null, "닉네임을 입력하세요.",
                "몽글몽글 포프 로그인",
                JOptionPane.QUESTION_MESSAGE);

        if (nickname == null || nickname.isBlank()) {
            return;
        }

        nickname = nickname.trim();

        frame = new JFrame("몽글몽글 포프 - " + nickname);
        frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);  // 프레임 종료 버튼(X)을 클릭했을 때의 동작 설정

        frame.addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosing(java.awt.event.WindowEvent e) {
                if (out != null) {
                    out.println("/BYE");  // 문자열 전송
                }
                closeConnection();
            }
        });

        frame.setSize(400, 550);
        frame.setLocationRelativeTo(null);

        chatPanel = new ChatPanel();
        frame.add(chatPanel, BorderLayout.CENTER);

        frame.setVisible(true);  // 화면에 나타나도록 설정

        // 네트워크 연결은 별도 스레드에서 실행
        final String loginName = nickname;

        new Thread(() -> connect(loginName)).start();  // 스레드 실행
    }

    private void connect(String nickname) {

        try {
            socket = new Socket("localhost", 9999);  // 클라이언트 소켓 생성

            in = new BufferedReader(  // 입력 스트림 (한 행씩 읽기)
                    new InputStreamReader(
                            socket.getInputStream(),
                            StandardCharsets.UTF_8));

            out = new PrintWriter(  // 출력 스트림 (한 행씩 보내기)
                    new OutputStreamWriter(
                            socket.getOutputStream(),
                            StandardCharsets.UTF_8), true);

            chatPanel.appendMessage("[시스템] 서버에 연결되었습니다.");

            // 로그인 요청
            out.println("/LOGIN " + nickname);  // 문자열 전송

            // 전송 기능 연결

            chatPanel.setMessageSender(message -> {

                if (message.equalsIgnoreCase("/BYE")) {
                    out.println("/BYE");  // 문자열 전송
                    chatPanel.appendMessage("[시스템] 연결을 종료합니다.");

                    SwingUtilities.invokeLater(frame::dispose);  // EDT(이벤트 디스패치 스레드)에서 실행
                } else {
                    out.println("/CHAT " + message);  // 문자열 전송
                }
            });


            String message;

            while ((message = in.readLine()) != null) {  // 상대로부터 한 행의 문자열 받기

                if (message.equals("/LOGIN_OK")) {
                    chatPanel.appendMessage(
                            "[시스템] 로그인 성공!");

                } else if (message.startsWith("/LOGIN_FAIL")) {
                    chatPanel.appendMessage(
                            "[시스템] " + message.substring(11));

                    closeConnection();
                    SwingUtilities.invokeLater(frame::dispose);
                    break;

                } else if (message.startsWith("/ENTER ")) {
                    chatPanel.appendMessage(
                            "[입장] " + message.substring(7));

                } else if (message.startsWith("/LEAVE ")) {
                    chatPanel.appendMessage(
                            "[퇴장] " + message.substring(7));

                } else if (message.startsWith("/CHAT ")) {
                    chatPanel.appendMessage(
                            message.substring(6));

                } else {
                    chatPanel.appendMessage(message);
                }
            }

        } catch (IOException e) {
            chatPanel.appendMessage(
                    "[시스템] 서버 연결 오류: " + e.getMessage());

        } finally {
            closeConnection();
        }
    }

    private void closeConnection() {
        try {
            if (socket != null && !socket.isClosed()) {
                socket.close();  // 소켓 닫기
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
