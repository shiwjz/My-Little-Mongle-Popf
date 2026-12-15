/*
 * 작성: 김예민 (15주차)
 * - 수업 코드(스윙·이벤트 처리)를 바탕으로 한 부분은 교수님 코드처럼 설명 주석을 달았음
 * - 수업에서 배우지 않은 부분은 "AI 도움을 받았음" 주석으로 표시함
 * - 람다식( -> )은 수업에서 배우지 않아 AI 도움을 받았음 (익명 클래스를 짧게 쓰는 문법)
 */
package client;

import common.GrowthRule;
import common.Pop;

import javax.swing.*;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

/**
 * 친구 집에 놀러 갔을 때 뜨는 창.
 * 친구의 집 화면(HomePanel 을 그대로 씀)과 [쓰다듬어 주기], [집으로 돌아가기] 버튼.
 *
 * - 처음 열 때와 친구 포프가 바뀔 때마다 서버가 /VISIT_OK 를 보내면 setPop() 으로 갱신
 * - [쓰다듬어 주기] -> 손 연출 + /VISIT_PET 친구 (petSender)
 * - 창을 닫으면 /VISIT_END 친구 (closeSender)
 */
public class VisitDialog extends JDialog {

    private static final long serialVersionUID = 1L;

    private final String friend;
    private final HomePanel home;
    private boolean closedByServer = false;

    public VisitDialog(Frame owner, String friend, Runnable petSender, Runnable closeSender) {
        super(owner, friend + "님의 집에 놀러 왔어요", false);  // 모달이 아닌 창 (메인 창 채팅도 계속 쓸 수 있게)
        this.friend = friend;

        home = new HomePanel(friend);
        home.setVisitMode(true);
        home.setPreferredSize(new Dimension(520, 420));

        JButton pet = new JButton("쓰다듬어 주기 (행복 +" + GrowthRule.FRIEND_PET_AMOUNT + ")");
        JButton back = new JButton("집으로 돌아가기");
        pet.setFocusable(false);
        back.setFocusable(false);

        pet.addActionListener(e -> {  // 버튼(엔터) 이벤트 처리
            home.playCare(GrowthRule.PET);   // 손이 머리를 빙글빙글
            petSender.run();
        });
        back.addActionListener(e -> dispose());  // 버튼(엔터) 이벤트 처리

        JPanel buttons = new JPanel(new GridLayout(1, 2, 8, 0));  // GridLayout 배치관리자 사용
        buttons.setBorder(BorderFactory.createEmptyBorder(6, 10, 8, 10));
        buttons.setBackground(new Color(0xFFF0F5));
        buttons.add(pet);
        buttons.add(back);

        setLayout(new BorderLayout());  // BorderLayout 배치관리자 사용
        add(home, BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);

        // 창이 닫히면(X 버튼, 돌아가기 버튼) 서버에 방문이 끝났다고 알림. 서버가 끝낸 경우는 보내지 않음
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent e) {
                if (!closedByServer) {
                    closeSender.run();
                }
            }
        });

        pack();
        setLocationRelativeTo(owner);
    }

    public String getFriend() {
        return friend;
    }

    /** 서버에서 /VISIT_OK 를 받을 때마다 (EDT 에서) */
    public void setPop(Pop pop) {
        home.setPop(pop);
    }

    /** 친구가 나가서 서버가 방문을 끝냈을 때 (/VISIT_END 친구) */
    public void closeByServer() {
        closedByServer = true;
        dispose();
    }
}
