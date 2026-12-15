/*
 * 작성: 김예민 (15주차)
 * - 수업 코드(스윙·이벤트 처리)를 바탕으로 한 부분은 교수님 코드처럼 설명 주석을 달았음
 * - 수업에서 배우지 않은 부분은 "AI 도움을 받았음" 주석으로 표시함
 * - 람다식( -> )은 수업에서 배우지 않아 AI 도움을 받았음 (익명 클래스를 짧게 쓰는 문법)
 */
package client;

import common.Gene;
import common.Pop;

import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.List;

/**
 * 광장에서 포프를 클릭하고 [정보 보기]를 누르면 뜨는 창 (보기만).
 * 주인, 단계, 파츠(희귀 파츠 표시), 테마 색, 상태(배부름·청결·행복)를 보여준다.
 * 정보는 서버가 광장에 보내준 /PLAZA_IN 의 포프 정보를 그대로 쓴다.
 */
public class PopInfoDialog extends JDialog {

    private static final long serialVersionUID = 1L;

    private static final Color BG = new Color(0xFFF5F8);
    private static final Color RARE = new Color(0xD9468F);

    public PopInfoDialog(Frame owner, String name, Pop pop, boolean npc) {
        super(owner, name + "의 포프", true);  // 모달 창 (닫을 때까지 메인 창 클릭 막기)

        JPanel root = new JPanel(new BorderLayout(12, 8));  // BorderLayout 배치관리자 사용
        root.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        root.setBackground(BG);

        if (pop == null) {
            root.add(new JLabel("포프 정보를 아직 받지 못했어요."), BorderLayout.CENTER);
        } else {
            root.add(new JLabel(new ImageIcon(spriteOf(pop))), BorderLayout.WEST);
            root.add(infoPanel(name, pop, npc), BorderLayout.CENTER);
        }

        JButton close = new JButton("닫기");
        close.addActionListener(e -> dispose());  // 버튼(엔터) 이벤트 처리
        JPanel south = new JPanel(new FlowLayout(FlowLayout.RIGHT));  // FlowLayout 배치관리자 사용
        south.setOpaque(false);
        south.add(close);
        root.add(south, BorderLayout.SOUTH);

        setContentPane(root);
        pack();
        setLocationRelativeTo(owner);
    }

    // AI 도움을 받았음: 1024 크기 그림을 192 로 도트 그대로 줄이기
    private static BufferedImage spriteOf(Pop pop) {
        BufferedImage big = PopRenderer.render(pop, PopRenderer.SIZE);
        BufferedImage small = new BufferedImage(192, 192, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = small.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g.drawImage(big, 0, 0, 192, 192, null);  // 이미지 그리기
        g.dispose();
        return small;
    }

    private static JPanel infoPanel(String name, Pop pop, boolean npc) {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));  // 위에서 아래로 차례로 쌓기
        p.setOpaque(false);

        JLabel title = new JLabel(name + (npc ? " (NPC)" : "") + " · " + pop.stage.label);
        title.setFont(title.getFont().deriveFont(Font.BOLD, 15f));
        p.add(title);
        p.add(Box.createVerticalStrut(8));

        // 파츠: 알이면 아직 모름
        if (pop.stage == Pop.Stage.EGG) {
            p.add(new JLabel("아직 알이라서 어떤 모습일지 몰라요!"));
        } else {
            Gene gene = pop.gene;
            List<String> rare = gene.rareParts();
            for (String key : Gene.PART_KEYS) {
                String value = key.equals("acc")
                        ? (gene.getAccs().isEmpty() ? null : String.join(", ", gene.getAccs()))
                        : gene.get(key);
                if (value == null) {
                    continue;
                }
                boolean isRare = rare.contains(Gene.partLabel(key));
                JLabel l = new JLabel(Gene.partLabel(key) + ": " + value + (isRare ? "  ★희귀" : ""));
                if (isRare) {
                    l.setForeground(RARE);
                }
                p.add(l);
            }
            if (rare.isEmpty()) {
                p.add(new JLabel("(희귀 파츠 없음)"));
            }
            p.add(Box.createVerticalStrut(6));
            p.add(colorRow(gene.getColors()));
        }

        // 상태 (NPC 는 상태가 없음)
        if (!npc) {
            p.add(Box.createVerticalStrut(8));
            p.add(new JLabel("배부름 " + pop.hunger + " · 청결 " + pop.clean + " · 행복 " + pop.happy));
            String mood = pop.moodLine();
            if (mood != null) {
                JLabel m = new JLabel("기분: " + mood);
                m.setForeground(new Color(0x6B7F8A));
                p.add(m);
            }
        }
        return p;
    }

    /** 테마 색 4개를 작은 네모로 */
    private static JPanel colorRow(int[] colors) {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));  // FlowLayout 배치관리자 사용
        row.setOpaque(false);
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.add(new JLabel("색:"));
        for (int c : colors) {
            JLabel sw = new JLabel("    ");
            sw.setOpaque(true);
            sw.setBackground(new Color(c));
            sw.setBorder(BorderFactory.createLineBorder(new Color(0xE0B0C0)));
            row.add(sw);
        }
        row.setMaximumSize(row.getPreferredSize());   // 세로로 늘어나지 않게
        return row;
    }
}
