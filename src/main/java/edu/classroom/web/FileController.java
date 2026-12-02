package edu.classroom.web;

import edu.classroom.model.Submission;
import edu.classroom.model.User;
import edu.classroom.model.Work;
import edu.classroom.repo.SubmissionRepository;
import edu.classroom.repo.WorkRepository;
import edu.classroom.service.FileStorageService;
import edu.classroom.service.UserService;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/files")
public class FileController {
    private final FileStorageService storage;
    private final WorkRepository works;
    private final SubmissionRepository submissions;
    private final UserService userService;

    public FileController(FileStorageService storage, WorkRepository works, SubmissionRepository submissions, UserService userService) {
        this.storage = storage; this.works = works; this.submissions = submissions; this.userService = userService;
    }

    /** The lecturer's attached PDF: visible to every signed-in user. */
    @GetMapping("/work/{id}")
    public ResponseEntity<Resource> workFile(@PathVariable Long id) {
        Work w = works.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (!w.isHasPdf()) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        return pdf(w.getPdfStoredName(), w.getPdfOriginalName());
    }

    /** A student's submitted PDF: visible to lecturers and to the student who submitted it. */
    @GetMapping("/submission/{id}")
    public ResponseEntity<Resource> submissionFile(@PathVariable Long id, Authentication auth) {
        Submission s = submissions.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        User me = userService.current(auth);
        if (!me.isLecturer() && !s.getStudent().getId().equals(me.getId())) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        if (!s.isHasFile()) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        return pdf(s.getFileStoredName(), s.getFileOriginalName());
    }

    private ResponseEntity<Resource> pdf(String stored, String original) {
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.inline().filename(original).build().toString())
                .header("X-Content-Type-Options", "nosniff")
                .body(storage.load(stored));
    }
}
