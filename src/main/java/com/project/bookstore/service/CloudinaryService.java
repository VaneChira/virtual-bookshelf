package com.project.bookstore.service;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Map;

@Slf4j
@Service
public class CloudinaryService {

    private final Cloudinary cloudinary;

    public CloudinaryService(Cloudinary cloudinary) {
        this.cloudinary = cloudinary;
    }

    public String uploadImage(MultipartFile file) throws IOException {
        // Uploads image to Cloudinary and returns the public CDN URL
        try {
            Map uploadResult = cloudinary.uploader().upload(
                    file.getBytes(),
                    ObjectUtils.asMap(
                            "folder", "book_covers" // Optional folder name inside Cloudinary
                    )
            );
            final var url = uploadResult.get("secure_url").toString();
            log.debug("Cover \"{}\" uploaded to {}", file.getOriginalFilename(), url);
            return url;
        } catch (IOException | RuntimeException e) {
            // the stack trace is logged once, where the error ends up being handled
            log.warn("Uploading cover \"{}\" to Cloudinary failed: {}", file.getOriginalFilename(), e.getMessage());
            throw e;
        }
    }
}
