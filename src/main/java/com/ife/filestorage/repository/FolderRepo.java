package com.ife.filestorage.repository;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;


import com.ife.filestorage.model.Folders;
import com.ife.filestorage.model.Users;

public interface  FolderRepo extends JpaRepository<Folders, Long> {
    
    
    List<Folders> findByUser(Users user);
    boolean existsByUserId(Long userId);
    boolean existsByFolderName(String folderName);
    
    List<Folders> findByCreatedAtBetween(LocalDateTime start, LocalDateTime end);
    List<Folders> findByCreatedAtBetweenAndUserId(LocalDateTime start, LocalDateTime end, Long userId);

    @Query("SELECT f FROM Folders f WHERE LOWER(f.folderName) LIKE LOWER(CONCAT('%', :keyword, '%')) ")
    List<Folders> searchByKeyword(@Param("keyword") String keyword);

    @Query("SELECT f FROM Folders f WHERE LOWER(f.folderName) LIKE LOWER(CONCAT('%', :keyword, '%')) AND f.user.id = :userId")
    List<Folders> searchByKeywordAndUser(@Param("keyword") String keyword, @Param("userId") Long userId);

}
