/*
 * 작성: 김예민
 * - 수업 코드(소켓·스레드·스윙·이벤트 처리)를 바탕으로 한 부분은 교수님 코드처럼 설명 주석을 달았음
 * - 수업에서 배우지 않은 부분은 "AI 도움을 받았음" 주석으로 표시함
 * - 람다식( -> )은 수업에서 배우지 않아 AI 도움을 받았음 (익명 클래스를 짧게 쓰는 문법)
 */
package server;

import common.DexEntry;
import common.Gene;
import common.GrowthRule;
import common.Pop;
import common.Protocol;

import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Reader;
import java.io.Writer;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Random;

/**
 * 포프 육성을 담당하는 서버 쪽 코드 (예민 담당).
 *
 * 사용자마다 "지금 키우는 포프" 1마리 + "도감"(청혼으로 떠나보낸 포프들)을 가진다.
 * - 로그인: 저장된 포프를 불러오고, 없으면 랜덤 유전자의 알을 새로 만든다 -> /POP, /DEX 전송
 * - /CARE: 육성 규칙(GrowthRule)을 적용하고 저장한 뒤 -> /CARE_MSG 안내 -> (자라면 /GROW) -> /POP 전송
 * - 1분마다 접속 중인 사람의 포프를 확인해서, 10분이 지났으면 상태를 5~30 떨어뜨리고 /POP 전송
 * - /TEST_ADULT: 테스트용으로 바로 성체로
 * - (15주차) 부화·성장하면 접속한 모두에게 /NOTICE 공지, 상태가 바뀌면 광장 사람들과 놀러 온 친구 화면도 갱신
 * - (15주차) petByFriend(): 친구가 놀러 와서 쓰다듬어 주면 행복이 오른다
 * - startNewGeneration(): 청혼 성공. 지금 포프는 도감으로, 새 알을 키운다 (BreedService 에서 호출) -> /POP, /DEX
 *   도감의 포프는 보기만 하고 다시 키울 수 없다.
 * - 저장: data/(닉네임).txt (Properties 형식). 서버를 껐다 켜도 그대로 남는다.
 *
 * 여러 클라이언트 스레드에서 동시에 불리므로 메서드마다 synchronized.
 */
public final class PopService {

    private PopService() {
    }

    private static final File DATA_DIR = new File("data");
    /** 지금 키우는 포프 */
    private static final Map<String, Pop> POPS = new HashMap<>();
    /** 도감 (오래된 순) */
    private static final Map<String, List<DexEntry>> DEXES = new HashMap<>();
    private static final Map<String, ClientHandler> CLIENTS = new HashMap<>();
    private static final Random RANDOM = new Random();

    // AI 도움을 받았음: 저장된 포프 불러오기, 없으면 새 알 만들기
    /** 로그인 직후 ClientHandler 에서 호출 */
    public static synchronized void onLogin(ClientHandler client, String nickname) {
        if (!load(nickname)) {
            POPS.put(nickname, new Pop(Gene.random(RANDOM)));
            DEXES.put(nickname, new ArrayList<>());
            save(nickname);
            System.out.println("[포프] " + nickname + " 에게 새 알 지급: " + POPS.get(nickname).gene);
        }
        CLIENTS.put(nickname, client);
        if (GrowthRule.decay(POPS.get(nickname), System.currentTimeMillis(), RANDOM)) {
            save(nickname);   // 접속하지 않은 동안 떨어진 상태 반영
        }
        startDecayTimer();
        client.sendMessage(Protocol.POP + " " + POPS.get(nickname).toProtocol());
        client.sendMessage(dexLine(nickname));
    }

    /** "/CARE 행동" 을 받았을 때 ClientHandler 에서 호출 */
    public static void onCare(ClientHandler client, String nickname, String action) {
        Pop.Stage grown = careLocked(client, nickname, action);
        // 락을 풀고 나서 광장·놀러 온 친구에게 알린다 (PlazaService 와 서로 기다리는 일이 없게)
        notifyChanged(nickname);
        if (grown != null) {
            announceGrow(nickname, grown);
        }
    }

    // 김예민 작성 (15주차): 포프가 바뀌면 광장의 다른 사람과 놀러 온 친구 화면을 갱신
    /** PopService 의 락 밖에서 불러야 한다 */
    private static void notifyChanged(String nickname) {
        PlazaService.onPopChanged(nickname);
        VisitService.onPopChanged(nickname);
    }

    // 김예민 작성 (15주차): 부화·성장을 접속한 모두에게 공지 (수업 코드의 WriteAll 처럼 전체 전송)
    private static void announceGrow(String nickname, Pop.Stage grown) {
        String text;
        if (grown == Pop.Stage.BABY) {
            text = nickname + "님의 알이 부화했어요! 아기 포프가 태어났어요.";
        } else {
            Pop pop = get(nickname);
            java.util.List<String> rare = pop == null ? new ArrayList<>() : pop.gene.rareParts();
            text = nickname + "님의 포프가 다 자랐어요!"
                    + (rare.isEmpty() ? "" : " 희귀 파츠: " + String.join(", ", rare));
        }
        ChatServer.broadcast(Protocol.NOTICE + " " + text);
    }

    // AI 도움을 받았음: 육성 규칙 적용 후 저장
    /** 자랐으면 새 단계, 아니면 null */
    private static synchronized Pop.Stage careLocked(ClientHandler client, String nickname, String action) {
        Pop pop = POPS.get(nickname);
        if (pop == null) {
            return null;
        }
        if (!GrowthRule.isAction(action)) {
            client.sendMessage("알 수 없는 돌보기입니다: " + action);
            return null;
        }

        long now = System.currentTimeMillis();
        GrowthRule.decay(pop, now, RANDOM);
        GrowthRule.Result r = GrowthRule.apply(pop, action, now);
        save(nickname);

        if (r.blocked) {
            client.sendMessage(Protocol.CARE_MSG + " " + fullMessage(action));
        } else if (r.gained) {
            client.sendMessage(Protocol.CARE_MSG + " " + (pop.stage == Pop.Stage.EGG ? "부화" : "성장")
                    + " 게이지 +" + GrowthRule.EXP_PER_CARE + "!");
        } else if (pop.stage != Pop.Stage.ADULT) {
            long min = (r.waitMs + 59_999) / 60_000;   // 올림해서 분으로
            client.sendMessage(Protocol.CARE_MSG + " " + actionName(action) + "은(는) " + min
                    + "분 뒤에 다시 성장 게이지에 반영돼요.");
        }
        if (r.grown != null) {
            client.sendMessage(Protocol.GROW + " " + r.grown.name());
            System.out.println("[포프] " + nickname + " 의 포프가 " + r.grown.label + "(으)로 성장");
        }
        client.sendMessage(Protocol.POP + " " + pop.toProtocol());
        return r.grown;
    }

    private static String actionName(String action) {
        switch (action) {
            case GrowthRule.FEED:
                return "밥 주기";
            case GrowthRule.WASH:
                return "씻기기";
            default:
                return "쓰다듬기";
        }
    }

    private static String fullMessage(String action) {
        return GrowthRule.FEED.equals(action) ? "배가 가득 찼어요!" : "이미 깨끗해요!";
    }

    /** "/TEST_ADULT": 테스트용으로 지금 포프를 바로 성체로 만든다 */
    public static void onTestAdult(ClientHandler client, String nickname) {
        boolean changed = testAdultLocked(client, nickname);
        if (changed) {
            notifyChanged(nickname);   // 락을 풀고 나서 광장·놀러 온 친구에게 알림
            announceGrow(nickname, Pop.Stage.ADULT);
        }
    }

    private static synchronized boolean testAdultLocked(ClientHandler client, String nickname) {
        Pop pop = POPS.get(nickname);
        if (pop == null || pop.stage == Pop.Stage.ADULT) {
            return false;
        }
        pop.stage = Pop.Stage.ADULT;
        pop.exp = 0;
        save(nickname);
        client.sendMessage(Protocol.GROW + " " + Pop.Stage.ADULT.name());
        client.sendMessage(Protocol.POP + " " + pop.toProtocol());
        System.out.println("[포프] (테스트) " + nickname + " 의 포프를 성체로");
        return true;
    }

    // 김예민 작성 (15주차)
    /** "/TEST_LOW": 테스트·시연용으로 배부름·청결·행복을 TEST_LOW_STAT 으로 내린다 (시무룩 말풍선 확인용) */
    public static void onTestLow(ClientHandler client, String nickname) {
        if (testLowLocked(client, nickname)) {
            notifyChanged(nickname);   // 락을 풀고 나서 광장·놀러 온 친구에게 알림
        }
    }

    private static synchronized boolean testLowLocked(ClientHandler client, String nickname) {
        Pop pop = POPS.get(nickname);
        if (pop == null) {
            return false;
        }
        pop.hunger = GrowthRule.TEST_LOW_STAT;
        pop.clean = GrowthRule.TEST_LOW_STAT;
        pop.happy = GrowthRule.TEST_LOW_STAT;
        save(nickname);
        client.sendMessage(Protocol.CARE_MSG + " (테스트) 배부름·청결·행복을 " + GrowthRule.TEST_LOW_STAT + "(으)로 내렸어요.");
        client.sendMessage(Protocol.POP + " " + pop.toProtocol());
        System.out.println("[포프] (테스트) " + nickname + " 의 상태를 내림");
        return true;
    }

    // AI 도움을 받았음: 1분마다 접속 중인 사람의 상태를 확인해서 10분이 지났으면 떨어뜨리고 알려줌
    private static java.util.concurrent.ScheduledExecutorService decayTimer;

    private static synchronized void startDecayTimer() {
        if (decayTimer != null) {
            return;
        }
        decayTimer = java.util.concurrent.Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "pop-decay");
            t.setDaemon(true);
            return t;
        });
        decayTimer.scheduleAtFixedRate(PopService::decayOnline, 1, 1, java.util.concurrent.TimeUnit.MINUTES);
    }

    private static void decayOnline() {
        // 김예민 수정 (15주차): 상태가 떨어진 사람은 락을 풀고 나서 광장·놀러 온 친구에게도 알림 (시무룩 말풍선)
        for (String nickname : decayLocked()) {
            notifyChanged(nickname);
        }
    }

    /** 상태가 떨어진 사람의 닉네임 목록 */
    private static synchronized List<String> decayLocked() {
        long now = System.currentTimeMillis();
        List<String> changed = new ArrayList<>();
        for (Map.Entry<String, ClientHandler> e : CLIENTS.entrySet()) {
            Pop pop = POPS.get(e.getKey());
            if (pop != null && GrowthRule.decay(pop, now, RANDOM)) {
                save(e.getKey());
                e.getValue().sendMessage(Protocol.POP + " " + pop.toProtocol());
                changed.add(e.getKey());
            }
        }
        return changed;
    }

    // 김예민 작성 (15주차): 친구가 놀러 와서 쓰다듬어 줌
    /**
     * 친구(owner)의 포프 행복을 FRIEND_PET_AMOUNT 만큼 올리고 저장한 뒤 owner 에게 /POP 을 보낸다.
     * 성장 게이지는 오르지 않는다 (주인이 키워야 하니까). 포프가 없으면(접속 안 함) false.
     */
    public static boolean petByFriend(String owner) {
        boolean ok = petLocked(owner);
        if (ok) {
            notifyChanged(owner);
        }
        return ok;
    }

    private static synchronized boolean petLocked(String owner) {
        Pop pop = POPS.get(owner);
        if (pop == null) {
            return false;
        }
        pop.happy = Math.min(GrowthRule.MAX_STAT, pop.happy + GrowthRule.FRIEND_PET_AMOUNT);
        save(owner);
        ClientHandler client = CLIENTS.get(owner);
        if (client != null) {
            client.sendMessage(Protocol.POP + " " + pop.toProtocol());
        }
        return true;
    }

    // AI 도움을 받았음: 청혼 성공 후 지금 포프를 도감으로 옮기고 새 알 키우기
    /**
     * 청혼 성공: 지금 포프를 도감에 넣고, 새 알(child)을 키우기 시작한다.
     * 접속 중이면 /POP, /DEX 를 보낸다. 광장 사람들에게 알리는 건 부른 쪽(BreedService)이 락 밖에서 한다.
     */
    public static synchronized void startNewGeneration(String nickname, Gene child, String partner) {
        Pop old = POPS.get(nickname);
        List<DexEntry> dex = DEXES.get(nickname);
        if (old == null || dex == null) {
            return;
        }
        dex.add(new DexEntry(old.gene, partner));
        POPS.put(nickname, new Pop(child));
        save(nickname);
        ClientHandler client = CLIENTS.get(nickname);
        if (client != null) {
            client.sendMessage(Protocol.POP + " " + POPS.get(nickname).toProtocol());
            client.sendMessage(dexLine(nickname));
        }
    }

    /** 김예민 작성 (15주차): 지금 접속 중인 사용자의 포프를 프로토콜 문자열로 (없으면 null) */
    public static synchronized String popText(String nickname) {
        Pop pop = POPS.get(nickname);
        return pop == null ? null : pop.toProtocol();
    }

    /** 지금 접속 중인 사용자의 포프 (없으면 null) */
    public static synchronized Pop get(String nickname) {
        return POPS.get(nickname);
    }

    /** 로그아웃할 때 메모리에서만 지운다 (파일은 남음) */
    public static synchronized void onLogout(String nickname) {
        POPS.remove(nickname);
        DEXES.remove(nickname);
        CLIENTS.remove(nickname);
    }

    /** /DEX 유전자|짝 유전자|짝 ... */
    private static String dexLine(String nickname) {
        StringBuilder sb = new StringBuilder(Protocol.DEX);
        for (DexEntry e : DEXES.get(nickname)) {
            sb.append(' ').append(e.toProtocol());
        }
        return sb.toString();
    }

    // ------------------------------------------------------------------
    // 파일 저장 / 불러오기
    // ------------------------------------------------------------------

    // AI 도움을 받았음: 한글 닉네임을 파일 이름으로 쓰기 위해 URLEncoder 사용
    /**
     * 닉네임을 파일 이름으로 쓸 때 한글·특수문자를 %XX 형태로 바꾼다 (예: 예민 -> %EC%98%88%EB%AF%BC.txt).
     * 컴퓨터마다 파일 이름 인코딩이 달라도 저장이 깨지지 않게 하기 위해서. 실제 닉네임은 파일 안에 적어둔다.
     */
    private static File fileOf(String nickname) {
        String safe;
        try {
            safe = URLEncoder.encode(nickname, StandardCharsets.UTF_8.name()).replace("*", "%2A");
        } catch (java.io.UnsupportedEncodingException e) {
            safe = Integer.toHexString(nickname.hashCode());
        }
        return new File(DATA_DIR, safe + ".txt");
    }

    // AI 도움을 받았음: Properties 파일로 저장·불러오기
    /** 파일에서 포프와 도감을 읽어 POPS/DEXES 에 넣는다. 파일이 없거나 깨졌으면 false */
    private static boolean load(String nickname) {
        File f = fileOf(nickname);
        if (!f.isFile()) {
            return false;
        }
        Properties p = new Properties();
        try (Reader r = new InputStreamReader(Files.newInputStream(f.toPath()), StandardCharsets.UTF_8)) {
            p.load(r);
            POPS.put(nickname, readPop(p, ""));
            List<DexEntry> dex = new ArrayList<>();
            int count = Integer.parseInt(p.getProperty("dex.count", "0")); // 예전 파일에는 없음 -> 빈 도감
            for (int i = 0; i < count; i++) {
                dex.add(new DexEntry(Gene.parse(p.getProperty("dex." + i + ".gene", "")),
                        p.getProperty("dex." + i + ".partner", "?")));
            }
            DEXES.put(nickname, dex);
            return true;
        } catch (IOException | RuntimeException e) {
            System.out.println("[포프] 저장 파일을 읽지 못함 (" + f + "): " + e.getMessage());
            return false;
        }
    }

    private static Pop readPop(Properties p, String prefix) {
        Pop pop = new Pop(Gene.parse(p.getProperty(prefix + "gene", "")));
        pop.stage = Pop.Stage.valueOf(p.getProperty(prefix + "stage", "EGG"));
        pop.exp = Integer.parseInt(p.getProperty(prefix + "exp", "0"));
        pop.hunger = Integer.parseInt(p.getProperty(prefix + "hunger", "50"));
        pop.clean = Integer.parseInt(p.getProperty(prefix + "clean", "50"));
        pop.happy = Integer.parseInt(p.getProperty(prefix + "happy", "50"));
        pop.lastDecay = Long.parseLong(p.getProperty(prefix + "lastDecay", "0"));
        pop.lastFeedGain = Long.parseLong(p.getProperty(prefix + "lastFeedGain", "0"));
        pop.lastWashGain = Long.parseLong(p.getProperty(prefix + "lastWashGain", "0"));
        pop.lastPetGain = Long.parseLong(p.getProperty(prefix + "lastPetGain", "0"));
        return pop;
    }

    private static void writePop(Properties p, String prefix, Pop pop) {
        p.setProperty(prefix + "stage", pop.stage.name());
        p.setProperty(prefix + "exp", String.valueOf(pop.exp));
        p.setProperty(prefix + "hunger", String.valueOf(pop.hunger));
        p.setProperty(prefix + "clean", String.valueOf(pop.clean));
        p.setProperty(prefix + "happy", String.valueOf(pop.happy));
        p.setProperty(prefix + "gene", pop.gene.toString());
        p.setProperty(prefix + "lastDecay", String.valueOf(pop.lastDecay));
        p.setProperty(prefix + "lastFeedGain", String.valueOf(pop.lastFeedGain));
        p.setProperty(prefix + "lastWashGain", String.valueOf(pop.lastWashGain));
        p.setProperty(prefix + "lastPetGain", String.valueOf(pop.lastPetGain));
    }

    private static void save(String nickname) {
        if (!DATA_DIR.isDirectory() && !DATA_DIR.mkdirs()) {
            System.out.println("[포프] data 폴더를 만들 수 없음");
            return;
        }
        Properties p = new Properties();
        writePop(p, "", POPS.get(nickname));
        List<DexEntry> dex = DEXES.get(nickname);
        p.setProperty("dex.count", String.valueOf(dex.size()));
        for (int i = 0; i < dex.size(); i++) {
            p.setProperty("dex." + i + ".gene", dex.get(i).gene.toString());
            p.setProperty("dex." + i + ".partner", dex.get(i).partner);
        }
        p.setProperty("nickname", nickname);
        try (Writer w = new OutputStreamWriter(Files.newOutputStream(fileOf(nickname).toPath()), StandardCharsets.UTF_8)) {
            p.store(w, "Kimongpo pop of " + nickname);
        } catch (IOException | RuntimeException e) {
            System.out.println("[포프] 저장 실패: " + e.getMessage());
        }
    }
}
