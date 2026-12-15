/*
 * 작성: 김예민
 * - 수업 코드(19주차 UDP 소켓 프로그래밍, UDPEchoClient)를 바탕으로 한 부분은 교수님 코드처럼 설명 주석을 달았음
 * - 수업에서 배우지 않은 부분은 "AI 도움을 받았음" 주석으로 표시함
 */
package client;

import common.Discovery;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * 같은 와이파이에 켜져 있는 키몽포 서버를 UDP 로 찾는다 (예민 담당).
 * "KIMONGPO_FIND" 를 브로드캐스트로 보내고, 정해진 시간 동안 "KIMONGPO_HERE 포트" 답장을 모은다.
 */
public final class ServerFinder {

    private ServerFinder() {
    }

    /** 찾은 서버 하나 */
    public static final class Found {
        public final String host;
        public final int port;

        Found(String host, int port) {
            this.host = host;
            this.port = port;
        }

        @Override
        public String toString() {
            return host + " : " + port;
        }
    }

    /** 서버를 찾는다. 시간이 걸리므로(약 1.5초) 화면(EDT)이 아닌 별도 스레드에서 부를 것 */
    public static List<Found> find() throws IOException {
        List<Found> found = new ArrayList<>();
        try (DatagramSocket socket = new DatagramSocket()) {  // UDP 소켓 생성 (포트는 자동)
            socket.setBroadcast(true);                // 브로드캐스트로 보낼 수 있게 설정
            socket.setSoTimeout(Discovery.WAIT_MS);   // receive() 를 이 시간까지만 기다림

            byte[] ask = Discovery.ASK.getBytes(StandardCharsets.UTF_8);
            // 같은 네트워크의 모든 컴퓨터에게 (브로드캐스트)
            socket.send(new DatagramPacket(ask, ask.length, InetAddress.getByName("255.255.255.255"), Discovery.PORT));
            // 내 컴퓨터에서 서버를 켠 경우도 찾을 수 있게 (브로드캐스트가 나에게는 안 오는 경우가 있음)
            socket.send(new DatagramPacket(ask, ask.length, InetAddress.getLoopbackAddress(), Discovery.PORT));

            byte[] buf = new byte[256];
            long end = System.currentTimeMillis() + Discovery.WAIT_MS;
            while (System.currentTimeMillis() < end) {
                DatagramPacket packet = new DatagramPacket(buf, buf.length);  // 받은 데이터를 담을 패킷
                try {
                    socket.receive(packet);  // 답장이 올 때까지 대기 (최대 WAIT_MS)
                } catch (SocketTimeoutException e) {
                    break;  // 시간이 다 됨
                }
                String msg = new String(packet.getData(), 0, packet.getLength(), StandardCharsets.UTF_8).trim();
                if (!msg.startsWith(Discovery.ANSWER + " ")) {
                    continue;
                }
                int port;
                try {
                    port = Integer.parseInt(msg.substring(Discovery.ANSWER.length() + 1).trim());
                } catch (NumberFormatException e) {
                    continue;  // 형식이 이상한 답장은 무시
                }
                String host = packet.getAddress().getHostAddress();  // 답장을 보낸 컴퓨터의 IP
                if (packet.getAddress().isLoopbackAddress()) {
                    host = "localhost";
                }
                add(found, host, port);
            }
        }
        removeDuplicateLocal(found);
        return found;
    }

    // AI 도움을 받았음: 내 컴퓨터의 서버가 "192.168.x.x" 와 "localhost" 로 두 번 잡히면 localhost 를 뺀다
    private static void removeDuplicateLocal(List<Found> list) {
        Found local = null;
        for (Found f : list) {
            if (f.host.equals("localhost")) {
                local = f;
            }
        }
        if (local == null) {
            return;
        }
        for (Found f : list) {
            if (f == local || f.port != local.port) {
                continue;
            }
            try {
                if (java.net.NetworkInterface.getByInetAddress(InetAddress.getByName(f.host)) != null) {
                    list.remove(local);   // 같은 서버(내 컴퓨터)이므로 localhost 는 지움
                    return;
                }
            } catch (IOException ignored) {
                // 주소를 확인할 수 없으면 같은 서버인지 모르므로 목록을 그대로 둔다
            }
        }
    }

    // AI 도움을 받았음: 같은 서버가 브로드캐스트·loopback 으로 두 번 답하면 한 번만 넣기
    private static void add(List<Found> list, String host, int port) {
        for (Found f : list) {
            if (f.host.equals(host) && f.port == port) {
                return;
            }
        }
        // 내 컴퓨터 서버(localhost)보다 다른 컴퓨터 IP 를 앞에 둔다 (두 대로 할 때 보통 그쪽이 서버)
        if (host.equals("localhost")) {
            list.add(new Found(host, port));
        } else {
            list.add(0, new Found(host, port));
        }
    }
}
