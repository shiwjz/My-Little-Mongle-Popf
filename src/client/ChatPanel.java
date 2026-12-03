/*
 * 작성: 김예민, 성정헌 (성정헌이 작성한 부분은 "성정헌 작성", 김예민이 작성한 부분은 "김예민 작성" 주석으로 표시)
 * - 수업 코드(소켓·스레드·스윙·이벤트 처리)를 바탕으로 한 부분은 교수님 코드처럼 설명 주석을 달았음
 * - 수업에서 배우지 않은 부분은 "AI 도움을 받았음" 주석으로 표시함
 * - 람다식( -> )은 수업에서 배우지 않아 AI 도움을 받았음 (익명 클래스를 짧게 쓰는 문법)
 */
package client;

import javax.swing.*;
import java.awt.*;
import java.util.function.Consumer;

public class ChatPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private final JTextArea chatArea;
    private final JTextField inputField;
    private final JButton sendButton;

    // AI 도움을 받았음: 보낼 때 실행할 함수를 Consumer 로 받음
    private Consumer<String> messageSender;

    public ChatPanel() {

        setLayout(new BorderLayout(5, 5));  // BorderLayout 배치관리자 사용
        setPreferredSize(new Dimension(300, 500));

        // 채팅 기록 영역
        chatArea = new JTextArea();
        chatArea.setEditable(false);  // 편집 불가
        chatArea.setLineWrap(true);
        chatArea.setWrapStyleWord(true);

        JScrollPane scrollPane = new JScrollPane(chatArea);  // 스크롤바를 위해 JScrollPane 이용
        add(scrollPane, BorderLayout.CENTER);

        // 메시지 입력 영역
        JPanel inputPanel = new JPanel(new BorderLayout(5, 0));  // BorderLayout 배치관리자 사용

        inputField = new JTextField();
        sendButton = new JButton("전송");

        inputPanel.add(inputField, BorderLayout.CENTER);
        inputPanel.add(sendButton, BorderLayout.EAST);

        add(inputPanel, BorderLayout.SOUTH);

        // 버튼 클릭 시 전송
        sendButton.addActionListener(e -> sendMessage());  // 버튼(엔터) 이벤트 처리

        // Enter 키 입력 시 전송
        inputField.addActionListener(e -> sendMessage());  // 버튼(엔터) 이벤트 처리
    }

    // 메시지 전송
    private void sendMessage() {

        String message = inputField.getText().trim();

        if (message.isEmpty()) {
            return;
        }

        if (messageSender != null) {
            messageSender.accept(message);
            inputField.setText("");
        }
    }

    // 네트워크 송신 기능 연결
    public void setMessageSender(Consumer<String> sender) {
        this.messageSender = sender;
    }

    // 김예민 작성
    // 입력칸에 글자를 미리 채우고 포커스 (광장에서 포프를 눌러 "귓속말 보내기" 할 때, 예민 추가)
    public void prefillInput(String text) {
        inputField.setText(text);
        inputField.requestFocusInWindow();  // 키 입력을 받기 위해 포커스 요청
        inputField.setCaretPosition(text.length());  // caret(커서)을 가장 마지막으로 이동
    }

    // 채팅 메시지 화면 출력
    public void appendMessage(String message) {

        SwingUtilities.invokeLater(() -> {  // EDT(이벤트 디스패치 스레드)에서 실행
            chatArea.append(message + "\n");
            chatArea.setCaretPosition(  // caret(커서)을 가장 마지막으로 이동
                    chatArea.getDocument().getLength());
        });
    }
}
