package com.project.bookstore.service;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class CloudinaryService {

    /** The Cloudinary folder book covers are uploaded to. */
    private static final String COVERS_FOLDER = "book_covers";

    private final Cloudinary cloudinary;

    /** Uploads the image to Cloudinary and returns its public (https) CDN URL. */
    public String uploadImage(MultipartFile file) throws IOException {
        try {
            final Map<?, ?> uploadResult = cloudinary.uploader().upload(
                    file.getBytes(), ObjectUtils.asMap("folder", COVERS_FOLDER));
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
