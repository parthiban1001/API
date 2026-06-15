package com.document.mydrive.controller;

import com.document.mydrive.model.Notification;
import com.document.mydrive.model.User;
import com.document.mydrive.repository.NotificationRepository;
import com.document.mydrive.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@CrossOrigin(origins = "*", maxAge = 3600)
@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    @Autowired
    NotificationRepository notificationRepository;

    @Autowired
    UserRepository userRepository;

    @GetMapping
    public ResponseEntity<?> getMyNotifications() {
        User user = getCurrentUser();
        List<Notification> notifications = notificationRepository.findByToUserIdOrderByCreatedAtDesc(user.getId());

        List<Map<String, Object>> response = notifications.stream().map(n -> {
            Map<String, Object> map = new HashMap<>();
            map.put("id", n.getId());
            map.put("message", n.getMessage());
            map.put("type", n.getType());
            map.put("isRead", n.isRead());
            map.put("fromUserId", n.getFromUser() != null ? n.getFromUser().getId() : null);
            map.put("fromUsername", n.getFromUser() != null ? n.getFromUser().getUsername() : null);
            map.put("toUserId", n.getToUser() != null ? n.getToUser().getId() : null);
            map.put("toUsername", n.getToUser() != null ? n.getToUser().getUsername() : null);
            map.put("createdAt", n.getCreatedAt());
            return map;
        }).collect(Collectors.toList());

        return ResponseEntity.ok(response);
    }

    @GetMapping("/unread-count")
    public ResponseEntity<?> getUnreadCount() {
        User user = getCurrentUser();
        long count = notificationRepository.countByToUserIdAndIsReadFalse(user.getId());
        return ResponseEntity.ok(Map.of("unreadCount", count));
    }

    @PutMapping("/{id}/read")
    public ResponseEntity<?> markAsRead(@PathVariable Long id) {
        Notification notification = notificationRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Error: Notification not found."));

        User user = getCurrentUser();
        if (!notification.getToUser().getId().equals(user.getId())) {
            return new ResponseEntity<>("Error: Unauthorized.", HttpStatus.FORBIDDEN);
        }

        notification.setRead(true);
        notificationRepository.save(notification);
        return ResponseEntity.ok(Map.of("message", "Notification marked as read."));
    }

    @GetMapping("/user/{toUserId}")
    public ResponseEntity<?> getNotificationsByUser(@PathVariable Long toUserId) {
        List<Notification> notifications = notificationRepository
                .findByToUserIdOrderByCreatedAtDesc(toUserId);

        List<Map<String, Object>> response = notifications.stream().map(n -> {
            Map<String, Object> map = new HashMap<>();
            map.put("id", n.getId());
            map.put("message", n.getMessage());
            map.put("type", n.getType());
            map.put("isRead", n.isRead());
            map.put("fromUserId", n.getFromUser() != null ? n.getFromUser().getId() : null);
            map.put("fromUsername", n.getFromUser() != null ? n.getFromUser().getUsername() : null);
            map.put("toUserId", n.getToUser() != null ? n.getToUser().getId() : null);
            map.put("toUsername", n.getToUser() != null ? n.getToUser().getUsername() : null);
            map.put("createdAt", n.getCreatedAt());
            return map;
        }).collect(Collectors.toList());

        return ResponseEntity.ok(response);
    }

    @PutMapping("/read-all")
    public ResponseEntity<?> markAllAsRead() {
        User user = getCurrentUser();
        notificationRepository.markAllAsRead(user.getId());
        return ResponseEntity.ok(Map.of("message", "All notifications marked as read."));
    }

    @PostMapping
    public ResponseEntity<?> createNotification(@RequestBody NotificationRequest request) {
        User fromUser = getCurrentUser();

        if (request.getToUserId() == null) {
            return ResponseEntity.badRequest().body("Error: toUserId is required.");
        }

        User toUser = userRepository.findById(request.getToUserId())
                .orElseThrow(() -> new RuntimeException("Error: Recipient user not found."));

        Notification notification = new Notification(
                fromUser,
                toUser,
                request.getMessage(),
                request.getType());

        Notification saved = notificationRepository.save(notification);

        Map<String, Object> response = new HashMap<>();
        response.put("id", saved.getId());
        response.put("message", saved.getMessage());
        response.put("type", saved.getType());
        response.put("isRead", saved.isRead());
        response.put("fromUserId", saved.getFromUser().getId());
        response.put("fromUsername", saved.getFromUser().getUsername());
        response.put("toUserId", saved.getToUser().getId());
        response.put("toUsername", saved.getToUser().getUsername());
        response.put("createdAt", saved.getCreatedAt());
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    private User getCurrentUser() {
        UserDetails userDetails = (UserDetails) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        return userRepository.findByUsername(userDetails.getUsername())
                .orElseThrow(() -> new RuntimeException("Error: User not found."));
    }

    public static class NotificationRequest {
        private Long toUserId;
        private String message;
        private Notification.NotificationType type;
        private Long fromUserId;

        public Long getToUserId() {
            return toUserId;
        }

        public void setToUserId(Long toUserId) {
            this.toUserId = toUserId;
        }

        public String getMessage() {
            return message;
        }

        public void setMessage(String message) {
            this.message = message;
        }

        public Notification.NotificationType getType() {
            return type;
        }

        public void setType(Notification.NotificationType type) {
            this.type = type;
        }

        public Long getFromUserId() {
            return fromUserId;
        }

        public void setFromUserId(Long fromUserId) {
            this.fromUserId = fromUserId;
        }
    }
}