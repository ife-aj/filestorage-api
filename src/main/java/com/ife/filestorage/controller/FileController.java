package com.ife.filestorage.controller;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.apache.commons.io.FilenameUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import com.ife.filestorage.dto.FileRequest;
import com.ife.filestorage.dto.moveRequest;
import com.ife.filestorage.dto.renameRequest;
import com.ife.filestorage.model.FileShare;
import com.ife.filestorage.model.Files;
import com.ife.filestorage.model.Folders;
import com.ife.filestorage.model.Users;
import com.ife.filestorage.repository.FileRepo;
import com.ife.filestorage.repository.FileShareRepo;
import com.ife.filestorage.repository.FolderRepo;

@RestController
@RequestMapping("/api/files")
public class FileController {

    @Autowired
    private FileRepo fileRepo;

    @Autowired
    private FileShareRepo fileShareRepo;

    @Autowired
    private FolderRepo folderRepo;

    @Autowired
    private Cloudinary cloudinary;

    private static final List<String> ALLOWED_TYPES = List.of(
    // Images
    "image/jpeg", "image/png", "image/gif", "image/webp",

    // Documents
    "application/pdf",
    "application/msword", // .doc
    "application/vnd.openxmlformats-officedocument.wordprocessingml.document", // .docx
    "application/vnd.ms-excel", // .xls
    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", // .xlsx
    "application/vnd.ms-powerpoint", // .ppt
    "application/vnd.openxmlformats-officedocument.presentationml.presentation", // .pptx

    // Text
    "text/plain",
    "text/csv",

    // Archives
    "application/zip",
    "application/x-7z-compressed",
    "application/x-rar-compressed",
    "application/x-tar"
);

    private String resolveFileNameConflict(String originalName, Long userId) {
    String name = FilenameUtils.getBaseName(originalName);
    String ext = FilenameUtils.getExtension(originalName);
    String fileName = originalName;
    int counter = 1;

    while (fileRepo.existsByFileNameAndUserId(fileName, userId)) {
        fileName = name + "(" + counter + ")" + (ext.isEmpty() ? "" : "." + ext);
        counter++;
    }

    return fileName;
}



    @PostMapping("/upload")
    public ResponseEntity<?> uploadFile(@RequestParam("file") MultipartFile file, Authentication auth) {
        
        if (file.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of(
                "error", true,
                "message", "File is empty"
            ));
        }

        try {
            Users user = (Users) auth.getPrincipal();
            String fileName = resolveFileNameConflict(file.getOriginalFilename(), user.getId());
            
            if(file.getSize() > 10485760) { // 10 MB limit
                return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE).body(Map.of(
                    "error", true,
                    "message", "File size exceeds the maximum limit of 10 MB"
                ));
            }

            if (!ALLOWED_TYPES.contains(file.getContentType())) {
                return ResponseEntity.status(HttpStatus.UNSUPPORTED_MEDIA_TYPE).body(Map.of(
                    "error", true,
                    "message", "Unsupported file type: " + file.getContentType()
                ));
            }

            // === Upload to Cloudinary ===
            Map<String, Object> uploadResult = cloudinary.uploader().upload(
                    file.getBytes(),
                    ObjectUtils.asMap(
                            "resource_type", "auto",
                            "folder", "file_storage/" + user.getId()
                    )
            );

            // Extract URL from Cloudinary response
            String fileUrl = (String) uploadResult.get("secure_url");
            String publicId = (String) uploadResult.get("public_id");
            System.out.println("Upload result: " + fileUrl);

            // Save file metadata to the database
            Files newFile = new Files();
            newFile.setFileName(fileName);
            newFile.setFilePath(fileUrl);
            newFile.setFileSize(file.getSize());
            newFile.setFileType(file.getContentType());
            newFile.setUser(user);
            newFile.setCreatedAt(LocalDateTime.now());
            newFile.setCloudPublicId(publicId);
            fileRepo.save(newFile);

            return ResponseEntity.ok(Map.of(
                "error", false,
                "message", "File uploaded successfully",
                "data", new FileRequest(newFile)
            ));
        } catch (IOException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Failed to upload file: " + e.getMessage());
        }
    }

    @GetMapping("/all")
    public ResponseEntity<?> getAllFiles(Authentication auth) {
        try {
            Users user = (Users) auth.getPrincipal();
        List<Files> files;
        if(user.getRole().equals("ADMIN")) {
            files = fileRepo.findAll();
        } else {
            files = fileRepo.findByUserId(user.getId());
        }

        if (files.isEmpty()) {
            return ResponseEntity.ok(Map.of(
                "error", true,
                "message", "No files found",
                "data", List.of()));
        }
            List<FileRequest> fileRequests = files.stream()
                    .map(FileRequest::new)
                    .toList();
            return ResponseEntity.ok(Map.of(
                "error", false,
                "message", "Files retrieved successfully",
                "data", fileRequests
            ));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of(
                "error", true,
                "message", "An error occurred while retrieving files: " + e.getMessage(),
                "data", List.of()
            ));
        }
    }

    @GetMapping("/{id}/download")
    public ResponseEntity<?> downloadFile(@PathVariable("id") Long id, @RequestParam(value = "download", required = false, defaultValue = "false") boolean download, Authentication auth) {
        Users user = (Users) auth.getPrincipal();
        return fileRepo.findById(id)
                .map(file -> {
                    if(!file.getUser().getId().equals(user.getId())) {
                        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of(
                            "error", true,
                            "message", "You do not have permission to access this file",
                            "data", List.of()
                        ));
                    }
                    try {
                        // Fetch file bytes from Cloudinary URL
                        URL url = new URL(file.getFilePath());
                        HttpURLConnection connection = (HttpURLConnection) url.openConnection();
                        connection.setRequestMethod("GET");
                        connection.connect();

                        try (InputStream inputStream = connection.getInputStream();
                             ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {

                            byte[] buffer = new byte[8192];
                            int bytesRead;
                            while ((bytesRead = inputStream.read(buffer)) != -1) {
                                outputStream.write(buffer, 0, bytesRead);
                            }

                            byte[] fileBytes = outputStream.toByteArray();
                            ByteArrayResource resource = new ByteArrayResource(fileBytes);

                            String dispositionType;
                            if (download) {
                                dispositionType = "attachment";
                            } else if (file.getFileType() != null &&
                                    (file.getFileType().startsWith("image/") || file.getFileType().equals("application/pdf"))) {
                                dispositionType = "inline";
                            } else {
                                dispositionType = "attachment";
                            }

                            return ResponseEntity.ok()
                                    .contentType(org.springframework.http.MediaType.parseMediaType(file.getFileType()))
                                    .contentLength(file.getFileSize())
                                    .header("Content-Disposition", dispositionType + "; filename=\"" + file.getFileName() + "\"")
                                    .body(resource);
                        }
                    } catch (IOException e) {
                        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of(
                            "error", true,
                            "message", "Failed to read file: " + e.getMessage(),
                            "data", List.of()
                        ));
                    }
                })
                .orElse(ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of(
                    "error", true,
                    "message", "File not found",
                    "data", List.of()
                )));
    }

    @DeleteMapping("/{id}/delete")
    public ResponseEntity<?> deleteFile(@PathVariable("id") Long id, Authentication auth) {
        Users user = (Users) auth.getPrincipal();
        return fileRepo.findById(id)
                .map(file -> {
                    if(!file.getUser().getId().equals(user.getId())) {
                        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of(
                            "error", true,
                            "message", "You do not have permission to delete this file",
                            "data", List.of()
                        ));
                    }
                    
                    try {
                        cloudinary.uploader().destroy(file.getCloudPublicId(), Map.of());
                        fileRepo.deleteById(id);
                        return ResponseEntity.ok(Map.of(
                            "error", false,
                            "message", "File deleted successfully",
                            "data", List.of()
                        ));
                    } catch (IOException e) {
                        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of(
                            "error", true,
                            "message", "Failed to delete file: " + e.getMessage(),
                            "data", List.of()
                        ));
                    }
                })
                .orElse(ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of(
                    "error", true,
                    "message", "File not found",
                    "data", List.of()
                )));
    }

    @GetMapping("/search")
    public ResponseEntity<?> searchFiles(@RequestParam String keyword, Authentication auth) {
        Users user = (Users) auth.getPrincipal();
        List<Files> files;
        if(user.getRole().equals("ADMIN")){
            files = fileRepo.searchByKeyword(keyword);
        }else {
            files = fileRepo.searchByKeywordAndUser(keyword, user.getId());
        }
        
        if (files.isEmpty()) {
            return ResponseEntity.ok(Map.of(
                "error", true,
                "message", "No files found matching the search query",
                "data", List.of()
            ));
        }
        List<FileRequest> fileRequests = files.stream()
                .map(FileRequest::new)
                .toList();
        return ResponseEntity.ok(Map.of(
            "error", false,
            "message", "Files found",
            "data", fileRequests
        ));
    }

    @GetMapping("/type")
    public ResponseEntity<?> getFilesByType(@RequestParam String fileType, Authentication auth) {
        Users user = (Users) auth.getPrincipal();
        List<Files> files;
        if(user.getRole().equals("ADMIN")){
            files = fileRepo.findByFileType(fileType);
        }else {
            files = fileRepo.findByFileTypeAndUserId(fileType, user.getId());
        }
        
        if (files.isEmpty()) {
            return ResponseEntity.ok(Map.of(
                "error", true,
                "message", "No files found for the specified type",
                "data", List.of()
            ));
        }
        List<FileRequest> fileRequests = files.stream()
                .map(FileRequest::new)
                .toList();
        return ResponseEntity.ok(Map.of(
            "error", false,
            "message", "Files retrieved successfully",
            "data", fileRequests
        ));
    }

    @GetMapping("/size")
    public ResponseEntity<?> getFilesBySize(@RequestParam Long minSize, @RequestParam Long maxSize, Authentication auth) {
        Users user = (Users) auth.getPrincipal();
        List<Files> files;
        if(user.getRole().equals("ADMIN")){
            files = fileRepo.findByFileSizeBetween(minSize, maxSize);
        }else {
            files = fileRepo.findByFileSizeBetweenAndUserId(minSize, maxSize, user.getId());
        }
        if (files.isEmpty()) {
            return ResponseEntity.ok(Map.of(
                "error", true,
                "message", "No files found within the specified size range",
                "data", List.of()
            ));
        }
        List<FileRequest> fileRequests = files.stream()
                .map(FileRequest::new)
                .toList();
        return ResponseEntity.ok(Map.of(
            "error", false,
            "message", "Files retrieved successfully",
            "data", fileRequests
        ));
    }

    @GetMapping("/createdAt")
    public ResponseEntity<?> getFilesByCreatedAt(@RequestParam String start,@RequestParam String end, Authentication auth) {

        LocalDate startDate = LocalDate.parse(start);  // expects yyyy-MM-dd
        LocalDate endDate = LocalDate.parse(end);

        // convert LocalDate → LocalDateTime (full day range)
        LocalDateTime startDateTime = startDate.atStartOfDay();
        LocalDateTime endDateTime = endDate.atTime(LocalTime.MAX);
        Users user = (Users) auth.getPrincipal();
        List<Files> files;
        if(user.getRole().equals("ADMIN")){
            files = fileRepo.findByCreatedAtBetween(startDateTime, endDateTime);
        }else {
            files = fileRepo.findByCreatedAtBetweenAndUserId(startDateTime, endDateTime, user.getId());
        }
        if (files.isEmpty()) {
            return ResponseEntity.ok(Map.of(
                "error", true,
                "message", "No files found within the specified date range",
                "data", List.of()
            ));}
        List<FileRequest> fileRequests = files.stream()
                .map(FileRequest::new)
                .toList();
        return ResponseEntity.ok(Map.of(
            "error", false,
            "message", "Files retrieved successfully",
            "data", fileRequests
        ));
    }


    @GetMapping("/types")
    public ResponseEntity<?> getAllFileTypes(Authentication auth) {
        Users user = (Users) auth.getPrincipal();
        List<String> fileTypes;
        if(user.getRole().equals("ADMIN")){
            fileTypes = fileRepo.findDistinctFileTypes()
                .stream()
                .sorted()
                .toList();
        }else {
            fileTypes = fileRepo.findDistinctFileTypesAndUser(user.getId())
                .stream()
                .sorted()
                .toList();
        }
        
        if (fileTypes.isEmpty()) {
            return ResponseEntity.ok(Map.of(
                "error", true,
                "message", "No file types found",
                "data", List.of()
            ));
        }
        return ResponseEntity.ok(Map.of(
            "error", false,
            "message", "File types retrieved successfully",
            "data", fileTypes
        ));
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getFileById(@PathVariable("id") Long id, Authentication auth) {
        Users user = (Users) auth.getPrincipal();
        if(!user.getRole().equals("ADMIN")){
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of(
                "error", true,
                "message", "You do not have permission to access this file",
                "data", List.of()
            ));
        }
        return fileRepo.findById(id)
                .map(file -> ResponseEntity.ok(Map.of(
                    "error", false,
                    "message", "File retrieved successfully",
                    "data", new FileRequest(file)
                )))
                .orElse(ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of(
                    "error", true,
                    "message", "File not found",
                    "data", List.of()
                )));
    }

    @PutMapping("/{id}/rename")
    public ResponseEntity<?> renameFile(@PathVariable("id") Long id, @RequestBody renameRequest request, Authentication auth) {
        String newName = request.getNewName();
        Users user = (Users) auth.getPrincipal();
        return fileRepo.findById(id)
        
                .map(file -> {
                    if(!file.getUser().getId().equals(user.getId())) {
                        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of(
                            "error", true,
                            "message", "You do not have permission to rename this file",
                            "data", List.of()
                        ));
                    }
                    
            
            String originalFileName = file.getFileName();
            String extension = "";

            int dotIndex = originalFileName.lastIndexOf(".");
            if (dotIndex != -1) {
                extension = originalFileName.substring(dotIndex);
            }


            String baseNewName = newName.contains(".")
                    ? newName.substring(0, newName.lastIndexOf("."))
                    : newName;


            String newFileName = resolveFileNameConflict(baseNewName + extension, user.getId());

                    
                    try {
                         // Extract current public ID (without extension)
                    String oldPublicId = file.getCloudPublicId();
                    String fileExtension = file.getFileName().substring(file.getFileName().lastIndexOf("."));
                    String newPublicId = "uploads/" + newFileName;  // Optional: keep in same folder

                    // Call Cloudinary rename API
                    Map renameResult = cloudinary.uploader().rename(
                            oldPublicId,
                            newPublicId,
                            Map.of("overwrite", true)
                    );

                    // Update file info in DB
                    file.setFileName(newName + fileExtension);
                    file.setCloudPublicId(newPublicId);
                    file.setFilePath((String) renameResult.get("secure_url"));
                    fileRepo.save(file);

                    return ResponseEntity.ok(Map.of(
                        "error", false,
                        "message", "File renamed successfully",
                        "data", new FileRequest(file)
                    ));
                    } catch (IOException e) {
                        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of(
                            "error", true,
                            "message", "Failed to rename file: " + e.getMessage(),
                            "data", List.of()
                        ));
                    }
                })
                .orElse(ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of(
                    "error", true,
                    "message", "File not found",
                    "data", List.of()
                )));
    }

    @GetMapping("/share/{id}")
    public ResponseEntity<?> shareFile(@PathVariable("id") Long id, Authentication auth){
        Files file = fileRepo.findById(id).orElse(null);
        
        Users user = (Users) auth.getPrincipal();
        if(file == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of(
                "error", true,
                "message", "File not found",
                "data", List.of()
            ));
        }
        if(!file.getUser().getId().equals(user.getId())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of(
                "error", true,
                "message", "You do not have permission to share this file",
                "data", List.of()
            ));
        }
        String token = UUID.randomUUID().toString();
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime expiry = now.plusDays(7);
        FileShare newShare = new FileShare();
        newShare.setFile(file);
        newShare.setSharedby(user);
        newShare.setToken(token);
        newShare.setSharedAt(now);
        newShare.setExpiresAt(expiry);
        fileShareRepo.save(newShare);

        String baseUrl = ServletUriComponentsBuilder.fromCurrentContextPath().build().toUriString();
        String shareableLink = baseUrl + "/api/files/shared/" + token;
        return ResponseEntity.ok(Map.of(
            "error", false,
            "message", "File shared successfully",
            "data", Map.of(
                "shareableLink", shareableLink,
                "expiresAt", expiry
            )
        ));
    }

    @GetMapping("/shared/{token}")
    public ResponseEntity<?> accessSharedFile(@PathVariable("token") String token, @RequestParam(value = "download", required = false, defaultValue = "false") boolean download) {
        FileShare share = fileShareRepo.findByToken(token);
        if(share == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of(
                "error", true,
                "message", "Invalid or expired share link",
                "data", List.of()
            ));
        }
        if(share.getExpiresAt().isBefore(LocalDateTime.now())) {
            return ResponseEntity.status(HttpStatus.GONE).body(Map.of(
                "error", true,
                "message", "This share link has expired",
                "data", List.of()
            ));
        }
        Files file = share.getFile();
        if(file != null) {
        
            try {

                // Fetch file bytes from Cloudinary URL
                        URL url = new URL(file.getFilePath());
                        HttpURLConnection connection = (HttpURLConnection) url.openConnection();
                        connection.setRequestMethod("GET");
                        connection.connect();

                        try (InputStream inputStream = connection.getInputStream();
                             ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {

                            byte[] buffer = new byte[8192];
                            int bytesRead;
                            while ((bytesRead = inputStream.read(buffer)) != -1) {
                                outputStream.write(buffer, 0, bytesRead);
                            }

                            byte[] fileBytes = outputStream.toByteArray();
                            ByteArrayResource resource = new ByteArrayResource(fileBytes);

                            String dispositionType;
                            if (download) {
                                dispositionType = "attachment";
                            } else if (file.getFileType() != null &&
                                    (file.getFileType().startsWith("image/") || file.getFileType().equals("application/pdf"))) {
                                dispositionType = "inline";
                            } else {
                                dispositionType = "attachment";
                            }

                            return ResponseEntity.ok()
                                    .contentType(org.springframework.http.MediaType.parseMediaType(file.getFileType()))
                                    .contentLength(file.getFileSize())
                                    .header("Content-Disposition", dispositionType + "; filename=\"" + file.getFileName() + "\"")
                                    .body(resource);
                        }
            } catch (IOException e) {
                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of(
                    "error", true,
                    "message", "Failed to read file: " + e.getMessage(),
                    "data", List.of()
                ));
            }
        } else {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of(
                "error", true,
                "message", "File not found",
                "data", List.of()
            ));
        }
    }

    @PatchMapping("/{id}/move")
    public ResponseEntity<?> moveFileToFolder(@PathVariable("id") Long id, @RequestBody moveRequest request, Authentication auth) {
        Users user = (Users) auth.getPrincipal();
        if (request.getFolderId() == null) {
            return fileRepo.findById(id)
                    .map(file -> {
                        if (!file.getUser().getId().equals(user.getId())) {
                            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of(
                                    "error", true,
                                    "message", "You do not have permission to move this file",
                                    "data", List.of()
                            ));
                        }
                        file.setFolder(null);
                        fileRepo.save(file);
                        return ResponseEntity.ok(Map.of(
                                "error", false,
                                "message", "File moved to root successfully",
                                "data", new FileRequest(file)
                        ));
                    })
                    .orElse(ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of(
                            "error", true,
                            "message", "File not found",
                            "data", List.of()
                    )));
        }
        Folders folder = folderRepo.findById(request.getFolderId()).orElse(null);
        if (folder == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of(
                    "error", true,
                    "message", "Folder not found",
                    "data", List.of()
            ));
        }
        if (!folder.getUser().getId().equals(user.getId())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of(
                    "error", true,
                    "message", "You do not have permission to move files to this folder",
                    "data", List.of()
            ));
        }
        return fileRepo.findById(id)
                .map(file -> {
                    if (!file.getUser().getId().equals(user.getId())) {
                        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of(
                                "error", true,
                                "message", "You do not have permission to move this file",
                                "data", List.of()
                        ));
                    }
                    file.setFolder(folder);
                    fileRepo.save(file);
                    return ResponseEntity.ok(Map.of(
                            "error", false,
                            "message", "File moved successfully",
                            "data", new FileRequest(file)
                    ));
                })
                .orElse(ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of(
                        "error", true,
                        "message", "File not found",
                        "data", List.of()
                )));
    }
    


}
