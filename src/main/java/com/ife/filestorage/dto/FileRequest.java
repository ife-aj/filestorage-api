package com.ife.filestorage.dto;

import java.time.LocalDateTime;

import com.ife.filestorage.model.Files;

import lombok.*;

@Getter
@Setter

public class FileRequest {
    private String fileName;
    private String fileType;
    private Long fileSize;
    private LocalDateTime createdAt;

    public FileRequest(Files file) {
        this.fileName = file.getFileName();
        this.fileType = file.getFileType();
        this.fileSize = file.getFileSize();
        this.createdAt = file.getCreatedAt();
    }
}
