package com.document.mydrive.repository;

import com.document.mydrive.model.Folder;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface FolderRepository extends JpaRepository<Folder, String> {

    // Using LEFT JOIN FETCH ensures that the 'files' collection is loaded in the same query,
    // preventing the N+1 problem when we calculate the file count in the DTO.
    // DISTINCT is used to avoid duplicate Folder entities in the result.
    @Query("SELECT DISTINCT f FROM Folder f LEFT JOIN FETCH f.files WHERE f.project.id = :projectId")
    List<Folder> findByProjectId(@Param("projectId") Long projectId);

    @Query("SELECT CASE WHEN COUNT(f) > 0 THEN TRUE ELSE FALSE END " +
           "FROM Folder f WHERE f.project.id = :projectId AND f.name = :name AND f.user.id = :userId")
    boolean existsByProjectIdAndNameAndUserId(@Param("projectId") Long projectId,
                                              @Param("name") String name,
                                              @Param("userId") Long userId);

    @Query("SELECT f FROM Folder f WHERE f.project.id = :projectId AND f.name = :name")
    Optional<Folder> findByProjectIdAndName(@Param("projectId") Long projectId,
                                            @Param("name") String name);

    @Query("SELECT COALESCE(MAX(CAST(SUBSTRING(f.id, 4) AS int)), 0) FROM Folder f")
    int findMaxFolderNumber();
}