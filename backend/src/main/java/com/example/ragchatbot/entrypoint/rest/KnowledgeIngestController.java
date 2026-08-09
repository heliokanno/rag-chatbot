package com.example.ragchatbot.entrypoint.rest;

import com.example.ragchatbot.application.dto.KnowledgeIngestResponse;
import com.example.ragchatbot.application.service.KnowledgeIngestionService;
import com.example.ragchatbot.domain.entity.User;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/knowledge")
public class KnowledgeIngestController {

    private final KnowledgeIngestionService knowledgeIngestionService;

    public KnowledgeIngestController(KnowledgeIngestionService knowledgeIngestionService) {
        this.knowledgeIngestionService = knowledgeIngestionService;
    }

    @PostMapping("/ingest")
    public ResponseEntity<KnowledgeIngestResponse> ingest(
            @RequestParam("file") MultipartFile file,
            @RequestParam("domain") String domain,
            @RequestParam("category") String category,
            @RequestParam("sourceType") String sourceType,
            @RequestParam(value = "filePath", required = false) String filePath,
            @RequestParam(value = "project", required = false) String project,
            @RequestParam(value = "language", required = false) String language,
            @RequestParam(value = "version", required = false) String version,
            @RequestParam(value = "documentType", required = false) String documentType,
            @RequestParam(value = "branch", required = false) String branch,
            @RequestParam(value = "commit", required = false) String commit,
            @RequestParam(value = "module", required = false) String module,
            @RequestParam(value = "package", required = false) String pkg,
            @RequestParam(value = "class", required = false) String clazz,
            @RequestParam(value = "method", required = false) String method,
            @AuthenticationPrincipal User user) {

        Map<String, String> optionalMetadata = buildOptionalMetadata(
                project, language, version, documentType, branch, commit, module, pkg, clazz, method);

        KnowledgeIngestResponse response = knowledgeIngestionService.ingest(
                user.getId(), file, domain, category, sourceType, filePath, optionalMetadata);

        return ResponseEntity.ok(response);
    }

    private Map<String, String> buildOptionalMetadata(String project, String language, String version,
                                                      String documentType, String branch, String commit,
                                                      String module, String pkg, String clazz, String method) {
        Map<String, String> metadata = new HashMap<>();
        if (project != null) metadata.put("project", project);
        if (language != null) metadata.put("language", language);
        if (version != null) metadata.put("version", version);
        if (documentType != null) metadata.put("document_type", documentType);
        if (branch != null) metadata.put("branch", branch);
        if (commit != null) metadata.put("commit", commit);
        if (module != null) metadata.put("module", module);
        if (pkg != null) metadata.put("package", pkg);
        if (clazz != null) metadata.put("class", clazz);
        if (method != null) metadata.put("method", method);
        return metadata;
    }
}
