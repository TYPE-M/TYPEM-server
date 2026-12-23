package com.typem.server.domain.test.entity;

import com.typem.server.domain.major.entity.Major;
import com.typem.server.domain.major.entity.Track;
import com.typem.server.global.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** 검사에서 낸 문항과 그 답. 문항마다 답은 하나다. */
@Getter
@Entity
@Table(
        name = "test_questions",
        uniqueConstraints = {
            @UniqueConstraint(columnNames = {"test_id", "question_number"}),
            @UniqueConstraint(columnNames = {"test_id", "question_id"})
        })
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class TestQuestion extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "test_id", nullable = false, updatable = false)
    private AptitudeTest test;

    /** 검사 안에서 낸 순서. 1부터 시작한다. */
    @Column(nullable = false, updatable = false)
    private int questionNumber;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, updatable = false, length = 20)
    private QuestionSource source;

    /** 기본 문항. AI가 만든 문항이면 null이다. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "question_id", updatable = false)
    private Question question;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, updatable = false, length = 20)
    private Track track;

    /** 성향 문항이면 null이다. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "major_id", updatable = false)
    private Major major;

    /** 낸 당시의 문장. 기본 문항을 나중에 고쳐도 바뀌지 않는다. */
    @Column(nullable = false, updatable = false)
    private String text;

    /** 1~5. 아직 답하지 않았으면 null이다. */
    private Integer answer;

    private TestQuestion(AptitudeTest test, int questionNumber, Question question) {
        this.test = test;
        this.questionNumber = questionNumber;
        this.source = QuestionSource.BANK;
        this.question = question;
        this.track = question.getTrack();
        this.major = question.getMajor();
        this.text = question.getText();
    }

    public static TestQuestion fromBank(AptitudeTest test, int questionNumber, Question question) {
        return new TestQuestion(test, questionNumber, question);
    }

    /** AI가 만든 문항. */
    public static TestQuestion fromAi(
            AptitudeTest test, int questionNumber, Major major, String text) {
        TestQuestion question = new TestQuestion();
        question.test = test;
        question.questionNumber = questionNumber;
        question.source = QuestionSource.AI;
        question.track = major.getTrack();
        question.major = major;
        question.text = text;
        return question;
    }

    /** 답만 바꾼 사본. 저장하지 않고 다음 상태를 미리 계산할 때만 쓴다. */
    public TestQuestion copyWithAnswer(int answer) {
        TestQuestion copy = new TestQuestion();
        copy.id = id;
        copy.test = test;
        copy.questionNumber = questionNumber;
        copy.source = source;
        copy.question = question;
        copy.track = track;
        copy.major = major;
        copy.text = text;
        copy.answer = answer;
        return copy;
    }

    public void answer(int answer) {
        this.answer = answer;
    }

    public boolean isAnswered() {
        return answer != null;
    }

    public boolean isTypeQuestion() {
        return major == null;
    }
}
