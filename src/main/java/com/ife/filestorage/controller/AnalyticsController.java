package com.ife.filestorage.controller;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ife.filestorage.model.Users;
import com.ife.filestorage.repository.FileRepo;

@RestController
@RequestMapping("/api/analytics")
public class AnalyticsController {
    @Autowired
    FileRepo fileRepo;


    @GetMapping("/user")
    public ResponseEntity<?> getUserAnalytics(Authentication auth) {
        Users user = (Users) auth.getPrincipal();
        Long userId = user.getId();

        // Fetch storage and file count
        Object[] totalStorage = fileRepo.getUserStorage(userId);
        int fileCount = fileRepo.getUserFileCount(userId);

        // Fetch breakdown by file type
        List<String> fileTypes = fileRepo.findDistinctFileTypesAndUser(user.getId());
        

        return ResponseEntity.ok(Map.of(
                "error", false,
                "message", "User analytics fetched successfully",
                "data", Map.of(
                        "totalStorage", totalStorage,
                        "fileCount", fileCount,
                        "fileTypes", fileTypes
                )
        ));
    }

    @GetMapping("/admin")
    public ResponseEntity<?> getAdminAnalytics(Authentication auth) {
        Users user = (Users) auth.getPrincipal();
        if(!user.getRole().equals("ADMIN")) {
            return ResponseEntity.status(403).body(Map.of(
                "error", true,
                "message", "Access denied",
                "data", null
            ));
        }

        // Fetch total storage and file count
        Object[] totalStorage = fileRepo.getTotalStorage();
        int totalFileCount = fileRepo.getTotalFileCount();

        // Fetch breakdown by file type
        List<String> fileTypes = fileRepo.findDistinctFileTypes();

        List<Map<String, Object>> storageByUser = fileRepo.getStoragePerUser().stream().map(record -> Map.of(
            "userId", record[0],
            "firstName", record[1],
            "lastName", record[2],
            "totalStorage", record[3]
        )).toList();

        

        return ResponseEntity.ok(Map.of(
                "error", false,
                "message", "Admin analytics fetched successfully",
                "data", Map.of(
                        "totalStorage", totalStorage,
                        "totalFileCount", totalFileCount,
                        "fileTypeBreakdown", fileTypes,
                        "storageByUser", storageByUser
                )
        ));
    }

    
}


