package com.ai.diagnostics.controller;

import com.ai.diagnostics.service.DiagnosticsAgent;
import com.ai.diagnostics.service.VectorStoreService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class DiagnosticsController {

    private final DiagnosticsAgent diagnosticsAgent;
    private final VectorStoreService vectorStoreService;

    @PostMapping("/diagnose")
    public ResponseEntity<Map<String, Object>> diagnose(@RequestBody DiagnoseRequest request) {
        log.info("收到诊断请求 - 错误日志: {}", request.errorLog());

        String similarCases = "";
        if (vectorStoreService.isAvailable()) {
            similarCases = String.join("\n---\n", 
                    vectorStoreService.retrieveSimilarCases(request.errorLog(), 3));
        }

        String enhancedPrompt = request.errorLog();
        if (!similarCases.isEmpty()) {
            enhancedPrompt = "已知历史经验：\n" + similarCases + "\n\n当前报错：\n" + request.errorLog() + 
                    "\n\n请结合历史经验给出详细的排查步骤。";
        }

        String result = diagnosticsAgent.diagnose(enhancedPrompt);

        return ResponseEntity.ok(Map.of(
                "success", true,
                "errorLog", request.errorLog(),
                "diagnosis", result,
                "similarCasesUsed", !similarCases.isEmpty()
        ));
    }

    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> health() {
        return ResponseEntity.ok(Map.of(
                "status", "UP",
                "mockDataSource", true,
                "vectorStore", vectorStoreService.isAvailable() ? "connected" : "unavailable"
        ));
    }

    @PostMapping("/ingest")
    public ResponseEntity<Map<String, Object>> ingestDocument(@RequestBody Map<String, String> request) {
        String content = request.get("content");
        if (content == null || content.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("error", "content is required"));
        }
        vectorStoreService.ingestDocument(content);
        return ResponseEntity.ok(Map.of("success", true, "message", "Document ingested"));
    }

    public record DiagnoseRequest(String errorLog) {}
}
