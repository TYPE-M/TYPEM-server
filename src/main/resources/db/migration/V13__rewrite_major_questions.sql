-- 신입생이 바로 떠올릴 수 있는 일상 장면으로 바꾼다.
-- 관리자가 이미 고친 문항은 덮어쓰지 않도록 처음 문장 그대로인 것만 바꾼다.

UPDATE questions
SET text = '나는 사이트에서 버튼이 움직이는 것을 보면 어떻게 만들었는지 궁금하다.', updated_at = NOW(6)
WHERE id = 'frontend-1'
  AND text = '나는 버튼을 눌렀을 때 화면이 반응하는 것을 보면 어떻게 만들었는지 궁금하다.';

UPDATE questions
SET text = '나는 자주 가는 사이트의 첫 화면을 내 마음대로 바꿔 보고 싶다.', updated_at = NOW(6)
WHERE id = 'frontend-2'
  AND text = '나는 인터넷 사이트를 보며 나라면 어떻게 만들지 상상하는 것이 좋다.';

UPDATE questions
SET text = '나는 색이나 글자를 바꾸면 화면이 바로 달라지는 것이 재미있다.', updated_at = NOW(6)
WHERE id = 'frontend-3'
  AND text = '나는 만든 결과가 눈앞에 바로 보이는 작업이 좋다.';

UPDATE questions
SET text = '나는 게임을 껐다 켜도 내 기록이 남아 있는 이유가 궁금하다.', updated_at = NOW(6)
WHERE id = 'backend-1'
  AND text = '나는 눈에 보이지 않는 곳에서 일이 어떻게 처리되는지 알아보는 것이 좋다.';

UPDATE questions
SET text = '나는 사진이나 파일을 찾기 쉽게 폴더별로 나눠 두는 편이다.', updated_at = NOW(6)
WHERE id = 'backend-2'
  AND text = '나는 많은 정보를 찾기 쉽게 분류하고 정리하는 것이 좋다.';

UPDATE questions
SET text = '나는 주문이 한꺼번에 몰려도 순서가 꼬이지 않는 방법이 궁금하다.', updated_at = NOW(6)
WHERE id = 'backend-3'
  AND text = '나는 일이 어긋나지 않도록 순서와 규칙을 꼼꼼히 정하는 것이 좋다.';

UPDATE questions
SET text = '나는 매일 반복하는 일을 저절로 되게 만들어 보고 싶다.', updated_at = NOW(6)
WHERE id = 'devops-1'
  AND text = '나는 매번 손으로 하던 일을 저절로 되게 바꾸는 것이 좋다.';

UPDATE questions
SET text = '나는 기계가 갑자기 멈추면 언제부터 이상했는지 되짚어 보는 편이다.', updated_at = NOW(6)
WHERE id = 'devops-2'
  AND text = '나는 문제가 생기면 기록을 하나씩 살펴보며 원인을 찾는 것이 좋다.';

UPDATE questions
SET text = '나는 게임 점검 시간에 어떤 일을 하는지 궁금하다.', updated_at = NOW(6)
WHERE id = 'devops-3'
  AND text = '나는 여러 사람이 쓰는 것이 멈추지 않고 잘 돌아가게 챙기는 일이 뿌듯하다.';

UPDATE questions
SET text = '나는 앱 화면이 부드럽게 넘어가는지까지 눈여겨보는 편이다.', updated_at = NOW(6)
WHERE id = 'ios-1'
  AND text = '나는 작은 부분까지 매끄럽게 다듬어 완성도를 높이는 것이 좋다.';

UPDATE questions
SET text = '나는 휴대폰에서 보던 것이 태블릿이나 시계로 이어지는 것이 흥미롭다.', updated_at = NOW(6)
WHERE id = 'ios-2'
  AND text = '나는 휴대폰, 시계, 태블릿이 서로 자연스럽게 이어지는 것에 관심이 많다.';

UPDATE questions
SET text = '나는 아이폰에 꼭 맞는 앱을 만들어 보고 싶다.', updated_at = NOW(6)
WHERE id = 'ios-3'
  AND text = '나는 한 종류의 기기에 꼭 맞는 앱을 깊이 있게 만들어 보고 싶다.';

UPDATE questions
SET text = '나는 발표 자료를 만들 때 글자 크기와 색을 여러 번 바꿔 보는 편이다.', updated_at = NOW(6)
WHERE id = 'uiux-1'
  AND text = '나는 글자 크기, 색, 간격을 보기 좋게 맞추는 것이 좋다.';

UPDATE questions
SET text = '나는 앱에서 버튼을 찾기 어려우면 어디로 옮기면 좋을지 떠올리는 편이다.', updated_at = NOW(6)
WHERE id = 'uiux-2'
  AND text = '나는 물건이나 앱의 불편한 점을 찾아 고칠 방법을 떠올리는 것이 좋다.';

UPDATE questions
SET text = '나는 앱 화면을 종이에 먼저 그려 보는 것이 재미있다.', updated_at = NOW(6)
WHERE id = 'uiux-3'
  AND text = '나는 만들기 전에 그림으로 그려 보고 왜 그렇게 그렸는지 설명하는 것이 좋다.';

UPDATE questions
SET text = '나는 하던 놀이에 새 규칙을 넣어 보는 것이 재미있다.', updated_at = NOW(6)
WHERE id = 'game-1'
  AND text = '나는 새로운 놀이 규칙을 만들어 친구들과 해 보는 것이 좋다.';

UPDATE questions
SET text = '나는 내가 만든 캐릭터가 나오는 게임을 만들어 보고 싶다.', updated_at = NOW(6)
WHERE id = 'game-2'
  AND text = '나는 캐릭터, 이야기, 소리가 어우러진 나만의 세계를 만들어 보고 싶다.';

UPDATE questions
SET text = '나는 게임이 너무 쉬우면 어떻게 어렵게 바꿀지 생각하는 편이다.', updated_at = NOW(6)
WHERE id = 'game-3'
  AND text = '나는 사람들이 더 재미있어하도록 난이도를 여러 번 조절하는 것이 즐겁다.';

UPDATE questions
SET text = '나는 아이폰과 갤럭시에서 모두 쓸 수 있는 앱을 만들어 보고 싶다.', updated_at = NOW(6)
WHERE id = 'flutter-1'
  AND text = '나는 한 번 만든 것을 여러 종류의 기기에서 똑같이 쓸 수 있게 하는 것이 좋다.';

UPDATE questions
SET text = '나는 조금 고칠 때마다 바뀐 모습을 바로 확인하는 것이 좋다.', updated_at = NOW(6)
WHERE id = 'flutter-2'
  AND text = '나는 조금 고칠 때마다 바뀐 모습을 바로 확인하며 만드는 것이 좋다.';

UPDATE questions
SET text = '나는 준비된 조각을 블록처럼 조립해 앱을 만드는 것이 재미있을 것 같다.', updated_at = NOW(6)
WHERE id = 'flutter-3'
  AND text = '나는 준비된 조각들을 조립해 휴대폰 앱을 빠르게 만들어 보고 싶다.';

UPDATE questions
SET text = '나는 추천 영상을 보면 왜 나에게 떴는지 궁금하다.', updated_at = NOW(6)
WHERE id = 'ai-1'
  AND text = '나는 많은 자료에서 비슷한 점이나 규칙을 찾아내는 것이 좋다.';

UPDATE questions
SET text = '나는 지난 경기 기록을 보고 다음 경기 결과를 맞혀 보는 것이 재미있다.', updated_at = NOW(6)
WHERE id = 'ai-2'
  AND text = '나는 근거를 모아 앞으로 일어날 일을 예측해 보는 것이 좋다.';

UPDATE questions
SET text = '나는 컴퓨터가 강아지와 고양이 사진을 구별하도록 가르쳐 보고 싶다.', updated_at = NOW(6)
WHERE id = 'ai-3'
  AND text = '나는 컴퓨터가 사진이나 말을 이해하도록 가르쳐 보고 싶다.';

UPDATE questions
SET text = '나는 전선과 작은 전구를 이어 불이 켜지게 만드는 것이 재미있다.', updated_at = NOW(6)
WHERE id = 'iot-1'
  AND text = '나는 부품과 전선을 연결해 움직이거나 빛나는 것을 만드는 것이 좋다.';

UPDATE questions
SET text = '나는 밖에서 휴대폰으로 내 방 불을 끄는 장치를 만들어 보고 싶다.', updated_at = NOW(6)
WHERE id = 'iot-2'
  AND text = '나는 멀리서 휴대폰으로 집 안의 물건을 켜고 끄는 장치를 만들어 보고 싶다.';

UPDATE questions
SET text = '나는 사람이 지나가면 저절로 켜지는 불의 원리가 궁금하다.', updated_at = NOW(6)
WHERE id = 'iot-3'
  AND text = '나는 온도나 소리의 변화를 알아차리고 반응하는 물건에 관심이 많다.';

UPDATE questions
SET text = '나는 암호나 수수께끼를 푸는 것이 재미있다.', updated_at = NOW(6)
WHERE id = 'security-1'
  AND text = '나는 숨겨진 단서를 모아 비밀을 풀어내는 것이 좋다.';

UPDATE questions
SET text = '나는 친구가 보낸 링크도 주소가 이상하지 않은지 살펴보는 편이다.', updated_at = NOW(6)
WHERE id = 'security-2'
  AND text = '나는 규칙을 보면 허점이 없는지 살펴보는 편이다.';

UPDATE questions
SET text = '나는 남의 계정을 훔치려는 사람을 막는 일을 해 보고 싶다.', updated_at = NOW(6)
WHERE id = 'security-3'
  AND text = '나는 나쁜 의도를 가진 사람에게서 중요한 정보를 지키는 일을 해 보고 싶다.';

UPDATE questions
SET text = '나는 틀린 그림 찾기처럼 수상한 점을 찾아내는 것이 재미있다.', updated_at = NOW(6)
WHERE id = 'security-4'
  AND text = '나는 남들이 그냥 지나치는 수상한 점을 찾아내는 것이 좋다.';

UPDATE questions
SET text = '나는 정해진 시간 안에 할 일을 하나씩 끝내면 뿌듯하다.', updated_at = NOW(6)
WHERE id = 'mobile-app-1'
  AND text = '나는 필요한 기능 목록을 보고 하나씩 작동하게 만드는 것이 좋다.';

UPDATE questions
SET text = '나는 급식이나 시간표를 알려 주는 앱을 직접 만들어 보고 싶다.', updated_at = NOW(6)
WHERE id = 'mobile-app-2'
  AND text = '나는 생활에 필요한 휴대폰 앱을 직접 만들어 보고 싶다.';

UPDATE questions
SET text = '나는 앱 화면 그림을 보고 똑같이 따라 만드는 것이 재미있을 것 같다.', updated_at = NOW(6)
WHERE id = 'mobile-app-3'
  AND text = '나는 설명이나 그림을 보고 똑같이 작동하는 화면을 만들어 보고 싶다.';

UPDATE questions
SET text = '나는 앱이 휴대폰의 카메라나 지도를 어떻게 쓰는지 궁금하다.', updated_at = NOW(6)
WHERE id = 'mobile-app-4'
  AND text = '나는 휴대폰의 카메라, 지도, 알림 같은 기능을 활용해 보고 싶다.';

UPDATE questions
SET text = '나는 장난감 로봇이 내가 시킨 대로 움직이면 신난다.', updated_at = NOW(6)
WHERE id = 'robotics-1'
  AND text = '나는 기계가 내가 시킨 대로 정확히 움직이게 만드는 것이 좋다.';

UPDATE questions
SET text = '나는 바퀴가 달린 로봇을 직접 조립해 보고 싶다.', updated_at = NOW(6)
WHERE id = 'robotics-2'
  AND text = '나는 바퀴나 팔이 달린 기계를 직접 조립해 보고 싶다.';

UPDATE questions
SET text = '나는 로봇 청소기가 어떻게 벽을 피해 다니는지 궁금하다.', updated_at = NOW(6)
WHERE id = 'robotics-3'
  AND text = '나는 장애물을 피해 스스로 길을 찾는 기계를 만들어 보고 싶다.';

UPDATE questions
SET text = '나는 만든 것이 조금 어긋나면 딱 맞을 때까지 고치는 편이다.', updated_at = NOW(6)
WHERE id = 'robotics-4'
  AND text = '나는 실제로 움직여 보고 조금씩 고치며 오차를 줄이는 것이 좋다.';

UPDATE questions
SET text = '나는 멀리 있는 친구에게 메시지가 어떻게 바로 가는지 궁금하다.', updated_at = NOW(6)
WHERE id = 'network-1'
  AND text = '나는 여러 기기가 서로 연결되어 정보를 주고받는 방법이 궁금하다.';

UPDATE questions
SET text = '나는 와이파이가 안 되면 어디가 문제인지 하나씩 확인하는 편이다.', updated_at = NOW(6)
WHERE id = 'network-2'
  AND text = '나는 인터넷이 안 될 때 어디에서 끊겼는지 차근차근 찾아보는 것이 좋다.';

UPDATE questions
SET text = '나는 뒤엉킨 전선을 깔끔하게 정리하면 뿌듯하다.', updated_at = NOW(6)
WHERE id = 'network-3'
  AND text = '나는 복잡하게 얽힌 선과 장비를 깔끔하게 정리하고 연결하는 것이 좋다.';

UPDATE questions
SET text = '나는 교실 컴퓨터를 모두 인터넷에 연결하는 방법을 그려 보고 싶다.', updated_at = NOW(6)
WHERE id = 'network-4'
  AND text = '나는 건물 안의 컴퓨터를 어떻게 이을지 그림으로 그려 보고 싶다.';

UPDATE questions
SET text = '나는 가끔 쓰는 물건은 사기보다 필요할 때만 빌리는 것이 좋다.', updated_at = NOW(6)
WHERE id = 'cloud-1'
  AND text = '나는 필요한 만큼만 빌려서 알뜰하게 쓰는 방법을 찾는 것이 좋다.';

UPDATE questions
SET text = '나는 콘서트 예매처럼 사람이 몰려도 멈추지 않는 사이트를 만들어 보고 싶다.', updated_at = NOW(6)
WHERE id = 'cloud-2'
  AND text = '나는 사람이 갑자기 몰려도 느려지지 않게 준비하는 일을 해 보고 싶다.';

UPDATE questions
SET text = '나는 컴퓨터 여러 대를 한곳에서 한꺼번에 움직여 보고 싶다.', updated_at = NOW(6)
WHERE id = 'cloud-3'
  AND text = '나는 여러 대의 컴퓨터를 한곳에서 한꺼번에 관리해 보고 싶다.';

UPDATE questions
SET text = '나는 하나가 고장 날 때를 대비해 여분을 챙겨 두는 편이다.', updated_at = NOW(6)
WHERE id = 'cloud-4'
  AND text = '나는 하나가 고장 나도 다른 것이 바로 대신하도록 대비하는 것이 좋다.';
