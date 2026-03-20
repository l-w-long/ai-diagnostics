package com.ai.diagnostics.service;

import dev.langchain4j.service.AiServices;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class DiagnosticsAgent {

    private final AiServices<Assistant> aiServices;
    private final Assistant assistant;

    public String diagnose(String errorLog) {
        log.info("开始诊断错误日志: {}", errorLog);
        try {
            String result = assistant.diagnose(errorLog);
            log.info("诊断完成");
            return result;
        } catch (Exception e) {
            log.error("诊断失败", e);
            return "诊断失败: " + e.getMessage();
        }
    }
}
