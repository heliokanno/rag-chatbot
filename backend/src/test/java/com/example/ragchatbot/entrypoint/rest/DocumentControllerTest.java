package com.example.ragchatbot.entrypoint.rest;

import com.example.ragchatbot.application.dto.UploadResponse;
import com.example.ragchatbot.domain.entity.User;
import com.example.ragchatbot.domain.exception.*;
import com.example.ragchatbot.infrastructure.exception.GlobalExceptionHandler;
import com.example.ragchatbot.application.service.DocumentIngestionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class DocumentControllerTest {

    private MockMvc mockMvc;

    @Mock
    private DocumentIngestionService documentIngestionService;

    private User authenticatedUser;

    @BeforeEach
    void setUp() {
        DocumentController documentController = new DocumentController(documentIngestionService);
        mockMvc = MockMvcBuilders.standaloneSetup(documentController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .setCustomArgumentResolvers(new AuthenticationPrincipalResolver())
                .build();

        authenticatedUser = new User("testuser", "hashedpassword");
        authenticatedUser.setId(1L);
        AuthenticationPrincipalResolver.setUser(authenticatedUser);
    }

    @Test
    void upload_withValidPdfFile_shouldReturn200() throws Exception {
        UUID documentId = UUID.randomUUID();
        UploadResponse uploadResponse = new UploadResponse(documentId, 5);

        when(documentIngestionService.ingestFile(eq(1L), any()))
                .thenReturn(uploadResponse);

        MockMultipartFile file = new MockMultipartFile(
                "file", "document.pdf", "application/pdf", "PDF content".getBytes());

        mockMvc.perform(multipart("/api/documents/upload").file(file))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.documentId").value(documentId.toString()))
                .andExpect(jsonPath("$.segmentCount").value(5));

        verify(documentIngestionService).ingestFile(eq(1L), any());
    }

    @Test
    void upload_withValidTxtFile_shouldReturn200() throws Exception {
        UUID documentId = UUID.randomUUID();
        UploadResponse uploadResponse = new UploadResponse(documentId, 3);

        when(documentIngestionService.ingestFile(eq(1L), any()))
                .thenReturn(uploadResponse);

        MockMultipartFile file = new MockMultipartFile(
                "file", "notes.txt", "text/plain", "Some text content".getBytes());

        mockMvc.perform(multipart("/api/documents/upload").file(file))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.documentId").value(documentId.toString()))
                .andExpect(jsonPath("$.segmentCount").value(3));

        verify(documentIngestionService).ingestFile(eq(1L), any());
    }

    @Test
    void upload_withEmptyFile_shouldReturn400() throws Exception {
        when(documentIngestionService.ingestFile(eq(1L), any()))
                .thenThrow(new ValidationException("File must not be empty"));

        MockMultipartFile file = new MockMultipartFile(
                "file", "empty.pdf", "application/pdf", new byte[0]);

        mockMvc.perform(multipart("/api/documents/upload").file(file))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("File must not be empty"))
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void upload_withUnsupportedFileType_shouldReturn415() throws Exception {
        when(documentIngestionService.ingestFile(eq(1L), any()))
                .thenThrow(new UnsupportedFileTypeException("Unsupported file type. Supported: PDF, DOCX, TXT"));

        MockMultipartFile file = new MockMultipartFile(
                "file", "image.png", "image/png", "fake image".getBytes());

        mockMvc.perform(multipart("/api/documents/upload").file(file))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.detail").value("Unsupported file type. Supported: PDF, DOCX, TXT"))
                .andExpect(jsonPath("$.status").value(415));
    }

    @Test
    void upload_withFileTooLarge_shouldReturn413() throws Exception {
        when(documentIngestionService.ingestFile(eq(1L), any()))
                .thenThrow(new FileTooLargeException("File exceeds maximum size of 10 MB"));

        MockMultipartFile file = new MockMultipartFile(
                "file", "large.pdf", "application/pdf", "content".getBytes());

        mockMvc.perform(multipart("/api/documents/upload").file(file))
                .andExpect(status().isPayloadTooLarge())
                .andExpect(jsonPath("$.detail").value("File exceeds maximum size of 10 MB"))
                .andExpect(jsonPath("$.status").value(413));
    }

    @Test
    void upload_withUnprocessableFile_shouldReturn422() throws Exception {
        when(documentIngestionService.ingestFile(eq(1L), any()))
                .thenThrow(new UnprocessableFileException("File could not be parsed"));

        MockMultipartFile file = new MockMultipartFile(
                "file", "corrupt.pdf", "application/pdf", "corrupt data".getBytes());

        mockMvc.perform(multipart("/api/documents/upload").file(file))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.detail").value("File could not be parsed"))
                .andExpect(jsonPath("$.status").value(422));
    }

    @Test
    void upload_withDuplicateFilename_shouldReturn409() throws Exception {
        when(documentIngestionService.ingestFile(eq(1L), any()))
                .thenThrow(new ConflictException("Document with filename 'existing.pdf' already exists"));

        MockMultipartFile file = new MockMultipartFile(
                "file", "existing.pdf", "application/pdf", "content".getBytes());

        mockMvc.perform(multipart("/api/documents/upload").file(file))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Document with filename 'existing.pdf' already exists"))
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void upload_withFilenameTooLong_shouldReturn400() throws Exception {
        String longFilename = "a".repeat(256) + ".pdf";
        when(documentIngestionService.ingestFile(eq(1L), any()))
                .thenThrow(new ValidationException("Filename exceeds 255 characters"));

        MockMultipartFile file = new MockMultipartFile(
                "file", longFilename, "application/pdf", "content".getBytes());

        mockMvc.perform(multipart("/api/documents/upload").file(file))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Filename exceeds 255 characters"))
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void upload_withNoTextContent_shouldReturn422() throws Exception {
        when(documentIngestionService.ingestFile(eq(1L), any()))
                .thenThrow(new UnprocessableFileException("File contained no extractable text"));

        MockMultipartFile file = new MockMultipartFile(
                "file", "empty-content.pdf", "application/pdf", "binary".getBytes());

        mockMvc.perform(multipart("/api/documents/upload").file(file))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.detail").value("File contained no extractable text"))
                .andExpect(jsonPath("$.status").value(422));
    }

    @Test
    void upload_delegatesToServiceWithCorrectUserId() throws Exception {
        UUID documentId = UUID.randomUUID();
        UploadResponse uploadResponse = new UploadResponse(documentId, 10);

        when(documentIngestionService.ingestFile(eq(1L), any()))
                .thenReturn(uploadResponse);

        MockMultipartFile file = new MockMultipartFile(
                "file", "report.docx",
                "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                "docx content".getBytes());

        mockMvc.perform(multipart("/api/documents/upload").file(file))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.documentId").value(documentId.toString()))
                .andExpect(jsonPath("$.segmentCount").value(10));

        verify(documentIngestionService).ingestFile(eq(1L), any());
    }
}
