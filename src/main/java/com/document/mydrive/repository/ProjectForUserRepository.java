package com.document.mydrive.repository;

import com.document.mydrive.model.ProjectForUser;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface ProjectForUserRepository extends JpaRepository<ProjectForUser, Long> {
    List<ProjectForUser> findByUserId(Long userId);
    
    Optional<ProjectForUser> findByUserIdAndIsLastUsedTrue(Long userId);
    
    Optional<ProjectForUser> findByUserIdAndProjectId(Long userId, Long projectId);
}