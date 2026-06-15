package com.document.mydrive.controller;

import com.document.mydrive.model.RaiseRequest;
import com.document.mydrive.model.User;
import com.document.mydrive.repository.RaiseRequestRepository;
import com.document.mydrive.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@CrossOrigin(origins = "*", maxAge = 3600)
@RestController
@RequestMapping("/api/raise-requests")
public class RaiseRequestController {

    private static final Logger logger = LoggerFactory.getLogger(RaiseRequestController.class);

    @Autowired
    RaiseRequestRepository raiseRequestRepository;

    @Autowired
    UserRepository userRepository;

    @PostMapping
    public ResponseEntity<?> createRequest(@RequestBody CreateRequestPayload payload) {
        UserDetails userDetails = (UserDetails) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        User fromUser = userRepository.findByUsername(userDetails.getUsername())
                .orElseThrow(() -> new RuntimeException("Error: Current user not found."));

        if (payload.getToUserId() == null) {
            return ResponseEntity.badRequest().body("Error: toUserId is required.");
        }
        Long toUserId = payload.getToUserId();

        User toUser = userRepository.findById(toUserId)
                .orElseThrow(() -> new RuntimeException("Error: Recipient user not found."));

        if (fromUser.getId().equals(toUserId)) {
            return ResponseEntity.badRequest().body("Error: You cannot send a request to yourself.");
        }

        RaiseRequest request = new RaiseRequest(fromUser, toUser);
        request.setDescription(payload.getDescription());

        return new ResponseEntity<>(raiseRequestRepository.save(request), HttpStatus.CREATED);
    }

    @GetMapping("/sent")
    public ResponseEntity<List<RaiseRequest>> getSentRequests() {
        UserDetails userDetails = (UserDetails) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        User user = userRepository.findByUsername(userDetails.getUsername())
                .orElseThrow(() -> new RuntimeException("Error: User not found."));
        return ResponseEntity.ok(raiseRequestRepository.findByFromUserId(user.getId()));
    }

    @GetMapping("/received")
    public ResponseEntity<List<RaiseRequest>> getReceivedRequests(
            @RequestParam(required = false) RaiseRequest.RequestStatus status) {
        UserDetails userDetails = (UserDetails) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        User user = userRepository.findByUsername(userDetails.getUsername())
                .orElseThrow(() -> new RuntimeException("Error: User not found."));

        if (status != null) {
            return ResponseEntity.ok(raiseRequestRepository.findByToUserIdAndStatus(user.getId(), status));
        }
        return ResponseEntity.ok(raiseRequestRepository.findByToUserId(user.getId()));
    }

    @PutMapping("/{id}/status")
    public ResponseEntity<?> updateStatus(@PathVariable Long id, @RequestBody Map<String, String> payload) {
        UserDetails userDetails = (UserDetails) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        String statusStr = payload.get("status");
        if (statusStr == null) {
            return ResponseEntity.badRequest().body("Error: status is required.");
        }

        RaiseRequest.RequestStatus newStatus;
        try {
            newStatus = RaiseRequest.RequestStatus.valueOf(statusStr.toUpperCase());
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body("Error: Invalid status value.");
        }

        RaiseRequest request = raiseRequestRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Error: Request not found."));

        // Security logic:
        // 1. Only receiver can Approve/Reject
        // 2. Only sender can Cancel
        if (newStatus == RaiseRequest.RequestStatus.APPROVED || newStatus == RaiseRequest.RequestStatus.REJECTED) {
            if (!request.getToUser().getUsername().equals(userDetails.getUsername())) {
                return new ResponseEntity<>("Error: Only the recipient can approve or reject this request.",
                        HttpStatus.FORBIDDEN);
            }
        } else if (newStatus == RaiseRequest.RequestStatus.CANCELLED) {
            if (!request.getFromUser().getUsername().equals(userDetails.getUsername())) {
                return new ResponseEntity<>("Error: Only the sender can cancel this request.", HttpStatus.FORBIDDEN);
            }
        }

        request.setStatus(newStatus);
        return ResponseEntity.ok(raiseRequestRepository.save(request));
    }

    @GetMapping("/between")
    public ResponseEntity<List<RaiseRequest>> getRequestsBetween(@RequestParam Long fromUserId,
            @RequestParam Long toUserId) {
        return ResponseEntity.ok(raiseRequestRepository.findByFromUserIdAndToUserId(fromUserId, toUserId));
    }

    @GetMapping("/recipient/{toUserId}")
    @Transactional(readOnly = true)
    public ResponseEntity<?> getRequestsByToUserId(@PathVariable Long toUserId) {
        List<RaiseRequest> requests = raiseRequestRepository.findByToUserIdAndStatus(toUserId,
                RaiseRequest.RequestStatus.PENDING);

        List<Map<String, Object>> response = requests.stream().map(req -> {
            Map<String, Object> map = new HashMap<>();
            map.put("id", req.getId());
            map.put("fromUserId", req.getFromUser().getId());
            map.put("fromUsername", req.getFromUser().getUsername());
            map.put("description", req.getDescription());
            map.put("status", req.getStatus());
            map.put("createdOn", req.getCreatedOn());
            map.put("lastUpdated", req.getLastUpdated());
            return map;
        }).collect(Collectors.toList());

        return ResponseEntity.ok(response);
    }

    public static class CreateRequestPayload {
        private Long toUserId;
        private Long fromUserId;
        private String description;

         public Long getFromUserId() {
            return fromUserId;
        }

        public void setFromUserId(Long fromUserId) {
            this.fromUserId = fromUserId;
        }


        public Long getToUserId() {
            return toUserId;
        }

        public void setToUserId(Long toUserId) {
            this.toUserId = toUserId;
        }

        public String getDescription() {
            return description;
        }

        public void setDescription(String description) {
            this.description = description;
        }
    }
}