-- 협업 문항은 일반 전공 점수로만 들어가, 협업을 싫어하면 기능반으로 기울었다. 협업을 묻지 않는 문항으로 바꾼다.
-- 관리자가 이미 고친 문항은 덮어쓰지 않도록 처음 문장 그대로인 것만 바꾼다.

UPDATE questions
SET text = '나는 관심 있는 것이 자주 바뀌는 편이다.', updated_at = NOW(6)
WHERE id = 'type-general-1'
  AND text = '나는 여러 친구와 역할을 나눠 하나를 함께 만드는 것이 좋다.';

UPDATE questions
SET text = '나는 정해진 주제보다 내가 고른 주제로 과제를 하는 것이 좋다.', updated_at = NOW(6)
WHERE id = 'type-general-2'
  AND text = '나는 무엇을 만들지 처음부터 직접 정하는 것이 좋다.';

UPDATE questions
SET text = '나는 동아리를 고르기 전에 여러 곳을 체험해 보고 싶다.', updated_at = NOW(6)
WHERE id = 'type-general-3'
  AND text = '나는 여러 분야를 두루 경험해 보고 싶다.';

UPDATE questions
SET text = '나는 생활하다 불편한 점이 있으면 고칠 방법을 떠올리는 편이다.', updated_at = NOW(6)
WHERE id = 'type-general-4'
  AND text = '나는 내가 만든 것을 써 본 사람의 이야기를 듣는 것이 좋다.';

UPDATE questions
SET text = '나는 만들기를 하다가 더 재미있는 생각이 나면 바로 바꿔 보고 싶다.', updated_at = NOW(6)
WHERE id = 'type-general-5'
  AND text = '나는 만들다가 더 좋은 생각이 떠오르면 계획을 바꾸는 것이 즐겁다.';

UPDATE questions
SET text = '나는 설명서 없이 내 마음대로 만드는 것이 재미있다.', updated_at = NOW(6)
WHERE id = 'type-general-6'
  AND text = '나는 친구들과 의견을 나누며 생각을 맞춰 가는 것이 좋다.';

UPDATE questions
SET text = '나는 대회에 나가 내 실력을 겨뤄 보고 싶다.', updated_at = NOW(6)
WHERE id = 'type-skill-1'
  AND text = '나는 대회에 나가 다른 사람과 실력을 겨뤄 보고 싶다.';

UPDATE questions
SET text = '나는 게임이나 운동에서 안 되는 기술을 될 때까지 연습하는 편이다.', updated_at = NOW(6)
WHERE id = 'type-skill-2'
  AND text = '나는 같은 연습을 반복하며 점점 빠르고 정확해지는 것이 좋다.';

UPDATE questions
SET text = '나는 좋아하는 것이 생기면 몇 달이고 그것만 파고드는 편이다.', updated_at = NOW(6)
WHERE id = 'type-skill-3'
  AND text = '나는 한 가지를 정하면 오랫동안 깊이 파고드는 편이다.';

UPDATE questions
SET text = '나는 시간을 재면서 문제를 풀면 집중이 더 잘된다.', updated_at = NOW(6)
WHERE id = 'type-skill-4'
  AND text = '나는 시간제한이 있으면 집중이 더 잘된다.';

UPDATE questions
SET text = '나는 목표가 있으면 방학에도 매일 연습할 수 있다.', updated_at = NOW(6)
WHERE id = 'type-skill-5'
  AND text = '나는 목표가 있으면 방과 후나 방학에도 꾸준히 연습할 수 있다.';

UPDATE questions
SET text = '나는 견본과 똑같이 만들어 내면 뿌듯하다.', updated_at = NOW(6)
WHERE id = 'type-skill-6'
  AND text = '나는 정해진 기준에 맞춰 빈틈없이 완성하는 것이 좋다.';
