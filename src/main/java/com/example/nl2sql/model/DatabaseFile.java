package com.example.nl2sql.model;

import lombok.*;
import org.springframework.web.multipart.MultipartFile;

@Data
@NoArgsConstructor
public class DatabaseFile {
    private MultipartFile file;
    private String fileType; // "sqlite", "excel", "db"

    public DatabaseFile(MultipartFile file, String fileType) {
        this.file = file;
        this.fileType = fileType;
    }

    public MultipartFile getFile() {
        return file;
    }

    public String getFileType() {
        return fileType;
    }
}

