package com.ife.filestorage.model;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;


@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@Builder
@Entity
@Table(name = "files")
public class Files {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String fileName;
    private String fileType;
    private String filePath;

    @Column(name = "cloud_public_id")
    private String cloudPublicId;

    

    @ManyToOne
    @JoinColumn(name = "user_id", nullable = false)
    private Users user;
    
    private Long fileSize;
    private LocalDateTime createdAt;

    @ManyToOne
    @JoinColumn(name = "folder_id", nullable = true)
    private Folders folder;

}
