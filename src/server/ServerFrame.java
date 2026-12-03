/*
 * 작성: 김예민
 * - 수업 코드(12·14주차 JavaChatServer 의 서버 GUI)를 바탕으로 한 부분은 교수님 코드처럼 설명 주석을 달았음
 * - 수업에서 배우지 않은 부분은 "AI 도움을 받았음" 주석으로 표시함
 * - 람다식( -> )은 수업에서 배우지 않아 AI 도움을 받았음 (익명 클래스를 짧게 쓰는 문법)
 */
package server;

import javax.swing.*;
import java.awt.*;
import java.io.IOException;
import java.io.OutputStream;
import java.io.PrintStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

/**
 * 서버 GUI 창 (예민 담당). 수업의 JavaChatServer 처럼
 * 포트 번호를 입력하고 [Server Start] 를 누르면 서버가 시작되고, 로그와 현재 연결 수를 보여준다.
 * 같이 UDP 서버 찾기(DiscoveryService)도 시작해서, 같은 와이파이의 클라이언트가 이 서버를 찾을 수 있다.
 *
 * 실행: java -cp out server.ServerFrame
 * (콘솔로만 켜고 싶으면 예전처럼 java -cp out server.ChatServer 도 된다. 단, 서버 찾기는 안 됨)
 */
public class ServerFrame extends JFrame {

    private static final long serialVersionUID = 1L;

    private final JTextArea textArea = new JTextArea();          // 서버 로그
    private final JTextField txtPortNumber = new JTextField("9999");  // 포트 번호 입력
    private final JButton btnServerStart = new JButton("Server Start");
    private final JLabel countLabel = new JLabel("현재 연결 수 0");

    private ServerSocket socket;          // 서버소켓
    private int connectionCount = 0;      // 지금 연결된 클라이언트 수 (로그인 전 포함)

    /**
     * Launch the application.
     */
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new ServerFrame().setVisible(true));  // EDT(이벤트 디스패치 스레드)에서 실행
    }

    public ServerFrame() {
        super("키몽포 서버");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);  // 프레임 종료 버튼(X)을 클릭하면 서버 종료

        textArea.setEditable(false);  // 편집 불가
        textArea.setLineWrap(true);
        JScrollPane scrollPane = new JScrollPane(textArea);  // 스크롤바를 위해 JScrollPane 이용
        scrollPane.setPreferredSize(new Dimension(460, 300));

        txtPortNumber.setHorizontalAlignment(SwingConstants.CENTER);
        txtPortNumber.setColumns(8);

        JPanel portPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));  // FlowLayout 배치관리자 사용
        portPanel.add(new JLabel("Port Number"));
        portPanel.add(txtPortNumber);
        portPanel.add(countLabel);

        JPanel bottom = new JPanel(new BorderLayout(0, 6));  // BorderLayout 배치관리자 사용
        bottom.add(portPanel, BorderLayout.NORTH);
        bottom.add(btnServerStart, BorderLayout.SOUTH);

        JPanel root = new JPanel(new BorderLayout(0, 8));
        root.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        root.add(scrollPane, BorderLayout.CENTER);
        root.add(bottom, BorderLayout.SOUTH);
        setContentPane(root);

        btnServerStart.addActionListener(e -> startServer());  // [Server Start] 버튼 클릭 이벤트 처리
        txtPortNumber.addActionListener(e -> startServer());   // 포트 입력칸에서 엔터

        redirectSystemOut();
        pack();
        setLocationRelativeTo(null);
    }

    /** [Server Start]: 입력한 포트로 서버소켓을 만들고 접속을 받기 시작한다 */
    private void startServer() {
        int port;
        try {
            port = Integer.parseInt(txtPortNumber.getText().trim());  // 입력한 포트 번호
            if (port < 1024 || port > 65535) {
                throw new NumberFormatException();
            }
        } catch (NumberFormatException e) {  // 숫자가 아니거나 범위를 벗어난 경우
            AppendText("포트 번호는 1024 ~ 65535 사이의 숫자로 입력하세요.");
            return;
        }

        try {
            socket = new ServerSocket(port);  // 서버 소켓 생성
        } catch (IOException e) {  // 이미 그 포트를 다른 프로그램(또는 다른 서버)이 쓰는 경우 등
            AppendText("서버를 시작하지 못했어요: " + e.getMessage());
            return;
        }

        AppendText("몽글몽글 포프 서버 시작! (포트 " + port + ")");
        btnServerStart.setText("Chat Server Running..");
        btnServerStart.setEnabled(false);  // 서버를 더이상 실행시키지 못 하게 막는다
        txtPortNumber.setEnabled(false);   // 더이상 포트번호 수정 못 하게 막는다

        new AcceptServer().start();  // 접속을 받는 스레드 실행
        new DiscoveryService(port, this::AppendText).start();  // UDP 서버 찾기 응답 스레드 실행
    }

    // 새로운 참가자 accept() 하고 클라이언트마다 스레드를 새로 생성한다. 한번 만들어서 계속 사용하는 스레드
    class AcceptServer extends Thread {
        @Override
        public void run() {
            while (true) {  // 사용자 접속을 계속해서 받기 위해 while문
                try {
                    AppendText("Waiting clients ...");
                    Socket client_socket = socket.accept();  // accept가 일어나기 전까지는 무한 대기중
                    AppendText("새로운 참가자 from " + client_socket.getInetAddress().getHostAddress());
                    ClientHandler handler = new ClientHandler(client_socket);  // 클라이언트 한 명을 담당하는 객체
                    new Thread(() -> runAndCount(handler)).start();  // User 당 하나씩 Thread 생성 후 실행
                } catch (IOException e) {
                    AppendText("!!!! accept 에러 발생... !!!!");
                    break;
                }
            }
        }
    }

    /** 클라이언트 스레드가 시작되면 연결 수 +1, 끝나면 -1 */
    private void runAndCount(ClientHandler handler) {
        changeCount(+1);
        try {
            handler.run();  // ClientHandler 의 run() (메시지를 주고받는 반복문)
        } finally {
            changeCount(-1);
        }
    }

    // AI 도움을 받았음: 여러 클라이언트 스레드가 동시에 바꿔도 안전하도록 synchronized
    private synchronized void changeCount(int delta) {
        connectionCount += delta;
        int now = connectionCount;
        SwingUtilities.invokeLater(() -> countLabel.setText("현재 연결 수 " + now));  // EDT(이벤트 디스패치 스레드)에서 실행
    }

    // JtextArea에 문자열을 출력해 주는 기능을 수행하는 맴버 함수 (수업 코드의 AppendText)
    public void AppendText(String str) {
        SwingUtilities.invokeLater(() -> {
            textArea.append(str + "\n");  // 전달된 문자열 str을 textArea에 추가
            textArea.setCaretPosition(textArea.getText().length());  // textArea의 커서(캐럿) 위치를 텍스트 영역의 마지막으로 이동
        });
    }

    // AI 도움을 받았음: 다른 클래스(ClientHandler, PopService 등)의 System.out.println 출력을 서버 창에도 보이게 함
    private void redirectSystemOut() {
        PrintStream console = System.out;
        OutputStream toArea = new OutputStream() {
            private final StringBuilder line = new StringBuilder();
            private final java.io.ByteArrayOutputStream bytes = new java.io.ByteArrayOutputStream();

            @Override
            public synchronized void write(int b) {
                console.write(b);           // 콘솔에도 그대로 출력
                if (b == '\n') {
                    line.append(new String(bytes.toByteArray(), StandardCharsets.UTF_8));
                    bytes.reset();
                    AppendText(line.toString());
                    line.setLength(0);
                } else if (b != '\r') {
                    bytes.write(b);
                }
            }
        };
        System.setOut(new PrintStream(toArea, true, StandardCharsets.UTF_8));
    }
}
