package com.fintech.urls.repository;

import com.fintech.urls.entity.AnalyticsLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface AnalyticsLogRepository extends JpaRepository<AnalyticsLog, Long> {
}
