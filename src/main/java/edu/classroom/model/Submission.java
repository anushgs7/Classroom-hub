package edu.classroom.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"work_id", "student_id"}))
public class Submission {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false)
    private Work work;
    @ManyToOne(optional = false)
    private User student;
    @Column(length = 4000)
    private String note;
    private String fileStoredName;
    private String fileOriginalName;
    private LocalDateTime submittedAt;
    /** Mark out of 100, set by the lecturer (null = not graded yet). */
    private Integer marks;
    @Column(length = 2000)
    private String feedback;

    protected Submission() {}
    public Submission(Work work, User student) { this.work = work; this.student = student; }

    public void update(String note, String storedName, String originalName) {
        this.note = note;
        if (storedName != null) { this.fileStoredName = storedName; this.fileOriginalName = originalName; }
        this.submittedAt = LocalDateTime.now();
        this.marks = null; this.feedback = null; // a resubmission needs fresh grading
    }
    public void grade(Integer marks, String feedback) { this.marks = marks; this.feedback = feedback; }
    public boolean isHasFile() { return fileStoredName != null; }

    public Long getId() { return id; }
    public Work getWork() { return work; }
    public User getStudent() { return student; }
    public String getNote() { return note; }
    public String getFileStoredName() { return fileStoredName; }
    public String getFileOriginalName() { return fileOriginalName; }
    public LocalDateTime getSubmittedAt() { return submittedAt; }
    public Integer getMarks() { return marks; }
    public String getFeedback() { return feedback; }
}
