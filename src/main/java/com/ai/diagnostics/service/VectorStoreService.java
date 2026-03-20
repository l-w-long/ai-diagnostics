package com.ai.diagnostics.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class VectorStoreService {

    private boolean initialized = false;

    public VectorStoreService() {
        this.initialized = true;
        log.info("VectorStoreService 初始化完成 (Mock 模式)");
    }

    public void ingestDocument(String content) {
        log.info("Mock: 文档已摄入到向量库 - {}", content.substring(0, Math.min(100, content.length())));
    }

    public String retrieveSimilarCases(String query, int topK) {
        log.info("Mock: 检索相似案例 - 查询: {}, topK: {}", query, topK);
        return """
            历史案例1: 数据库连接超时通常由连接池配置不当或磁盘 IO 过高导致
            历史案例2: 查询慢可检查是否有新索引或优化 SQL
            """;
    }

    public boolean isAvailable() {
        return initialized;
    }
}
