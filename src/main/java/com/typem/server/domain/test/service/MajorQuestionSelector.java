package com.typem.server.domain.test.service;

import com.typem.server.domain.test.entity.AptitudeTest;
import com.typem.server.domain.test.entity.TestQuestion;

/** 세부 검사에서 다음에 물어볼 전공과 기본 문항을 고른다. AI 문항도 여기서 고른 전공으로 만든다. */
public interface MajorQuestionSelector {

    /** 다음에 낼 문항을 만든다. 저장은 호출한 쪽에서 한다. */
    TestQuestion selectNext(AptitudeTest test, TestQuestions asked);
}
