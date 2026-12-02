package edu.classroom.service;

import edu.classroom.model.*;
import edu.classroom.repo.*;
import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Builds the progress numbers shown on the lecturer and student dashboards. */
@Service
@Transactional(readOnly = true)
public class ProgressService {

    public record QuizRow(Quiz quiz, Quiz.Status status, QuizAttempt attempt) {
        public boolean missed() { return attempt == null && status == Quiz.Status.CLOSED; }
    }

    /** state: GRADED, SUBMITTED, PENDING (still open) or MISSED (closed, nothing submitted). */
    public record WorkRow(Work work, Submission submission, String state) {}

    public record Summary(User student,
                          int quizzesTotal, int quizzesTaken, int avgQuizPercent,
                          int assignmentsTotal, int assignmentsDone,
                          int homeworksTotal, int homeworksDone,
                          Integer avgMarks, int overallPercent) {}

    public record Detail(Summary summary, List<QuizRow> quizzes, List<WorkRow> assignments, List<WorkRow> homeworks) {}

    private final UserRepository users;
    private final QuizRepository quizzes;
    private final QuizAttemptRepository attempts;
    private final WorkRepository works;
    private final SubmissionRepository submissions;

    public ProgressService(UserRepository users, QuizRepository quizzes, QuizAttemptRepository attempts,
                           WorkRepository works, SubmissionRepository submissions) {
        this.users = users; this.quizzes = quizzes; this.attempts = attempts;
        this.works = works; this.submissions = submissions;
    }

    /** One summary row per student, for the lecturer's class overview. */
    public List<Summary> classOverview() {
        List<Quiz> allQuizzes = quizzes.findAll();
        List<Work> allWorks = works.findAll();
        Map<Long, List<QuizAttempt>> attemptsByStudent = attempts.findAll().stream()
                .collect(Collectors.groupingBy(a -> a.getStudent().getId()));
        Map<Long, List<Submission>> subsByStudent = submissions.findAll().stream()
                .collect(Collectors.groupingBy(s -> s.getStudent().getId()));
        List<Summary> out = new ArrayList<>();
        for (User s : users.findByRoleOrderByFullNameAsc(Role.STUDENT)) {
            out.add(summarise(s, allQuizzes, allWorks,
                    attemptsByStudent.getOrDefault(s.getId(), List.of()),
                    subsByStudent.getOrDefault(s.getId(), List.of())));
        }
        return out;
    }

    public Detail detail(User student) {
        LocalDateTime now = LocalDateTime.now();
        List<QuizAttempt> myAttempts = attempts.findByStudent(student);
        List<Submission> mySubs = submissions.findByStudent(student);
        Map<Long, QuizAttempt> attemptByQuiz = myAttempts.stream().collect(Collectors.toMap(a -> a.getQuiz().getId(), Function.identity()));
        Map<Long, Submission> subByWork = mySubs.stream().collect(Collectors.toMap(s -> s.getWork().getId(), Function.identity()));

        List<QuizRow> quizRows = quizzes.findAllByOrderByStartTimeDesc().stream()
                .map(q -> new QuizRow(q, q.statusAt(now), attemptByQuiz.get(q.getId()))).toList();
        List<WorkRow> assignments = workRows(WorkType.ASSIGNMENT, subByWork, now);
        List<WorkRow> homeworks = workRows(WorkType.HOMEWORK, subByWork, now);
        Summary summary = summarise(student, quizzes.findAll(), works.findAll(), myAttempts, mySubs);
        return new Detail(summary, quizRows, assignments, homeworks);
    }

    private List<WorkRow> workRows(WorkType type, Map<Long, Submission> subByWork, LocalDateTime now) {
        return works.findByTypeOrderByDueAtDesc(type).stream().map(w -> {
            Submission s = subByWork.get(w.getId());
            String state = s != null ? (s.getMarks() != null ? "GRADED" : "SUBMITTED")
                    : (now.isBefore(w.getDueAt()) ? "PENDING" : "MISSED");
            return new WorkRow(w, s, state);
        }).toList();
    }

    private Summary summarise(User s, List<Quiz> allQuizzes, List<Work> allWorks,
                              List<QuizAttempt> myAttempts, List<Submission> mySubs) {
        LocalDateTime now = LocalDateTime.now();
        int quizzesTotal = (int) allQuizzes.stream().filter(q -> !now.isBefore(q.getStartTime())).count();
        int taken = myAttempts.size();
        int avgQuiz = taken == 0 ? 0 : (int) Math.round(myAttempts.stream().mapToInt(QuizAttempt::getPercent).average().orElse(0));

        int aTotal = 0, hTotal = 0;
        for (Work w : allWorks) { if (w.getType() == WorkType.ASSIGNMENT) aTotal++; else hTotal++; }
        int aDone = 0, hDone = 0;
        for (Submission sub : mySubs) { if (sub.getWork().getType() == WorkType.ASSIGNMENT) aDone++; else hDone++; }

        List<Integer> marks = mySubs.stream().map(Submission::getMarks).filter(Objects::nonNull).toList();
        Integer avgMarks = marks.isEmpty() ? null : (int) Math.round(marks.stream().mapToInt(Integer::intValue).average().orElse(0));

        int denom = quizzesTotal + aTotal + hTotal;
        int overall = denom == 0 ? 0 : Math.min(100, Math.round((taken + aDone + hDone) * 100f / denom));
        return new Summary(s, quizzesTotal, taken, avgQuiz, aTotal, aDone, hTotal, hDone, avgMarks, overall);
    }
}
