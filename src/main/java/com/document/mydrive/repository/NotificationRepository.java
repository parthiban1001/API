package com.document.mydrive.repository;

import com.document.mydrive.model.Notification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Repository
public interface NotificationRepository extends JpaRepository<Notification, Long> {
    
    List<Notification> findByToUserIdOrderByCreatedAtDesc(Long userId);

    List<Notification> findByToUserIdAndIsReadFalse(Long userId);
    
    long countByToUserIdAndIsReadFalse(Long userId);

    @Modifying
    @Transactional
    @Query("UPDATE Notification n SET n.isRead = true WHERE n.toUser.id = :userId AND n.isRead = false")
    void markAllAsRead(@Param("userId") Long userId);
}