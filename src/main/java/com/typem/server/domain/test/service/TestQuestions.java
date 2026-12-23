package com.typem.server.domain.test.service;

import com.typem.server.domain.test.entity.TestQuestion;
import com.typem.server.domain.test.service.ScoreCalculator.MajorAnswer;
import com.typem.server.domain.test.service.ScoreCalculator.TypeAnswer;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/** 한 검사에서 낸 문항 전체. 낸 순서대로 들어 있다. */
public record TestQuestions(List<TestQuestion> all) {

    public Optional<TestQuestion> find(Long id) {
        return all.stream().filter(question -> question.getId().equals(id)).findFirst();
    }

    /** 냈지만 아직 답하지 않은 문항. */
    public Optional<TestQuestion> pending() {
        return all.stream().filter(question -> !question.isAnswered()).findFirst();
    }

    public int nextNumber() {
        return all.size() + 1;
    }

    /** 이미 낸 기본 문항인지 확인한다. */
    public boolean containsBank(String questionId) {
        return all.stream()
                .anyMatch(asked ->
                        asked.getQuestion() != null
                                && asked.getQuestion().getId().equals(questionId));
    }

    public List<TypeAnswer> typeAnswers() {
        return answered()
                .filter(TestQuestion::isTypeQuestion)
                .map(question -> new TypeAnswer(question.getTrack(), question.getAnswer()))
                .toList();
    }

    public List<MajorAnswer> majorAnswers() {
        return answeredMajorQuestions().stream()
                .map(question ->
                        new MajorAnswer(
                                question.getMajor().getId(),
                                question.getMajor().getSortOrder(),
                                question.getAnswer()))
                .toList();
    }

    public List<TestQuestion> answeredMajorQuestions() {
        return answered().filter(question -> !question.isTypeQuestion()).toList();
    }

    private Stream<TestQuestion> answered() {
        return all.stream().filter(TestQuestion::isAnswered);
    }
}
