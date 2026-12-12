package com.solveon.service;

import com.solveon.dto.problem.AttachmentDto;
import com.solveon.entity.Attachment;
import com.solveon.entity.User;
import com.solveon.exception.BadRequestException;
import com.solveon.exception.ResourceNotFoundException;
import com.solveon.mapper.DtoMapper;
import com.solveon.repository.AttachmentRepository;
import com.solveon.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Set;
import java.util.UUID;

@Service
public class AttachmentService {

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("png", "jpg", "jpeg", "gif", "webp");
    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
            "image/png", "image/jpeg", "image/gif", "image/webp"
    );

    private final Path uploadDir;
    private final long maxSizeBytes;
    private final AttachmentRepository attachmentRepository;
    private final UserRepository userRepository;

    public AttachmentService(
            @Value("${app.upload.dir:./uploads}") String uploadDir,
            @Value("${app.upload.max-size-bytes:5242880}") long maxSizeBytes,
            AttachmentRepository attachmentRepository,
            UserRepository userRepository) throws IOException {
        this.uploadDir = Paths.get(uploadDir).toAbsolutePath().normalize();
        this.maxSizeBytes = maxSizeBytes;
        this.attachmentRepository = attachmentRepository;
        this.userRepository = userRepository;
        Files.createDirectories(this.uploadDir);
    }

    @Transactional
    public AttachmentDto storeScreenshot(Long uploaderId, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Please select an image file to upload");
        }
        if (file.getSize() > maxSizeBytes) {
            throw new BadRequestException("File exceeds maximum allowed size of 5 MB");
        }

        String originalName = StringUtils.cleanPath(
                file.getOriginalFilename() != null ? file.getOriginalFilename() : "image.png"
        );
        if (originalName.contains("..")) {
            throw new BadRequestException("Invalid filename");
        }

        String ext = "";
        int dotIdx = originalName.lastIndexOf('.');
        if (dotIdx > 0 && dotIdx < originalName.length() - 1) {
            ext = originalName.substring(dotIdx + 1).toLowerCase();
        }
        if (!ALLOWED_EXTENSIONS.contains(ext)) {
            throw new BadRequestException("Only PNG, JPG, JPEG, GIF, and WEBP images are allowed");
        }

        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_CONTENT_TYPES.contains(contentType.toLowerCase())) {
            throw new BadRequestException("Unsupported image MIME type");
        }

        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException e) {
            throw new BadRequestException("Failed to read uploaded file");
        }
        if (!hasValidImageSignature(ext, bytes)) {
            throw new BadRequestException("File contents do not match a valid image signature");
        }

        User uploader = userRepository.findById(uploaderId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        String storedName = UUID.randomUUID() + "." + ext;
        Path targetPath = uploadDir.resolve(storedName).normalize();
        if (!targetPath.startsWith(uploadDir)) {
            throw new BadRequestException("Invalid upload destination");
        }

        try {
            Files.write(targetPath, bytes);
        } catch (IOException e) {
            throw new BadRequestException("Failed to store uploaded file");
        }

        Attachment attachment = new Attachment();
        attachment.setUploader(uploader);
        attachment.setFileName(originalName);
        attachment.setStoredFileName(storedName);
        attachment.setContentType(contentType);
        attachment.setFileSize(file.getSize());
        attachment.setUrl("/uploads/" + storedName);

        Attachment saved = attachmentRepository.save(attachment);
        return DtoMapper.toAttachmentDto(saved);
    }

    private boolean hasValidImageSignature(String ext, byte[] bytes) {
        if (bytes.length < 12) {
            return false;
        }
        return switch (ext) {
            case "png" -> (bytes[0] & 0xFF) == 0x89 && bytes[1] == 0x50 && bytes[2] == 0x4E && bytes[3] == 0x47;
            case "jpg", "jpeg" -> (bytes[0] & 0xFF) == 0xFF && (bytes[1] & 0xFF) == 0xD8 && (bytes[2] & 0xFF) == 0xFF;
            case "gif" -> bytes[0] == 'G' && bytes[1] == 'I' && bytes[2] == 'F' && bytes[3] == '8';
            case "webp" -> bytes[0] == 'R' && bytes[1] == 'I' && bytes[2] == 'F' && bytes[3] == 'F'
                    && bytes[8] == 'W' && bytes[9] == 'E' && bytes[10] == 'B' && bytes[11] == 'P';
            default -> false;
        };
    }
}
