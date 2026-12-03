/*
 * 작성: 김예민
 * - 수업 코드(소켓·스레드·스윙·이벤트 처리)를 바탕으로 한 부분은 교수님 코드처럼 설명 주석을 달았음
 * - 수업에서 배우지 않은 부분은 "AI 도움을 받았음" 주석으로 표시함
 * - 람다식( -> )은 수업에서 배우지 않아 AI 도움을 받았음 (익명 클래스를 짧게 쓰는 문법)
 */
package client;

import javax.swing.*;

/**
 * 키몽포 클라이언트 시작점. 로그인 창을 띄운다.
 *
 * 실행: java -cp out client.PopfClient
 * (서버를 먼저 켜야 함: java -cp out server.ServerFrame  ->  [Server Start])
 */
public class PopfClient {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new LoginFrame().setVisible(true));  // EDT(이벤트 디스패치 스레드)에서 실행
    }
}
