package com.example.ragchatbot.integration;

import org.springframework.core.io.ByteArrayResource;

/**
 * Custom resource that preserves filename and content-type for multipart uploads in tests.
 */
class UnsupportedFileResource extends ByteArrayResource {

    private final String filename;
    private final String contentType;

    UnsupportedFileResource(String filename, String contentType, byte[] content) {
        super(content);
        this.filename = filename;
        this.contentType = contentType;
    }

    @Override
    public String getFilename() {
        return filename;
    }

    public String getContentType() {
        return contentType;
    }
}
