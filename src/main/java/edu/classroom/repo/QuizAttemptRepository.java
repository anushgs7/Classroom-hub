package edu.classroom.repo;

import edu.classroom.model.Quiz;
import edu.classroom.model.QuizAttempt;
import edu.classroom.model.User;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface QuizAttemptRepository extends JpaRepository<QuizAttempt, Long> {
    Optional<QuizAttempt> findByQuizAndStudent(Quiz quiz, User student);
    List<QuizAttempt> findByQuizOrderByStudentFullNameAsc(Quiz quiz);
    List<QuizAttempt> findByStudent(User student);
    void deleteByQuiz(Quiz quiz);
}
