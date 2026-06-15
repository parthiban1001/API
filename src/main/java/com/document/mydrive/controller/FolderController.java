package com.document.mydrive.controller;

import java.util.HashMap;
import java.util.List;
import java.util.Optional;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import com.document.mydrive.dto.ProjectWithFoldersDto;
import com.document.mydrive.model.Folder;
import com.document.mydrive.model.Project;
import com.document.mydrive.repository.FileRepository;
import com.document.mydrive.model.User;
import com.document.mydrive.repository.FolderRepository;
import com.document.mydrive.repository.ProjectRepository;
import com.document.mydrive.repository.UserRepository;

@CrossOrigin(origins = "*", maxAge = 3600)
@RestController
@RequestMapping("/api/folders")
public class FolderController {

    @Autowired FolderRepository folderRepository;
    @Autowired ProjectRepository projectRepository;
    @Autowired UserRepository userRepository;
    @Autowired
    FileRepository fileRepository;

    @GetMapping("/project/{projectId}")
    @Transactional(readOnly = true)
    public ResponseEntity<List<ProjectWithFoldersDto.FolderDto>> getFoldersByProjectId(@PathVariable Long projectId) {
        List<Folder> folders = folderRepository.findByProjectId(projectId);
        if (folders.isEmpty()) {
            return ResponseEntity.noContent().build();
        }

        // Map each Folder entity to a FolderDto. The file count is calculated
        // efficiently because the files were eager-loaded in the repository query.
        List<ProjectWithFoldersDto.FolderDto> folderDtos = folders.stream()
                .map(ProjectWithFoldersDto.FolderDto::new)
                .collect(Collectors.toList());

        return ResponseEntity.ok(folderDtos);
    }

    @GetMapping("/{folderId}/files/count")
    public ResponseEntity<?> getFileCountInFolder(@PathVariable String folderId) {
        UserDetails userDetails = (UserDetails) SecurityContextHolder.getContext()
                .getAuthentication().getPrincipal();

        Folder folder = folderRepository.findById(folderId)
                .orElseThrow(() -> new RuntimeException("Error: Folder not found."));

        if (!folder.getUser().getUsername().equals(userDetails.getUsername())) {
            return new ResponseEntity<>("Error: Not authorized.", HttpStatus.FORBIDDEN);
        }

        long count = fileRepository.countByFolderId(folderId);

        Map<String, Object> response = new HashMap<>();
        response.put("fileCount", count);
        return ResponseEntity.ok(response);
    }

    @PostMapping
    public ResponseEntity<?> createFolder(@RequestBody FolderRequest folderRequest) {
        UserDetails userDetails = (UserDetails) SecurityContextHolder.getContext()
                .getAuthentication().getPrincipal();

        User user = userRepository.findByUsername(userDetails.getUsername())
                .orElseThrow(() -> new RuntimeException("Error: User not found."));

        Project project = projectRepository.findById(folderRequest.getProjectId())
                .orElseThrow(() -> new RuntimeException("Error: Project not found."));

        if (!project.getUser().getId().equals(user.getId())) {
            return new ResponseEntity<>("Not authorized.", HttpStatus.FORBIDDEN);
        }

        // Duplicate check
        if (folderRepository.existsByProjectIdAndNameAndUserId(
                project.getId(), folderRequest.getName(), user.getId())) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "A folder with this name already exists in this project."));
        }

        // Generate FLR1, FLR2, FLR3...
        int nextNum = folderRepository.findMaxFolderNumber() + 1;
        String folderId = "FLR" + nextNum;

        Folder folder = new Folder(
                folderRequest.getName(),
                folderRequest.getDescription(),
                folderRequest.getStatus(),
                user,
                project
        );
        folder.setId(folderId);

        Folder saved = folderRepository.save(folder);

        Map<String, Object> response = new HashMap<>();
        response.put("id", saved.getId());
        response.put("name", saved.getName());
        response.put("description", saved.getDescription());
        response.put("status", saved.getStatus());
        response.put("projectId", folderRequest.getProjectId());
        response.put("userId", user.getId());

        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @PutMapping("/{folderId}")
    public ResponseEntity<?> updateFolder(@PathVariable String folderId,
                                          @RequestBody FolderRequest folderRequest) {
        UserDetails userDetails = (UserDetails) SecurityContextHolder.getContext()
                .getAuthentication().getPrincipal();

        Folder folder = folderRepository.findById(folderId)
                .orElseThrow(() -> new RuntimeException("Error: Folder not found."));

        if (!folder.getUser().getUsername().equals(userDetails.getUsername())) {
            return new ResponseEntity<>("Error: Not authorized.", HttpStatus.FORBIDDEN);
        }

        // Check name conflict (exclude current folder)
        Optional<Folder> conflict = folderRepository.findByProjectIdAndName(
                folder.getProjectId(), folderRequest.getName());
        if (conflict.isPresent() && !conflict.get().getId().equals(folderId)) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "A folder with this name already exists in this project."));
        }

        folder.setName(folderRequest.getName());
        folder.setDescription(folderRequest.getDescription());
        folder.setStatus(folderRequest.getStatus());

        Folder updated = folderRepository.save(folder);

        Map<String, Object> response = new HashMap<>();
        response.put("id", updated.getId());
        response.put("name", updated.getName());
        response.put("description", updated.getDescription());
        response.put("status", updated.getStatus());
        response.put("projectId", updated.getProjectId());
        response.put("userId", updated.getUserId());

        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{folderId}")
    public ResponseEntity<?> deleteFolder(@PathVariable String folderId) {
        UserDetails userDetails = (UserDetails) SecurityContextHolder.getContext()
                .getAuthentication().getPrincipal();

        Folder folder = folderRepository.findById(folderId)
                .orElseThrow(() -> new RuntimeException("Error: Folder not found."));

        if (!folder.getUser().getUsername().equals(userDetails.getUsername())) {
            return new ResponseEntity<>("Error: Not authorized.", HttpStatus.FORBIDDEN);
        }

        folderRepository.delete(folder);
        return ResponseEntity.noContent().build();
    }

    public static class FolderRequest {
        private String name;
        private String description;
        private String status;
        private Long projectId;

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        public Long getProjectId() { return projectId; }
        public void setProjectId(Long projectId) { this.projectId = projectId; }
    }
}