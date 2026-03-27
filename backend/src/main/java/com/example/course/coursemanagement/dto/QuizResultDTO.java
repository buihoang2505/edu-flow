package com.example.course.coursemanagement.dto;

import com.example.course.coursemanagement.entity.AttemptAnswer;
import com.example.course.coursemanagement.entity.QuizAttempt;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

// Trả về sau khi chấm điểm — CÓ đáp án đúng + giải thích
@Data
public class QuizResultDTO {
    private Long          attemptId;
    private Double        score;         // 0–100
    private Integer       correctCount;
    private Integer       totalQuestions;
    private Boolean       passed;
    private Integer       timeSpentSeconds;
    private LocalDateTime completedAt;
    private List<AnswerResultDTO> answers;

    @Data
    public static class AnswerResultDTO {
        private Long    questionId;
        private String  questionContent;
        private String  explanation;
        private Long    selectedChoiceId;   // học sinh chọn
        private Long    correctChoiceId;    // đáp án đúng
        private Boolean isCorrect;
    }

    /**
     * Dùng khi đã có choicesMap trong memory (submitQuiz) — KHÔNG trigger lazy load.
     * choicesMap: questionId → List<Choice> (đã fetch sẵn trước đó)
     */
    public static QuizResultDTO from(QuizAttempt attempt,
                                     java.util.Map<Long, java.util.List<com.example.course.coursemanagement.entity.Choice>> choicesMap) {
        QuizResultDTO dto = new QuizResultDTO();
        dto.setAttemptId(attempt.getId());
        dto.setScore(attempt.getScore());
        dto.setCorrectCount(attempt.getCorrectCount());
        dto.setTotalQuestions(attempt.getTotalQuestions());
        dto.setPassed(attempt.getPassed());
        dto.setTimeSpentSeconds(attempt.getTimeSpentSeconds());
        dto.setCompletedAt(attempt.getCompletedAt());

        dto.setAnswers(attempt.getAnswers().stream().map(aa -> {
            AnswerResultDTO a = new AnswerResultDTO();
            a.setQuestionId(aa.getQuestion().getId());
            a.setQuestionContent(aa.getQuestion().getContent());
            a.setExplanation(aa.getQuestion().getExplanation());
            a.setSelectedChoiceId(aa.getChoice() != null ? aa.getChoice().getId() : null);
            a.setIsCorrect(aa.getIsCorrect());

            // Lấy correctChoiceId từ map đã có sẵn — KHÔNG lazy load
            java.util.List<com.example.course.coursemanagement.entity.Choice> choices =
                    choicesMap.getOrDefault(aa.getQuestion().getId(), java.util.Collections.emptyList());
            choices.stream()
                    .filter(c -> Boolean.TRUE.equals(c.getIsCorrect()))
                    .findFirst()
                    .ifPresent(c -> a.setCorrectChoiceId(c.getId()));

            return a;
        }).collect(Collectors.toList()));

        return dto;
    }

    /**
     * Dùng khi đọc kết quả cũ từ DB (getAttemptResult) — fetch choices theo từng question.
     * Chỉ dùng khi không có choicesMap sẵn.
     */
    public static QuizResultDTO from(QuizAttempt attempt) {
        QuizResultDTO dto = new QuizResultDTO();
        dto.setAttemptId(attempt.getId());
        dto.setScore(attempt.getScore());
        dto.setCorrectCount(attempt.getCorrectCount());
        dto.setTotalQuestions(attempt.getTotalQuestions());
        dto.setPassed(attempt.getPassed());
        dto.setTimeSpentSeconds(attempt.getTimeSpentSeconds());
        dto.setCompletedAt(attempt.getCompletedAt());

        dto.setAnswers(attempt.getAnswers().stream().map(aa -> {
            AnswerResultDTO a = new AnswerResultDTO();
            a.setQuestionId(aa.getQuestion().getId());
            a.setQuestionContent(aa.getQuestion().getContent());
            a.setExplanation(aa.getQuestion().getExplanation());
            a.setSelectedChoiceId(aa.getChoice() != null ? aa.getChoice().getId() : null);
            a.setIsCorrect(aa.getIsCorrect());

            // getAttemptResult đã fetch eager qua findByIdWithAnswers — choices đã load sẵn
            aa.getQuestion().getChoices().stream()
                    .filter(c -> Boolean.TRUE.equals(c.getIsCorrect()))
                    .findFirst()
                    .ifPresent(c -> a.setCorrectChoiceId(c.getId()));

            return a;
        }).collect(Collectors.toList()));

        return dto;
    }
}