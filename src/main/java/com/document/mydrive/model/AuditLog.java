package com.document.mydrive.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "audit_logs")
public class AuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String action;

    @Column(length = 1000)
    private String details;

    private LocalDateTime timestamp;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private User user;

    // Identity & Context
    @Column(name = "ip_address", length = 45)
    private String ipAddress;

    @Column(name = "user_agent", length = 500)
    private String userAgent;

    @Column(name = "session_id", length = 100)
    private String sessionId;

    // What Changed
    @Column(name = "entity_type", length = 50)
    private String entityType;   // e.g. "FILE", "FOLDER", "USER"

    @Column(name = "entity_id")
    private Long entityId;


    // Action Outcome
    @Enumerated(EnumType.STRING)
    @Column(name = "status", length = 20)
    private AuditStatus status;

    @Column(name = "error_message", length = 500)
    private String errorMessage;

    // Request Tracing
    @Column(name = "request_id", length = 100)
    private String requestId;

    @Column(name = "username", length = 100)
    private String username;

    @Column(name = "firstname", length = 100)
    private String firstname;

    @Column(name = "lastname", length = 100)
    private String lastname;

    @Column(name = "endpoint", length = 255)
    private String endpoint;

    @Column(name = "http_method", length = 10)
    private String httpMethod;   // GET, POST, PUT, DELETE

    public enum AuditStatus {
        SUCCESS, FAILED, UNAUTHORIZED
    }

    // ── Constructors ──────────────────────────────────────────────

    public AuditLog() {
    }

    // Basic constructor (backward compatible)
    public AuditLog(String action, String details, User user) {
        this.action = action;
        this.details = details;
        this.user = user;
        this.timestamp = LocalDateTime.now();
        this.status = AuditStatus.SUCCESS;
    }

    // Full constructor
    public AuditLog(String action, String details, User user,
                    String ipAddress, String userAgent, String sessionId,
                    String entityType, Long entityId,
                    String oldValue, String newValue,
                    AuditStatus status, String errorMessage,
                    String requestId, String endpoint, String httpMethod) {
        this.action = action;
        this.details = details;
        this.user = user;
        this.timestamp = LocalDateTime.now();
        this.ipAddress = ipAddress;
        this.userAgent = userAgent;
        this.sessionId = sessionId;
        this.entityType = entityType;
        this.entityId = entityId;
        this.status = status;
        this.errorMessage = errorMessage;
        this.requestId = requestId;
        this.endpoint = endpoint;
        this.httpMethod = httpMethod;
    }

    // ── Getters & Setters ─────────────────────────────────────────

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getAction() { return action; }
    public void setAction(String action) { this.action = action; }

    public String getDetails() { return details; }
    public void setDetails(String details) { this.details = details; }

    public LocalDateTime getTimestamp() { return timestamp; }
    public void setTimestamp(LocalDateTime timestamp) { this.timestamp = timestamp; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    
    public String getFirstname() { return firstname; }
    public void setFirstname(String firstname) { this.firstname = firstname; }

    public String getLastname() { return lastname; }
    public void setLastname(String lastname) { this.lastname = lastname; }
    
    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }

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

    public AuditStatus getStatus() { return status; }
    public void setStatus(AuditStatus status) { this.status = status; }

    public String getErrorMessage() { return errorMessage; }
    public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }

    public String getRequestId() { return requestId; }
    public void setRequestId(String requestId) { this.requestId = requestId; }

    public String getEndpoint() { return endpoint; }
    public void setEndpoint(String endpoint) { this.endpoint = endpoint; }

    public String getHttpMethod() { return httpMethod; }
    public void setHttpMethod(String httpMethod) { this.httpMethod = httpMethod; }
}