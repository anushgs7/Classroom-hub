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
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/student")
public class StudentController {
    private final UserService userService;
    private final ProgressService progress;
    private final QuizRepository quizzes;
    private final QuizAttemptRepository attempts;
    private final WorkRepository works;
    private final SubmissionRepository submissions;
    private final FileStorageService storage;

    public StudentController(UserService userService, ProgressService progress, QuizRepository quizzes,
                             QuizAttemptRepository attempts, WorkRepository works, SubmissionRepository submissions,
                             FileStorageService storage) {
        this.userService = userService; this.progress = progress; this.quizzes = quizzes; this.attempts = attempts;
        this.works = works; this.submissions = submissions; this.storage = storage;
    }

    @GetMapping
    public String dashboard(Authentication auth, Model model) {
        model.addAttribute("detail", progress.detail(userService.current(auth)));
        model.addAttribute("viewer", "student");
        return "student/dashboard";
    }

    // ---------- quizzes ----------

    @GetMapping("/quizzes")
    public String quizList(Authentication auth, Model model) {
        model.addAttribute("rows", progress.detail(userService.current(auth)).quizzes());
        return "student/quizzes";
    }

    @GetMapping("/quizzes/{id}")
    public String quiz(@PathVariable Long id, Authentication auth, Model model) {
        Quiz quiz = quizzes.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        QuizAttempt attempt = attempts.findByQuizAndStudent(quiz, userService.current(auth)).orElse(null);
        model.addAttribute("quiz", quiz);
        model.addAttribute("status", quiz.getStatus());
        model.addAttribute("attempt", attempt);
        return "student/quiz";
    }

    @PostMapping("/quizzes/{id}/submit")
    public String submitQuiz(@PathVariable Long id, HttpServletRequest req, Authentication auth, RedirectAttributes ra) {
        Quiz quiz = quizzes.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        User me = userService.current(auth);
        if (attempts.findByQuizAndStudent(quiz, me).isPresent()) {
            ra.addFlashAttribute("error", "You have already submitted this quiz.");
        } else if (!acceptingAnswers(quiz)) {
            ra.addFlashAttribute("error", "This quiz is not open right now, so your answers were not accepted.");
        } else {
            List<Integer> answers = new ArrayList<>();
            int score = 0;
            for (Question q : quiz.getQuestions()) {
                int chosen = -1;
                String v = req.getParameter("q" + q.getId());
                if (v != null) try { chosen = Integer.parseInt(v); } catch (NumberFormatException ignored) { }
                if (chosen < 0 || chosen > 3) chosen = -1;
                if (chosen == q.getCorrectIndex()) score++;
                answers.add(chosen);
            }
            try {
                attempts.save(new QuizAttempt(quiz, me, score, quiz.getQuestions().size(), answers));
            } catch (DataIntegrityViolationException e) {
                ra.addFlashAttribute("error", "You have already submitted this quiz.");
            }
        }
        return "redirect:/student/quizzes/" + id;
    }

    // ---------- assignments & homeworks ----------

    @GetMapping("/{kind}")
    public String workList(@PathVariable String kind, Authentication auth, Model model) {
        WorkType type = WorkType.fromPath(kind);
        ProgressService.Detail d = progress.detail(userService.current(auth));
        model.addAttribute("type", type);
        model.addAttribute("rows", type == WorkType.ASSIGNMENT ? d.assignments() : d.homeworks());
        return "student/works";
    }

    @GetMapping("/{kind}/{id}")
    public String work(@PathVariable String kind, @PathVariable Long id, Authentication auth, Model model) {
        Work w = findWork(kind, id);
        model.addAttribute("work", w);
        model.addAttribute("type", w.getType());
        model.addAttribute("submission", submissions.findByWorkAndStudent(w, userService.current(auth)).orElse(null));
        return "student/work";
    }

    @PostMapping("/{kind}/{id}/submit")
    public String submitWork(@PathVariable String kind, @PathVariable Long id, @RequestParam(required = false) String note,
                             @RequestParam(required = false) MultipartFile file, Authentication auth, RedirectAttributes ra) throws IOException {
        Work w = findWork(kind, id);
        User me = userService.current(auth);
        String back = "redirect:/student/" + w.getType().getPath() + "/" + id;
        if (LocalDateTime.now().isAfter(w.getDueAt())) {
            ra.addFlashAttribute("error", "The deadline has passed, so submissions are closed.");
            return back;
        }
        boolean hasNote = note != null && !note.isBlank();
        Submission existing = submissions.findByWorkAndStudent(w, me).orElse(null);
        if (!hasNote && storage.isEmpty(file) && existing == null) {
            ra.addFlashAttribute("error", "Attach a PDF or write a note before submitting.");
            return back;
        }
        String[] stored = null;
        if (!storage.isEmpty(file)) {
            try { stored = storage.storePdf(file); }
            catch (IllegalArgumentException e) { ra.addFlashAttribute("error", e.getMessage()); return back; }
        }
        Submission s = existing != null ? existing : new Submission(w, me);
        String oldFile = (stored != null) ? s.getFileStoredName() : null;
        s.update(hasNote ? note.trim() : null, stored == null ? null : stored[0], stored == null ? null : stored[1]);
        try {
            submissions.save(s);
        } catch (DataIntegrityViolationException e) {
            storage.deleteQuietly(stored == null ? null : stored[0]);
            ra.addFlashAttribute("error", "Your submission could not be saved, please try again.");
            return back;
        }
        storage.deleteQuietly(oldFile);
        ra.addFlashAttribute("success", existing == null ? "Submitted successfully." : "Submission updated.");
        return back;
    }

    /** Open window, plus a short grace period so the browser's automatic submit at the deadline is not rejected. */
    private boolean acceptingAnswers(Quiz quiz) {
        LocalDateTime now = LocalDateTime.now();
        return !now.isBefore(quiz.getStartTime()) && now.isBefore(quiz.getEndTime().plusSeconds(15));
    }

    private Work findWork(String kind, Long id) {
        WorkType type = WorkType.fromPath(kind);
        return works.findById(id).filter(w -> w.getType() == type)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }
}
