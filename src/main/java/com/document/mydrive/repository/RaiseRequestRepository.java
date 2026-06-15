package com.document.mydrive.repository;

import com.document.mydrive.model.RaiseRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface RaiseRequestRepository extends JpaRepository<RaiseRequest, Long> {
    List<RaiseRequest> findByFromUserId(Long fromUserId);
    List<RaiseRequest> findByToUserId(Long toUserId);
    List<RaiseRequest> findByToUserIdAndStatus(Long toUserId, RaiseRequest.RequestStatus status);

    @Query("SELECT r FROM RaiseRequest r WHERE (r.fromUser.id = :fromUserId AND r.toUser.id = :toUserId) OR (r.fromUser.id = :toUserId AND r.toUser.id = :fromUserId)")
    List<RaiseRequest> findByFromUserIdAndToUserId(
        @Param("fromUserId") Long fromUserId, 
        @Param("toUserId") Long toUserId
    );
}