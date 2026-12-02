package edu.classroom.repo;

import edu.classroom.model.Work;
import edu.classroom.model.WorkType;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WorkRepository extends JpaRepository<Work, Long> {
    List<Work> findByTypeOrderByDueAtDesc(WorkType type);
}
