package com.ife.filestorage.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ife.filestorage.model.FileShare;

public interface  FileShareRepo extends JpaRepository<FileShare, Long> {
    FileShare findByToken(String token);

}
