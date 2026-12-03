/*
 * 작성: 김예민
 * - 수업 코드(소켓·스레드·스윙·이벤트 처리)를 바탕으로 한 부분은 교수님 코드처럼 설명 주석을 달았음
 * - 수업에서 배우지 않은 부분은 "AI 도움을 받았음" 주석으로 표시함
 * - 람다식( -> )은 수업에서 배우지 않아 AI 도움을 받았음 (익명 클래스를 짧게 쓰는 문법)
 */
package client;

import common.Protocol;

import javax.swing.*;
import java.awt.*;
import java.io.IOException;
import java.util.List;

/**
 * 로그인 창. 서버 주소·포트와 닉네임을 입력하고 [접속]을 누르면
 *   1) 서버에 연결 -> 2) "/LOGIN 닉네임" 전송
 *   3) "/LOGIN_OK" 가 오면 메인 창으로 넘어가고, "/LOGIN_FAIL 이유" 가 오면 이유를 보여주고 다시 입력받는다.
 * [서버 찾기]를 누르면 같은 와이파이의 서버를 UDP 로 찾아서 주소·포트를 채운다 (ServerFinder).
 * 게임 중 서버와 연결이 끊기면 offerReconnect() 로 다시 접속할지 묻고, 이 창을 다시 띄운다.
 */
public class LoginFrame extends JFrame {

    private static final long serialVersionUID = 1L;

    private final JTextField hostField = new JTextField(Protocol.DEFAULT_HOST, 14);
    private final JTextField portField = new JTextField(String.valueOf(Protocol.PORT), 6);
    private final JTextField nicknameField = new JTextField(14);
    private final JButton connectButton = new JButton("접속");
    private final JButton findButton = new JButton("서버 찾기");
    private final JLabel statusLabel = new JLabel(" ");

    public LoginFrame() {
        super("키워봐요 몽글몽글 포프 - 로그인");
        setDefaultCloseOperation(EXIT_ON_CLOSE);  // 프레임 종료 버튼(X)을 클릭했을 때의 동작 설정
        setResizable(false);

        JLabel title = new JLabel("키워봐요 몽글몽글 포프", SwingConstants.CENTER);
        title.setFont(title.getFont().deriveFont(Font.BOLD, 18f));
        title.setForeground(new Color(0xFF6B9D));

        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(4, 4, 4, 4);
        c.anchor = GridBagConstraints.WEST;

        c.gridx = 0; c.gridy = 0;
        form.add(new JLabel("서버 주소"), c);
        c.gridx = 1;
        form.add(hostField, c);

        c.gridx = 2;
        form.add(findButton, c);

        c.gridx = 0; c.gridy = 1;
        form.add(new JLabel("포트"), c);
        c.gridx = 1;
        form.add(portField, c);

        c.gridx = 0; c.gridy = 2;
        form.add(new JLabel("닉네임"), c);
        c.gridx = 1;
        form.add(nicknameField, c);

        statusLabel.setForeground(new Color(0xCC4477));
        statusLabel.setHorizontalAlignment(SwingConstants.CENTER);

        JPanel bottom = new JPanel(new BorderLayout(0, 6));  // BorderLayout 배치관리자 사용
        bottom.add(connectButton, BorderLayout.NORTH);
        bottom.add(statusLabel, BorderLayout.SOUTH);

        JPanel root = new JPanel(new BorderLayout(0, 12));  // BorderLayout 배치관리자 사용
        root.setBorder(BorderFactory.createEmptyBorder(20, 28, 16, 28));
        root.setBackground(new Color(0xFFF5F8));
        form.setOpaque(false);
        bottom.setOpaque(false);
        root.add(title, BorderLayout.NORTH);
        root.add(form, BorderLayout.CENTER);
        root.add(bottom, BorderLayout.SOUTH);
        setContentPane(root);

        connectButton.addActionListener(e -> tryLogin());  // 버튼(엔터) 이벤트 처리
        nicknameField.addActionListener(e -> tryLogin()); // 엔터로도 접속
        findButton.addActionListener(e -> findServer());  // [서버 찾기] 버튼 클릭 이벤트 처리

        pack();
        setLocationRelativeTo(null);
    }

    /** 다시 접속할 때: 예전에 쓰던 서버 주소·포트·닉네임을 채워서 연다 */
    public LoginFrame(String host, int port, String nickname, String message) {
        this();
        hostField.setText(host);
        portField.setText(String.valueOf(port));
        nicknameField.setText(nickname);
        statusLabel.setText(message);
    }

    /** [서버 찾기]: UDP 로 같은 와이파이의 서버를 찾아서 주소·포트를 채운다 */
    private void findServer() {
        setInputEnabled(false);
        statusLabel.setText("같은 와이파이에서 서버를 찾는 중...");
        new Thread(() -> {  // UDP 답장을 기다리는 동안 화면이 멈추지 않게 별도 스레드에서
            List<ServerFinder.Found> found;
            try {
                found = ServerFinder.find();
            } catch (IOException e) {
                SwingUtilities.invokeLater(() -> {  // EDT(이벤트 디스패치 스레드)에서 실행
                    statusLabel.setText("서버를 찾지 못했어요: " + e.getMessage());
                    setInputEnabled(true);
                });
                return;
            }
            SwingUtilities.invokeLater(() -> showFound(found));
        }, "find-server").start();  // 스레드 실행
    }

    /** 찾은 서버를 채운다. 여러 개면 고르게 한다 */
    private void showFound(List<ServerFinder.Found> found) {
        setInputEnabled(true);
        if (found.isEmpty()) {
            statusLabel.setText("서버를 못 찾았어요. 서버 컴퓨터의 IP 를 직접 입력하세요.");
            return;
        }
        ServerFinder.Found pick = found.get(0);
        if (found.size() > 1) {
            Object choice = JOptionPane.showInputDialog(this, "서버가 " + found.size() + "개 있어요. 접속할 서버를 고르세요.",
                    "서버 찾기", JOptionPane.QUESTION_MESSAGE, null, found.toArray(), found.get(0));  // 대화상자 띄우기
            if (choice == null) {
                statusLabel.setText(" ");
                return;
            }
            pick = (ServerFinder.Found) choice;
        }
        hostField.setText(pick.host);
        portField.setText(String.valueOf(pick.port));
        statusLabel.setText("서버를 찾았어요: " + pick);
        nicknameField.requestFocusInWindow();  // 바로 닉네임을 칠 수 있게 포커스
    }

    /**
     * 게임 중 서버와 연결이 끊겼을 때 (수신 스레드에서 불림).
     * 다시 접속할지 묻고, [다시 접속]이면 메인 창을 닫고 로그인 창을 다시 띄운다.
     */
    public static void offerReconnect(JFrame main, String host, int port, String nickname) {
        SwingUtilities.invokeLater(() -> {  // EDT(이벤트 디스패치 스레드)에서 실행
            Object[] options = {"다시 접속", "종료"};
            int answer = JOptionPane.showOptionDialog(main,
                    "서버와 연결이 끊어졌어요.\n(서버가 꺼졌거나 인터넷 연결이 끊겼을 수 있어요)",
                    "연결 끊김", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE, null, options, options[0]);
            main.dispose();
            if (answer == 0) {
                new LoginFrame(host, port, nickname, "서버가 켜져 있는지 확인하고 다시 접속하세요.").setVisible(true);
            } else {
                System.exit(0);
            }
        });
    }

    private void tryLogin() {
        String host = hostField.getText().trim();
        String nickname = nicknameField.getText().trim();

        if (nickname.isEmpty() || nickname.contains(" ")) {
            statusLabel.setText("띄어쓰기 없이 닉네임을 입력하세요.");
            return;
        }
        if (host.isEmpty()) {
            host = Protocol.DEFAULT_HOST;
        }
        int port;
        try {
            port = Integer.parseInt(portField.getText().trim());  // 입력한 포트 번호
        } catch (NumberFormatException e) {  // 숫자가 아닌 경우
            statusLabel.setText("포트는 숫자로 입력하세요. (기본 " + Protocol.PORT + ")");
            return;
        }

        setInputEnabled(false);
        statusLabel.setText("접속 중...");

        final String h = host;
        // 연결은 시간이 걸릴 수 있어서 화면(EDT)이 멈추지 않게 별도 스레드에서
        new Thread(() -> connect(h, port, nickname), "login").start();  // 스레드 실행
    }

    // 서버에 접속 (네트워크는 시간이 걸리므로 화면이 멈추지 않게 별도 스레드에서 실행)
    private void connect(String host, int port, String nickname) {
        ServerConnection conn;
        try {
            conn = new ServerConnection(host, port);
        } catch (IOException e) {  // 서버가 꺼져 있거나 주소·포트가 틀린 경우
            SwingUtilities.invokeLater(() -> {  // EDT(이벤트 디스패치 스레드)에서 실행
                statusLabel.setText("서버에 연결할 수 없어요: " + e.getMessage());
                setInputEnabled(true);
            });
            return;
        }

        conn.setListener(line -> {
            if (line.equals(Protocol.LOGIN_OK)) {
                openMain(conn, nickname);
            } else if (Protocol.is(line, Protocol.LOGIN_FAIL)) {
                String reason = Protocol.body(line, Protocol.LOGIN_FAIL);
                conn.setListener(l -> { });
                conn.close();
                SwingUtilities.invokeLater(() -> {  // EDT(이벤트 디스패치 스레드)에서 실행
                    statusLabel.setText(reason.isEmpty() ? "로그인 실패" : reason);
                    setInputEnabled(true);
                });
            }
        });
        conn.send(Protocol.LOGIN + " " + nickname);
    }

    // AI 도움을 받았음: invokeAndWait 로 메인 창을 다 만든 뒤에 수신 처리를 바꿔서 메시지를 놓치지 않게 함
    /**
     * 수신 스레드에서 호출된다. 메인 창을 다 만들 때까지(invokeAndWait) 기다렸다가
     * listener 를 메인 창으로 바꾸기 때문에, 바로 뒤에 오는 /ENTER 같은 메시지를 놓치지 않는다.
     */
    private void openMain(ServerConnection conn, String nickname) {
        final MainFrame[] holder = new MainFrame[1];
        try {
            SwingUtilities.invokeAndWait(() -> {
                holder[0] = new MainFrame(conn, nickname);
                holder[0].setVisible(true);  // 화면에 나타나도록 설정
                dispose();
            });
        } catch (Exception e) {
            e.printStackTrace();
            conn.close();
            return;
        }
        conn.setListener(holder[0]::handleServerMessage);
    }

    private void setInputEnabled(boolean enabled) {
        hostField.setEnabled(enabled);
        portField.setEnabled(enabled);
        nicknameField.setEnabled(enabled);
        connectButton.setEnabled(enabled);
        findButton.setEnabled(enabled);
    }
}
