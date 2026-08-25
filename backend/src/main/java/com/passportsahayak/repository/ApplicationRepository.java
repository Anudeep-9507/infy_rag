package com.passportsahayak.repository;

import com.passportsahayak.entity.Application;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ApplicationRepository extends JpaRepository<Application, UUID> {
    Optional<Application> findByArn(String arn);
    List<Application> findByStatus(com.passportsahayak.entity.ApplicationStatus status);
    List<Application> findByStatusNotIn(List<com.passportsahayak.entity.ApplicationStatus> statuses);
}
