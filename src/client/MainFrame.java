/*
 * 작성: 김예민, 성정헌 (성정헌이 작성한 부분은 "성정헌 작성", 김예민이 작성한 부분은 "김예민 작성" 주석으로 표시)
 * - 수업 코드(소켓·스레드·스윙·이벤트 처리)를 바탕으로 한 부분은 교수님 코드처럼 설명 주석을 달았음
 * - 수업에서 배우지 않은 부분은 "AI 도움을 받았음" 주석으로 표시함
 * - 람다식( -> )은 수업에서 배우지 않아 AI 도움을 받았음 (익명 클래스를 짧게 쓰는 문법)
 */
package client;

import common.DexEntry;
import common.Emojis;
import common.Pop;
import common.Protocol;

import javax.swing.*;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Base64;
import java.nio.charset.StandardCharsets;

public class MainFrame extends JFrame {

    private static final long serialVersionUID = 1L;

    private final ServerConnection conn;
    private final String nickname;

    private final FriendListPanel friendPanel = new FriendListPanel();
    private final HomePanel homePanel;
    private final CarePanel carePanel = new CarePanel();
    private final PlazaPanel plazaPanel;

    private final CardLayout cards = new CardLayout();  // CardLayout: 여러 화면을 카드처럼 바꿔 끼움
    private final JPanel gameArea = new JPanel(cards);

    private final JButton moveButton = new JButton("광장으로 가기");
    private final JLabel placeLabel = new JLabel("집");
    private final JButton dexButton = new JButton("도감 (0)");

    // 김예민 작성 (15주차): 전체 공지를 위쪽 띠에 잠깐 보여주기, 친구 집 놀러가기 창
    private final JLabel noticeLabel = new JLabel("", SwingConstants.CENTER);
    private final Timer noticeTimer = new Timer(6000, e -> noticeLabel.setText(""));  // 6초 뒤 공지 지우기
    private VisitDialog visitDialog;
    private String pendingVisit;   // 놀러가기를 눌러서 대답을 기다리는 친구 (창을 닫은 뒤 늦게 온 /VISIT_OK 로 다시 열리지 않게)

    private Pop myPop;  // 내 포프 (광장에 들고 가서 그림)
    private List<DexEntry> dex = new ArrayList<>();  // 도감 (청혼으로 떠나보낸 포프들, 보기만)
    private boolean inPlaza = false;

    private final ChatPanel chatPanel = new ChatPanel();

    // 성정헌 작성: 전체 채팅과 1:1 채팅방 전환
    private final CardLayout chatCards = new CardLayout();  // CardLayout: 여러 화면을 카드처럼 바꿔 끼움
    private final JPanel chatArea = new JPanel(chatCards);

    // AI 도움을 받았음: 상대별 채팅방을 HashMap에 저장
    private final Map<String, DmRoomPanel> dmRooms = new HashMap<>();

    public MainFrame(ServerConnection conn, String nickname) {

        super("키워봐요 몽글몽글 포프 - " + nickname);

        this.conn = conn;
        this.nickname = nickname;

        homePanel = new HomePanel(nickname);
        plazaPanel = new PlazaPanel(nickname);

        setLayout(new BorderLayout());  // BorderLayout 배치관리자 사용

        add(friendPanel, BorderLayout.WEST);

        // 집 화면 및 돌보기
        JPanel home = new JPanel(new BorderLayout());  // BorderLayout 배치관리자 사용

        home.add(homePanel, BorderLayout.CENTER);
        home.add(carePanel, BorderLayout.SOUTH);

        gameArea.add(home, "home");
        gameArea.add(plazaPanel, "plaza");

        // 상단 위치 표시 및 이동 버튼
        JPanel topBar = new JPanel(new BorderLayout());  // BorderLayout 배치관리자 사용

        topBar.setBorder(
                BorderFactory.createEmptyBorder(4, 10, 4, 10));

        topBar.setBackground(new Color(0xFFE6EE));

        placeLabel.setFont(
                placeLabel.getFont().deriveFont(Font.BOLD));

        topBar.add(placeLabel, BorderLayout.WEST);

        noticeLabel.setForeground(new Color(0xD9468F));
        noticeLabel.setFont(noticeLabel.getFont().deriveFont(Font.BOLD));
        noticeTimer.setRepeats(false);
        topBar.add(noticeLabel, BorderLayout.CENTER);

        JPanel topButtons = new JPanel(  // FlowLayout 배치관리자 사용
                new FlowLayout(FlowLayout.RIGHT, 6, 0));

        topButtons.setOpaque(false);

        topButtons.add(dexButton);
        topButtons.add(moveButton);

        topBar.add(topButtons, BorderLayout.EAST);

        moveButton.setFocusable(false);
        dexButton.setFocusable(false);

        // 김예민 작성: 도감 열기
        dexButton.addActionListener(e ->  // 버튼(엔터) 이벤트 처리
                new DexDialog(this, dex).setVisible(true));

        // 집과 광장 사이 이동
        moveButton.addActionListener(e -> {  // 버튼(엔터) 이벤트 처리

            if (inPlaza) {
                conn.send(Protocol.HOME);
            } else {
                conn.send(Protocol.PLAZA);
            }
        });

        JPanel center = new JPanel(new BorderLayout());

        center.add(topBar, BorderLayout.NORTH);
        center.add(gameArea, BorderLayout.CENTER);

        add(center, BorderLayout.CENTER);

        // 광장에서 포프 이동
        plazaPanel.setMoveSender((x, dir) ->
                conn.send(Protocol.MOVE + " " + x + " " + dir));

        // 광장 포프 클릭 메뉴
        plazaPanel.setAvatarClickListener(this::showAvatarMenu);

        // 돌보기 버튼 -> /CARE FEED|WASH|PET
        carePanel.setCareSender(action -> {
            homePanel.playCare(action);   // 밥 주기·씻기기·쓰다듬기 연출
            conn.send(Protocol.CARE + " " + action);
        });
        carePanel.setTestAdultSender(() -> conn.send(Protocol.TEST_ADULT));   // 테스트용: 바로 성체로
        carePanel.setTestLowSender(() -> conn.send(Protocol.TEST_LOW));       // 김예민 작성 (15주차) 테스트용: 상태 내리기

        // 성정헌 작성: 오른쪽 채팅 영역
        chatArea.add(chatPanel, "all");

        add(chatArea, BorderLayout.EAST);

        // 일반 채팅 입력 처리
        chatPanel.setMessageSender(this::onUserInput);

        // 성정헌 작성 - AI 도움을 받았음
        // 이모티콘 버튼에서 선택한 코드를 서버로 전송
        chatPanel.setEmojiSender(code ->
                conn.send(Protocol.EMOJI + " " + code));

        // 성정헌 작성: 친구 신청 및 1:1 채팅방 열기
        friendPanel.setAddHandler(nick ->
                conn.send(Protocol.FRIEND_REQ + " " + nick));

        friendPanel.setChatHandler(this::openDm);

        // 김예민 작성 (15주차): 친구 집 놀러가기
        friendPanel.setVisitHandler(nick -> {
            pendingVisit = nick;
            conn.send(Protocol.VISIT + " " + nick);
        });

        // 서버 연결이 끊기면 알려준다
        conn.setOnDisconnect(() -> {
            chatPanel.appendMessage("[시스템] 서버와 연결이 끊어졌습니다.");
            LoginFrame.offerReconnect(this, conn.getHost(), conn.getPort(), nickname);  // 김예민 작성: 다시 접속할지 묻기
        });

        // 창을 닫으면 /BYE 를 보내고 종료
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);  // 프레임 종료 버튼(X)을 클릭했을 때의 동작 설정
        addWindowListener(new WindowAdapter() {

            @Override
            public void windowClosing(WindowEvent e) {
                quit();
            }
        });

        chatPanel.appendMessage(
                "[시스템] 로그인 성공! " + nickname + "님의 집입니다.");

        setSize(1100, 700);
        setMinimumSize(new Dimension(900, 520));
        setLocationRelativeTo(null);

        // 친구 목록 및 받지 못한 친구 신청 요청
        conn.send(Protocol.FRIEND_LIST);
    }

    // 채팅 입력 처리 (/광장·/집 은 김예민 작성, 귓속말·이모티콘 명령 부분은 성정헌 작성)
    private void onUserInput(String text) {

        if (text.equalsIgnoreCase("/bye")
                || text.equalsIgnoreCase(Protocol.BYE)) {

            quit();
            return;
        }

        if (text.equals("/광장")) {

            conn.send(Protocol.PLAZA);
            return;
        }

        if (text.equals("/집")) {

            conn.send(Protocol.HOME);
            return;
        }

        String input = text.trim();

        if (input.equalsIgnoreCase("/PLAZA")) {

            conn.send(Protocol.PLAZA);

        } else if (input.equalsIgnoreCase("/HOME")) {

            conn.send(Protocol.HOME);

        } else if (input.startsWith("/귓속말 ")
                || input.equals("/귓속말")
                || input.startsWith(Protocol.WHISPER + " ")
                || input.equals(Protocol.WHISPER)
                || input.startsWith(Protocol.WHISPER_HISTORY + " ")) {

            conn.send(input);

        } else if (input.toUpperCase().startsWith(
                Protocol.EMOJI + " ")) {

            conn.send(Protocol.EMOJI + " "
                    + input.substring(
                    Protocol.EMOJI.length()).trim());

        } else if (input.equals("/이모티콘")) {

            chatPanel.appendMessage(
                    "[이모티콘] /EMOJI "
                            + String.join(" | ", Emojis.codes()));

        } else if (!input.isEmpty()) {

            conn.send(Protocol.CHAT + " " + text);
        }
    }

    // 서버에서 받은 메시지를 명령어별로 처리
    public void handleServerMessage(String line) {

        if (Protocol.is(line, Protocol.ENTER)) {

            chatPanel.appendMessage(
                    "[입장] "
                            + Protocol.body(line, Protocol.ENTER)
                            + "님이 들어왔습니다.");

        } else if (Protocol.is(line, Protocol.LEAVE)) {

            chatPanel.appendMessage(
                    "[퇴장] "
                            + Protocol.body(line, Protocol.LEAVE)
                            + "님이 나갔습니다.");

        } else if (Protocol.is(line, Protocol.POP)) {

            // 내 포프 상태 갱신
            Pop pop = Pop.fromProtocol(
                    Protocol.body(line, Protocol.POP));

            if (pop != null) {

                SwingUtilities.invokeLater(() -> {  // EDT(이벤트 디스패치 스레드)에서 실행

                    myPop = pop;

                    homePanel.setPop(pop);
                    carePanel.setPop(pop);
                    plazaPanel.updateMyPop(pop);
                });
            }
        } else if (Protocol.is(line, Protocol.CARE_MSG)) {
            chatPanel.appendMessage("[돌보기] " + Protocol.body(line, Protocol.CARE_MSG));
        } else if (Protocol.is(line, Protocol.GROW)) {

            // 포프 부화 및 성장 처리
            String stage =
                    Protocol.body(line, Protocol.GROW);

            SwingUtilities.invokeLater(homePanel::playGrow);  // EDT(이벤트 디스패치 스레드)에서 실행

            if (stage.equals(Pop.Stage.BABY.name())) {

                chatPanel.appendMessage(
                        "[성장] 알이 부화했어요! 아기 포프가 태어났어요.");

            } else if (stage.equals(Pop.Stage.ADULT.name())) {

                chatPanel.appendMessage(
                        "[성장] 다 자랐어요! 최종 외형이 공개됐어요.");
            }

        } else if (Protocol.is(line, Protocol.PLAZA_OK)) {

            // 김예민 작성: 광장 입장
            int x = parseInt(
                    Protocol.body(line, Protocol.PLAZA_OK),
                    common.Plaza.START_X);

            SwingUtilities.invokeLater(() -> {

                inPlaza = true;

                plazaPanel.enter(x, myPop);

                cards.show(gameArea, "plaza");

                placeLabel.setText("광장");
                moveButton.setText("집으로 가기");

                plazaPanel.requestFocusInWindow();  // 키 입력을 받기 위해 포커스 요청
            });

            chatPanel.appendMessage("[이동] 광장에 왔어요.");

        } else if (Protocol.is(line, Protocol.HOME_OK)) {

            SwingUtilities.invokeLater(() -> {

                inPlaza = false;

                plazaPanel.leave();

                cards.show(gameArea, "home");

                placeLabel.setText("집");
                moveButton.setText("광장으로 가기");
            });

            chatPanel.appendMessage("[이동] 집으로 돌아왔어요.");

        } else if (Protocol.is(line, Protocol.PLAZA_IN)) {

            String[] t =
                    Protocol.body(line, Protocol.PLAZA_IN)
                            .split(" ", 4);  // 공백을 기준으로 나누기

            if (t.length == 4) {

                Pop pop = Pop.fromProtocol(t[3]);

                int x = parseInt(
                        t[1], common.Plaza.START_X);

                SwingUtilities.invokeLater(() ->
                        plazaPanel.putOther(
                                t[0], x, t[2], pop));
            }

        } else if (Protocol.is(line, Protocol.PLAZA_OUT)) {

            String who =
                    Protocol.body(line, Protocol.PLAZA_OUT);

            SwingUtilities.invokeLater(() ->
                    plazaPanel.removeOther(who));

        } else if (Protocol.is(line, Protocol.MOVE)) {

            String[] t =
                    Protocol.body(line, Protocol.MOVE)
                            .split(" ");  // 공백을 기준으로 나누기

            if (t.length >= 2) {

                int x = parseInt(
                        t[1], common.Plaza.START_X);

                String dir = t.length > 2 ? t[2] : "R";

                SwingUtilities.invokeLater(() ->
                        plazaPanel.moveOther(t[0], x, dir));
            }

        } else if (Protocol.is(line, Protocol.DEX)) {

            // 김예민 작성: 도감 갱신
            List<DexEntry> list =
                    parseDex(Protocol.body(line, Protocol.DEX));

            SwingUtilities.invokeLater(() -> {

                dex = list;

                dexButton.setText(
                        "도감 (" + list.size() + ")");
            });

        } else if (Protocol.is(line, Protocol.PROPOSE_SAY)) {

            // 김예민 작성: 청혼 대사 출력
            String[] t =
                    Protocol.body(line, Protocol.PROPOSE_SAY)
                            .split(" ", 3);  // 공백을 기준으로 나누기

            if (t.length == 3) {

                chatPanel.appendMessage(
                        "[청혼] " + t[0]
                                + " → " + t[1] + ": " + t[2]);

                SwingUtilities.invokeLater(() ->
                        plazaPanel.showBubble(t[0], t[2]));
            }

        } else if (Protocol.is(line, Protocol.PROPOSE_ASK)) {

            String requester =
                    Protocol.body(line, Protocol.PROPOSE_ASK);

            SwingUtilities.invokeLater(() -> {

                Timer timer = new Timer(  // 타이머 생성 (2초 뒤 실행, 아래 setRepeats(false)로 한 번만)
                        2000, e -> askProposal(requester));

                timer.setRepeats(false);
                timer.start();  // 타이머 시작
            });

        } else if (Protocol.is(line, Protocol.PROPOSE_ANSWER)) {

            String[] t =
                    Protocol.body(line, Protocol.PROPOSE_ANSWER)
                            .split(" ", 4);

            if (t.length == 4) {

                boolean yes = t[2].equals("YES");

                chatPanel.appendMessage(
                        "[청혼] " + t[0] + ": " + t[3]
                                + (yes
                                ? "  (" + t[1] + "님의 청혼 성공!)"
                                : "  (" + t[1] + "님의 청혼을 거절)"));

                SwingUtilities.invokeLater(() ->
                        plazaPanel.showBubble(t[0], t[3]));
            }

        } else if (Protocol.is(line, Protocol.PROPOSE_FAIL)) {

            chatPanel.appendMessage(
                    "[청혼] "
                            + Protocol.body(
                            line, Protocol.PROPOSE_FAIL));

        } else if (Protocol.is(line, Protocol.EGG)) {

            String[] t =
                    Protocol.body(line, Protocol.EGG)
                            .split(" ", 3);

            if (t.length == 3) {

                int mutations = parseInt(t[1], 0);

                chatPanel.appendMessage(
                        "[청혼] " + t[0]
                                + "와(과)의 알이 생겼어요! "
                                + "지금까지 키운 포프는 [도감]에 남았어요."
                                + (mutations > 0
                                ? " (돌연변이 " + mutations + "개!)"
                                : ""));
            }

        } else if (Protocol.is(line, Protocol.NOTICE)) {

            // 김예민 작성 (15주차): 전체 공지 (부화·성장·청혼 성공)
            String text = Protocol.body(line, Protocol.NOTICE);

            chatPanel.appendMessage("[공지] " + text);

            SwingUtilities.invokeLater(() -> {
                noticeLabel.setText("★ " + text);
                noticeTimer.restart();  // 새 공지가 오면 6초를 다시 셈
            });

        } else if (Protocol.is(line, Protocol.VISIT_OK)) {

            // 김예민 작성 (15주차): 친구 집 화면 열기 / 친구 포프가 바뀌면 갱신
            String[] t = Protocol.body(line, Protocol.VISIT_OK).split(" ", 2);  // 공백을 기준으로 나누기
            Pop pop = t.length == 2 ? Pop.fromProtocol(t[1]) : null;

            if (pop != null) {
                SwingUtilities.invokeLater(() -> showVisit(t[0], pop));
            }

        } else if (Protocol.is(line, Protocol.VISIT_FAIL)) {

            chatPanel.appendMessage("[놀러가기] " + Protocol.body(line, Protocol.VISIT_FAIL));

        } else if (Protocol.is(line, Protocol.VISITED)) {

            chatPanel.appendMessage("[놀러옴] " + Protocol.body(line, Protocol.VISITED)
                    + "님이 우리 집에 놀러 왔어요!");

        } else if (Protocol.is(line, Protocol.PETTED)) {

            // 친구가 내 포프를 쓰다듬어 줌: 내 집 화면에도 손 연출
            chatPanel.appendMessage("[놀러옴] " + Protocol.body(line, Protocol.PETTED)
                    + "님이 내 포프를 쓰다듬어 줬어요! (행복 +" + common.GrowthRule.FRIEND_PET_AMOUNT + ")");

            SwingUtilities.invokeLater(() -> homePanel.playCare(common.GrowthRule.PET));

        } else if (Protocol.is(line, Protocol.VISIT_LEFT)) {

            chatPanel.appendMessage("[놀러옴] " + Protocol.body(line, Protocol.VISIT_LEFT)
                    + "님이 돌아갔어요.");

        } else if (Protocol.is(line, Protocol.VISIT_END)) {

            // 친구가 나가서 서버가 방문을 끝냄
            String friend = Protocol.body(line, Protocol.VISIT_END);

            chatPanel.appendMessage("[놀러가기] " + friend + "님이 나가서 집으로 돌아왔어요.");

            SwingUtilities.invokeLater(() -> {
                if (visitDialog != null && visitDialog.getFriend().equals(friend)) {
                    visitDialog.closeByServer();
                    visitDialog = null;
                }
            });

        } else if (Protocol.is(line, Protocol.FRIEND_REQ)) {

            // 성정헌 작성: 친구 신청 수신
            String from =
                    Protocol.body(line, Protocol.FRIEND_REQ);

            SwingUtilities.invokeLater(() -> {

                int r = JOptionPane.showConfirmDialog(
                        this,
                        from + "님이 친구 신청을 보냈어요. 수락할까요?",
                        "친구 신청",
                        JOptionPane.YES_NO_OPTION);

                String cmd =
                        r == JOptionPane.YES_OPTION
                                ? Protocol.FRIEND_OK
                                : Protocol.FRIEND_NO;

                conn.send(cmd + " " + from);
            });

        } else if (Protocol.is(line, Protocol.FRIEND_OK)) {

            chatPanel.appendMessage(
                    "[친구] "
                            + Protocol.body(line, Protocol.FRIEND_OK)
                            + "님과 친구가 됐어요!");

        } else if (Protocol.is(line, Protocol.FRIEND_NO)) {

            chatPanel.appendMessage(
                    "[친구] "
                            + Protocol.body(line, Protocol.FRIEND_NO)
                            + "님이 신청을 거절했어요.");

        } else if (Protocol.is(line, Protocol.FRIEND_FAIL)) {

            chatPanel.appendMessage(
                    "[친구] 신청 실패: "
                            + Protocol.body(
                            line, Protocol.FRIEND_FAIL));

        } else if (Protocol.is(line, Protocol.FRIEND_LIST)) {

            // 성정헌 작성: 친구 목록 및 접속 상태
            // AI 도움을 받았음: LinkedHashMap 으로 친구 이름과 접속 여부(true/false)를 받은 순서대로 보관
            Map<String, Boolean> friends =
                    new LinkedHashMap<>();

            String body =
                    Protocol.body(line, Protocol.FRIEND_LIST);

            if (!body.isEmpty()) {

                for (String tok : body.split(" ")) {

                    int c = tok.lastIndexOf(':');

                    if (c > 0) {

                        friends.put(
                                tok.substring(0, c),
                                tok.substring(c + 1).equals("1"));
                    }
                }
            }

            SwingUtilities.invokeLater(() ->
                    friendPanel.setFriends(friends));

        } else if (Protocol.is(line, Protocol.DM_HISTORY)) {

            // 성정헌 작성 - AI 도움을 받았음
            // 서버에서 받은 이전 대화 기록 복원
            handleDmHistory(
                    Protocol.body(line, Protocol.DM_HISTORY));

        } else if (Protocol.is(line, Protocol.DM_HISTORY_FAIL)) {

            String peer =
                    Protocol.body(line, Protocol.DM_HISTORY_FAIL);

            SwingUtilities.invokeLater(() ->

                    getRoom(peer).appendMessage(
                            "[시스템] 채팅 기록을 불러오지 못했어요."));

        } else if (Protocol.is(line, Protocol.DM)) {

            // 성정헌 작성: 1:1 메시지 수신
            String[] t =
                    Protocol.body(line, Protocol.DM)
                            .split(" ", 2);  // 공백을 기준으로 나누기

            if (t.length == 2) {

                SwingUtilities.invokeLater(() ->

                        getRoom(t[0]).appendMessage(
                                t[0] + ": " + t[1]));

                chatPanel.appendMessage(
                        "[1:1] " + t[0]
                                + "님에게서 메시지가 왔어요.");
            }

        } else if (Protocol.is(line, Protocol.DM_SENT)) {

            // 성정헌 작성: 전송 성공 시 보낸 메시지 출력
            String[] t =
                    Protocol.body(line, Protocol.DM_SENT)
                            .split(" ", 2);  // 공백을 기준으로 나누기

            if (t.length == 2) {

                SwingUtilities.invokeLater(() ->

                        getRoom(t[0]).appendMessage(
                                "나: " + t[1]));
            }

        } else if (Protocol.is(line, Protocol.DM_FAIL)) {

            String peer =
                    Protocol.body(line, Protocol.DM_FAIL);

            SwingUtilities.invokeLater(() ->

                    getRoom(peer).appendMessage(
                            "[시스템] 보내지 못했어요. "
                                    + "(오프라인이거나 친구가 아님)"));

        } else if (Protocol.is(line, Protocol.EMOJI)) {

            // 성정헌 작성: 이모티콘 수신 및 화면 표시
            String[] t =
                    Protocol.body(line, Protocol.EMOJI)
                            .split(" ", 2);

            if (t.length == 2 && Emojis.get(t[1]) != null) {

                // AI 도움을 받았음: 미지원 이모티콘 대체 문자 사용
                String symbol = ChatPanel.displayEmoji(t[1]);

                chatPanel.appendMessage(
                        t[0] + ": " + symbol);

                if (inPlaza) {

                    SwingUtilities.invokeLater(() ->
                            plazaPanel.showBubble(t[0], symbol));
                }
            }

        } else if (Protocol.is(line, Protocol.WHISPER_FROM)) {

            // 성정헌 작성: 받은 귓속말
            handleWhisper(
                    true,
                    Protocol.body(line, Protocol.WHISPER_FROM));

        } else if (Protocol.is(line, Protocol.WHISPER_TO)) {

            // 성정헌 작성: 보낸 귓속말
            handleWhisper(
                    false,
                    Protocol.body(line, Protocol.WHISPER_TO));

        } else if (Protocol.is(line, Protocol.CHAT)) {

            // 성정헌 작성: 전체 채팅 및 광장 말풍선
            String body =
                    Protocol.body(line, Protocol.CHAT);

            chatPanel.appendMessage(body);

            int colon = body.indexOf(": ");

            if (colon > 0 && inPlaza) {

                String who = body.substring(0, colon);
                String content = body.substring(colon + 2);

                SwingUtilities.invokeLater(() ->
                        plazaPanel.showBubble(who, content));
            }

        } else {

            chatPanel.appendMessage(line);
        }
    }

    // 광장에서 다른 포프를 클릭했을 때 나타나는 메뉴
    private void showAvatarMenu(
            String name,
            boolean npc,
            Pop.Stage stage,
            Point at) {

        JPopupMenu menu = new JPopupMenu();

        JMenuItem title =
                new JMenuItem(name + (npc ? " (NPC)" : ""));

        title.setEnabled(false);

        menu.add(title);
        menu.addSeparator();

        // 김예민 작성 (15주차): 포프 정보 보기 (광장에서 받은 /PLAZA_IN 정보로 보여줌)
        JMenuItem info = new JMenuItem("정보 보기");

        info.addActionListener(e ->  // 버튼(엔터) 이벤트 처리
                new PopInfoDialog(this, name, plazaPanel.popOf(name), npc).setVisible(true));

        menu.add(info);

        if (name.equals(nickname)) {
            menu.show(plazaPanel, at.x, at.y);   // 내 포프는 정보 보기만
            return;
        }

        // 김예민 작성: 청혼 메뉴
        JMenuItem propose = new JMenuItem("청혼하기");

        boolean meAdult =
                myPop != null && myPop.stage == Pop.Stage.ADULT;

        boolean otherAdult =
                stage == Pop.Stage.ADULT;

        propose.setEnabled(meAdult && otherAdult);

        if (!meAdult) {

            propose.setToolTipText(
                    "내 포프가 다 자라야 청혼할 수 있어요");

        } else if (!otherAdult) {

            propose.setToolTipText(
                    "상대 포프가 아직 다 자라지 않았어요");
        }

        propose.addActionListener(e ->  // 버튼(엔터) 이벤트 처리
                confirmPropose(name));

        menu.add(propose);

        if (!npc) {

            JMenuItem whisper =
                    new JMenuItem("귓속말 보내기");

            // 성정헌 작성: 클라이언트에서도 본인 귓속말 차단
            whisper.setEnabled(!nickname.equals(name));

            whisper.addActionListener(e -> {

                chatCards.show(chatArea, "all");

                chatPanel.prefillInput(
                        "/귓속말 " + name + " ");
            });

            menu.add(whisper);

            // 성정헌 작성: 친구 신청 메뉴
            JMenuItem friend =
                    new JMenuItem("친구 신청");

            friend.setEnabled(!nickname.equals(name));

            friend.addActionListener(e ->

                    conn.send(
                            Protocol.FRIEND_REQ + " " + name));

            menu.add(friend);
        }

        menu.show(plazaPanel, at.x, at.y);
    }

    // 김예민 작성: 청혼하기 전 확인
    private void confirmPropose(String target) {

        int answer = JOptionPane.showConfirmDialog(
                this,
                target + "님에게 청혼할까요?\n"
                        + "(청혼이 성공하면 현재 포프는 도감으로 가고, "
                        + "새 알을 키우게 돼요!)",
                "청혼하기",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE);

        if (answer == JOptionPane.YES_OPTION) {

            conn.send(Protocol.PROPOSE + " " + target);
        }
    }

    // 김예민 작성: 청혼 수락 및 거절
    private void askProposal(String requester) {

        Object[] options = {
                "받아들이기",
                "거절하기"
        };

        int answer = JOptionPane.showOptionDialog(
                this,
                requester + "님의 청혼을 받아들이겠습니까?\n"
                        + "(청혼받으면 현재 포프는 볼 수 없어요!)",
                "청혼",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE,
                null,
                options,
                options[0]);

        if (answer == 0) {

            conn.send(
                    Protocol.PROPOSE_ACCEPT + " " + requester);

        } else {

            conn.send(
                    Protocol.PROPOSE_REJECT + " " + requester);
        }
    }

    // AI 도움을 받았음: 도감 문자열 해석
    private static List<DexEntry> parseDex(String body) {

        List<DexEntry> list = new ArrayList<>();

        if (body.isEmpty()) {
            return list;
        }

        for (String item : body.split(" ")) {

            DexEntry e = DexEntry.fromProtocol(item);

            if (e != null) {
                list.add(e);
            }
        }

        return list;
    }

    // 성정헌 작성: 귓속말 처리
    private void handleWhisper(
            boolean received, String body) {

        String[] t = body.split(" ", 2);

        if (t.length < 2) {

            chatPanel.appendMessage("[귓속말] " + body);

            return;
        }

        String peer = t[0];
        String content = t[1];

        if (received) {

            chatPanel.appendMessage(
                    "[귓속말] " + peer + ": " + content);

            // 김예민 수정: 이미 열어 둔 1:1 방이 있을 때만 거기에도 표시 (친구가 아니면 방을 새로 만들지 않음)
            SwingUtilities.invokeLater(() ->
                    appendToRoomIfOpen(peer,
                            "[귓속말] " + peer + ": " + content));

        } else {

            chatPanel.appendMessage(
                    "[보낸 귓속말] "
                            + peer + "에게: " + content);

            SwingUtilities.invokeLater(() ->
                    appendToRoomIfOpen(peer,
                            "[보낸 귓속말] 나: " + content));
        }
    }

    // 김예민 작성: 1:1 방이 이미 있으면 메시지를 추가 (EDT 에서 호출)
    private void appendToRoomIfOpen(String peer, String text) {

        DmRoomPanel room = dmRooms.get(peer);

        if (room != null) {
            room.appendMessage(text);
        }
    }

    // 성정헌 작성 - AI 도움을 받았음
    // 서버에서 받은 Base64 채팅 기록을 원래 문자열로 복원
    private void handleDmHistory(String body) {

        String[] t = body.split(" ", 2);

        if (t.length < 2) {
            return;
        }

        String peer = t[0];
        String encoded = t[1];

        try {

            String history;

            if (encoded.equals("-")) {

                history = "";

            } else {

                byte[] decoded =
                        Base64.getDecoder().decode(encoded);

                history = new String(
                        decoded, StandardCharsets.UTF_8);
            }

            // 자신의 닉네임으로 저장된 기록은 "나:"로 표시
            List<String> lines = new ArrayList<>();

            if (!history.isEmpty()) {

                for (String entry : history.split("\n")) {

                    if (entry.startsWith(nickname + ": ")) {

                        entry = "나: "
                                + entry.substring(
                                nickname.length() + 2);
                    }

                    lines.add(entry);
                }
            }

            String restored = String.join("\n", lines);

            SwingUtilities.invokeLater(() ->

                    getRoom(peer).replaceHistory(restored));

        } catch (IllegalArgumentException e) {

            SwingUtilities.invokeLater(() ->

                    getRoom(peer).appendMessage(
                            "[시스템] 채팅 기록 복원 실패"));
        }
    }

    // 성정헌 작성 - AI 도움을 받았음
    // 상대별 1:1 채팅방 생성 및 관리
    private DmRoomPanel getRoom(String peer) {

        DmRoomPanel room = dmRooms.get(peer);

        if (room == null) {

            room = new DmRoomPanel(
                    peer,
                    text -> conn.send(
                            Protocol.DM + " " + peer + " " + text),
                    this::closeDm);

            dmRooms.put(peer, room);

            chatArea.add(room, "dm:" + peer);
        }

        return room;
    }

    // 성정헌 작성
    // 1:1 채팅방 입장 시 서버에 이전 대화 기록 요청
    private void openDm(String peer) {

        getRoom(peer);

        chatCards.show(chatArea, "dm:" + peer);

        // 4주차 추가: 저장된 채팅 기록 요청
        conn.send(Protocol.DM_HISTORY + " " + peer);
    }

    // 김예민 작성 (15주차): 친구 집 창을 열거나 (이미 열려 있으면) 친구 포프만 갱신. EDT 에서 호출
    private void showVisit(String friend, Pop pop) {

        if (visitDialog != null && visitDialog.isDisplayable()
                && visitDialog.getFriend().equals(friend)) {

            visitDialog.setPop(pop);
            return;
        }

        if (!friend.equals(pendingVisit)) {
            return;   // 이미 닫은 창에 대한 늦은 갱신
        }
        pendingVisit = null;

        if (visitDialog != null) {
            visitDialog.dispose();   // 다른 친구 집에 있었으면 닫기 (서버에 /VISIT_END 가 감)
        }

        visitDialog = new VisitDialog(
                this,
                friend,
                () -> conn.send(Protocol.VISIT_PET + " " + friend),
                () -> {
                    if (!conn.isClosed()) {
                        conn.send(Protocol.VISIT_END + " " + friend);
                    }
                });

        visitDialog.setPop(pop);
        visitDialog.setVisible(true);

        chatPanel.appendMessage("[놀러가기] " + friend + "님의 집에 놀러 왔어요.");
    }

    // 성정헌 작성: 전체 채팅으로 복귀
    private void closeDm() {

        chatCards.show(chatArea, "all");
    }

    private static int parseInt(
            String s, int fallback) {

        try {

            return Integer.parseInt(s.trim());

        } catch (NumberFormatException e) {

            return fallback;
        }
    }

    public PlazaPanel getPlazaPanel() {

        return plazaPanel;
    }

    public boolean isInPlaza() {

        return inPlaza;
    }

    // 프로그램 종료
    private void quit() {

        if (!conn.isClosed()) {

            conn.send(Protocol.BYE);
            conn.close();
        }

        dispose();

        System.exit(0);
    }

    public String getNickname() {

        return nickname;
    }
}
