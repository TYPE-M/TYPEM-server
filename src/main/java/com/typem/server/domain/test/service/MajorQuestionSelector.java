package com.typem.server.domain.test.service;

import com.typem.server.domain.test.entity.AptitudeTest;
import com.typem.server.domain.test.entity.TestQuestion;

/** 세부 검사의 다음 문항을 고른다. 나중에 AI가 만든 문항으로 바꿀 수 있게 분리했다. */
public interface MajorQuestionSelector {

    /** 다음에 낼 문항을 만든다. 저장은 호출한 쪽에서 한다. */
    TestQuestion selectNext(AptitudeTest test, TestQuestions asked);
}
