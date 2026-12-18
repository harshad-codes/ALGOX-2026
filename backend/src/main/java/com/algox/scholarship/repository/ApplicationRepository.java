package com.algox.scholarship.repository;

import com.algox.scholarship.model.Application;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ApplicationRepository extends JpaRepository<Application, Long> {

    List<Application> findByUserIdOrderByCreatedAtDesc(Long userId);

    List<Application> findAllByOrderByCreatedAtDesc();

    List<Application> findByStatusOrderByCreatedAtDesc(String status);

    List<Application> findByScholarshipId(Long scholarshipId);

    boolean existsByUserIdAndScholarshipId(Long userId, Long scholarshipId);
}
