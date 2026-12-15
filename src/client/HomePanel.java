/*
 * 작성: 김예민
 * - 수업 코드(소켓·스레드·스윙·이벤트 처리)를 바탕으로 한 부분은 교수님 코드처럼 설명 주석을 달았음
 * - 수업에서 배우지 않은 부분은 "AI 도움을 받았음" 주석으로 표시함
 * - 람다식( -> )은 수업에서 배우지 않아 AI 도움을 받았음 (익명 클래스를 짧게 쓰는 문법)
 */
package client;

import common.PartCatalog;
import common.Pop;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;

/**
 * 집 화면 (메인 창 가운데).
 *
 * - 배경: bg/home.png (200x192 도트 권장) 가 있으면 그걸 정수배로 키워서, 없으면 코드로 그린 방
 * - 포프: 서버에서 받은 Pop 의 단계(알/아기/성체)에 맞는 그림. 64 도트를 배경과 같은 배율로 키운다
 * - 부화·성장할 때: 알이 크게 흔들리다가 반짝이며 새 모습으로 바뀐다
 * - 돌보기 연출 (effect 폴더 그림): 밥 주기 = 사탕을 포물선으로 던져서 냠냠,
 *   씻기기 = 비누가 지그재그로 닦고 거품이 올라감, 쓰다듬기 = 손이 머리를 빙글빙글
 * - (15주차) 상태가 낮으면 포프 머리 위에 "배고파요..." 같은 말풍선이 가끔 뜬다
 * - (15주차) 친구 집 놀러가기 창(VisitDialog)에서도 이 화면을 그대로 쓴다 (setVisitMode)
 */
public class HomePanel extends JPanel {

    private static final long serialVersionUID = 1L;

    // 배경 그림 기준 크기 (도트)
    private static final int BG_W = 200;
    private static final int BG_H = 192;
    /** 배경 그림에서 발이 닿는 높이 (도트, 위에서부터) */
    private static final int BG_FEET_Y = 168;
    /** 스프라이트(64 도트) 안에서 발이 닿는 줄 */
    private static final int SPRITE_FEET_Y = 60;

    private static final Color WALL = new Color(0xFFF5F8);
    private static final Color WALL_LINE = new Color(0xFFE3EC);
    private static final Color FLOOR = new Color(0xFFE1EA);
    private static final Color FLOOR_LINE = new Color(0xF8CFDB);
    private static final Color RUG = new Color(0xFFC9D8);
    private static final Color WINDOW = new Color(0xD8EEFF);
    private static final Color FRAME = new Color(0xE7B6C6);
    private static final Color INK = new Color(0x3A2E33);

    private static final long SHAKE_MS = 1200;   // 흔들리는 시간
    private static final long SPARKLE_MS = 900;  // 반짝이는 시간

    private final String owner;
    private final BufferedImage background = loadBackground();

    private Pop pop;
    private BufferedImage sprite;      // 지금 보이는 그림 (64 도트 x16 = 1024)
    private BufferedImage nextSprite;  // 성장 연출 중에 바뀔 그림

    private long animStart = -1;       // 성장 연출 시작 시각 (-1 = 연출 없음)

    // 돌보기 연출
    private static final long FEED_MS = 1700;
    private static final long WASH_MS = 3000;
    private static final long PET_MS = 2400;
    private final BufferedImage candyImg = loadEffect("candy");
    private final BufferedImage soapImg = loadEffect("soap");
    private final BufferedImage bubbleImg = loadEffect("bubble");
    private final BufferedImage handImg = loadEffect("hand");
    private String careAction = null;  // 지금 보여주는 돌보기 (FEED/WASH/PET), 없으면 null
    private long careStart = 0;
    private double t = 0;              // 평소 흔들림 시간
    private boolean visitMode = false;  // 김예민 작성 (15주차): 친구 집에 놀러 가서 보는 화면인지
    private final Timer timer;

    public HomePanel(String owner) {
        this.owner = owner;
        setPreferredSize(new Dimension(600, 500));
        timer = new Timer(33, e -> {  // 타이머 생성 (정해진 시간마다 실행)
            t += 0.08;
            repaint();  // 화면 다시 그리기
        });
        timer.start();  // 타이머 시작
    }

    // 김예민 작성 (15주차): 놀러가기 창을 닫으면 타이머도 멈추고, 다시 화면에 붙으면 다시 시작
    @Override
    public void addNotify() {
        super.addNotify();
        if (!timer.isRunning()) {
            timer.start();
        }
    }

    @Override
    public void removeNotify() {
        timer.stop();
        super.removeNotify();
    }

    /** 김예민 작성 (15주차): 친구 집에 놀러 가서 보는 화면이면 true (아래 안내 문구가 바뀜) */
    public void setVisitMode(boolean visitMode) {
        this.visitMode = visitMode;
    }

    // AI 도움을 받았음: ImageIO 로 배경 그림 읽기
    private static BufferedImage loadBackground() {
        File f = PartCatalog.file("bg", "home");
        if (!f.isFile()) {
            return null;
        }
        try {
            return ImageIO.read(f);
        } catch (IOException e) {
            return null;
        }
    }

    /** 서버에서 /POP 을 받을 때마다 호출 (EDT 에서) */
    public void setPop(Pop pop) {
        this.pop = pop;
        BufferedImage img = PopRenderer.render(pop, PopRenderer.SIZE);
        if (isShaking()) {
            nextSprite = img;   // 흔들기가 끝나면 바뀐다
        } else {
            sprite = img;
        }
        repaint();  // 화면 다시 그리기
    }

    // AI 도움을 받았음: effect 폴더의 연출 그림 읽기
    private static BufferedImage loadEffect(String name) {
        File f = PartCatalog.file("effect", name);
        if (!f.isFile()) {
            return null;
        }
        try {
            return ImageIO.read(f);
        } catch (IOException e) {
            return null;
        }
    }

    /** 돌보기 버튼을 누르면 호출 (FEED/WASH/PET). 연출을 처음부터 다시 시작한다 */
    public void playCare(String action) {
        careAction = action;
        careStart = System.currentTimeMillis();
    }

    /** 서버에서 /GROW 를 받으면 호출 (/POP 보다 먼저 온다) */
    public void playGrow() {
        animStart = System.currentTimeMillis();
        nextSprite = null;
    }

    private boolean isShaking() {
        return animStart >= 0 && System.currentTimeMillis() - animStart < SHAKE_MS;
    }

    // 수업의 슈팅게임 예제처럼 paintComponent 에서 배경과 포프를 그림 (Graphics2D 확대·투명도는 AI 도움을 받았음)
    @Override
    protected void paintComponent(Graphics g0) {
        super.paintComponent(g0);  // 이전에 그려진 내용 지우기
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);

        int w = getWidth();
        int h = getHeight();

        // ---- 배경 + 배율 정하기 ----
        int scale;
        int feetX = w / 2;
        int feetY;
        if (background != null) {
            scale = Math.max(1, Math.min(w / background.getWidth(), h / background.getHeight()));
            int bw = background.getWidth() * scale;
            int bh = background.getHeight() * scale;
            int bx = (w - bw) / 2;
            int by = (h - bh) / 2;
            g.setColor(WALL);
            g.fillRect(0, 0, w, h);
            g.drawImage(background, bx, by, bw, bh, null);  // 이미지 그리기
            feetY = by + BG_FEET_Y * bh / BG_H;
        } else {
            scale = Math.max(1, Math.min(3, Math.min(w / BG_W, h / BG_H)));
            feetY = drawDefaultRoom(g, w, h);
        }

        // ---- 포프 ----
        if (sprite == null) {
            g.setColor(INK);
            g.setFont(getFont().deriveFont(14f));
            g.drawString("포프를 불러오는 중...", feetX - 60, feetY - 40);
        } else {
            drawPop(g, feetX, feetY, 64 * scale);
            drawMood(g, feetX, feetY, 64 * scale);
        }

        // ---- 글씨 ----
        g.setColor(INK);
        g.setFont(getFont().deriveFont(Font.BOLD, 16f));
        g.drawString(owner + "의 집", 16, 26);
        if (pop != null) {
            g.setFont(getFont().deriveFont(12f));
            g.setColor(new Color(0x9A7F8A));
            g.drawString(subtitle(), 16, 46);
        }
        g.dispose();
    }

    // 김예민 작성 (15주차): 상태가 낮으면 9초에 4초씩 머리 위에 시무룩 말풍선 (돌보기·성장 연출 중에는 안 보임)
    private void drawMood(Graphics2D g, int feetX, int feetY, int size) {
        String mood = pop == null ? null : pop.moodLine();
        long now = System.currentTimeMillis();
        if (mood == null || careAction != null || animStart >= 0 || (now / 1000) % 9 >= 4) {
            return;
        }
        g.setFont(getFont().deriveFont(14f));
        FontMetrics fm = g.getFontMetrics();
        int bw = fm.stringWidth(mood) + 20;
        int bh = fm.getHeight() + 10;
        int top = feetY - 56 * size / 64 - bh - 12;
        int left = feetX - bw / 2;
        g.setColor(new Color(255, 255, 255, 240));
        g.fillRoundRect(left, top, bw, bh, 14, 14);
        g.fillPolygon(new int[]{feetX - 7, feetX + 7, feetX}, new int[]{top + bh - 1, top + bh - 1, top + bh + 9}, 3);
        g.setColor(new Color(0xE0B0C0));
        g.drawRoundRect(left, top, bw, bh, 14, 14);
        g.setColor(INK);
        g.drawString(mood, left + 10, top + 5 + fm.getAscent());
    }

    private String subtitle() {
        if (visitMode) {
            return "친구의 포프예요. [쓰다듬어 주기]로 행복을 올려줄 수 있어요.";
        }
        int left = (pop.expGoal() - pop.exp + common.GrowthRule.EXP_PER_CARE - 1) / common.GrowthRule.EXP_PER_CARE;
        switch (pop.stage) {
            case EGG:
                return "알을 돌봐주세요. 부화까지 " + left + "번! (같은 돌보기는 10분에 한 번 반영)";
            case BABY:
                return "아기 포프예요. 다 자라기까지 " + left + "번! (같은 돌보기는 10분에 한 번 반영)";
            default:
                return "다 자란 포프예요. 광장에서 청혼할 수 있어요. 계속 돌봐줄 수도 있어요.";
        }
    }

    // AI 도움을 받았음: 흔들림·반짝임 성장 연출
    private void drawPop(Graphics2D g, int feetX, int feetY, int size) {
        long now = System.currentTimeMillis();
        long elapsed = animStart >= 0 ? now - animStart : -1;

        // 흔들기가 끝나면 새 그림으로 바꾸고 반짝이 시작
        if (elapsed >= SHAKE_MS && nextSprite != null) {
            sprite = nextSprite;
            nextSprite = null;
        }
        if (elapsed >= SHAKE_MS + SPARKLE_MS) {
            animStart = -1;
            elapsed = -1;
        }

        int bob = (int) Math.round(Math.sin(t) * 3);
        double tilt = 0;
        int shakeX = 0;
        if (elapsed >= 0 && elapsed < SHAKE_MS) {
            // 점점 세게 흔들림
            double power = 0.3 + 0.7 * elapsed / (double) SHAKE_MS;
            tilt = Math.sin(elapsed * 0.05) * 0.18 * power;
            shakeX = (int) Math.round(Math.sin(elapsed * 0.09) * 6 * power);
            bob = 0;
        } else if (pop != null && pop.stage == Pop.Stage.EGG) {
            tilt = Math.sin(t * 0.7) * 0.05; // 알은 평소에도 살짝 기우뚱
        }

        int sx = feetX - size / 2 + shakeX;
        int sy = feetY - SPRITE_FEET_Y * size / 64 + bob;

        // 그림자
        g.setColor(new Color(0, 0, 0, 30));
        int shadowW = size / 2 - bob * 2;
        g.fillOval(feetX - shadowW / 2, feetY - 6, shadowW, 12);

        // 돌보기 연출 중 포프 움직임 (냠냠 통통 / 쓰다듬으면 좌우로 갸웃)
        double squash = 1.0;
        long ce = careAction == null ? -1 : now - careStart;
        if (common.GrowthRule.FEED.equals(careAction) && ce >= 900 && ce < FEED_MS) {
            squash = 1.0 - 0.08 * Math.abs(Math.sin((ce - 900) * 0.025));  // 씹을 때마다 납작
        } else if (common.GrowthRule.PET.equals(careAction) && ce >= 0 && ce < PET_MS) {
            tilt += Math.sin(ce * 0.012) * 0.06;
        }
        int drawH = (int) Math.round(size * squash);

        Graphics2D sg = (Graphics2D) g.create();
        sg.rotate(tilt, feetX, feetY);
        sg.drawImage(sprite, sx, sy + (size - drawH), size, drawH, null);  // 이미지 그리기 (발은 바닥에 붙인 채)
        sg.dispose();

        drawCareEffect(g, feetX, feetY, size, now);

        // 반짝이
        if (elapsed >= SHAKE_MS) {
            double p = (elapsed - SHAKE_MS) / (double) SPARKLE_MS; // 0 -> 1
            int cy = feetY - size / 3;
            g.setColor(new Color(255, 255, 255, (int) (200 * (1 - p))));
            int flash = (int) (size * (0.4 + p));
            g.fillOval(feetX - flash / 2, cy - flash / 2, flash, flash);
            g.setColor(new Color(255, 200, 220, (int) (255 * (1 - p))));
            for (int i = 0; i < 10; i++) {
                double ang = i * Math.PI / 5;
                int r = (int) (size * 0.25 + size * 0.45 * p);
                int px = feetX + (int) (Math.cos(ang) * r);
                int py = cy + (int) (Math.sin(ang) * r);
                int s = Math.max(2, size / 24);
                g.fillRect(px - s / 2, py - s * 2, s, s * 4);
                g.fillRect(px - s * 2, py - s / 2, s * 4, s);
            }
        }
    }

    // AI 도움을 받았음: 돌보기 연출 (포물선·지그재그·원 운동 계산)
    private void drawCareEffect(Graphics2D g, int feetX, int feetY, int size, long now) {
        if (careAction == null || pop == null) {
            return;
        }
        long e = now - careStart;
        double d = size / 64.0;   // 도트 1칸의 화면 크기
        // 단계마다 머리·입 높이가 다르다 (발에서 위로 몇 도트인지)
        int headUp = pop.stage == Pop.Stage.ADULT ? 44 : pop.stage == Pop.Stage.BABY ? 34 : 24;
        int mouthUp = pop.stage == Pop.Stage.ADULT ? 28 : pop.stage == Pop.Stage.BABY ? 22 : 14;
        int headY = feetY - (int) (headUp * d);
        int mouthY = feetY - (int) (mouthUp * d);

        switch (careAction) {
            case common.GrowthRule.FEED:
                if (e >= FEED_MS) {
                    careAction = null;
                    return;
                }
                drawFeed(g, e, feetX, mouthY, d);
                break;
            case common.GrowthRule.WASH:
                if (e >= WASH_MS) {
                    careAction = null;
                    return;
                }
                drawWash(g, e, feetX, headY, feetY, d);
                break;
            case common.GrowthRule.PET:
                if (e >= PET_MS) {
                    careAction = null;
                    return;
                }
                drawPet(g, e, feetX, headY, d);
                break;
            default:
                careAction = null;
        }
    }

    /** 밥 주기: 0~0.9초 사탕이 왼쪽 아래에서 포물선으로 날아와 입에 닿고, 그 뒤 작아지면서 냠냠 */
    private void drawFeed(Graphics2D g, long e, int feetX, int mouthY, double d) {
        int w = (int) (22 * d);
        int startX = feetX - (int) (95 * d);
        int startY = mouthY + (int) (30 * d);
        int endX = feetX - (int) (6 * d);
        if (e < 900) {
            double p = e / 900.0;                                   // 0 -> 1
            double x = startX + (endX - startX) * p;
            double y = startY + (mouthY - startY) * p - 60 * d * 4 * p * (1 - p);  // 포물선 (가운데가 가장 높음)
            drawItem(g, candyImg, x, y, w, p * Math.PI * 3);        // 날아가면서 빙글빙글
        } else {
            double p = (e - 900) / (double) (FEED_MS - 900);        // 0 -> 1
            int cw = (int) (w * (1 - p));
            if (cw > 2) {
                drawItem(g, candyImg, endX, mouthY, cw, 0.4);       // 입에서 점점 작아짐
            }
            // 부스러기 + 하트
            g.setColor(new Color(0xB3DCFF));
            for (int i = 0; i < 6; i++) {
                double ang = -Math.PI / 2 + (i - 2.5) * 0.45;
                int r = (int) ((8 + 22 * p) * d);
                int s = Math.max(2, (int) (2 * d));
                g.fillRect(endX + (int) (Math.cos(ang) * r), mouthY + (int) (Math.sin(ang) * r), s, s);
            }
            drawHeart(g, feetX + (int) (14 * d), mouthY - (int) ((14 + 16 * p) * d), d, 1 - p);
            g.setFont(getFont().deriveFont(Font.BOLD, (float) Math.max(12, 6 * d)));
            g.setColor(new Color(255, 120, 160, (int) (255 * (1 - p * 0.7))));
            g.drawString("냠냠", feetX + (int) (18 * d), mouthY - (int) (4 * d));
        }
    }

    /** 씻기기: 비누가 머리부터 발까지 지그재그로 닦고, 지나간 자리에서 거품이 생겨 위로 떠오름 */
    private void drawWash(Graphics2D g, long e, int feetX, int headY, int feetY, double d) {
        long rub = 2000;   // 비누가 닦는 시간
        // 거품: 0.15초마다 하나씩, 비누가 있던 자리에서 생겨서 1초 동안 떠오르며 사라짐
        for (int i = 0; i < 13; i++) {
            long born = i * 150L;
            long age = e - born;
            if (age < 0 || age > 1000) {
                continue;
            }
            double[] at = soapPos(born / (double) rub, feetX, headY, feetY, d);
            double a = age / 1000.0;
            int bw = (int) ((8 + (i % 3) * 3) * d * (0.6 + 0.4 * a));
            double bx = at[0] + Math.sin(i * 1.7 + a * 3) * 6 * d;
            double by = at[1] - 26 * d * a;
            drawItemAlpha(g, bubbleImg, bx, by, bw, (float) (1 - a * a));
        }
        if (e < rub) {
            double[] at = soapPos(e / (double) rub, feetX, headY, feetY, d);
            drawItem(g, soapImg, at[0], at[1], (int) (18 * d), Math.sin(e * 0.02) * 0.3);
        }
    }

    /** 비누 위치: 위에서 아래로 내려오면서 좌우로 3번 왕복 (지그재그) */
    private static double[] soapPos(double p, int feetX, int headY, int feetY, double d) {
        p = Math.max(0, Math.min(1, p));
        double x = feetX + Math.sin(p * Math.PI * 6) * 16 * d;
        double y = headY + (feetY - 10 * d - headY) * p;
        return new double[]{x, y};
    }

    /** 쓰다듬기: 손이 머리 위에서 빙글빙글 (타원), 끝날 때 하트 */
    private void drawPet(Graphics2D g, long e, int feetX, int headY, double d) {
        long circle = 1800;
        if (e < circle) {
            double ang = e / (double) circle * Math.PI * 2 * 2.5;   // 2바퀴 반
            double x = feetX + 4 * d + Math.cos(ang) * 10 * d;
            double y = headY - 6 * d + Math.sin(ang) * 3.5 * d;
            drawItem(g, handImg, x, y, (int) (24 * d), Math.sin(ang) * 0.12);
        }
        if (e > circle - 400) {
            double p = Math.min(1, (e - (circle - 400)) / 1000.0);
            drawHeart(g, feetX - (int) (14 * d), headY - (int) ((8 + 18 * p) * d), d, 1 - p);
            drawHeart(g, feetX + (int) (16 * d), headY - (int) ((14 + 18 * p) * d), d, 1 - p);
        }
    }

    /** 연출 그림을 (cx, cy) 가운데에 너비 w 로, rot 만큼 돌려서 그린다. 그림이 없으면 동그라미 */
    private static void drawItem(Graphics2D g, BufferedImage img, double cx, double cy, int w, double rot) {
        drawItem(g, img, cx, cy, w, rot, 1f);
    }

    private static void drawItemAlpha(Graphics2D g, BufferedImage img, double cx, double cy, int w, float alpha) {
        drawItem(g, img, cx, cy, w, 0, alpha);
    }

    private static void drawItem(Graphics2D g, BufferedImage img, double cx, double cy, int w, double rot, float alpha) {
        if (w <= 0 || alpha <= 0) {
            return;
        }
        Graphics2D ig = (Graphics2D) g.create();
        ig.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.min(1f, alpha)));
        ig.rotate(rot, cx, cy);
        if (img == null) {
            ig.setColor(new Color(255, 255, 255, 200));
            ig.fillOval((int) cx - w / 2, (int) cy - w / 2, w, w);
        } else {
            int h = w * img.getHeight() / img.getWidth();
            ig.drawImage(img, (int) cx - w / 2, (int) cy - h / 2, w, h, null);  // 이미지 그리기
        }
        ig.dispose();
    }

    /** 도트 하트 (alpha: 1 = 진하게, 0 = 사라짐) */
    private static void drawHeart(Graphics2D g, int x, int y, double d, double alpha) {
        if (alpha <= 0) {
            return;
        }
        int s = Math.max(2, (int) Math.round(d * 1.2));
        String[] rows = {".XX.XX.", "XXXXXXX", "XXXXXXX", ".XXXXX.", "..XXX..", "...X..."};
        g.setColor(new Color(255, 120, 170, (int) (255 * Math.min(1, alpha))));
        for (int r = 0; r < rows.length; r++) {
            for (int c = 0; c < rows[r].length(); c++) {
                if (rows[r].charAt(c) == 'X') {
                    g.fillRect(x + (c - 3) * s, y + (r - 3) * s, s, s);
                }
            }
        }
    }

    // AI 도움을 받았음: 배경 그림이 없을 때 코드로 방 그리기
    /** bg/home.png 가 없을 때 쓰는 기본 방. 발 위치(y)를 돌려준다 */
    private int drawDefaultRoom(Graphics2D g, int w, int h) {
        int floorY = (int) (h * 0.62);

        g.setColor(WALL);
        g.fillRect(0, 0, w, floorY);
        g.setColor(WALL_LINE);
        for (int x = 24; x < w; x += 48) {
            g.fillRect(x, 0, 2, floorY);
        }

        int winW = Math.min(170, w / 4);
        int winH = (int) (winW * 0.8);
        int winX = w / 8;
        int winY = floorY / 5;
        g.setColor(FRAME);
        g.fillRoundRect(winX - 8, winY - 8, winW + 16, winH + 16, 16, 16);
        g.setColor(WINDOW);
        g.fillRect(winX, winY, winW, winH);
        g.setColor(FRAME);
        g.fillRect(winX + winW / 2 - 3, winY, 6, winH);
        g.fillRect(winX, winY + winH / 2 - 3, winW, 6);

        g.setColor(FLOOR);
        g.fillRect(0, floorY, w, h - floorY);
        g.setColor(FLOOR_LINE);
        for (int y = floorY + 20; y < h; y += 28) {
            g.fillRect(0, y, w, 2);
        }

        int rugW = Math.min(360, (int) (w * 0.6));
        int rugY = floorY + (h - floorY) / 2;
        g.setColor(RUG);
        g.fillOval(w / 2 - rugW / 2, rugY - 30, rugW, 60);
        return rugY;
    }
}
