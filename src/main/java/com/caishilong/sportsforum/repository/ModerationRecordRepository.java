package com.caishilong.sportsforum.repository;

import com.caishilong.sportsforum.entity.ModerationRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ModerationRecordRepository extends JpaRepository<ModerationRecord, Long> {
    List<ModerationRecord> findTop20ByOrderByCreatedAtDesc();
}
