/*
 * 작성: 김예민
 * - 수업 코드(소켓·스레드·스윙·이벤트 처리)를 바탕으로 한 부분은 교수님 코드처럼 설명 주석을 달았음
 * - 수업에서 배우지 않은 부분은 "AI 도움을 받았음" 주석으로 표시함
 * - 람다식( -> )은 수업에서 배우지 않아 AI 도움을 받았음 (익명 클래스를 짧게 쓰는 문법)
 */
package client;

import common.GrowthRule;
import common.PartCatalog;
import common.Pop;

import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.function.Consumer;

/**
 * 집 화면 아래의 돌보기 버튼과 상태창. 성체가 되어도 계속 돌볼 수 있다.
 * 버튼을 누르면 서버로 보낼 행동(FEED/WASH/PET)을 넘겨주기만 하고, 결과는 서버가 /POP 으로 알려준다.
 * 상태가 100 이면 그 버튼은 눌리지 않는다 (쓰다듬기는 항상 가능). [테스트] 어른 되기 버튼은 시연·테스트용.
 *
 * 아이콘: icon/feed.png, icon/wash.png, icon/pet.png (16x16 권장) 가 있으면 버튼에 붙는다.
 */
public class CarePanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private final JButton feedButton = makeButton("밥 주기", "feed");
    private final JButton washButton = makeButton("씻기기", "wash");
    private final JButton petButton = makeButton("쓰다듬기", "pet");
    private final JButton testAdultButton = new JButton("<html><center>[테스트]<br>어른 되기</center></html>");
    private final JButton testLowButton = new JButton("<html><center>[테스트]<br>상태 내리기</center></html>");   // 김예민 작성 (15주차)

    private final JProgressBar hungerBar = makeBar(new Color(0xFFB37A));
    private final JProgressBar cleanBar = makeBar(new Color(0x8FCBFF));
    private final JProgressBar happyBar = makeBar(new Color(0xFF8FB8));
    private final JProgressBar expBar = makeBar(new Color(0xB59CFF));
    private final JLabel expLabel = new JLabel("성장");

    private transient Consumer<String> careSender = a -> { };
    private transient Runnable testAdultSender = () -> { };
    private transient Runnable testLowSender = () -> { };
    private Pop pop;   // 지금 상태 (버튼을 누를 수 있는지 판단용)

    public CarePanel() {
        setLayout(new BorderLayout(8, 4));  // BorderLayout 배치관리자 사용
        setBorder(BorderFactory.createEmptyBorder(6, 10, 8, 10));
        setBackground(new Color(0xFFF0F5));

        JPanel buttons = new JPanel(new GridLayout(1, 5, 8, 0));  // GridLayout 배치관리자 사용
        buttons.setOpaque(false);
        buttons.add(feedButton);
        buttons.add(washButton);
        buttons.add(petButton);
        buttons.add(testAdultButton);
        testAdultButton.setForeground(new Color(0x9A7F8A));
        testAdultButton.setFocusable(false);
        testAdultButton.addActionListener(e -> testAdultSender.run());  // [테스트] 버튼 클릭 이벤트 처리
        buttons.add(testLowButton);
        testLowButton.setForeground(new Color(0x9A7F8A));
        testLowButton.setFocusable(false);
        testLowButton.addActionListener(e -> testLowSender.run());  // [테스트] 버튼 클릭 이벤트 처리

        feedButton.addActionListener(e -> careSender.accept(GrowthRule.FEED));  // 버튼(엔터) 이벤트 처리
        washButton.addActionListener(e -> careSender.accept(GrowthRule.WASH));  // 버튼(엔터) 이벤트 처리
        petButton.addActionListener(e -> careSender.accept(GrowthRule.PET));  // 버튼(엔터) 이벤트 처리

        JPanel bars = new JPanel(new GridLayout(2, 4, 6, 2));  // GridLayout 배치관리자 사용
        bars.setOpaque(false);
        bars.add(new JLabel("배부름"));
        bars.add(hungerBar);
        bars.add(new JLabel("청결"));
        bars.add(cleanBar);
        bars.add(new JLabel("행복"));
        bars.add(happyBar);
        bars.add(expLabel);
        bars.add(expBar);

        add(buttons, BorderLayout.NORTH);
        add(bars, BorderLayout.CENTER);
        setButtonsEnabled(false);
    }

    /** 버튼을 눌렀을 때 서버로 보내는 함수 연결 */
    public void setCareSender(Consumer<String> sender) {
        this.careSender = sender;
    }

    /** [테스트] 어른 되기 버튼을 눌렀을 때 서버로 보내는 함수 연결 */
    public void setTestAdultSender(Runnable sender) {
        this.testAdultSender = sender;
    }

    /** 김예민 작성 (15주차): [테스트] 상태 내리기 버튼을 눌렀을 때 서버로 보내는 함수 연결 */
    public void setTestLowSender(Runnable sender) {
        this.testLowSender = sender;
    }

    /** 서버에서 /POP 을 받을 때마다 호출 (EDT 에서) */
    public void setPop(Pop pop) {
        this.pop = pop;
        hungerBar.setValue(pop.hunger);
        cleanBar.setValue(pop.clean);
        happyBar.setValue(pop.happy);
        hungerBar.setString(pop.hunger + "");
        cleanBar.setString(pop.clean + "");
        happyBar.setString(pop.happy + "");

        int goal = pop.expGoal();
        if (goal > 0) {
            expBar.setMaximum(goal);
            expBar.setValue(pop.exp);
            expBar.setString(pop.exp + " / " + goal);
            expLabel.setText(pop.stage == Pop.Stage.EGG ? "부화" : "성장");
        } else {
            expBar.setMaximum(1);
            expBar.setValue(1);
            expBar.setString("다 자람");
            expLabel.setText("성장");
        }
        setButtonsEnabled(true);
    }

    /** 상태가 100 이면 그 버튼은 못 누름 (쓰다듬기는 항상 가능) */
    private void setButtonsEnabled(boolean enabled) {
        feedButton.setEnabled(enabled && pop != null && GrowthRule.canCare(pop, GrowthRule.FEED));
        washButton.setEnabled(enabled && pop != null && GrowthRule.canCare(pop, GrowthRule.WASH));
        petButton.setEnabled(enabled);
        testAdultButton.setEnabled(enabled && pop != null && pop.stage != Pop.Stage.ADULT);
        testLowButton.setEnabled(enabled && pop != null);
        feedButton.setToolTipText(feedButton.isEnabled() ? null : "배가 가득 찼어요");
        washButton.setToolTipText(washButton.isEnabled() ? null : "이미 깨끗해요");
    }

    // AI 도움을 받았음: 아이콘 그림을 읽어서 2배로 키워 버튼에 붙임
    private static JButton makeButton(String text, String iconName) {
        JButton b = new JButton(text);
        File f = PartCatalog.file("icon", iconName);
        if (f.isFile()) {
            try {
                BufferedImage img = javax.imageio.ImageIO.read(f);
                if (img != null) {
                    // 16x16 아이콘을 2배로 (도트 유지)
                    BufferedImage big = new BufferedImage(img.getWidth() * 2, img.getHeight() * 2, BufferedImage.TYPE_INT_ARGB);
                    Graphics2D g = big.createGraphics();
                    g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
                    g.drawImage(img, 0, 0, big.getWidth(), big.getHeight(), null);  // 이미지 그리기
                    g.dispose();
                    b.setIcon(new ImageIcon(big));
                }
            } catch (java.io.IOException ignored) {
                // 아이콘 그림을 못 읽으면 글자만 있는 버튼으로 둔다
            }
        }
        return b;
    }

    // AI 도움을 받았음: JProgressBar 로 상태 막대
    private static JProgressBar makeBar(Color color) {
        JProgressBar bar = new JProgressBar(0, 100);
        bar.setStringPainted(true);
        bar.setForeground(color);
        return bar;
    }
}
