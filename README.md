# My-Little-Mongle-Popf
A personal project for developing a cozy tamagotchi-style game

## 키워봐요 몽글몽글 포프 (키몽포) — 네트워크프로그래밍 텀프로젝트 (정예팀)

Java + Swing + TCP 소켓으로 만드는 실시간 채팅 기반 포프 육성 게임.

### 폴더 구조

```
body/ eye/ mouth/ hair/ hat/ cloth/ tail/ acc/   포프 파츠 그림 (64x64 도트, 64x64 또는 16배 1024x1024 파일 둘 다 OK)
baby/                  아기 그림 (눈까지 다 그린 한 장). 몸통과 같은 파일 이름 (baby/bunny.png). 몸통 색으로 칠해짐. 없으면 성체를 줄여서 임시로 보여줌
egg/egg.png            (선택) 알 그림. 없으면 코드로 그린 기본 알
bg/home.png            (선택) 집 배경 (200x192 권장). 없으면 코드로 그린 방
bg/plaza.png           (선택) 광장 배경 (400x192 권장, 옆으로 스크롤). 없으면 코드로 그린 임시 광장
icon/feed.png wash.png pet.png   (선택) 돌보기 버튼 아이콘 (16x16)
effect/candy.png soap.png bubble.png hand.png   돌보기 연출 그림 (밥 주기 사탕, 씻기기 비누·거품, 쓰다듬기 손). 바꾸려면 같은 이름으로 덮어쓰기
data/                  서버가 만드는 저장 폴더 (사용자별 포프). git 에는 안 올림
src/
  common/   서버·클라이언트가 같이 쓰는 것
    Protocol.java       프로토콜 상수 (/LOGIN, /CHAT ...)
    Gene.java           포프 유전자 (문자열 <-> 객체, 랜덤 생성)
    PartCatalog.java    파츠 폴더를 자동으로 읽어서 파츠 목록 만들기
    Pop.java            포프 상태 (단계, 경험치, 배고픔·청결·행복, 유전자)
    GrowthRule.java     육성 규칙 (경험치, 부화·성장 조건) — 숫자만 바꾸면 조절
    Plaza.java          광장 크기·이동 속도·NPC 목록과 대사
    DexEntry.java       도감 한 칸 (유전자 + 짝 이름)
    Discovery.java      UDP 서버 찾기 약속 (포트 9998, KIMONGPO_FIND / KIMONGPO_HERE)
  server/   서버 (정헌)
    ServerFrame.java    ★ 서버 GUI (포트 입력, Server Start, 로그, 현재 연결 수) + UDP 서버 찾기 시작 (예민)
    DiscoveryService.java  UDP 로 "서버 있어요?" 에 답하는 스레드 (예민)
    ChatServer.java     접속 받기, 접속자 목록, 전체 전송 (콘솔 서버)
    ClientHandler.java  클라이언트 1명당 스레드 1개, 메시지 처리
    PopService.java     포프 불러오기·랜덤 알 지급·돌보기 처리·파일 저장 (예민)
    PlazaService.java   집/광장 위치 관리, 광장 입장·퇴장·이동 전달 (예민). isInPlaza(), broadcastToPlaza() 는 채팅용
    BreedService.java   청혼 신청·대답·NPC 대답, 새 알 만들기 (예민)
  client/   클라이언트
    PopfClient.java     ★ 시작점 (로그인 창)
    LoginFrame.java     로그인 창 (서버 주소·포트·닉네임, [서버 찾기], 끊겼을 때 다시 접속)
    ServerFinder.java   UDP 브로드캐스트로 같은 와이파이의 서버 찾기 (예민)
    MainFrame.java      메인 창 (왼쪽 친구 목록 / 가운데 게임 화면 / 오른쪽 채팅)
    ServerConnection.java  서버 연결 + 수신 스레드
    HomePanel.java      집 화면 (알/아기/성체 + 부화·성장 연출)
    CarePanel.java      돌보기 버튼 + 상태창
    PlazaPanel.java     광장 화면 (방향키 이동, 다른 사람·NPC, 말풍선 showBubble, 포프 클릭 메뉴: 청혼·귓속말)
    DexDialog.java      도감 창 (청혼으로 떠나보낸 포프들, 보기만)
    FriendListPanel.java   친구 목록 자리 (4주차)
    ChatPanel.java      채팅 패널 (정헌)
    PopRenderer.java    유전자대로 파츠를 색칠해서 겹쳐 그리기
    PopPreview.java     포프 그리기 테스트 창 (서버 없이 실행)
    ChatClient.java, ChatClientGUI.java   1주차 채팅 테스트용 (정헌)
```

### 실행 방법 (프로젝트 폴더에서, 터미널)

```bash
# 1. 컴파일 (한 번만, 코드 바꿀 때마다 다시)
javac -encoding UTF-8 -d out src/common/*.java src/server/*.java src/client/*.java

# 2. 서버 실행 (터미널 1): 서버 창이 뜨면 포트 확인 후 [Server Start]
java -cp out server.ServerFrame
#    (콘솔로만 켜려면 java -cp out server.ChatServer, 단 [서버 찾기]는 안 됨)

# 3. 클라이언트 실행 (터미널 2, 3 ... 여러 개 켜서 테스트)
java -cp out client.PopfClient

# 포프 그리기만 테스트 (서버 필요 없음)
java -cp out client.PopPreview
```

- 파츠 그림을 찾을 수 있게 **프로젝트 폴더(body 폴더가 있는 곳)에서** 실행한다.
- 다른 PC에서 접속할 때는 로그인 창의 [서버 찾기]를 누르면 같은 와이파이의 서버 주소·포트가 채워진다 (UDP 9998). 안 찾아지면 서버 PC의 IP 를 직접 넣는다 (포트 9999).
- 게임 중 서버가 꺼지면 "다시 접속" 창이 뜨고, 로그인 창에 주소·포트·닉네임이 채워진 채로 돌아간다.
- 이클립스: ServerFrame.java 우클릭 → Run As → Java Application 으로 서버, PopfClient.java 로 클라이언트.
- 서버와 클라이언트 모두 UTF-8로 주고받는다 (윈도우에서도 한글 안 깨지게).

### 프로토콜 (1주차)

| 기능 | 형식 | 방향 |
| --- | --- | --- |
| 로그인 요청 | `/LOGIN 닉네임` | 클라이언트 → 서버 |
| 로그인 성공 | `/LOGIN_OK` | 서버 → 요청자 |
| 로그인 실패 | `/LOGIN_FAIL 이유` | 서버 → 요청자 |
| 입장 알림 | `/ENTER 닉네임` | 서버 → 모두 |
| 전체 채팅 | `/CHAT 내용` | 클라이언트 → 서버 |
| 전체 채팅 전달 | `/CHAT 닉네임: 내용` | 서버 → 모두 |
| 퇴장 알림 | `/LEAVE 닉네임` | 서버 → 모두 |
| 접속 종료 | `/BYE` | 클라이언트 → 서버 |

### 파츠 바꾸는 법

- 파츠 폴더에 PNG 를 넣으면 바로 랜덤 후보가 되고, 지우면 빠진다 (코드 수정 필요 없음)
- 이름이 `_` 로 시작하는 파일은 무시한다 → 그리는 중인 파일은 `_` 를 붙여서 잠깐 숨기기
- 이미 저장된 포프의 파츠 파일을 지워도 저장 데이터는 남고, 그 파츠만 안 그려진다
- 배경은 꼭 투명하게 (흰 배경이면 흰 네모가 같이 그려짐)
- `PopPreview` 의 [파일 다시 읽기]로 창을 끄지 않고 바로 확인

### 프로토콜 (2주차: 육성)

| 기능 | 형식 | 방향 |
| --- | --- | --- |
| 내 포프 정보 | `/POP 단계 경험치 배부름 청결 행복 유전자` | 서버 → 본인 (로그인 직후, 돌볼 때마다, 상태가 떨어질 때) |
| 돌보기 | `/CARE FEED` · `/CARE WASH` · `/CARE PET` | 클라이언트 → 서버 |
| 돌보기 안내 | `/CARE_MSG 내용` (게이지 +10 / 몇 분 뒤 반영 / 가득 참) | 서버 → 본인 |
| 부화·성장 | `/GROW BABY` · `/GROW ADULT` | 서버 → 본인 (`/POP` 보다 먼저) |
| 테스트: 어른 되기 | `/TEST_ADULT` | 클라이언트 → 서버 ([테스트] 어른 되기 버튼) |

육성 규칙 (`GrowthRule.java`, 숫자만 바꾸면 조절):
- 배부름·청결·행복은 70 에서 시작, 밥 주기·씻기기·쓰다듬기 1번에 각각 +30 (최대 100)
- 100 이면 그 버튼은 못 누름. 쓰다듬기는 100 이어도 가능
- 부화·성장 게이지는 돌보기 1번에 +10, 목표 1000 (`EGG_GOAL`, `BABY_GOAL`) → 인정되는 돌보기 100번
- 같은 돌보기는 10분에 한 번만 게이지에 반영 (`GAIN_COOLDOWN_MS`). 그 사이엔 상태만 오름
- 상태는 10분마다 각각 5~30 랜덤으로 떨어짐 (`DECAY_*`). 접속 안 한 동안도 계산 (최대 20번분)
- 성체도 돌보기·상태 감소는 똑같고 더 자라지는 않음
- 연출: 밥 주기 = 사탕이 포물선으로 날아와 냠냠, 씻기기 = 비누가 지그재그로 닦고 거품, 쓰다듬기 = 손이 머리를 빙글빙글 (`HomePanel.playCare`)

### 프로토콜 (광장)

| 기능 | 형식 | 방향 |
| --- | --- | --- |
| 광장 가기 | `/PLAZA` (채팅에 `/광장` 또는 [광장으로 가기] 버튼) | 클라이언트 → 서버 |
| 광장 입장 성공 | `/PLAZA_OK 내x` | 서버 → 본인 (이어서 이미 있던 사람들의 `/PLAZA_IN`) |
| 누가 광장에 옴 | `/PLAZA_IN 닉네임 x 방향 단계 경험치 배고픔 청결 행복 유전자` | 서버 → 광장 |
| 누가 광장을 나감 | `/PLAZA_OUT 닉네임` | 서버 → 광장 |
| 집 가기 | `/HOME` (채팅에 `/집` 또는 [집으로 가기] 버튼) | 클라이언트 → 서버 |
| 집 도착 | `/HOME_OK` | 서버 → 본인 |
| 이동 | `/MOVE x 방향` → `/MOVE 닉네임 x 방향` | 클라이언트 → 서버 → 광장의 다른 사람 |

좌표는 도트 단위 (광장 가로 400도트). 로그인하면 집에서 시작한다.
광장에서 방향키가 안 먹으면 광장 화면을 한 번 클릭 (채팅 입력칸에 포커스가 있으면 글자 입력으로 감).

### 프로토콜 (청혼·도감)

| 기능 | 형식 | 방향 |
| --- | --- | --- |
| 청혼 | `/PROPOSE 상대` (광장에서 포프 클릭 → 청혼하기) | 클라이언트 → 서버 |
| 청혼 대사 | `/PROPOSE_SAY 신청자 상대 대사` | 서버 → 광장 (신청자 포프 말풍선) |
| 청혼 받음 | `/PROPOSE_ASK 신청자` | 서버 → 상대 (2초 뒤 받아들일지 묻는 창) |
| 받아들이기 / 거절 | `/PROPOSE_ACCEPT 신청자` · `/PROPOSE_REJECT 신청자` | 상대 → 서버 |
| 대답 대사 | `/PROPOSE_ANSWER 대답한사람 신청자 YES\|NO 대사` | 서버 → 광장 (대답한 포프 말풍선) |
| 실패 | `/PROPOSE_FAIL 이유` | 서버 → 본인 |
| 새 알 | `/EGG 상대 돌연변이수 유전자` (바로 뒤에 `/POP`, `/DEX`, `/HOME_OK`) | 서버 → 둘 다 (대답 2초 뒤, 각자 다른 알) |
| 도감 | `/DEX 유전자\|짝 유전자\|짝 ...` | 서버 → 본인 (로그인, 청혼 성공 때) |

- 조건: 둘 다 광장에 있고, 둘 다 다 자란 포프
- 청혼에 성공하면 2초 뒤(대답 말풍선을 볼 시간) 지금 포프는 도감으로 가고(다시 키울 수 없음, 보기만) 새 알을 품고 집으로 돌아간다. 알 상태로는 광장에 있을 수 없다
- NPC 에게 청혼하면 2초 뒤 NPC 가 대답. 20% 확률로 거절, 받아주면 신청자만 새 알
- 청혼 대사 10개, 대답 대사(받아줌 3개, 거절 3개)는 `BreedService.java` 맨 위 배열에서 고칠 수 있음
- 유전 확률 (`Gene.breed`): 파츠마다 A 45% / B 45% / 돌연변이 10%. 돌연변이는 처음 생성 확률(몸통·눈 100%, 입 40%, 그 외 10%)로 다시 뽑음. 색 테마도 A / B / 새 색
- 저장: `data/닉네임.txt` 에 `dex.count`, `dex.0.gene`, `dex.0.partner` ... 로 같이 저장
- 다 자라면 집 화면 아래 돌보기 칸은 사라진다 (더 키울 게 없으므로)

### 서버 찾기 (UDP)

| 기능 | 형식 | 방향 |
| --- | --- | --- |
| 서버 있어요? | `KIMONGPO_FIND` (UDP, 255.255.255.255:9998 브로드캐스트 + 127.0.0.1:9998) | 클라이언트 → 같은 네트워크 모두 |
| 여기 있어요 | `KIMONGPO_HERE 게임포트` (UDP, 물어본 클라이언트 주소로) | 서버 → 물어본 클라이언트 |

- 게임 메시지는 TCP(9999), 서버 찾기만 UDP(9998). 답장은 1.5초 동안 모은다.
- 학교·공공 와이파이는 브로드캐스트를 막는 경우가 있어서, 그때는 IP 를 직접 입력한다.

### 유전자 문자열

```
body=slime_body;eye=anime_eye;mouth=kitty_mouth;hair=-;hat=-;cloth=-;tail=-;acc=glasses_acc;color=FFB3C1,B3DCFF,FFF0B3,D2B3FF
```

- `-` = 그 파츠 없음, 장신구는 `+`로 여러 개 (`acc=glasses_acc+touch_acc`)
- `color` = 테마 색 4개. 파츠마다 이 중 두 색을 기본색/포인트색으로 씀
- 처음 생성 확률: 몸통·눈 100%, 입 40%, 그 외(머리·모자·옷·꼬리·장신구) 10%
