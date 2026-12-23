package com.caishilong.sportsforum.repository;

import com.caishilong.sportsforum.entity.Section;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface SectionRepository extends JpaRepository<Section, Long> {
    List<Section> findByEnabledTrueOrderBySortOrderAsc();
    List<Section> findAllByOrderBySortOrderAsc();
    Optional<Section> findByName(String name);
}
