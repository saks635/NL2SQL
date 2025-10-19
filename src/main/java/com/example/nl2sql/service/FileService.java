package com.example.nl2sql.service;

import com.example.nl2sql.model.DatabaseFile;
import org.springframework.stereotype.Service;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

@Service
public class FileService {
    public String saveFile(DatabaseFile databaseFile) throws IOException {
        String uploadDir = System.getProperty("user.dir") + "/uploads";
        Path uploadPath = Paths.get(uploadDir);
        Files.createDirectories(uploadPath);

        String fileName = databaseFile.getFile().getOriginalFilename();
        Path filePath = uploadPath.resolve(fileName);
        File dest = filePath.toFile();
        databaseFile.getFile().transferTo(dest);
        return dest.getAbsolutePath();
    }
}

