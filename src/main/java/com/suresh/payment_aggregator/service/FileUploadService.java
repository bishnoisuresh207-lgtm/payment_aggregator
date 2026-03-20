package com.suresh.payment_aggregator.service;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class FileUploadService {
    public boolean isEmptyFile(MultipartFile file) {
        return file.isEmpty();
    }

    public boolean allowedExtension(String filename) {
        List<String> allowed = List.of(".jpg", ".jpeg", ".png");
        String extension = filename.substring(filename.lastIndexOf("."));
        return allowed.contains(extension);
    }

    public String changeFileName(MultipartFile file) {
        String orignalFileName = file.getOriginalFilename();
        String extension = orignalFileName.substring(orignalFileName.lastIndexOf("."));
        return System.currentTimeMillis() + extension;
    }

    public String fileCreate() {
        String filePath = System.getProperty("user.dir") + File.separator + "upload";
        File dir = new File(filePath);
        if (!dir.exists())
            dir.mkdirs();
        return filePath;
    }

    public void writeFile(MultipartFile file, String fileName) throws FileNotFoundException, IOException {
        String filePath = fileCreate();
        filePath += File.separator + fileName;
        try (FileOutputStream fout = new FileOutputStream(filePath)) {
            fout.write(file.getBytes());
        }
    }

    public boolean deleteFile(String fileName) {
        String filePath = fileCreate() + File.separator + fileName;
        try {
            return Files.deleteIfExists(Paths.get(filePath));
        } catch (Exception e) {
            return false;
        }
    }
}
