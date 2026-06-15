package com.document.mydrive.dto;

import com.document.mydrive.model.Folder;
import com.document.mydrive.model.Project;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

public class ProjectWithFoldersDto {

    @JsonProperty("projectId")
    private Long projectId;

    @JsonProperty("userId")
    private Long userId;

    @JsonProperty("name")
    private String name;

    @JsonProperty("description")
    private String description;

    @JsonProperty("folder")
    private List<FolderDto> folders;  // ← simple DTO, not Folder entity

    public ProjectWithFoldersDto(Project project, List<Folder> folders) {
        this.projectId = project.getId();
        this.userId = project.getUser().getId();
        this.name = project.getName();
        this.description = project.getDescription();
        // Map each Folder entity → simple FolderDto
        this.folders = folders.stream()
                .map(FolderDto::new)
                .toList();
    }

    public Long getProjectId() { return projectId; }
    public Long getUserId() { return userId; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public List<FolderDto> getFolders() { return folders; }

    // ── Inner DTO — only safe scalar fields, no entity references ────────
    public static class FolderDto {
        @JsonProperty("id")
        private String id;

        @JsonProperty("name")
        private String name;

        @JsonProperty("description")
        private String description;

        @JsonProperty("status")
        private String status;

        @JsonProperty("fileCount")
        private int fileCount;

        public FolderDto(Folder folder) {
            this.id = folder.getId();
            this.name = folder.getName();
            this.description = folder.getDescription();
            this.status = folder.getStatus();
            this.fileCount = folder.getFiles().size();
        }

        public String getId() { return id; }
        public String getName() { return name; }
        public String getDescription() { return description; }
        public String getStatus() { return status; }
        public int getFileCount() { return fileCount; }
    }
}