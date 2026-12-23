-- 모바일 앱 개발의 선배 조언은 아직 없어 NULL이다. 준비되면 별도 마이그레이션으로 넣는다.
INSERT INTO majors (id, name, track, description, sort_order, created_at, updated_at)
VALUES
    ('frontend', '프론트엔드', 'GENERAL', '사용자가 직접 만나는 웹 화면과 상호작용을 만듭니다.', 1, NOW(6), NOW(6)),
    ('backend', '백엔드', 'GENERAL', '서비스의 데이터와 업무 규칙을 설계하고 구현합니다.', 2, NOW(6), NOW(6)),
    ('devops', 'DevOps', 'GENERAL', '서비스 배포와 운영을 자동화하고 안정성을 높입니다.', 3, NOW(6), NOW(6)),
    ('ios', 'iOS', 'GENERAL', 'Apple 플랫폼 위에서 가장 자연스러운 흐름을 만듭니다.', 4, NOW(6), NOW(6)),
    ('uiux', 'UI/UX', 'GENERAL', '사용자의 문제를 이해하고 읽기 쉬운 화면과 흐름을 설계합니다.', 5, NOW(6), NOW(6)),
    ('game', '게임 개발', 'GENERAL', '사람들이 즐기는 게임을 만들어냅니다.', 6, NOW(6), NOW(6)),
    ('flutter', '플러터', 'GENERAL', '멀티 플랫폼 앱 개발의 효율성 전문가입니다.', 7, NOW(6), NOW(6)),
    ('ai', 'AI', 'GENERAL', '데이터에서 패턴을 찾고 예측이나 분류를 실험합니다.', 8, NOW(6), NOW(6)),
    ('iot', 'IoT', 'GENERAL', '사물을 인터넷에 연결하여 제어하는 기술입니다.', 9, NOW(6), NOW(6)),
    ('security', '사이버 보안', 'SKILL', '시스템의 취약점을 이해하고 위협을 분석·방어합니다.', 10, NOW(6), NOW(6)),
    ('mobile-app', '모바일 앱 개발', 'SKILL', '제한된 시간 안에 요구사항을 작동하는 앱으로 구현합니다.', 11, NOW(6), NOW(6)),
    ('robotics', '모바일 로보틱스', 'SKILL', '센서와 제어 코드를 연결해 로봇의 동작을 설계합니다.', 12, NOW(6), NOW(6)),
    ('network', 'IT 네트워크 시스템', 'SKILL', '장비와 통신 경로를 구성하고 연결 문제를 해결합니다.', 13, NOW(6), NOW(6)),
    ('cloud', '클라우드 컴퓨팅', 'SKILL', '클라우드 자원을 구성하고 서비스 운영을 자동화합니다.', 14, NOW(6), NOW(6));

INSERT INTO major_core_skills (major_id, sort_order, name)
VALUES
    ('frontend', 0, 'HTML'),
    ('frontend', 1, 'CSS'),
    ('frontend', 2, 'JS'),
    ('frontend', 3, 'React'),
    ('backend', 0, 'Java'),
    ('backend', 1, 'Spring Boot'),
    ('backend', 2, 'MySQL'),
    ('devops', 0, 'Linux'),
    ('devops', 1, 'Docker'),
    ('devops', 2, 'AWS'),
    ('ios', 0, 'Swift'),
    ('ios', 1, 'CoreAnimation'),
    ('ios', 2, 'Apple HIG'),
    ('uiux', 0, 'Figma'),
    ('uiux', 1, 'Design System'),
    ('game', 0, 'Unity'),
    ('game', 1, 'C#'),
    ('flutter', 0, 'Dart'),
    ('flutter', 1, 'Flutter'),
    ('ai', 0, 'Python'),
    ('ai', 1, 'PyTorch'),
    ('iot', 0, 'Embedded C'),
    ('iot', 1, 'Arduino'),
    ('security', 0, 'Network'),
    ('security', 1, 'Linux'),
    ('security', 2, 'Forensics'),
    ('mobile-app', 0, 'Android'),
    ('mobile-app', 1, 'Kotlin'),
    ('robotics', 0, 'Control Eng'),
    ('robotics', 1, 'ROS'),
    ('robotics', 2, 'C++'),
    ('network', 0, 'Network'),
    ('network', 1, 'Cisco'),
    ('network', 2, 'TCP/IP'),
    ('cloud', 0, 'Network'),
    ('cloud', 1, 'Linux'),
    ('cloud', 2, 'AWS'),
    ('cloud', 3, 'Container');

UPDATE majors
SET senior_advice = CONCAT_WS('\n',
    '프론트엔드 전공은 이론만 공부하기 보다는 직접 만들어보고 경험해 보아야 빨리 성장하게 됩니다.',
    '굳이 팀 프로젝트가 아니더라도 개인 프로젝트를 많이 진행하면서 실력을 쌓아보세요.')
WHERE id = 'frontend';

UPDATE majors
SET senior_advice = CONCAT_WS('\n',
    '백엔드(Back-end)는 사용자가 직접 보지 못하는 서버 측 영역으로,',
    '클라이언트의 요청을 받아 처리하고 데이터를 저장·관리·응답하는 모든 것을 담당합니다.')
WHERE id = 'backend';

UPDATE majors
SET senior_advice = CONCAT_WS('\n',
    '로그가 답이다. 서버, 클라이언트 어디서 오류가 나도 로그를 보면 해결할 수 있습니다.',
    '네트워크, 컨테이너, 클라우드부터 자동화까지 폭넓은 지식이 필요하지만, 검은 화면 가득한 영어들이 손에 익으면 어디서든 살아남습니다.')
WHERE id = 'devops';

UPDATE majors
SET senior_advice = CONCAT_WS('\n',
    'iOS 개발은 처음부터 쉬운 분야는 아닙니다. Swift, UIKit, SwiftUI 등 Apple만의 개발 방식과 생태계를 이해해야 하며 작은 디테일까지 완성도로 이어지는 분야입니다.',
    '하지만 그만큼 iPhone, MacBook, Apple Watch까지 하나의 흐름처럼 연결되는 Apple만의 고급스러운 경험을 직접 구현할 수 있습니다.',
    '흔한 길은 아니지만, 완성도 하나만으로도 존재감을 증명할 수 있는 분야입니다.')
WHERE id = 'ios';

UPDATE majors
SET senior_advice = CONCAT_WS('\n',
    'UI/UX 디자인은 단순히 예쁜 화면을 만드는 게 아니라, 사용자가 불편함 없이 원하는 목표에 도달하도록 돕는 설계하는 과정입니다.',
    '툴(Figma) 사용 능력도 중요하지만 "왜 이렇게 만들었는가"를 설명할 수 있는 사고력이 훨씬 중요합니다.',
    '또한 저는 실제 프로젝트 경험이 곧 실력이라고 생각하므로 작은 프로젝트라도 경험을 많이 쌓으면 좋겠습니다.')
WHERE id = 'uiux';

UPDATE majors
SET senior_advice = CONCAT_WS('\n',
    '개발 능력 뿐만 아니라 감과 창의력도 매우 중요합니다.',
    '클라이언트, 서버, 모델링, 사운드 등 다양한 세부 전공이 있습니다.',
    '실력과 운이 따라준다면 제일 높은 고점을 가지는 전공입니다.',
    '주의) 게임과 게임 개발에는 많은 차이가 있습니다')
WHERE id = 'game';

UPDATE majors
SET senior_advice = CONCAT_WS('\n',
    'Flutter는 코드를 작성하면 만들어지는 UI를 바로 확인하며 개발할 수 있는 크로스 플랫폼 기술입니다.',
    '하나의 코드로 안드로이드와 iOS 앱을 모두 개발할 수 있는 만큼, 단순히 화면 구현만 하기보다 구조와 원리를 함께 이해하며 공부하는 것이 중요합니다.',
    '처음에는 어려울 수 있지만 직접 프로젝트를 개발하고 협업하는 경험이 쌓일수록 빠르게 성장할 수 있는 분야라고 생각합니다.')
WHERE id = 'flutter';

UPDATE majors
SET senior_advice = '처음에 이론이 많아서 어렵고, 힘들 수 있습니다. 그래도 가장 미래지향적인 전공이고, 앞으로 활용 범위가 계속 넓어질 분야입니다.'
WHERE id = 'ai';

UPDATE majors
SET senior_advice = CONCAT_WS('\n',
    'IOT는 임베디드와 달리 통신 기술도 함께 사용하는 전공입니다.',
    '여러 가지 하드웨어 센서를 다루고 DB 연결 같은 다양한 지식도 필요합니다.',
    '배워야 할 것이 많은 전공이지만, 하드웨어를 직접 다루기 때문에 AI로 완전히 대체되기 어려운 분야라고 생각합니다.')
WHERE id = 'iot';

UPDATE majors
SET senior_advice = CONCAT_WS('\n',
    '기초를 탄탄히 해야 나중에 후배들에게 따라잡히지 않습니다.',
    'CS, CPU, 메모리, 프로그래밍 언어 등 여러가지 방면의 지식을 가지세요.',
    '기초장벽이 높은 전공이라 초반이 힘들테지만 고점이 높으니 버텨내세요.')
WHERE id = 'security';

UPDATE majors
SET senior_advice = CONCAT_WS('\n',
    '하드웨어라는 또 다른 지식을 요구하는 만큼 시간을 많이 투자해야 합니다.',
    '또한 주어진 과제에 맞춰 알고리즘과 로봇을 설계하는 유연한 사고가 필요합니다.')
WHERE id = 'robotics';

UPDATE majors
SET senior_advice = CONCAT_WS('\n',
    '다양한 운영체제 환경에서 네트워크를 구성하거나, 가상의 라우터, 스위치를 통해 네트워크를 구성하는 직종입니다.',
    '익혀야할 이론이 많은 만큼 처음에 기초지식을 잘 쌓아두어야 합니다.',
    '처음에 다가오기 힘든 전공이긴 하지만, 자신이 잘 할 수 있다는 의지만 있으면 좋은 전공이 될 것입니다.')
WHERE id = 'network';

UPDATE majors
SET senior_advice = CONCAT_WS('\n',
    '직접 컴퓨터를 다 준비하지 않아도 필요한 만큼 빌려 쓸 수 있습니다.',
    '웹사이트, 게임, AI 서비스까지 대부분 클라우드 위에서 동작합니다.')
WHERE id = 'cloud';
