package edu.classroom.repo;

import edu.classroom.model.Submission;
import edu.classroom.model.User;
import edu.classroom.model.Work;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SubmissionRepository extends JpaRepository<Submission, Long> {
    Optional<Submission> findByWorkAndStudent(Work work, User student);
    List<Submission> findByWorkOrderByStudentFullNameAsc(Work work);
    List<Submission> findByStudent(User student);
    void deleteByWork(Work work);
}
