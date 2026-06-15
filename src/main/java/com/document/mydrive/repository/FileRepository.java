package com.document.mydrive.repository;

import com.document.mydrive.model.FileEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface FileRepository extends JpaRepository<FileEntity, String> {
    List<FileEntity> findByFolderId(String folderId);
    List<FileEntity> findByProjectId(Long projectId);
    @Query("SELECT f FROM FileEntity f WHERE f.user.id = :userId AND f.project.id = :projectId AND f.folder.id = :folderId")
    List<FileEntity> findByUserIdAndProjectIdAndFolderId(
        @Param("userId") Long userId,
        @Param("projectId") Long projectId,
        @Param("folderId") String folderId
    );

    long countByFolderId(String folderId);

}