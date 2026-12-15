/*
 * 작성: 성정헌
 * - 수업 코드(소켓·스레드·스윙·이벤트 처리)를 바탕으로 한 부분은 교수님 코드처럼 설명 주석을 달았음
 * - 수업에서 배우지 않은 부분은 "AI 도움을 받았음" 주석으로 표시함
 * - 람다식( -> )은 수업에서 배우지 않아 AI 도움을 받았음 (익명 클래스를 짧게 쓰는 문법)
 */
package client;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

/**
 * 메인 창 왼쪽의 친구 목록.
 * 서버의 /FRIEND_LIST 를 받으면 setFriends() 로 통째로 다시 그린다.
 */
public class FriendListPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private final DefaultListModel<String> model = new DefaultListModel<>();
    private final JList<String> list = new JList<>(model);
    private final Map<String, Boolean> online = new HashMap<>();

    private final JLabel empty = new JLabel("<html><center>아직 친구가 없어요</center></html>", SwingConstants.CENTER);
    private final JButton chatButton = new JButton("대화하기");
    private final JButton visitButton = new JButton("놀러가기");   // 김예민 작성 (15주차)

    private Consumer<String> addHandler = nick -> { };
    private Consumer<String> chatHandler = nick -> { };
    private Consumer<String> visitHandler = nick -> { };

    public FriendListPanel() {
        setLayout(new BorderLayout(0, 6));  // BorderLayout 배치관리자 사용
        setPreferredSize(new Dimension(180, 0));
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        setBackground(new Color(0xFFF0F5));

        JLabel title = new JLabel("친구 목록");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 14f));

        empty.setForeground(Color.GRAY);

        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        // AI 도움을 받았음: DefaultListCellRenderer 로 접속 중이면 초록색, 아니면 회색 표시
        list.setCellRenderer(new DefaultListCellRenderer() {
            private static final long serialVersionUID = 1L;

            @Override
            public Component getListCellRendererComponent(JList<?> l, Object value, int index,
                                                          boolean selected, boolean focus) {
                String nick = (String) value;
                boolean on = online.getOrDefault(nick, false);
                JLabel label = (JLabel) super.getListCellRendererComponent(
                        l, (on ? "● " : "○ ") + nick, index, selected, focus);
                if (!selected) {
                    label.setForeground(on ? new Color(0x2E9E4F) : Color.GRAY);
                }
                return label;
            }
        });
        list.addListSelectionListener(e -> updateButtons());
        // 더블클릭하면 1:1 대화 (수업에서 배운 마우스 이벤트, MouseAdapter)
        list.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    openChat();
                }
            }
        });

        JPanel center = new JPanel(new BorderLayout());  // BorderLayout 배치관리자 사용
        center.setOpaque(false);
        center.add(new JScrollPane(list), BorderLayout.CENTER);  // 스크롤바를 위해 JScrollPane 이용
        center.add(empty, BorderLayout.SOUTH);

        chatButton.setEnabled(false);
        chatButton.setFocusable(false);
        chatButton.addActionListener(e -> openChat());  // 버튼(엔터) 이벤트 처리

        // 김예민 작성 (15주차): 접속 중인 친구를 고르면 그 친구 집에 놀러 갈 수 있음
        visitButton.setEnabled(false);
        visitButton.setFocusable(false);
        visitButton.setToolTipText("접속 중인 친구의 집에 놀러 가요");
        visitButton.addActionListener(e -> {  // 버튼(엔터) 이벤트 처리
            String nick = list.getSelectedValue();
            if (nick != null) {
                visitHandler.accept(nick);
            }
        });

        JButton addButton = new JButton("친구 추가");
        addButton.setFocusable(false);
        addButton.addActionListener(e -> {  // 버튼(엔터) 이벤트 처리
            String nick = JOptionPane.showInputDialog(this, "친구 신청할 닉네임을 입력하세요.", "친구 추가",
                    JOptionPane.PLAIN_MESSAGE);
            if (nick != null && !nick.trim().isEmpty()) {
                addHandler.accept(nick.trim());
            }
        });

        JPanel buttons = new JPanel(new GridLayout(3, 1, 0, 4));  // GridLayout 배치관리자 사용
        buttons.setOpaque(false);
        buttons.add(chatButton);
        buttons.add(visitButton);
        buttons.add(addButton);

        add(title, BorderLayout.NORTH);
        add(center, BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);
    }

    // 김예민 작성 (15주차): 고른 친구에 따라 버튼 켜고 끄기 (놀러가기는 접속 중인 친구만)
    private void updateButtons() {
        String nick = list.getSelectedValue();
        chatButton.setEnabled(nick != null);
        visitButton.setEnabled(nick != null && online.getOrDefault(nick, false));
    }

    /** 김예민 작성 (15주차): [놀러가기]를 누르면 호출된다 (MainFrame 이 /VISIT 를 보냄). */
    public void setVisitHandler(Consumer<String> handler) {
        this.visitHandler = handler;
    }

    private void openChat() {
        String nick = list.getSelectedValue();
        if (nick != null) {
            chatHandler.accept(nick);
        }
    }

    /** [친구 추가]에서 닉네임을 입력하면 호출된다 (MainFrame 이 /FRIEND_REQ 를 보냄). */
    public void setAddHandler(Consumer<String> handler) {
        this.addHandler = handler;
    }

    /** [대화하기]를 누르면 호출된다 (MainFrame 이 1:1 방을 연다). */
    public void setChatHandler(Consumer<String> handler) {
        this.chatHandler = handler;
    }

    // AI 도움을 받았음: DefaultListModel 로 목록을 통째로 갈아 끼움
    /** 친구 목록을 통째로 갈아 끼운다. 닉네임 -> 접속 여부. EDT 에서 호출할 것. */
    public void setFriends(Map<String, Boolean> friends) {
        String selected = list.getSelectedValue();
        online.clear();
        online.putAll(friends);
        model.clear();
        for (String nick : friends.keySet()) {
            model.addElement(nick);
        }
        if (selected != null && friends.containsKey(selected)) {
            list.setSelectedValue(selected, true);
        }
        empty.setVisible(model.isEmpty());
        updateButtons();   // 김예민 작성 (15주차): 친구가 접속하거나 나가면 놀러가기 버튼도 바뀜
    }

    public DefaultListModel<String> getModel() {
        return model;
    }

    public JList<String> getList() {
        return list;
    }
}