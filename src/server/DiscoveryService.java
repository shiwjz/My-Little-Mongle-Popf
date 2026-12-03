/*
 * 작성: 김예민
 * - 수업 코드(19주차 UDP 소켓 프로그래밍, UDPEchoServer)를 바탕으로 한 부분은 교수님 코드처럼 설명 주석을 달았음
 * - 수업에서 배우지 않은 부분은 "AI 도움을 받았음" 주석으로 표시함
 */
package server;

import common.Discovery;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.nio.charset.StandardCharsets;

/**
 * UDP 로 "서버 있어요?" (KIMONGPO_FIND) 를 받으면 "KIMONGPO_HERE 게임포트" 로 답하는 스레드 (예민 담당).
 * 수업의 UDPEchoServer 처럼 receive() 에서 기다리다가, 받은 패킷의 주소로 답장을 보낸다.
 */
public class DiscoveryService extends Thread {

    private final int gamePort;          // 답장에 넣을 게임(TCP) 포트
    private final LogTarget log;         // 로그를 보여줄 곳 (서버 GUI)
    private volatile boolean running = true;  // 스레드 종료 플래그
    private DatagramSocket socket;

    /** 로그 출력 (ServerFrame 의 AppendText) */
    public interface LogTarget {
        void append(String text);
    }

    public DiscoveryService(int gamePort, LogTarget log) {
        super("udp-discovery");
        this.gamePort = gamePort;
        this.log = log;
        setDaemon(true);  // 서버 창을 닫으면 같이 종료
    }

    @Override
    public void run() {
        try {
            socket = new DatagramSocket(Discovery.PORT);  // UDP 소켓 생성 (9998 번 포트에서 받기)
            log.append("서버 찾기(UDP " + Discovery.PORT + ") 응답 대기 중");
            byte[] buf = new byte[256];
            while (running) {
                DatagramPacket packet = new DatagramPacket(buf, buf.length);  // 받은 데이터를 담을 패킷
                socket.receive(packet);  // 패킷이 올 때까지 대기
                String msg = new String(packet.getData(), 0, packet.getLength(), StandardCharsets.UTF_8).trim();
                if (!msg.equals(Discovery.ASK)) {
                    continue;  // 우리 게임의 질문이 아니면 무시
                }
                byte[] reply = (Discovery.ANSWER + " " + gamePort).getBytes(StandardCharsets.UTF_8);
                // 받은 패킷의 주소와 포트로 답장 (UDPEchoServer 와 같은 방식)
                socket.send(new DatagramPacket(reply, reply.length, packet.getAddress(), packet.getPort()));
                log.append("서버 찾기 요청에 응답: " + packet.getAddress().getHostAddress());
            }
        } catch (IOException e) {
            if (running) {
                log.append("서버 찾기(UDP)를 시작하지 못했어요: " + e.getMessage()
                        + " (게임 접속은 IP 를 직접 입력하면 됩니다)");
            }
        } finally {
            if (socket != null) {
                socket.close();  // 소켓 닫기
            }
        }
    }

    /** 스레드 종료 (receive() 에서 기다리는 중이면 소켓을 닫아서 깨운다) */
    public void shutdown() {
        running = false;
        if (socket != null) {
            socket.close();
        }
    }
}
