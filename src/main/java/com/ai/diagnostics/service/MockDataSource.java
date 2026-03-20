package com.ai.diagnostics.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class MockDataSource {

    @Value("${datasource.mock.enabled:true}")
    private boolean mockEnabled;

    public String searchErrorLogs(String query, String timeRange) {
        log.info("Mock: 搜索错误日志 - enabled: {}", mockEnabled);
        if (!mockEnabled) {
            throw new UnsupportedOperationException("Mock 已禁用，请配置真实数据源");
        }
        return """
            {
                "logs": [
                    {"timestamp": "2026-03-20T10:30:00Z", "level": "ERROR", "host": "gerrit-db-01", "message": "Connection timeout to database"},
                    {"timestamp": "2026-03-20T10:30:05Z", "level": "ERROR", "host": "gerrit-db-01", "message": "Failed to execute query: SELECT * FROM changes"},
                    {"timestamp": "2026-03-20T10:30:10Z", "level": "ERROR", "host": "gerrit-db-01", "message": "Connection pool exhausted"},
                    {"timestamp": "2026-03-20T10:29:55Z", "level": "WARN", "host": "gerrit-app-01", "message": "Slow query detected: 5000ms"}
                ]
            }
            """;
    }

    public String queryPrometheusMetrics(String metric, String timeRange) {
        log.info("Mock: 查询 Prometheus 指标 - enabled: {}", mockEnabled);
        if (!mockEnabled) {
            throw new UnsupportedOperationException("Mock 已禁用，请配置真实数据源");
        }
        return """
            {
                "metric": "%s",
                "timeRange": "%s",
                "values": [
                    {"timestamp": "2026-03-20T10:25:00Z", "value": 0.75},
                    {"timestamp": "2026-03-20T10:26:00Z", "value": 0.82},
                    {"timestamp": "2026-03-20T10:27:00Z", "value": 0.89},
                    {"timestamp": "2026-03-20T10:28:00Z", "value": 0.95},
                    {"timestamp": "2026-03-20T10:29:00Z", "value": 0.98},
                    {"timestamp": "2026-03-20T10:30:00Z", "value": 1.0}
                ]
            }
            """.formatted(metric, timeRange);
    }

    public String queryGerritChanges(String project) {
        log.info("Mock: 查询 Gerrit 变更 - enabled: {}", mockEnabled);
        if (!mockEnabled) {
            throw new UnsupportedOperationException("Mock 已禁用，请配置真实数据源");
        }
        return """
            {
                "changes": [
                    {"id": "I123abc456", "project": "%s", "subject": "Optimize database connection pool", "status": "MERGED", "mergedAt": "2026-03-19T15:30:00Z", "author": "developer1"},
                    {"id": "I789def012", "project": "%s", "subject": "Add new index for changes table", "status": "MERGED", "mergedAt": "2026-03-18T10:00:00Z", "author": "developer2"},
                    {"id": "I345ghi678", "project": "%s", "subject": "Fix query performance issue", "status": "MERGED", "mergedAt": "2026-03-17T14:20:00Z", "author": "developer1"}
                ]
            }
            """.formatted(project, project, project);
    }
}
