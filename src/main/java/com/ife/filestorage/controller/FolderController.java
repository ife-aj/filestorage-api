package com.ife.filestorage.controller;


import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.ife.filestorage.dto.FolderRequest;
import com.ife.filestorage.dto.renameRequest;
import com.ife.filestorage.model.Files;
import com.ife.filestorage.model.Folders;
import com.ife.filestorage.model.Users;
import com.ife.filestorage.repository.FileRepo;
import com.ife.filestorage.repository.FolderRepo;

@RestController
@RequestMapping("/api/folders")
public class FolderController {
    @Autowired
    private FolderRepo folderRepo;

    @Autowired
    private FileRepo fileRepo;


    @PostMapping("/create")
    public ResponseEntity<?> createFolder(@RequestBody FolderRequest folderRequest, Authentication authentication) {
        Users currentUser = (Users) authentication.getPrincipal();
        if(folderRepo.existsByUserId(currentUser.getId())) {
            if(folderRepo.existsByFolderName(folderRequest.getFolderName())) {
                return ResponseEntity.badRequest().body(Map.of(
                "error", true,
                "message", "Folder with the same name already exists",
                "data", List.of()
            ));
            }
            
        }

        Folders newFolder = new Folders();
        newFolder.setFolderName(folderRequest.getFolderName());
        newFolder.setUser(currentUser);
        newFolder.setCreatedAt(LocalDateTime.now());
        newFolder.setUpdatedAt(LocalDateTime.now());

        folderRepo.save(newFolder);

        return ResponseEntity.ok(Map.of(
            "error", false,
            "message", "Folder created successfully",
            "data", Map.of(
                "id", newFolder.getId(),
                "folderName", newFolder.getFolderName(),
                "ownerId", currentUser.getId(),
                "createdAt", newFolder.getCreatedAt(),
                "updatedAt", newFolder.getUpdatedAt()
            )
        ));
    }

    @GetMapping("/list")
    public ResponseEntity<?> listFolders(Authentication authentication) {
        try {
            Users currentUser = (Users) authentication.getPrincipal();
        List<Folders> folders;
        if(currentUser.getRole().equals("ADMIN")) {
            folders = folderRepo.findAll();
        } else {
            folders = folderRepo.findByUser(currentUser);
        }
        if(folders.isEmpty()) {
            return ResponseEntity.ok(Map.of(
                "error", false,
                "message", "No folders found",
                "data", List.of()
            ));
        }
        return ResponseEntity.ok(Map.of(
            "error", false,
            "message", "Folders retrieved successfully",
            "data", folders.stream().map(folder -> Map.of(
                "id", folder.getId(),
                "folderName", folder.getFolderName(),
                "ownerId", folder.getUser().getId(),
                "createdAt", folder.getCreatedAt(),
                "updatedAt", folder.getUpdatedAt()
            ))
        ));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of(
                "error", true,
                "message", "An error occurred while retrieving folders",
                "data", List.of()
            ));
        }
        
    }

    @PutMapping("/{id}/rename")
    public ResponseEntity<?> renameFolder(@PathVariable Long id, @RequestBody renameRequest folderRequest, Authentication authentication){
        Users currentUser = (Users) authentication.getPrincipal();
        return folderRepo.findById(id).map(folder -> {
            if(!folder.getUser().getId().equals(currentUser.getId())) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of(
                    "error", true,
                    "message", "You do not have permission to rename this folder",
                    "data", List.of()
                ));
            }
            if(folderRepo.existsByUserId(currentUser.getId())) {
                if(folderRepo.existsByFolderName(folderRequest.getNewName())) {
                    return ResponseEntity.badRequest().body(Map.of(
                    "error", true,
                    "message", "Folder with the same name already exists",
                    "data", List.of()
                ));
                }
                
            }
            folder.setFolderName(folderRequest.getNewName());
            folder.setUpdatedAt(LocalDateTime.now());
            folderRepo.save(folder);
            return ResponseEntity.ok(Map.of(
                "error", false,
                "message", "Folder renamed successfully",
                "data", Map.of(
                    "id", folder.getId(),
                    "folderName", folder.getFolderName(),
                    "ownerId", folder.getUser().getId(),
                    "createdAt", folder.getCreatedAt(),
                    "updatedAt", folder.getUpdatedAt()
                )
            ));
        }).orElse(ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of(
            "error", true,
            "message", "Folder not found",
            "data", List.of()
        )));
    }

    @GetMapping("/{id}/files")
    public ResponseEntity<?> getFilesInFolder(@PathVariable Long id, Authentication authentication) {
        Users currentUser = (Users) authentication.getPrincipal();
        return folderRepo.findById(id).map(folder -> {
            if(!folder.getUser().getId().equals(currentUser.getId()) && !currentUser.getRole().equals("ADMIN")) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of(
                    "error", true,
                    "message", "You do not have permission to view files in this folder",
                    "data", List.of()
                ));
            }

            
            List<Files> files = fileRepo.findByFolderId(id);
            if(files.isEmpty()) {
                return ResponseEntity.ok(Map.of(
                    "error", false,
                    "message", "No files found in this folder",
                    "data", List.of()
                ));
            }
            return ResponseEntity.ok(Map.of(
                "error", false,
                "message", "Files retrieved successfully",
                "data", files.stream().map(file -> Map.of(
                    "id", file.getId(),
                    "fileName", file.getFileName(),
                    "fileType", file.getFileType(),
                    "filePath", file.getFilePath(),
                    "fileSize", file.getFileSize(),
                    "createdAt", file.getCreatedAt(),
                    "folderId", file.getFolder() != null ? file.getFolder().getId() : null
                ))
            ));
        }).orElse(ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of(
            "error", true,
            "message", "Folder not found",
            "data", List.of()
        )));
    }



    @DeleteMapping("/{id}/delete")
    public ResponseEntity<?> deleteFolder(@PathVariable Long id, Authentication authentication) {
        Users currentUser = (Users) authentication.getPrincipal();
        return folderRepo.findById(id).map(folder -> {
            if(!folder.getUser().getId().equals(currentUser.getId())) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of(
                    "error", true,
                    "message", "You do not have permission to delete this folder",
                    "data", List.of()
                ));
            }
            folderRepo.delete(folder);
            return ResponseEntity.ok(Map.of(
                "error", false,
                "message", "Folder deleted successfully",
                "data", List.of()
            ));
        }).orElse(ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of(
            "error", true,
            "message", "Folder not found",
            "data", List.of()
        )));
    }
    
    @GetMapping("/search")
    public ResponseEntity<?> searchFolders(@RequestParam String keyword, Authentication authentication) {
        Users currentUser = (Users) authentication.getPrincipal();
        List<Folders> folders;
        if(currentUser.getRole().equals("ADMIN")) {
            folders = folderRepo.searchByKeyword(keyword);
        } else {
            folders = folderRepo.searchByKeywordAndUser(keyword, currentUser.getId());
        }
        if(folders.isEmpty()) {
            return ResponseEntity.ok(Map.of(
                "error", false,
                "message", "No folders found",
                "data", List.of()
            ));
        }
        return ResponseEntity.ok(Map.of(
            "error", false,
            "message", "Folders retrieved successfully",
            "data", folders.stream().map(folder -> Map.of(
                "id", folder.getId(),
                "folderName", folder.getFolderName(),
                "ownerId", folder.getUser().getId(),
                "createdAt", folder.getCreatedAt(),
                "updatedAt", folder.getUpdatedAt()
            ))
        ));
    }

    

    @GetMapping("/date")
    public ResponseEntity<?> filterFoldersByDate(@RequestParam String start, @RequestParam String end, Authentication authentication) {
        Users currentUser = (Users) authentication.getPrincipal();
        LocalDate startDate = LocalDate.parse(start);  // expects yyyy-MM-dd
        LocalDate endDate = LocalDate.parse(end);

        // convert LocalDate → LocalDateTime (full day range)
        LocalDateTime startDateTime = startDate.atStartOfDay();
        LocalDateTime endDateTime = endDate.atTime(LocalTime.MAX);
       
        List<Folders> folders;
        if(currentUser.getRole().equals("ADMIN")) {
            folders = folderRepo.findByCreatedAtBetween(startDateTime, endDateTime);
        } else {
            folders = folderRepo.findByCreatedAtBetweenAndUserId(startDateTime, endDateTime, currentUser.getId());
        }
        if(folders.isEmpty()) {
            return ResponseEntity.ok(Map.of(
                "error", false,
                "message", "No folders found",
                "data", List.of()
            ));
        }
        return ResponseEntity.ok(Map.of(
            "error", false,
            "message", "Folders retrieved successfully",
            "data", folders.stream().map(folder -> Map.of(
                "id", folder.getId(),
                "folderName", folder.getFolderName(),
                "ownerId", folder.getUser().getId(),
                "createdAt", folder.getCreatedAt(),
                "updatedAt", folder.getUpdatedAt()
            ))
        ));
    }

}
