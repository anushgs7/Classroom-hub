package edu.classroom.model;

public enum WorkType {
    ASSIGNMENT("Assignment", "assignments"),
    HOMEWORK("Homework", "homeworks");

    private final String label;
    private final String path;

    WorkType(String label, String path) { this.label = label; this.path = path; }

    public String getLabel() { return label; }
    public String getPath() { return path; }

    public static WorkType fromPath(String path) {
        for (WorkType t : values()) if (t.path.equals(path)) return t;
        throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.NOT_FOUND);
    }
}
