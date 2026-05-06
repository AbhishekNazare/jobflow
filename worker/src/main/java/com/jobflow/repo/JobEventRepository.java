package com.jobflow.repo;

import com.jobflow.model.JobEvent;
import org.springframework.data.jpa.repository.JpaRepository;

public interface JobEventRepository extends JpaRepository<JobEvent, Long> {
}
