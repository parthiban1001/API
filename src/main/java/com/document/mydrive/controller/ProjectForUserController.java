package com.document.mydrive.controller;

import com.document.mydrive.model.Project;
import com.document.mydrive.model.ProjectForUser;
import com.document.mydrive.model.User;
import com.document.mydrive.repository.ProjectForUserRepository;
import com.document.mydrive.repository.ProjectRepository;
import com.document.mydrive.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;

@CrossOrigin(origins = "*", maxAge = 3600)
@RestController
@RequestMapping("/api/projectforuser")
public class ProjectForUserController {

    @Autowired
    ProjectForUserRepository projectForUserRepository;

    @Autowired
    UserRepository userRepository;

    @Autowired
    ProjectRepository projectRepository;

    @PostMapping("/save")
    public ResponseEntity<?> saveOrUpdateProjectForUser(@RequestBody ProjectForUserRequest request) {
        UserDetails userDetails = (UserDetails) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        User user = userRepository.findByUsername(userDetails.getUsername())
                .orElseThrow(() -> new RuntimeException("Error: User not found."));

        Project project = projectRepository.findById(request.getProjectId())
                .orElseThrow(() -> new RuntimeException("Error: Project not found."));

        // Logic for isLastUsed: reset others if this one is true
        if (request.isLastUsed()) {
            Optional<ProjectForUser> currentLastUsed = projectForUserRepository
                    .findByUserIdAndIsLastUsedTrue(user.getId());
            currentLastUsed.ifPresent(p -> {
                p.setLastUsed(false);
                projectForUserRepository.save(p);
            });
        }

        ProjectForUser pfu = projectForUserRepository.findByUserIdAndProjectId(user.getId(), project.getId())
                .orElse(new ProjectForUser(user, project, request.isLastUsed()));

        pfu.setLastUsed(request.isLastUsed());
        ProjectForUser saved = projectForUserRepository.save(pfu);

        return ResponseEntity.ok(saved);
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<?> getProjectsByUser(@PathVariable Long userId) {
        UserDetails userDetails = (UserDetails) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        User currentUser = userRepository.findByUsername(userDetails.getUsername())
                .orElseThrow(() -> new RuntimeException("Error: User not found."));

        if (!currentUser.getId().equals(userId)) {
            return new ResponseEntity<>("Unauthorized access.", HttpStatus.FORBIDDEN);
        }

        List<ProjectForUser> list = projectForUserRepository.findByUserId(userId);
        return ResponseEntity.ok(list);
    }

    @GetMapping("/last-used")
    public ResponseEntity<?> getLastUsedProject() {
        UserDetails userDetails = (UserDetails) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        User user = userRepository.findByUsername(userDetails.getUsername())
                .orElseThrow(() -> new RuntimeException("Error: User not found."));

        return projectForUserRepository.findByUserIdAndIsLastUsedTrue(user.getId())
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    public static class ProjectForUserRequest {
        private Long projectId;
        private Long userId; // Optional, can be derived from auth context
        private boolean lastUsed;

        // getters and setters
        public Long getUserId() {
            return userId;
        }

        public void setUserId(Long userId) {
            this.userId = userId;
        }

        public Long getProjectId() {
            return projectId;
        }

        public void setProjectId(Long projectId) {
            this.projectId = projectId;
        }

        public boolean isLastUsed() {
            return lastUsed;
        }

        public void setLastUsed(boolean lastUsed) {
            this.lastUsed = lastUsed;
        }
    }
}