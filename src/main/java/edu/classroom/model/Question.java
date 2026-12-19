package edu.classroom.model;

import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;

@Entity
public class Question {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false)
    private Quiz quiz;
    @Column(nullable = false, length = 1000)
    private String text;
    /** Always exactly four options. */
    @ElementCollection(fetch = FetchType.EAGER)
    @OrderColumn
    @Column(length = 500)
    private List<String> options = new ArrayList<>();
    /** Index (0-3) of the correct option. */
    private int correctIndex;

    protected Question() {
    }

    public Question(String text, List<String> options, int correctIndex) {
        this.text = text;
        this.options = new ArrayList<>(options);
        this.correctIndex = correctIndex;
    }

    public Long getId() {
        return id;
    }

    public Quiz getQuiz() {
        return quiz;
    }

    void setQuiz(Quiz quiz) {
        this.quiz = quiz;
    }

    public String getText() {
        return text;
    }

    public List<String> getOptions() {
        return options;
    }

    public int getCorrectIndex() {
        return correctIndex;
    }
}
