/*
 * 작성: 김예민
 * - 이 파일은 수업에서 배우지 않은 내용(포프 데이터와 프로토콜 문자열 변환 (enum))이 대부분이라 AI 도움을 받았음
 * - 그중 수업에서 배운 문법(클래스, 조건문, 반복문, 예외 처리)은 그대로 사용함
 */
package common;

/**
 * 사용자가 키우는 포프 한 마리의 상태.
 *   단계(알/아기/성체), 성장 경험치, 배고픔·청결·행복(0~100), 유전자
 *
 * 프로토콜로는 "/POP 단계 경험치 배고픔 청결 행복 유전자" 한 줄로 보낸다.
 *   예) /POP BABY 40 30 70 80 body=slime_body;eye=bean_eye;...;color=FFB3C1,...
 * 유전자에는 띄어쓰기가 없어서 맨 뒤에 그대로 붙인다.
 */
public class Pop {

    public enum Stage {
        EGG("알"), BABY("아기"), ADULT("성체");

        public final String label;

        Stage(String label) {
            this.label = label;
        }
    }

    public Stage stage = Stage.EGG;
    public int exp = 0;
    public int hunger = GrowthRule.START_STAT;   // 배부름: 높을수록 배부름 (밥 주기로 오름)
    public int clean = GrowthRule.START_STAT;    // 높을수록 깨끗함
    public int happy = GrowthRule.START_STAT;    // 높을수록 행복함
    public Gene gene;

    // 아래는 서버만 쓰는 시각 (프로토콜로는 안 보냄, 파일에는 저장)
    /** 마지막으로 상태가 떨어진 시각 */
    public long lastDecay = 0;
    /** 돌보기별로 마지막으로 성장 게이지에 반영된 시각 */
    public long lastFeedGain = 0;
    public long lastWashGain = 0;
    public long lastPetGain = 0;

    public Pop(Gene gene) {
        this.gene = gene;
    }

    /** "/POP" 뒤에 붙는 부분 */
    public String toProtocol() {
        return stage.name() + " " + exp + " " + hunger + " " + clean + " " + happy + " " + gene;
    }

    /** toProtocol() 로 만든 문자열을 다시 읽는다. 형식이 틀리면 null */
    public static Pop fromProtocol(String body) {
        String[] t = body.trim().split(" ", 6);  // 공백을 기준으로 나누기
        if (t.length < 6) {
            return null;
        }
        try {
            Pop p = new Pop(Gene.parse(t[5]));
            p.stage = Stage.valueOf(t[0]);
            p.exp = Integer.parseInt(t[1]);
            p.hunger = Integer.parseInt(t[2]);
            p.clean = Integer.parseInt(t[3]);
            p.happy = Integer.parseInt(t[4]);
            return p;
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    public long lastGain(String action) {
        if (GrowthRule.FEED.equals(action)) {
            return lastFeedGain;
        }
        return GrowthRule.WASH.equals(action) ? lastWashGain : lastPetGain;
    }

    public void setLastGain(String action, long time) {
        if (GrowthRule.FEED.equals(action)) {
            lastFeedGain = time;
        } else if (GrowthRule.WASH.equals(action)) {
            lastWashGain = time;
        } else {
            lastPetGain = time;
        }
    }

    // 김예민 작성 (15주차): 상태가 낮을 때 포프가 하는 말
    /**
     * 배부름·청결·행복 중 가장 낮은 것이 GrowthRule.MOOD_LOW 보다 낮으면 그 상태에 맞는 대사, 괜찮으면 null.
     * 알은 말을 못 하니까 null.
     */
    public String moodLine() {
        if (stage == Stage.EGG) {
            return null;
        }
        int low = Math.min(hunger, Math.min(clean, happy));
        if (low >= GrowthRule.MOOD_LOW) {
            return null;
        }
        if (low == hunger) {
            return "배고파요...";
        }
        if (low == clean) {
            return "씻고 싶어요...";
        }
        return "심심해요... 놀아주세요";
    }

    /** 다음 단계까지 필요한 경험치 (성체는 0) */
    public int expGoal() {
        return GrowthRule.goal(stage);
    }
}
