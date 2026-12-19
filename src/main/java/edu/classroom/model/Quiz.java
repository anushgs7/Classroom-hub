package edu.classroom.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
public class Quiz {
    public enum Status {
        UPCOMING, OPEN, CLOSED
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false)
    private String title;
    @Column(length = 2000)
    private String description;
    @Column(nullable = false)
    private LocalDateTime startTime;
    @Column(nullable = false)
    private LocalDateTime endTime;
    @ManyToOne(optional = false)
    private User createdBy;
    @OneToMany(mappedBy = "quiz", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    private List<Question> questions = new ArrayList<>();

    protected Quiz() {
    }

    public Quiz(String title, String description, LocalDateTime startTime, LocalDateTime endTime, User createdBy) {
        this.title = title;
        this.description = description;
        this.startTime = startTime;
        this.endTime = endTime;
        this.createdBy = createdBy;
    }

    public void addQuestion(Question q) {
        q.setQuiz(this);
        questions.add(q);
    }

    public Status statusAt(LocalDateTime now) {
        if (now.isBefore(startTime))
            return Status.UPCOMING;
        if (now.isBefore(endTime))
            return Status.OPEN;
        return Status.CLOSED;
    }

    public Status getStatus() {
        return statusAt(LocalDateTime.now());
    }

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public LocalDateTime getStartTime() {
        return startTime;
    }

    public LocalDateTime getEndTime() {
        return endTime;
    }

    public User getCreatedBy() {
        return createdBy;
    }

    public List<Question> getQuestions() {
        return questions;
    }
}
