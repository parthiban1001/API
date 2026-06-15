package com.document.mydrive.controller;

import java.io.IOException;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import com.document.mydrive.model.FileEntity;
import com.document.mydrive.model.Folder;
import com.document.mydrive.model.Project;
import com.document.mydrive.model.User;
import com.document.mydrive.repository.FileRepository;
import com.document.mydrive.repository.FolderRepository;
import com.document.mydrive.repository.ProjectRepository;
import com.document.mydrive.repository.UserRepository;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import javax.imageio.ImageIO;

@CrossOrigin(origins = "*", maxAge = 3600)
@RestController
@RequestMapping("/api/files")
public class FileController {

    @Autowired
    FileRepository fileRepository;
    @Autowired
    ProjectRepository projectRepository;
    @Autowired
    FolderRepository folderRepository;
    @Autowired
    UserRepository userRepository;

    // POST /api/files — application/json with base64 data field
    @PostMapping(consumes = "application/json")
    public ResponseEntity<?> createFile(@RequestBody FileUploadRequest request) {

        if (request.getData() == null || request.getData().isEmpty()) {
            return ResponseEntity.badRequest().body("Error: File data is empty.");
        }

        UserDetails userDetails = (UserDetails) SecurityContextHolder.getContext()
                .getAuthentication().getPrincipal();

        User user = userRepository.findByUsername(userDetails.getUsername())
                .orElseThrow(() -> new RuntimeException("Error: User not found."));

        Project project = projectRepository.findById(request.getProjectId())
                .orElseThrow(() -> new RuntimeException("Error: Project not found."));

        if (!project.getUser().getId().equals(user.getId())) {
            return new ResponseEntity<>("Error: Not authorized.", HttpStatus.FORBIDDEN);
        }

        Folder folder = null;
        if (request.getFolderId() != null && !request.getFolderId().isEmpty()) {
            folder = folderRepository.findById(request.getFolderId())
                    .orElseThrow(() -> new RuntimeException("Error: Folder not found."));
            if (!folder.getProjectId().equals(project.getId())) {
                return ResponseEntity.badRequest()
                        .body("Error: Folder does not belong to this project.");
            }
        }

        try {
            // Decode base64 → bytes
            byte[] fileBytes = Base64.getDecoder().decode(request.getData());

            FileEntity file = new FileEntity();
            file.setName(request.getName());
            file.setDisplayName(request.getDisplayName() != null
                    ? request.getDisplayName()
                    : request.getName());
            file.setMimeType(request.getMimeType());
            file.setExtension(request.getExtension());
            file.setSize(request.getSize() != null
                    ? request.getSize()
                    : (long) fileBytes.length);
            file.setWidth(request.getWidth());
            file.setHeight(request.getHeight());
            file.setPageCount(request.getPageCount());
            file.setIsPublic(request.getIsPublic() != null ? request.getIsPublic() : false);
            file.setData(fileBytes);
            file.setUser(user);
            file.setProject(project);
            file.setFolder(folder);
            file.setFileType(detectFileType(request.getMimeType()));

            // With this:
            if (request.getThumbnailData() != null && !request.getThumbnailData().isEmpty()) {
                byte[] rawThumb = Base64.getDecoder().decode(request.getThumbnailData());
                file.setThumbnailData(resizeToThumbnail(rawThumb, request.getMimeType()));
            } else if (file.getFileType() == FileEntity.FileType.IMAGE) {
                // Auto-generate 20x20 thumbnail from the image itself
                file.setThumbnailData(resizeToThumbnail(fileBytes, request.getMimeType()));
            }
            FileEntity saved = fileRepository.save(file);

            // Return Map — avoids lazy load serialization error
            Map<String, Object> response = new HashMap<>();
            response.put("id", saved.getId());
            response.put("name", saved.getName());
            response.put("displayName", saved.getDisplayName());
            response.put("mimeType", saved.getMimeType());
            response.put("extension", saved.getExtension());
            response.put("size", saved.getSize());
            response.put("fileType", saved.getFileType());
            response.put("status", saved.getStatus());
            response.put("isPublic", saved.getIsPublic());
            response.put("width", saved.getWidth());
            response.put("height", saved.getHeight());
            response.put("projectId", request.getProjectId());
            response.put("folderId", request.getFolderId());
            response.put("userId", user.getId());
            response.put("createdAt", saved.getCreatedAt());

            return new ResponseEntity<>(response, HttpStatus.CREATED);

        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest()
                    .body("Error: Invalid base64 data. " + e.getMessage());
        }
    }
// FileController.java — change resizeTo20x20 to resizeToThumbnail
private byte[] resizeToThumbnail(byte[] imageBytes, String mimeType) {
    try {
        BufferedImage original = ImageIO.read(new ByteArrayInputStream(imageBytes));
        if (original == null) return imageBytes;

        boolean isPng = mimeType != null && mimeType.toLowerCase().contains("png");
        String format = isPng ? "png" : "jpg";
        int imageType = isPng ? BufferedImage.TYPE_INT_ARGB : BufferedImage.TYPE_INT_RGB;

        // ✅ 120x120 instead of 20x20
        BufferedImage resized = new BufferedImage(120, 120, imageType);
        Graphics2D g = resized.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.setRenderingHint(RenderingHints.KEY_RENDERING,
                RenderingHints.VALUE_RENDER_QUALITY);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON);

        if (!isPng) {
            g.setColor(java.awt.Color.WHITE);
            g.fillRect(0, 0, 120, 120);
        }

        g.drawImage(original, 0, 0, 120, 120, null);
        g.dispose();

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(resized, format, out);
        return out.toByteArray();

    } catch (IOException e) {
        return imageBytes;
    }
}

    private byte[] resizeTo20x20(byte[] imageBytes, String mimeType) {
        try {
            BufferedImage original = ImageIO.read(new ByteArrayInputStream(imageBytes));
            if (original == null)
                return imageBytes; // not a readable image, store as-is

            BufferedImage resized = new BufferedImage(20, 20, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = resized.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.setRenderingHint(RenderingHints.KEY_RENDERING,
                    RenderingHints.VALUE_RENDER_QUALITY);
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            g.drawImage(original, 0, 0, 20, 20, null);
            g.dispose();
            boolean isPng = mimeType != null && mimeType.toLowerCase().contains("png");
            String format = isPng ? "png" : "jpg";
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            ImageIO.write(resized, format, out);
            return out.toByteArray();

        } catch (IOException e) {
            return imageBytes; // fallback: store original bytes
        }
    }

    // POST /api/files/thumbnail — get thumbnail by file id via JSON body
    @PostMapping(value = "/thumbnail", consumes = "application/json")
    public ResponseEntity<?> getThumbnail(@RequestBody ThumbnailRequest request) {

        UserDetails userDetails = (UserDetails) SecurityContextHolder.getContext()
                .getAuthentication().getPrincipal();

        FileEntity file = fileRepository.findById(request.getId())
                .orElseThrow(() -> new RuntimeException("File not found"));

        // Security check: ensure the user owns the file
        if (!file.getUser().getUsername().equals(userDetails.getUsername())) {
            return new ResponseEntity<>("Not authorized.", HttpStatus.FORBIDDEN);
        }

        // Optional: ensure file belongs to the specified project
        if (request.getProjectId() != null && !file.getProject().getId().equals(request.getProjectId())) {
            return ResponseEntity.badRequest()
                    .body("Error: File does not belong to the specified project.");
        }

        // Optional: ensure file belongs to the specified folder
        if (request.getFolderId() != null) {
            if (file.getFolder() == null || !file.getFolder().getId().equals(request.getFolderId())) {
                return ResponseEntity.badRequest()
                        .body("Error: File does not belong to the specified folder.");
            }
        }

        if (file.getThumbnailData() == null) {
            return ResponseEntity.notFound().build();
        }

        Map<String, Object> response = new HashMap<>();
        response.put("id", file.getId());
        response.put("name", file.getName());
        response.put("type", (file.getMimeType() != null && file.getMimeType().contains("png"))
                ? "image/png"
                : "image/jpeg");
        response.put("thumbnail", Base64.getEncoder().encodeToString(file.getThumbnailData()));

        return ResponseEntity.ok(response);
    }

    // POST /api/files/folder — list files in folder
    @PostMapping(value = "/folder", consumes = "application/json")
    public ResponseEntity<?> getFilesByFolder(@RequestBody FolderFilesRequest request) {

        UserDetails userDetails = (UserDetails) SecurityContextHolder.getContext()
                .getAuthentication().getPrincipal();
        User user = userRepository.findByUsername(userDetails.getUsername())
                .orElseThrow(() -> new RuntimeException("Error: User not found."));

        Folder folder = folderRepository.findById(request.getFolderId())
                .orElseThrow(() -> new RuntimeException("Error: Folder not found."));

        Project project = projectRepository.findById(folder.getProjectId())
                .orElseThrow(() -> new RuntimeException("Error: Project not found."));

        if (!project.getUser().getId().equals(user.getId())) {
            return new ResponseEntity<>("Not authorized.", HttpStatus.FORBIDDEN);
        }

        List<FileEntity> files = fileRepository.findByUserIdAndProjectIdAndFolderId(request.getUserId(),
                request.getProjectId(), request.getFolderId());

        if (request.getProjectId() != null) {
            files = files.stream()
                    .filter(f -> f.getProject().getId().equals(request.getProjectId()))
                    .toList();
        }

        List<Map<String, Object>> result = files.stream().map(f -> {
            Map<String, Object> map = new HashMap<>();
            map.put("id", f.getId());
            map.put("name", f.getName());
            map.put("displayName", f.getDisplayName());
            map.put("mimeType", f.getMimeType());
            map.put("extension", f.getExtension());
            map.put("size", f.getSize());
            map.put("fileType", f.getFileType());
            map.put("status", f.getStatus());
            map.put("createdAt", f.getCreatedAt());
            map.put("thumbnail", f.getThumbnailData() != null
                    ? Base64.getEncoder().encodeToString(f.getThumbnailData())
                    : null);
            return map;
        }).toList();

        return ResponseEntity.ok(result);
    }

    public static class FolderFilesRequest {
        private Long userId;
        private String folderId;
        private Long projectId;

        public Long getUserId() {
            return userId;
        }

        public void setUserId(Long userId) {
            this.userId = userId;
        }

        public String getFolderId() {
            return folderId;
        }

        public void setFolderId(String folderId) {
            this.folderId = folderId;
        }

        public Long getProjectId() {
            return projectId;
        }

        public void setProjectId(Long projectId) {
            this.projectId = projectId;
        }
    }

    // GET /api/files/{id}/data — download raw file bytes
    @GetMapping("/{id}/data")
    public ResponseEntity<byte[]> getFileData(@PathVariable String id) {
        FileEntity file = fileRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("File not found"));
        if (file.getData() == null)
            return ResponseEntity.notFound().build();

        return ResponseEntity.ok()
                .header("Content-Type", file.getMimeType() != null
                        ? file.getMimeType()
                        : "application/octet-stream")
                .header("Content-Disposition",
                        "inline; filename=\"" + file.getName() + "\"")
                .body(file.getData());
    }

    // GET /api/files/{id}/base64 — get file as base64 JSON
    @GetMapping("/{id}/base64")
    public ResponseEntity<?> getFileAsBase64(@PathVariable String id) {
        FileEntity file = fileRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("File not found"));
        if (file.getData() == null)
            return ResponseEntity.notFound().build();

        Map<String, Object> response = new HashMap<>();
        response.put("id", file.getId());
        response.put("name", file.getName());
        response.put("mimeType", file.getMimeType());
        response.put("data", Base64.getEncoder().encodeToString(file.getData()));
        return ResponseEntity.ok(response);
    }

    // DELETE /api/files/{id}
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteFile(@PathVariable String id) {
        UserDetails userDetails = (UserDetails) SecurityContextHolder.getContext()
                .getAuthentication().getPrincipal();
        FileEntity file = fileRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("File not found"));
        if (!file.getUser().getUsername().equals(userDetails.getUsername())) {
            return new ResponseEntity<>("Not authorized.", HttpStatus.FORBIDDEN);
        }
        fileRepository.delete(file);
        return ResponseEntity.noContent().build();
    }

    // ── Helpers ──────────────────────────────────────────────────────────

    private FileEntity.FileType detectFileType(String mimeType) {
        if (mimeType == null)
            return FileEntity.FileType.OTHER;
        if (mimeType.startsWith("image/"))
            return FileEntity.FileType.IMAGE;
        if (mimeType.startsWith("video/"))
            return FileEntity.FileType.VIDEO;
        if (mimeType.startsWith("audio/"))
            return FileEntity.FileType.AUDIO;
        if (mimeType.contains("pdf") || mimeType.contains("word") ||
                mimeType.contains("sheet") || mimeType.startsWith("text/"))
            return FileEntity.FileType.DOCUMENT;
        return FileEntity.FileType.OTHER;
    }

    // ── Request DTO ───────────────────────────────────────────────────────

    public static class FileUploadRequest {
        private String name;
        private String displayName;
        private String mimeType;
        private String extension;
        private Long size;
        private Integer width;
        private Integer height;
        private Integer pageCount;
        private Boolean isPublic;
        private String folderId;
        private Long projectId;
        private String data; // base64 encoded file
        private String thumbnailData; // base64 encoded thumbnail (optional)

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public String getDisplayName() {
            return displayName;
        }

        public void setDisplayName(String displayName) {
            this.displayName = displayName;
        }

        public String getMimeType() {
            return mimeType;
        }

        public void setMimeType(String mimeType) {
            this.mimeType = mimeType;
        }

        public String getExtension() {
            return extension;
        }

        public void setExtension(String extension) {
            this.extension = extension;
        }

        public Long getSize() {
            return size;
        }

        public void setSize(Long size) {
            this.size = size;
        }

        public Integer getWidth() {
            return width;
        }

        public void setWidth(Integer width) {
            this.width = width;
        }

        public Integer getHeight() {
            return height;
        }

        public void setHeight(Integer height) {
            this.height = height;
        }

        public Integer getPageCount() {
            return pageCount;
        }

        public void setPageCount(Integer pageCount) {
            this.pageCount = pageCount;
        }

        public Boolean getIsPublic() {
            return isPublic;
        }

        public void setIsPublic(Boolean isPublic) {
            this.isPublic = isPublic;
        }

        public String getFolderId() {
            return folderId;
        }

        public void setFolderId(String folderId) {
            this.folderId = folderId;
        }

        public Long getProjectId() {
            return projectId;
        }

        public void setProjectId(Long projectId) {
            this.projectId = projectId;
        }

        public String getData() {
            return data;
        }

        public void setData(String data) {
            this.data = data;
        }

        public String getThumbnailData() {
            return thumbnailData;
        }

        public void setThumbnailData(String thumbnailData) {
            this.thumbnailData = thumbnailData;
        }
    }

    public static class ThumbnailRequest {
        private String id;
        private Long projectId;
        private String folderId;

        public String getId() {
            return id;
        }

        public void setId(String id) {
            this.id = id;
        }

        public Long getProjectId() {
            return projectId;
        }

        public void setProjectId(Long projectId) {
            this.projectId = projectId;
        }

        public String getFolderId() {
            return folderId;
        }

        public void setFolderId(String folderId) {
            this.folderId = folderId;
        }
    }
}