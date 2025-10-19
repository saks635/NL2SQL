package com.example.nl2sql.controller;

import java.io.IOException;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.example.nl2sql.model.DatabaseFile;
import com.example.nl2sql.service.DatabaseService;
import com.example.nl2sql.service.FileService;

@RestController
@RequestMapping("/api")
public class FileUploadController {

    private final FileService fileService;

    public FileUploadController(FileService fileService) {
        this.fileService = fileService;
    }

    @PostMapping("/upload")
    public ResponseEntity<String> uploadDatabase(@RequestParam("file") MultipartFile file) {
        if (file.isEmpty()) {
            return ResponseEntity.badRequest().body("No file selected");
        }

        String originalFilename = file.getOriginalFilename();
        if (originalFilename == null) {
            return ResponseEntity.badRequest().body("Invalid file name");
        }

        // Validate file extension
        String fileExtension = getFileExtension(originalFilename).toLowerCase();
        if (!fileExtension.equals("db") && !fileExtension.equals("sqlite") && !fileExtension.equals("xlsx")) {
            return ResponseEntity.badRequest().body("Unsupported file type. Only .db, .sqlite, and .xlsx files are allowed.");
        }

        try {
            DatabaseFile databaseFile = new DatabaseFile(file, fileExtension);
            String savedPath = fileService.saveFile(databaseFile);

            // Store path in DatabaseService (for backward compatibility, but will be refactored)
            DatabaseService.setDatabasePath(savedPath);

            return ResponseEntity.ok(savedPath);
        } catch (IOException e) {
            return ResponseEntity.status(500).body("File upload failed: " + e.getMessage());
        }
    }

    private String getFileExtension(String filename) {
        int lastDotIndex = filename.lastIndexOf('.');
        if (lastDotIndex == -1) {
            return "";
        }
        return filename.substring(lastDotIndex + 1);
    }
}
