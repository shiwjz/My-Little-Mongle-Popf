/*
 * 작성: 김예민
 * - 이 파일은 수업에서 배우지 않은 내용(육성 규칙(경험치·상태 계산))이 대부분이라 AI 도움을 받았음
 * - 그중 수업에서 배운 문법(클래스, 조건문, 반복문, 예외 처리)은 그대로 사용함
 * - 람다식( -> )은 수업에서 배우지 않아 AI 도움을 받았음 (익명 클래스를 짧게 쓰는 문법)
 */
package common;

/**
 * 육성 규칙을 한곳에 모아둔 클래스 (예민 담당). 숫자만 바꾸면 성장 속도를 조절할 수 있다.
 * 판정은 서버에서만 한다 (클라이언트는 결과를 받아서 보여주기만).
 *
 * 1) 상태(배부름·청결·행복)는 70 에서 시작하고, 밥 주기·씻기기·쓰다듬기 1번에 각각 +30 (최대 100)
 * 2) 상태가 100 이면 그 버튼은 누를 수 없다. 단, 쓰다듬기는 100 이어도 가능
 * 3) 성장 게이지(부화·성장)는 버튼 1번에 +10, 목표 1000 (= 성장으로 인정되는 돌보기 100번)
 * 4) 같은 버튼은 10분에 한 번만 성장 게이지에 반영된다 (계속 눌러도 게이지는 안 오름, 상태만 오름)
 * 5) 상태는 10분마다 각각 5~30 사이로 랜덤하게 떨어진다 (접속하지 않은 동안에도)
 * 6) 성체도 상태·돌보기는 똑같이 작동한다. 더 자라지는 않는다
 */
public final class GrowthRule {

    private GrowthRule() {
    }

    /** 돌보기 1번(10분에 한 번 인정)에 오르는 성장 게이지 */
    public static final int EXP_PER_CARE = 10;
    /** 알 -> 아기 */
    public static final int EGG_GOAL = 1000;
    /** 아기 -> 성체 */
    public static final int BABY_GOAL = 1000;

    public static final int MAX_STAT = 100;
    public static final int START_STAT = 70;
    public static final int CARE_AMOUNT = 30;
    /** 김예민 작성 (15주차): 친구 집에 놀러가서 쓰다듬어 주면 오르는 행복 */
    public static final int FRIEND_PET_AMOUNT = 10;
    /** 김예민 작성 (15주차): 상태가 이 값보다 낮으면 포프가 시무룩한 말풍선을 띄운다 */
    public static final int MOOD_LOW = 30;
    /** 김예민 작성 (15주차): [테스트] 상태 내리기를 누르면 배부름·청결·행복이 이 값이 된다 */
    public static final int TEST_LOW_STAT = 20;

    /** 같은 돌보기가 성장 게이지에 다시 반영되기까지 */
    public static final long GAIN_COOLDOWN_MS = 10 * 60 * 1000L;
    /** 상태가 떨어지는 간격 */
    public static final long DECAY_INTERVAL_MS = 10 * 60 * 1000L;
    public static final int DECAY_MIN = 5;
    public static final int DECAY_MAX = 30;

    /** 돌보기 종류 (프로토콜 값) */
    public static final String FEED = "FEED";   // 밥 주기: 배부름 증가
    public static final String WASH = "WASH";   // 씻기기: 청결 증가
    public static final String PET = "PET";     // 쓰다듬기: 행복 증가

    /** 돌보기 결과 */
    public static final class Result {
        /** 상태가 가득 차서 못 함 (이때는 아무것도 안 바뀜) */
        public boolean blocked;
        /** 성장 게이지가 올랐는지 */
        public boolean gained;
        /** 성장 게이지가 다시 오르기까지 남은 시간 (gained 가 false 일 때) */
        public long waitMs;
        /** 부화·성장했으면 새 단계, 아니면 null */
        public Pop.Stage grown;
    }

    public static int goal(Pop.Stage stage) {
        switch (stage) {
            case EGG:
                return EGG_GOAL;
            case BABY:
                return BABY_GOAL;
            default:
                return 0;
        }
    }

    public static boolean isAction(String action) {
        return FEED.equals(action) || WASH.equals(action) || PET.equals(action);
    }

    /** 버튼을 누를 수 있는지 (상태가 100 이면 못 누름, 쓰다듬기는 항상 가능) */
    public static boolean canCare(Pop pop, String action) {
        return PET.equals(action) || stat(pop, action) < MAX_STAT;
    }

    /** 돌보기를 적용한다 (now = 지금 시각) */
    public static Result apply(Pop pop, String action, long now) {
        Result r = new Result();
        if (!canCare(pop, action)) {
            r.blocked = true;
            return r;
        }
        setStat(pop, action, Math.min(MAX_STAT, stat(pop, action) + CARE_AMOUNT));

        if (pop.stage == Pop.Stage.ADULT) {
            return r;  // 성체는 상태만 바뀌고 더 자라지 않음
        }
        long last = pop.lastGain(action);
        if (now - last < GAIN_COOLDOWN_MS) {
            r.waitMs = GAIN_COOLDOWN_MS - (now - last);
            return r;  // 10분이 안 지났으면 게이지는 그대로
        }
        pop.setLastGain(action, now);
        pop.exp += EXP_PER_CARE;
        r.gained = true;
        if (pop.exp >= goal(pop.stage)) {
            pop.stage = (pop.stage == Pop.Stage.EGG) ? Pop.Stage.BABY : Pop.Stage.ADULT;
            pop.exp = 0;
            r.grown = pop.stage;
        }
        return r;
    }

    /**
     * 10분이 지날 때마다 상태를 5~30 씩 랜덤하게 떨어뜨린다. 접속하지 않은 동안 지난 시간도 계산한다.
     * @return 상태가 바뀌었으면 true
     */
    public static boolean decay(Pop pop, long now, java.util.Random rnd) {
        if (pop.lastDecay <= 0 || pop.lastDecay > now) {
            pop.lastDecay = now;   // 처음이면 지금부터 센다
            return false;
        }
        long times = (now - pop.lastDecay) / DECAY_INTERVAL_MS;
        if (times <= 0) {
            return false;
        }
        pop.lastDecay += times * DECAY_INTERVAL_MS;
        times = Math.min(times, 20);   // 오래 비웠으면 어차피 0 이 되므로 20번까지만 계산
        for (long i = 0; i < times; i++) {
            pop.hunger = Math.max(0, pop.hunger - randomDrop(rnd));
            pop.clean = Math.max(0, pop.clean - randomDrop(rnd));
            pop.happy = Math.max(0, pop.happy - randomDrop(rnd));
        }
        return true;
    }

    private static int randomDrop(java.util.Random rnd) {
        return DECAY_MIN + rnd.nextInt(DECAY_MAX - DECAY_MIN + 1);
    }

    public static int stat(Pop pop, String action) {
        switch (action) {
            case FEED:
                return pop.hunger;
            case WASH:
                return pop.clean;
            default:
                return pop.happy;
        }
    }

    private static void setStat(Pop pop, String action, int v) {
        switch (action) {
            case FEED:
                pop.hunger = v;
                break;
            case WASH:
                pop.clean = v;
                break;
            default:
                pop.happy = v;
        }
    }
}
