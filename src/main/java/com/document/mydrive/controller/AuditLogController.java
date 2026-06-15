package com.document.mydrive.controller;

import com.document.mydrive.model.AuditLog;
import com.document.mydrive.model.User;
import com.document.mydrive.repository.AuditLogRepository;
import com.document.mydrive.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@CrossOrigin(origins = "*", maxAge = 3600)
@RestController
@RequestMapping("/api/audit-logs")
public class AuditLogController {

    @Autowired
    AuditLogRepository auditLogRepository;

    @Autowired
    UserRepository userRepository;

    @GetMapping
    public ResponseEntity<?> getAuditLogs(@RequestParam(defaultValue = "0") int page,
                                          @RequestParam(defaultValue = "20") int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("timestamp").descending());
        List<AuditLog> logs = auditLogRepository.findAll(pageable).getContent();

        // Transform to response map to avoid recursion/lazy loading issues with User entity
        List<Map<String, Object>> response = logs.stream().map(log -> {
            Map<String, Object> item = new HashMap<>();
            item.put("id", log.getId());
            item.put("action", log.getAction());
            item.put("details", log.getDetails());
            item.put("timestamp", log.getTimestamp());
            item.put("userId", log.getUser() != null ? log.getUser().getId() : null);
            item.put("username", log.getUsername());
            item.put("firstname", log.getFirstname());
            item.put("lastname", log.getLastname());
            item.put("ipAddress", log.getIpAddress());
            item.put("userAgent", log.getUserAgent());
            item.put("sessionId", log.getSessionId());
            item.put("entityType", log.getEntityType());
            item.put("entityId", log.getEntityId());
            item.put("status", log.getStatus());
            item.put("errorMessage", log.getErrorMessage());
            item.put("requestId", log.getRequestId());
            item.put("endpoint", log.getEndpoint());
            item.put("httpMethod", log.getHttpMethod());
            return item;
        }).collect(Collectors.toList());

        return ResponseEntity.ok(response);
    }

    @PostMapping
    public ResponseEntity<?> createAuditLog(@RequestBody AuditLogRequest request) {
        UserDetails userDetails = (UserDetails) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        User user = userRepository.findByUsername(userDetails.getUsername())
                .orElseThrow(() -> new RuntimeException("Error: User not found."));

        AuditLog log = new AuditLog(request.getAction(), request.getDetails(), user);
        log.setUsername(user.getUsername());
        log.setFirstname(user.getFirstname());
        log.setLastname(user.getLastname());
        log.setIpAddress(request.getIpAddress());
        log.setUserAgent(request.getUserAgent());
        log.setSessionId(request.getSessionId());
        log.setEntityType(request.getEntityType());
        log.setEntityId(request.getEntityId());
        if (request.getStatus() != null) log.setStatus(request.getStatus());
        log.setErrorMessage(request.getErrorMessage());
        log.setRequestId(request.getRequestId());
        log.setEndpoint(request.getEndpoint());
        log.setHttpMethod(request.getHttpMethod());

        // Ensure timestamp is set
        if (log.getTimestamp() == null) {
            log.setTimestamp(LocalDateTime.now());
        }
        
        auditLogRepository.save(log);

        return ResponseEntity.ok(Map.of("message", "Audit log created successfully."));
    }

    public static class AuditLogRequest {
        private String action;
        private String details;
        private String ipAddress;
        private String userAgent;
        private String sessionId;
        private String entityType;
        private Long entityId;
        private AuditLog.AuditStatus status;
        private String errorMessage;
        private String requestId;
        private String endpoint;
        private String httpMethod;

        public String getAction() { return action; }
        public void setAction(String action) { this.action = action; }
        public String getDetails() { return details; }
        public void setDetails(String details) { this.details = details; }

        public String getIpAddress() { return ipAddress; }
        public void setIpAddress(String ipAddress) { this.ipAddress = ipAddress; }
        public String getUserAgent() { return userAgent; }
        public void setUserAgent(String userAgent) { this.userAgent = userAgent; }
        public String getSessionId() { return sessionId; }
        public void setSessionId(String sessionId) { this.sessionId = sessionId; }
        public String getEntityType() { return entityType; }
        public void setEntityType(String entityType) { this.entityType = entityType; }
        public Long getEntityId() { return entityId; }
        public void setEntityId(Long entityId) { this.entityId = entityId; }
        public AuditLog.AuditStatus getStatus() { return status; }
        public void setStatus(AuditLog.AuditStatus status) { this.status = status; }
        public String getErrorMessage() { return errorMessage; }
        public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }
        public String getRequestId() { return requestId; }
        public void setRequestId(String requestId) { this.requestId = requestId; }
        public String getEndpoint() { return endpoint; }
        public void setEndpoint(String endpoint) { this.endpoint = endpoint; }
        public String getHttpMethod() { return httpMethod; }
        public void setHttpMethod(String httpMethod) { this.httpMethod = httpMethod; }
    }
}