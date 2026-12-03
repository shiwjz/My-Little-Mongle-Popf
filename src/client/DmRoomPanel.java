/*
 * 작성: 성정헌
 * - 수업 코드(소켓·스레드·스윙·이벤트 처리)를 바탕으로 한 부분은 교수님 코드처럼 설명 주석을 달았음
 * - 수업에서 배우지 않은 부분은 "AI 도움을 받았음" 주석으로 표시함
 * - 람다식( -> )은 수업에서 배우지 않아 AI 도움을 받았음 (익명 클래스를 짧게 쓰는 문법)
 */
package client;

import javax.swing.*;
import java.awt.*;
import java.util.function.Consumer;

/** 1:1 채팅방 */
public class DmRoomPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private final ChatPanel chat = new ChatPanel();

    public DmRoomPanel(
            String peer,
            Consumer<String> sender,
            Runnable onClose) {

        super(new BorderLayout());  // BorderLayout 배치관리자 사용

        JPanel header = new JPanel(new BorderLayout());  // BorderLayout 배치관리자 사용

        header.setBorder(
                BorderFactory.createEmptyBorder(4, 10, 4, 6));

        header.setBackground(new Color(0xFFE6EE));

        JLabel title = new JLabel(peer + "님과 1:1 대화");

        title.setFont(
                title.getFont().deriveFont(Font.BOLD));

        JButton close = new JButton("X");
        close.setFocusable(false);

        close.addActionListener(e -> onClose.run());  // 버튼(엔터) 이벤트 처리

        header.add(title, BorderLayout.WEST);
        header.add(close, BorderLayout.EAST);

        add(header, BorderLayout.NORTH);
        add(chat, BorderLayout.CENTER);

        // AI 도움을 받았음: 람다식으로 전송 기능 연결
        chat.setMessageSender(text -> {

            String t = text.trim();

            if (!t.isEmpty()) {

                // 서버에서 전송 성공 응답을 받으면 화면에 표시
                sender.accept(t);  // /DM 상대닉 내용
            }
        });
    }

    // 성정헌 작성: 서버에서 받은 이전 채팅 기록 복원
    public void replaceHistory(String history) {
        chat.replaceHistory(history);
    }

    // 새 채팅 메시지 추가
    public void appendMessage(String s) {
        chat.appendMessage(s);
    }
}
