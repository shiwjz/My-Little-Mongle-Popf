/*
 * 작성: 성정헌
 * - 수업 코드(소켓·스레드·스윙·이벤트 처리)를 바탕으로 한 부분은 교수님 코드처럼 설명 주석을 달았음
 * - 수업에서 배우지 않은 부분은 "AI 도움을 받았음" 주석으로 표시함
 */
package server;

import common.Protocol;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

public class FriendService {

    // AI 도움을 받았음: 인터페이스로 접속자 관리와 친구 기능 분리
    public interface Gateway {

        boolean isOnline(String nick);

        void send(String nick, String line);
    }

    private final FriendStore store;
    private final Gateway gw;

    public FriendService(FriendStore store, Gateway gw) {

        this.store = store;
        this.gw = gw;
    }

    // 김예민 작성 (15주차): 친구 집 놀러가기에서 친구인지 확인할 때 사용
    public boolean areFriends(String a, String b) {
        return store.areFriends(a, b);
    }

    // 로그인 처리
    public void onLogin(String me) {

        store.registerUser(me);

        for (String f : store.friendsOf(me)) {
            sendList(f);
        }
    }

    // 로그아웃 처리
    public void onLogout(String me) {

        for (String f : store.friendsOf(me)) {
            sendList(f);
        }
    }

    // 친구 및 1:1 채팅 명령 처리
    public boolean handle(String me, String line) {

        if (Protocol.is(line, Protocol.FRIEND_REQ)) {

            request(me,
                    Protocol.body(line, Protocol.FRIEND_REQ));

        } else if (Protocol.is(line, Protocol.FRIEND_OK)) {

            accept(me,
                    Protocol.body(line, Protocol.FRIEND_OK));

        } else if (Protocol.is(line, Protocol.FRIEND_NO)) {

            reject(me,
                    Protocol.body(line, Protocol.FRIEND_NO));

        } else if (Protocol.is(line, Protocol.FRIEND_LIST)) {

            sendList(me);

            for (String from : store.pendingFor(me)) {

                gw.send(me,
                        Protocol.FRIEND_REQ + " " + from);
            }

        } else if (Protocol.is(line, Protocol.DM_HISTORY)) {

            // 성정헌 작성: 이전 대화 기록 조회
            sendHistory(me,
                    Protocol.body(line, Protocol.DM_HISTORY));

        } else if (Protocol.is(line, Protocol.DM)) {

            dm(me, Protocol.body(line, Protocol.DM));

        } else {

            return false;
        }

        return true;
    }

    // 친구 신청
    private void request(String me, String target) {

        if (target.isEmpty()) {

            fail(me, "닉네임을 입력하세요.");

        } else if (target.equals(me)) {

            fail(me, "본인에게는 신청할 수 없어요.");

        } else if (!store.isKnown(target)) {

            fail(me, "없는 닉네임이에요.");

        } else if (store.areFriends(me, target)) {

            fail(me, "이미 친구예요.");

        } else if (store.hasPending(me, target)) {

            fail(me, "이미 신청을 보냈어요.");

        } else if (store.hasPending(target, me)) {

            makeFriends(target, me);

        } else {

            store.addPending(me, target);

            if (gw.isOnline(target)) {

                gw.send(target,
                        Protocol.FRIEND_REQ + " " + me);
            }
        }
    }

    // 친구 신청 수락
    private void accept(String me, String from) {

        if (!store.removePending(from, me)) {

            fail(me, "받은 신청이 없어요.");
            return;
        }

        makeFriends(from, me);
    }

    // 친구 관계 생성
    private void makeFriends(String a, String b) {

        store.removePending(a, b);
        store.removePending(b, a);

        store.addFriends(a, b);

        if (gw.isOnline(a)) {

            gw.send(a, Protocol.FRIEND_OK + " " + b);
        }

        if (gw.isOnline(b)) {

            gw.send(b, Protocol.FRIEND_OK + " " + a);
        }

        sendList(a);
        sendList(b);
    }

    // 친구 신청 거절
    private void reject(String me, String from) {

        if (store.removePending(from, me)
                && gw.isOnline(from)) {

            gw.send(from,
                    Protocol.FRIEND_NO + " " + me);
        }
    }

    // 성정헌 작성: 1:1 메시지 전송
    private void dm(String me, String body) {

        String[] t = body.split(" ", 2);  // 공백을 기준으로 나누기

        if (t.length < 2 || t[1].trim().isEmpty()) {
            return;
        }

        String peer = t[0];
        String content = t[1].trim();

        // 본인, 친구가 아닌 사용자, 오프라인 사용자 차단
        if (me.equals(peer)
                || !store.areFriends(me, peer)
                || !gw.isOnline(peer)) {

            gw.send(me, Protocol.DM_FAIL + " " + peer);
            return;
        }

        // 성정헌 작성 - AI 도움을 받았음
        // 기록 저장과 메시지 전달 순서를 유지
        synchronized (ChatServer.class) {

            // 채팅 기록 저장
            ChatServer.saveWhisper(me, peer, content);

            // 상대방에게 메시지 전달
            gw.send(peer,
                    Protocol.DM + " " + me + " " + content);

            // 보낸 사람에게 전송 성공 응답
            gw.send(me,
                    Protocol.DM_SENT + " " + peer + " " + content);
        }
    }

    // 성정헌 작성 - AI 도움을 받았음
    // 친구 사이의 이전 채팅 기록을 조회
    private void sendHistory(String me, String peer) {

        if (peer.isEmpty() || !store.areFriends(me, peer)) {

            gw.send(me,
                    Protocol.DM_HISTORY_FAIL + " " + peer);

            return;
        }

        synchronized (ChatServer.class) {

            String history = String.join(
                    "\n",
                    ChatServer.getWhisperHistory(me, peer));

            // 여러 줄의 기록을 한 줄로 전송하기 위해 Base64 사용
            String encoded = Base64.getEncoder()
                    .encodeToString(
                            history.getBytes(StandardCharsets.UTF_8));

            // 기록이 없으면 "-" 전송
            gw.send(me,
                    Protocol.DM_HISTORY + " " + peer + " "
                            + (encoded.isEmpty() ? "-" : encoded));
        }
    }

    // 친구 목록 및 접속 여부 전송
    private void sendList(String nick) {

        if (!gw.isOnline(nick)) {
            return;
        }

        StringBuilder sb =  // AI 도움을 받았음: StringBuilder 로 문자열을 이어 붙임
                new StringBuilder(Protocol.FRIEND_LIST);

        for (String f : store.friendsOf(nick)) {

            sb.append(' ')
                    .append(f)
                    .append(':')
                    .append(gw.isOnline(f) ? 1 : 0);
        }

        gw.send(nick, sb.toString());
    }

    // 친구 기능 실패 메시지
    private void fail(String me, String reason) {

        gw.send(me,
                Protocol.FRIEND_FAIL + " " + reason);
    }
}
