package com.ife.filestorage.repository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.ife.filestorage.model.Files;


public interface  FileRepo extends JpaRepository<Files, Long> {
    
    
  
   
    List<Files> findByFileSizeBetweenAndUserId(Long minSize, Long maxSize, Long userId);
    List<Files> findByCreatedAtBetweenAndUserId(LocalDateTime start, LocalDateTime end, Long userId);
    List<Files> findByFileSizeBetween(Long minSize, Long maxSize);
    List<Files> findByCreatedAtBetween(LocalDateTime start, LocalDateTime end);
    List<Files> findByUserId(Long userId);
    boolean existsByFileNameAndUserId(String fileName, Long userId);
    List<Files> findByFolderId(Long folderId);

    @Query("SELECT DISTINCT f.fileType FROM Files f")
    List<String> findDistinctFileTypes();

    @Query("SELECT DISTINCT f.fileType FROM Files f WHERE f.user.id = :userId")
    List<String> findDistinctFileTypesAndUser(@Param("userId") Long userId);

    @Query("SELECT f FROM Files f WHERE LOWER(f.fileName) LIKE LOWER(CONCAT('%', :keyword, '%')) ")
    List<Files> searchByKeyword(@Param("keyword") String keyword);

    @Query("SELECT f FROM Files f WHERE LOWER(f.fileName) LIKE LOWER(CONCAT('%', :keyword, '%')) AND f.user.id = :userId")
    List<Files> searchByKeywordAndUser(@Param("keyword") String keyword, @Param("userId") Long userId);

    @Query("SELECT f FROM Files f WHERE f.fileType LIKE %:fileType% AND f.user.id = :userId")
    List<Files> findByFileTypeAndUserId(@Param("fileType") String fileType, @Param("userId") Long userId);

    @Query("SELECT f FROM Files f WHERE f.fileType LIKE %:fileType% ")
    List<Files> findByFileType(@Param("fileType") String fileType);


    @Query("SELECT SUM(f.fileSize) FROM Files f WHERE f.user.id = :userId ")
    Object[] getUserStorage(@Param("userId") Long userId);

    @Query("SELECT COUNT(f) FROM Files f WHERE f.user.id = :userId ")
    int getUserFileCount(@Param("userId") Long userId);


    @Query("SELECT SUM(f.fileSize) FROM Files f")
    Object[] getTotalStorage();

    @Query("SELECT COUNT(f) FROM Files f")
    int getTotalFileCount();



    

    @Query("SELECT f.user.id, f.user.firstName, f.user.lastName, SUM(f.fileSize) "
            + "FROM Files f GROUP BY f.user.id, f.user.firstName, f.user.lastName")
    List<Object[]> getStoragePerUser();





}
