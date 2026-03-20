package com.ai.diagnostics.service;

import dev.langchain4j.agent.tool.Tool;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class DiagnosticsTools {

    private final MockDataSource mockDataSource;

    @Value("${langchain4j.open-ai.api-key}")
    private String apiKey;

    @Value("${langchain4j.open-ai.base-url}")
    private String baseUrl;

    @Value("${langchain4j.open-ai.model-name}")
    private String modelName;

    @Tool("从 ELK 查询错误日志，参数：查询条件，时间范围")
    public String searchErrorLogs(String query, String timeRange) {
        log.info("查询错误日志 - 查询条件: {}, 时间范围: {}", query, timeRange);
        return mockDataSource.searchErrorLogs(query, timeRange);
    }

    @Tool("查询 Prometheus 指标，参数：指标名称，时间范围")
    public String queryPrometheusMetrics(String metric, String timeRange) {
        log.info("查询 Prometheus 指标 - 指标: {}, 时间范围: {}", metric, timeRange);
        return mockDataSource.queryPrometheusMetrics(metric, timeRange);
    }

    @Tool("查询 Gerrit 代码变更，参数：项目名称")
    public String queryGerritChanges(String project) {
        log.info("查询 Gerrit 变更 - 项目: {}", project);
        return mockDataSource.queryGerritChanges(project);
    }

    @Tool("获取当前系统时间")
    public String getCurrentTime() {
        return java.time.LocalDateTime.now().toString();
    }
}
