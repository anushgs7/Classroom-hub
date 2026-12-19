package edu.classroom.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(uniqueConstraints = @UniqueConstraint(columnNames = { "quiz_id", "student_id" }))
public class QuizAttempt {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false)
    private Quiz quiz;
    @ManyToOne(optional = false)
    private User student;
    private int score;
    private int total;
    private LocalDateTime submittedAt;
    /**
     * Chosen option index per question (same order as quiz questions), -1 =
     * unanswered.
     */
    @ElementCollection(fetch = FetchType.EAGER)
    @OrderColumn
    private List<Integer> answers = new ArrayList<>();

    protected QuizAttempt() {
    }

    public QuizAttempt(Quiz quiz, User student, int score, int total, List<Integer> answers) {
        this.quiz = quiz;
        this.student = student;
        this.score = score;
        this.total = total;
        this.answers = new ArrayList<>(answers);
        this.submittedAt = LocalDateTime.now();
    }

    public int getPercent() {
        return total == 0 ? 0 : Math.round(score * 100f / total);
    }

    public Long getId() {
        return id;
    }

    public Quiz getQuiz() {
        return quiz;
    }

    public User getStudent() {
        return student;
    }

    public int getScore() {
        return score;
    }

    public int getTotal() {
        return total;
    }

    public LocalDateTime getSubmittedAt() {
        return submittedAt;
    }

    public List<Integer> getAnswers() {
        return answers;
    }
}
