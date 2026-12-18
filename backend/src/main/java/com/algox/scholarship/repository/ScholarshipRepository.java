package com.algox.scholarship.repository;

import com.algox.scholarship.model.Scholarship;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ScholarshipRepository extends JpaRepository<Scholarship, Long> {

    List<Scholarship> findByDeadlineGreaterThanEqual(LocalDate date);

    List<Scholarship> findAllByOrderByDeadlineAsc();
}
