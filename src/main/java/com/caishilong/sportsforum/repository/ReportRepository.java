package com.caishilong.sportsforum.repository;

import com.caishilong.sportsforum.entity.Report;
import com.caishilong.sportsforum.entity.ReportStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface ReportRepository extends JpaRepository<Report, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from Report r where r.id = :id")
    Optional<Report> findByIdForUpdate(@Param("id") Long id);
    List<Report> findByStatusOrderByCreatedAtAsc(ReportStatus status);
    List<Report> findAllByOrderByCreatedAtDesc();
    long countByStatus(ReportStatus status);
}
