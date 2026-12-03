/*
 * 작성: 성정헌
 * - 수업 코드(소켓·스레드·스윙·이벤트 처리)를 바탕으로 한 부분은 교수님 코드처럼 설명 주석을 달았음
 * - 수업에서 배우지 않은 부분은 "AI 도움을 받았음" 주석으로 표시함
 * - 람다식( -> )은 수업에서 배우지 않아 AI 도움을 받았음 (익명 클래스를 짧게 쓰는 문법)
 */
package client;

import java.io.*;
import java.net.Socket;
import java.util.Scanner;

public class ChatClient {

    public static void main(String[] args) {

        try (
                Socket socket = new Socket("localhost", 9999);  // 클라이언트 소켓 생성
                BufferedReader in = new BufferedReader(  // 입력 스트림 (한 행씩 읽기)
                        new InputStreamReader(socket.getInputStream()));
                PrintWriter out = new PrintWriter(  // 출력 스트림 (한 행씩 보내기)
                        socket.getOutputStream(), true);
                Scanner scanner = new Scanner(System.in)
        ) {
            System.out.println("몽글몽글 포프 서버에 연결되었습니다!");

            // 서버 메시지 수신 스레드
            Thread receiveThread = new Thread(() -> {
                try {
                    String message;

                    while ((message = in.readLine()) != null) {  // 상대로부터 한 행의 문자열 받기
                        System.out.println(message);
                    }

                    System.out.println("서버와의 연결이 종료되었습니다.");
                } catch (IOException e) {
                    System.out.println("서버 수신 오류: " + e.getMessage());
                }
            });

            receiveThread.setDaemon(true);
            receiveThread.start();  // 스레드 실행

            System.out.print("닉네임 입력: ");
            String nickname = scanner.nextLine().trim();
            out.println("/LOGIN " + nickname);  // 문자열 전송

            System.out.println("채팅 메시지를 입력하세요. (/BYE 종료)");

            while (true) {
                String message = scanner.nextLine();

                if (message.equalsIgnoreCase("/BYE")) {
                    out.println("/BYE");  // 문자열 전송
                    break;
                }

                if (!message.isBlank()) {
                    out.println("/CHAT " + message);  // 문자열 전송
                }
            }

        } catch (IOException e) {
            System.out.println("서버 연결 오류: " + e.getMessage());
        }
    }
}
