package edu.classroom.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/** An assignment or a homework (same shape, different {@link WorkType}). */
@Entity
public class Work {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Enumerated(EnumType.STRING) @Column(nullable = false)
    private WorkType type;
    @Column(nullable = false)
    private String title;
    @Column(length = 4000)
    private String description;
    @Column(nullable = false)
    private LocalDateTime dueAt;
    private String pdfStoredName;
    private String pdfOriginalName;
    @ManyToOne(optional = false)
    private User createdBy;
    private LocalDateTime createdAt = LocalDateTime.now();

    protected Work() {}
    public Work(WorkType type, String title, String description, LocalDateTime dueAt, User createdBy) {
        this.type = type; this.title = title; this.description = description;
        this.dueAt = dueAt; this.createdBy = createdBy;
    }

    public void attachPdf(String storedName, String originalName) {
        this.pdfStoredName = storedName; this.pdfOriginalName = originalName;
    }
    public boolean isOpen() { return LocalDateTime.now().isBefore(dueAt); }
    public boolean isHasPdf() { return pdfStoredName != null; }

    public Long getId() { return id; }
    public WorkType getType() { return type; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public LocalDateTime getDueAt() { return dueAt; }
    public String getPdfStoredName() { return pdfStoredName; }
    public String getPdfOriginalName() { return pdfOriginalName; }
    public User getCreatedBy() { return createdBy; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
