/*
 * 작성: 김예민
 * - 이 파일은 수업에서 배우지 않은 내용(파츠 조합을 확인하는 테스트 창)이 대부분이라 AI 도움을 받았음
 * - 그중 수업에서 배운 문법(클래스, 조건문, 반복문, 예외 처리)은 그대로 사용함
 * - 람다식( -> )은 수업에서 배우지 않아 AI 도움을 받았음 (익명 클래스를 짧게 쓰는 문법)
 */
package client;

import common.Gene;
import common.Pop;

import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.Random;

/**
 * 파츠 겹쳐 그리기 테스트용 창 (서버 없이 실행).
 * - 랜덤 생성: 새 유전자
 * - 색만 바꾸기: 파츠는 그대로, 테마 색만 다시
 * - 알 / 아기 / 성체: 단계별 그림 확인 (아기 전용 그림이 없으면 성체를 줄인 임시 그림)
 * - 파일 다시 읽기: 파츠 PNG 를 바꾼 뒤 창을 끄지 않고 다시 보기
 *
 * 실행: java -cp out client.PopPreview
 */
public class PopPreview extends JFrame {

    private static final long serialVersionUID = 1L;

    private final transient Random rnd = new Random();
    private final JLabel imageLabel = new JLabel();
    private final JTextArea geneText = new JTextArea(3, 40);
    private final JComboBox<Pop.Stage> stageBox = new JComboBox<>(Pop.Stage.values());
    private transient Pop pop;

    public PopPreview() {
        super("포프 미리보기 (파츠 겹쳐 그리기 테스트)");
        setDefaultCloseOperation(EXIT_ON_CLOSE);  // 프레임 종료 버튼(X)을 클릭했을 때의 동작 설정

        imageLabel.setHorizontalAlignment(SwingConstants.CENTER);
        imageLabel.setPreferredSize(new Dimension(320, 320));
        imageLabel.setOpaque(true);
        imageLabel.setBackground(new Color(0xFFF5F8));

        geneText.setEditable(false);  // 편집 불가
        geneText.setLineWrap(true);

        JButton randomButton = new JButton("랜덤 생성");
        randomButton.addActionListener(e -> {  // 버튼(엔터) 이벤트 처리
            pop.gene = Gene.random(rnd);
            refresh();
        });

        JButton colorButton = new JButton("색만 바꾸기");
        colorButton.addActionListener(e -> {  // 버튼(엔터) 이벤트 처리
            pop.gene.randomColors(rnd);
            refresh();
        });

        JButton reloadButton = new JButton("파일 다시 읽기");
        reloadButton.addActionListener(e -> {  // 버튼(엔터) 이벤트 처리
            PopRenderer.clearCache();
            refresh();
        });

        stageBox.setSelectedItem(Pop.Stage.ADULT);
        stageBox.addActionListener(e -> {
            pop.stage = (Pop.Stage) stageBox.getSelectedItem();
            refresh();
        });

        JPanel buttons = new JPanel();
        buttons.add(randomButton);
        buttons.add(colorButton);
        buttons.add(stageBox);
        buttons.add(reloadButton);

        JPanel bottom = new JPanel(new BorderLayout());  // BorderLayout 배치관리자 사용
        bottom.add(new JScrollPane(geneText), BorderLayout.CENTER);  // 스크롤바를 위해 JScrollPane 이용
        bottom.add(buttons, BorderLayout.SOUTH);

        add(imageLabel, BorderLayout.CENTER);
        add(bottom, BorderLayout.SOUTH);

        pop = new Pop(Gene.random(rnd));
        pop.stage = Pop.Stage.ADULT;
        refresh();

        pack();
        setLocationRelativeTo(null);
    }

    private void refresh() {
        BufferedImage img = PopRenderer.render(pop, 320);
        imageLabel.setIcon(new ImageIcon(img));
        geneText.setText(pop.gene.toString());
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new PopPreview().setVisible(true));  // EDT(이벤트 디스패치 스레드)에서 실행
    }
}
