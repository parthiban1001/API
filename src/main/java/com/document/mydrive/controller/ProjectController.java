package com.document.mydrive.controller;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import com.fasterxml.jackson.annotation.JsonProperty;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import com.document.mydrive.dto.ProjectWithFoldersDto;
import com.document.mydrive.model.Folder;
import com.document.mydrive.model.Project;
import com.document.mydrive.model.User;
import com.document.mydrive.repository.FolderRepository;
import com.document.mydrive.repository.ProjectRepository;
import com.document.mydrive.repository.UserRepository;

@CrossOrigin(origins = "*", maxAge = 3600)
@RestController
@RequestMapping("/api/projects")
public class ProjectController {

  @Autowired
  ProjectRepository projectRepository;
  
  @Autowired
  FolderRepository folderRepository;

  @Autowired
  UserRepository userRepository;

@GetMapping("/user/{userId}")
@Transactional(readOnly = true)
public ResponseEntity<?> getProjectsByUserId(@PathVariable Long userId) {
    // Authorization check: Ensure the logged-in user can only access their own projects.
    UserDetails userDetails = (UserDetails) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
    User currentUser = userRepository.findByUsername(userDetails.getUsername())
            .orElseThrow(() -> new RuntimeException("Error: User is not found."));

    if (!currentUser.getId().equals(userId)) {
        // Depending on requirements, an admin might be allowed to bypass this.
        return new ResponseEntity<>("Error: You are not authorized to view these projects.", HttpStatus.FORBIDDEN);
    }

    List<Project> projects = projectRepository.findByUserId(userId);

    // Map each project → DTO with its folders
    List<ProjectWithFoldersDto> projectDtos = projects.stream()
        .map(project -> {
            return new ProjectWithFoldersDto(project, project.getFolders());
        })
        .collect(Collectors.toList());

    return ResponseEntity.ok(new UserProjectResponse(userId, projectDtos));
}

@PostMapping
public ResponseEntity<?> createProject(@RequestBody ProjectRequest projectRequest) {
    UserDetails userDetails = (UserDetails) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
    User user = userRepository.findByUsername(userDetails.getUsername())
        .orElseThrow(() -> new RuntimeException("Error: User is not found."));

    Project project = new Project(
        projectRequest.getName(),
        projectRequest.getDescription(),
        projectRequest.isIsdefault(),
        user
    );

    Project savedProject = projectRepository.save(project);
    return new ResponseEntity<>(savedProject, HttpStatus.CREATED);
}

@PutMapping("/{projectId}")
public ResponseEntity<?> updateProject(@PathVariable Long projectId, @RequestBody ProjectRequest projectRequest) {
    UserDetails userDetails = (UserDetails) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
    
    Project project = projectRepository.findById(projectId)
        .orElseThrow(() -> new RuntimeException("Error: Project not found."));

    // Authorization check
    if (!project.getUser().getUsername().equals(userDetails.getUsername())) {
        return new ResponseEntity<>("Error: You are not authorized to update this project.", HttpStatus.FORBIDDEN);
    }

    project.setName(projectRequest.getName());
    project.setDescription(projectRequest.getDescription());
    project.setIsdefault(projectRequest.isIsdefault());

    Project updatedProject = projectRepository.save(project);
    return ResponseEntity.ok(updatedProject);
}

public static class ProjectRequest {
    private String name;
    private String description;
    private boolean isdefault;

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public boolean isIsdefault() { return isdefault; }
    public void setIsdefault(boolean isdefault) { this.isdefault = isdefault; }
  }

public static class UserProjectResponse {
    private Long userId;
    private List<ProjectWithFoldersDto> projects;

    public UserProjectResponse(Long userId, List<ProjectWithFoldersDto> projects) {
        this.userId = userId;
        this.projects = projects;
    }

    @JsonProperty("userId")
    public Long getUserId() { return userId; }

    @JsonProperty("projects")
    public List<ProjectWithFoldersDto> getProjects() { return projects; }
}}