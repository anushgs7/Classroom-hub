package edu.classroom.web;

import edu.classroom.model.*;
import edu.classroom.repo.*;
import edu.classroom.service.FileStorageService;
import edu.classroom.service.ProgressService;
import edu.classroom.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/lecturer")
public class LecturerController {
    private static final int MAX_QUESTIONS = 100;

    /** Form state for the quiz editor, so nothing is lost when validation fails. */
    public static class QuestionForm {
        private final String text; private final List<String> options; private final int correct;
        public QuestionForm(String text, List<String> options, int correct) { this.text = text; this.options = options; this.correct = correct; }
        public String getText() { return text; }
        public List<String> getOptions() { return options; }
        public int getCorrect() { return correct; }
    }

    private final UserService userService;
    private final ProgressService progress;
    private final QuizRepository quizzes;
    private final QuizAttemptRepository attempts;
    private final WorkRepository works;
    private final SubmissionRepository submissions;
    private final UserRepository users;
    private final FileStorageService storage;

    public LecturerController(UserService userService, ProgressService progress, QuizRepository quizzes,
                              QuizAttemptRepository attempts, WorkRepository works, SubmissionRepository submissions,
                              UserRepository users, FileStorageService storage) {
        this.userService = userService; this.progress = progress; this.quizzes = quizzes; this.attempts = attempts;
        this.works = works; this.submissions = submissions; this.users = users; this.storage = storage;
    }

    // ---------- dashboard ----------

    @GetMapping
    public String dashboard(Model model) {
        model.addAttribute("rows", progress.classOverview());
        model.addAttribute("quizCount", quizzes.count());
        model.addAttribute("assignmentCount", works.findByTypeOrderByDueAtDesc(WorkType.ASSIGNMENT).size());
        model.addAttribute("homeworkCount", works.findByTypeOrderByDueAtDesc(WorkType.HOMEWORK).size());
        return "lecturer/dashboard";
    }

    @GetMapping("/students/{id}")
    public String student(@PathVariable Long id, Model model) {
        User s = users.findById(id).filter(u -> u.getRole() == Role.STUDENT)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        model.addAttribute("student", s);
        model.addAttribute("detail", progress.detail(s));
        model.addAttribute("viewer", "lecturer");
        return "lecturer/student";
    }

    // ---------- quizzes ----------

    @GetMapping("/quizzes")
    public String quizList(Model model) {
        model.addAttribute("quizzes", quizzes.findAllByOrderByStartTimeDesc());
        return "lecturer/quizzes";
    }

    @GetMapping("/quizzes/new")
    public String quizForm(Model model) {
        model.addAttribute("questions", List.of(new QuestionForm("", List.of("", "", "", ""), 0)));
        return "lecturer/quiz-form";
    }

    @PostMapping("/quizzes")
    public String createQuiz(@RequestParam String title, @RequestParam(required = false) String description,
                             @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startTime,
                             @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endTime,
                             HttpServletRequest req, Authentication auth, Model model, RedirectAttributes ra) {
        String[] texts = req.getParameterValues("qText");
        String[] opts = req.getParameterValues("qOpt");
        String[] correct = req.getParameterValues("qCorrect");
        List<QuestionForm> forms = new ArrayList<>();
        String error = null;
        if (texts == null || opts == null || correct == null || opts.length != texts.length * 4 || correct.length != texts.length) {
            error = "Please add at least one complete question.";
        } else if (texts.length > MAX_QUESTIONS) {
            error = "A quiz can have at most " + MAX_QUESTIONS + " questions.";
        } else {
            for (int i = 0; i < texts.length; i++) {
                List<String> o = new ArrayList<>();
                for (int k = 0; k < 4; k++) o.add(opts[i * 4 + k].trim());
                int c = 0;
                try { c = Integer.parseInt(correct[i]); } catch (NumberFormatException ignored) { }
                if (c < 0 || c > 3) c = 0;
                forms.add(new QuestionForm(texts[i].trim(), o, c));
            }
        }
        if (error == null) {
            if (title.isBlank()) error = "Please give the quiz a title.";
            else if (!endTime.isAfter(startTime)) error = "The end time must be after the start time.";
            else for (int i = 0; i < forms.size(); i++) {
                QuestionForm f = forms.get(i);
                if (f.getText().isEmpty() || f.getOptions().stream().anyMatch(String::isEmpty)) {
                    error = "Question " + (i + 1) + " needs question text and all four options."; break;
                }
            }
        }
        if (error != null) {
            model.addAttribute("error", error);
            model.addAttribute("title", title);
            model.addAttribute("description", description);
            model.addAttribute("startTime", startTime);
            model.addAttribute("endTime", endTime);
            model.addAttribute("questions", forms.isEmpty() ? List.of(new QuestionForm("", List.of("", "", "", ""), 0)) : forms);
            return "lecturer/quiz-form";
        }
        Quiz quiz = new Quiz(title.trim(), description == null ? "" : description.trim(), startTime, endTime, userService.current(auth));
        for (QuestionForm f : forms) quiz.addQuestion(new Question(f.getText(), f.getOptions(), f.getCorrect()));
        quizzes.save(quiz);
        ra.addFlashAttribute("success", "Quiz \"" + quiz.getTitle() + "\" created with " + forms.size() + " questions.");
        return "redirect:/lecturer/quizzes";
    }

    @GetMapping("/quizzes/{id}")
    public String quizResults(@PathVariable Long id, Model model) {
        Quiz quiz = quizzes.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        List<QuizAttempt> list = attempts.findByQuizOrderByStudentFullNameAsc(quiz);
        List<User> students = users.findByRoleOrderByFullNameAsc(Role.STUDENT);
        var attemptedIds = list.stream().map(a -> a.getStudent().getId()).toList();
        model.addAttribute("quiz", quiz);
        model.addAttribute("attempts", list);
        model.addAttribute("notAttempted", students.stream().filter(s -> !attemptedIds.contains(s.getId())).toList());
        model.addAttribute("average", list.isEmpty() ? 0 : (int) Math.round(list.stream().mapToInt(QuizAttempt::getPercent).average().orElse(0)));
        return "lecturer/quiz-results";
    }

    @PostMapping("/quizzes/{id}/delete")
    @Transactional
    public String deleteQuiz(@PathVariable Long id, RedirectAttributes ra) {
        Quiz quiz = quizzes.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        attempts.deleteByQuiz(quiz);
        quizzes.delete(quiz);
        ra.addFlashAttribute("success", "Quiz deleted.");
        return "redirect:/lecturer/quizzes";
    }

    // ---------- assignments & homeworks ({kind} = assignments | homeworks) ----------

    @GetMapping("/{kind}")
    public String workList(@PathVariable String kind, Model model) {
        WorkType type = WorkType.fromPath(kind);
        List<Work> list = works.findByTypeOrderByDueAtDesc(type);
        model.addAttribute("type", type);
        model.addAttribute("works", list);
        model.addAttribute("counts", list.stream().collect(java.util.stream.Collectors.toMap(Work::getId,
                w -> submissions.findByWorkOrderByStudentFullNameAsc(w).size())));
        model.addAttribute("studentCount", users.findByRoleOrderByFullNameAsc(Role.STUDENT).size());
        return "lecturer/works";
    }

    @GetMapping("/{kind}/new")
    public String workForm(@PathVariable String kind, Model model) {
        model.addAttribute("type", WorkType.fromPath(kind));
        return "lecturer/work-form";
    }

    @PostMapping("/{kind}")
    public String createWork(@PathVariable String kind, @RequestParam String title, @RequestParam(required = false) String description,
                             @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime dueAt,
                             @RequestParam(required = false) MultipartFile pdf,
                             Authentication auth, Model model, RedirectAttributes ra) throws IOException {
        WorkType type = WorkType.fromPath(kind);
        String error = null;
        String[] stored = null;
        if (title.isBlank()) error = "Please enter a title.";
        else if (!dueAt.isAfter(LocalDateTime.now())) error = "The due date must be in the future.";
        else if (!storage.isEmpty(pdf)) {
            try { stored = storage.storePdf(pdf); } catch (IllegalArgumentException e) { error = e.getMessage(); }
        }
        if (error != null) {
            model.addAttribute("type", type);
            model.addAttribute("error", error);
            model.addAttribute("title", title);
            model.addAttribute("description", description);
            model.addAttribute("dueAt", dueAt);
            return "lecturer/work-form";
        }
        Work w = new Work(type, title.trim(), description == null ? "" : description.trim(), dueAt, userService.current(auth));
        if (stored != null) w.attachPdf(stored[0], stored[1]);
        works.save(w);
        ra.addFlashAttribute("success", type.getLabel() + " \"" + w.getTitle() + "\" published.");
        return "redirect:/lecturer/" + type.getPath();
    }

    @GetMapping("/{kind}/{id}")
    public String submissionsFor(@PathVariable String kind, @PathVariable Long id, Model model) {
        Work w = findWork(kind, id);
        List<Submission> list = submissions.findByWorkOrderByStudentFullNameAsc(w);
        var doneIds = list.stream().map(s -> s.getStudent().getId()).toList();
        model.addAttribute("work", w);
        model.addAttribute("type", w.getType());
        model.addAttribute("submissions", list);
        model.addAttribute("missing", users.findByRoleOrderByFullNameAsc(Role.STUDENT).stream().filter(s -> !doneIds.contains(s.getId())).toList());
        return "lecturer/work-submissions";
    }

    @PostMapping("/{kind}/{id}/delete")
    @Transactional
    public String deleteWork(@PathVariable String kind, @PathVariable Long id, RedirectAttributes ra) {
        Work w = findWork(kind, id);
        for (Submission s : submissions.findByWorkOrderByStudentFullNameAsc(w)) storage.deleteQuietly(s.getFileStoredName());
        submissions.deleteByWork(w);
        storage.deleteQuietly(w.getPdfStoredName());
        works.delete(w);
        ra.addFlashAttribute("success", w.getType().getLabel() + " deleted.");
        return "redirect:/lecturer/" + w.getType().getPath();
    }

    @PostMapping("/submissions/{id}/grade")
    public String grade(@PathVariable Long id, @RequestParam int marks, @RequestParam(required = false) String feedback, RedirectAttributes ra) {
        Submission s = submissions.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (marks < 0 || marks > 100) {
            ra.addFlashAttribute("error", "Marks must be between 0 and 100.");
        } else {
            s.grade(marks, feedback == null ? null : feedback.trim());
            submissions.save(s);
            ra.addFlashAttribute("success", "Saved marks for " + s.getStudent().getFullName() + ".");
        }
        return "redirect:/lecturer/" + s.getWork().getType().getPath() + "/" + s.getWork().getId();
    }

    private Work findWork(String kind, Long id) {
        WorkType type = WorkType.fromPath(kind);
        return works.findById(id).filter(w -> w.getType() == type)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }
}
