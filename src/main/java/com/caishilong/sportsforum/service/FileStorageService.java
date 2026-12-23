package com.caishilong.sportsforum.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class FileStorageService {
    public static final int MAX_IMAGES = 6;
    public static final long MAX_IMAGE_SIZE = 5L * 1024 * 1024;
    private final Path uploadRoot;

    public FileStorageService(@Value("${sportsforum.upload-dir:./uploads}") String uploadDir) {
        this.uploadRoot = Path.of(uploadDir).toAbsolutePath().normalize();
    }

    public List<StoredImage> store(List<MultipartFile> files) {
        List<MultipartFile> selected = files == null ? List.of() : files.stream()
            .filter(file -> file != null && !file.isEmpty()).toList();
        if (selected.size() > MAX_IMAGES) {
            throw new BusinessException("每篇帖子最多上传6张图片");
        }
        List<StoredImage> stored = new ArrayList<>();
        try {
            Files.createDirectories(uploadRoot);
            for (MultipartFile file : selected) {
                stored.add(storeOne(file));
            }
        } catch (IOException ex) {
            throw new BusinessException("图片保存失败，请检查上传目录权限后重试");
        }
        return stored;
    }

    public void delete(String imageUrl) {
        if (imageUrl == null || !imageUrl.startsWith("/uploads/")) return;
        String filename = imageUrl.substring("/uploads/".length());
        if (!filename.matches("[A-Za-z0-9-]+\\.(jpg|png|gif)")) return;
        try {
            Files.deleteIfExists(uploadRoot.resolve(filename).normalize());
        } catch (IOException ignored) {
            // 数据库中的图片记录已删除，孤立文件可由管理员定期清理。
        }
    }

    private StoredImage storeOne(MultipartFile file) throws IOException {
        if (file.getSize() > MAX_IMAGE_SIZE) {
            throw new BusinessException("单张图片不能超过5MB");
        }
        byte[] data = file.getBytes();
        String extension = detectImageExtension(file.getContentType(), data);
        String filename = UUID.randomUUID() + "." + extension;
        Path target = uploadRoot.resolve(filename).normalize();
        if (!target.getParent().equals(uploadRoot)) throw new BusinessException("图片保存路径不合法");
        Files.write(target, data, StandardOpenOption.CREATE_NEW);
        String originalName = file.getOriginalFilename() == null ? "帖子图片" : file.getOriginalFilename();
        originalName = originalName.replace('\\', '_').replace('/', '_');
        if (originalName.length() > 120) originalName = originalName.substring(originalName.length() - 120);
        return new StoredImage("/uploads/" + filename, originalName);
    }

    private String detectImageExtension(String contentType, byte[] data) {
        if (data.length >= 8 && (data[0] & 0xff) == 0x89 && data[1] == 0x50
            && data[2] == 0x4e && data[3] == 0x47) return "png";
        if (data.length >= 3 && (data[0] & 0xff) == 0xff && (data[1] & 0xff) == 0xd8
            && (data[2] & 0xff) == 0xff) return "jpg";
        if (data.length >= 6 && data[0] == 'G' && data[1] == 'I' && data[2] == 'F'
            && data[3] == '8' && (data[4] == '7' || data[4] == '9') && data[5] == 'a') return "gif";
        throw new BusinessException("仅支持真实的 JPG、PNG、GIF 图片文件");
    }

    public record StoredImage(String url, String originalName) {}
}
