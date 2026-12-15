/*
 * 작성: 김예민 (15주차)
 * - 수업 코드(소켓·스레드·스윙·이벤트 처리)를 바탕으로 한 부분은 교수님 코드처럼 설명 주석을 달았음
 * - 수업에서 배우지 않은 부분은 "AI 도움을 받았음" 주석으로 표시함
 */
package server;

import common.Protocol;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 친구 집 놀러가기 (예민 담당, 15주차).
 *
 *   /VISIT 친구      -> 친구이고 접속 중이면 방문자에게 /VISIT_OK 친구 (포프 정보), 친구에게 /VISITED 방문자
 *   /VISIT_PET 친구  -> 친구 포프의 행복 +10. 친구에게 /PETTED 방문자 (+ /POP), 방문자에게 새 /VISIT_OK
 *   /VISIT_END 친구  -> 방문 끝. 친구에게 /VISIT_LEFT 방문자
 *
 * 친구의 포프가 바뀌면(돌보기, 상태 감소) 놀러 와 있는 사람에게 /VISIT_OK 를 다시 보내서 화면을 갱신한다.
 * 친구가 나가면 놀러 와 있던 사람에게 /VISIT_END 친구 를 보내서 창을 닫게 한다.
 *
 * 한 사람은 한 번에 한 집에만 놀러 갈 수 있다. 여러 클라이언트 스레드에서 불리므로 메소드마다 synchronized.
 */
public final class VisitService {

    private VisitService() {
    }

    /** 방문자 -> 놀러 간 친구 */
    private static final Map<String, String> VISITING = new HashMap<>();

    /** /VISIT 친구 (areFriends 는 ClientHandler 가 FriendService 로 확인해서 넘겨준다) */
    public static synchronized void visit(ClientHandler client, String me, String friend, boolean areFriends) {
        if (friend.isEmpty() || friend.equals(me)) {
            fail(client, "놀러 갈 친구를 골라주세요.");
            return;
        }
        if (!areFriends) {
            fail(client, "친구의 집에만 놀러 갈 수 있어요.");
            return;
        }
        ClientHandler target = ChatServer.findClient(friend);
        String popText = PopService.popText(friend);
        if (target == null || popText == null) {
            fail(client, friend + "님이 접속해 있을 때만 놀러 갈 수 있어요.");
            return;
        }

        // 다른 집에 놀러 가 있었으면 그 집에서는 나간 것으로
        String before = VISITING.put(me, friend);
        if (before != null && !before.equals(friend)) {
            sendTo(before, Protocol.VISIT_LEFT + " " + me);
        }

        client.sendMessage(Protocol.VISIT_OK + " " + friend + " " + popText);
        if (!friend.equals(before)) {
            target.sendMessage(Protocol.VISITED + " " + me);
            System.out.println("[놀러가기] " + me + " -> " + friend + " 의 집");
        }
    }

    /** /VISIT_PET 친구 */
    public static void pet(ClientHandler client, String me, String friend) {
        if (!isVisiting(me, friend)) {
            fail(client, "먼저 " + friend + "님의 집에 놀러 가야 해요.");
            return;
        }
        // PopService 의 락을 잡은 채로 VisitService 의 락을 기다리지 않게, 여기서는 락 없이 부른다
        if (!PopService.petByFriend(friend)) {
            fail(client, friend + "님이 나가서 쓰다듬을 수 없어요.");
            return;
        }
        sendTo(friend, Protocol.PETTED + " " + me);
    }

    /** /VISIT_END 친구 */
    public static synchronized void end(String me, String friend) {
        if (friend.equals(VISITING.get(me))) {
            VISITING.remove(me);
            sendTo(friend, Protocol.VISIT_LEFT + " " + me);
        }
    }

    // AI 도움을 받았음: 친구 포프가 바뀌면 놀러 온 사람들에게 다시 보내기
    /** PopService 에서 포프가 바뀐 뒤(락 밖에서) 호출 */
    public static synchronized void onPopChanged(String owner) {
        String popText = PopService.popText(owner);
        if (popText == null) {
            return;
        }
        for (String visitor : visitorsOf(owner)) {
            sendTo(visitor, Protocol.VISIT_OK + " " + owner + " " + popText);
        }
    }

    /** 연결이 끊겼을 때: 내가 놀러 간 집과 나에게 놀러 온 사람들 정리 */
    public static synchronized void onLogout(String nickname) {
        String friend = VISITING.remove(nickname);
        if (friend != null) {
            sendTo(friend, Protocol.VISIT_LEFT + " " + nickname);
        }
        for (String visitor : visitorsOf(nickname)) {
            VISITING.remove(visitor);
            sendTo(visitor, Protocol.VISIT_END + " " + nickname);
        }
    }

    private static synchronized boolean isVisiting(String me, String friend) {
        return friend.equals(VISITING.get(me));
    }

    private static List<String> visitorsOf(String owner) {
        List<String> out = new ArrayList<>();
        for (Map.Entry<String, String> e : VISITING.entrySet()) {
            if (e.getValue().equals(owner)) {
                out.add(e.getKey());
            }
        }
        return out;
    }

    private static void sendTo(String nickname, String message) {
        ClientHandler c = ChatServer.findClient(nickname);
        if (c != null) {
            c.sendMessage(message);
        }
    }

    private static void fail(ClientHandler client, String reason) {
        client.sendMessage(Protocol.VISIT_FAIL + " " + reason);
    }
}
