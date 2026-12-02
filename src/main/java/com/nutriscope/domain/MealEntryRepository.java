package com.nutriscope.domain;

import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MealEntryRepository extends JpaRepository<MealEntry, Long> {

    List<MealEntry> findByLoggedAtGreaterThanEqualAndLoggedAtLessThanOrderByLoggedAtAsc(LocalDateTime from,
                                                                                        LocalDateTime to);
}
