
/*
 * 작성: 김예민, 성정헌
 * - 수업 코드(소켓·스레드·스윙·이벤트 처리)를 바탕으로 작성
 * - 수업에서 배우지 않은 부분은 "AI 도움을 받았음"으로 표시
 */
package client;

import common.Emojis;
import javax.swing.*;
import java.awt.*;
import java.util.function.Consumer;

public class ChatPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private final JTextArea chatArea;
    private final JTextField inputField;
    private final JButton sendButton;
    private final JButton emojiButton = new JButton("이모티콘");

    // AI 도움을 받았음: Consumer를 이용한 함수 전달
    private Consumer<String> emojiSender;
    private Consumer<String> messageSender;

    public ChatPanel() {

        setLayout(new BorderLayout(5, 5));
        setPreferredSize(new Dimension(300, 500));

        // 채팅 기록 영역
        chatArea = new JTextArea();
        chatArea.setEditable(false);
        chatArea.setLineWrap(true);
        chatArea.setWrapStyleWord(true);

        JScrollPane scrollPane = new JScrollPane(chatArea);
        add(scrollPane, BorderLayout.CENTER);

        // 메시지 입력 영역
        JPanel inputPanel = new JPanel(new BorderLayout(5, 0));

        inputField = new JTextField();
        sendButton = new JButton("전송");

        inputPanel.add(inputField, BorderLayout.CENTER);

        // 성정헌 작성: 이모티콘 선택 버튼 추가
        JPanel buttons = new JPanel(new FlowLayout(
                FlowLayout.RIGHT, 2, 0));

        buttons.add(emojiButton);
        buttons.add(sendButton);

        inputPanel.add(buttons, BorderLayout.EAST);

        // AI 도움을 받았음: 람다식 이벤트 처리
        emojiButton.addActionListener(e -> showEmojiMenu());

        add(inputPanel, BorderLayout.SOUTH);

        // 전송 버튼 및 Enter 키 이벤트 처리
        sendButton.addActionListener(e -> sendMessage());
        inputField.addActionListener(e -> sendMessage());
    }

    // 성정헌 작성 - AI 도움을 받았음
    public void setEmojiSender(Consumer<String> sender) {
        emojiSender = sender;
    }

    // 성정헌 작성 - AI 도움을 받았음
    // 이모티콘 선택 메뉴
    private void showEmojiMenu() {

        JPopupMenu menu = new JPopupMenu();

        for (String code : Emojis.codes()) {

            JMenuItem item = new JMenuItem(
                    displayEmoji(code) + "  " + code);

            item.addActionListener(e -> {

                if (emojiSender != null) {
                    emojiSender.accept(code);
                } else {
                    // 1:1 채팅에서는 입력창에 이모티콘 삽입
                    inputField.replaceSelection(displayEmoji(code));
                    inputField.requestFocusInWindow();
                }
            });

            menu.add(item);
        }

        menu.show(emojiButton, 0, emojiButton.getHeight());
    }

    // 성정헌 작성 - AI 도움을 받았음
    // 운영체제에서 이모티콘을 지원하지 않으면 대체 문자 사용
    public static String displayEmoji(String code) {

        String symbol = Emojis.get(code);

        if (symbol == null) {
            return "[" + code + "]";
        }

        Font font = UIManager.getFont("TextArea.font");

        if (font != null && font.canDisplayUpTo(symbol) == -1) {
            return symbol;
        }

        String fallback;

        switch (code.toLowerCase(java.util.Locale.ROOT)) {

            case "heart":
                fallback = "♥";
                break;

            case "star":
                fallback = "★";
                break;

            case "smile":
            case "happy":
            case "laugh":
                fallback = ":)";
                break;

            case "sad":
            case "cry":
                fallback = ":(";
                break;

            case "angry":
                fallback = ">:(";
                break;

            default:
                fallback = "[" + code + "]";
        }

        return font != null && font.canDisplayUpTo(fallback) == -1
                ? fallback : "[" + code + "]";
    }

    // 성정헌 작성 - AI 도움을 받았음
    // 이전 대화 기록으로 화면을 교체
    public void replaceHistory(String history) {

        Runnable update = () -> {

            chatArea.setText(
                    history.isEmpty() ? "" : history + "\n");

            chatArea.setCaretPosition(
                    chatArea.getDocument().getLength());
        };

        if (SwingUtilities.isEventDispatchThread()) {
            update.run();
        } else {
            SwingUtilities.invokeLater(update);
        }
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
    // 귓속말 입력 시 입력창에 명령어를 미리 채움
    public void prefillInput(String text) {

        inputField.setText(text);
        inputField.requestFocusInWindow();
        inputField.setCaretPosition(text.length());
    }

    // 채팅 메시지 화면 출력
    public void appendMessage(String message) {

        Runnable update = () -> {

            chatArea.append(message + "\n");

            chatArea.setCaretPosition(
                    chatArea.getDocument().getLength());
        };

        if (SwingUtilities.isEventDispatchThread()) {
            update.run();
        } else {
            SwingUtilities.invokeLater(update);
        }
    }
}
