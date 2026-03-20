# AI 智能诊断系统 - Java 需求设计文档

## 1. 系统概述

本系统旨在构建一个多数据源集成的智能诊断平台，通过整合日志、指标、链路追踪等多种数据源，利用 AI 技术实现自动化故障诊断。

---

## 2. 系统架构

### 2.1 架构分层图

```
┌─────────────────────────────────────────────────────────┐
│                    数据源层 (Sources)                    │
│  ELK (日志) | Prometheus (指标) | Gerrit DB (元数据)     │
│  SkyWalking/Jaeger (链路追踪)                             │
└─────────────────────────────────────────────────────────┘
                           │
                           ▼
┌─────────────────────────────────────────────────────────┐
│                  数据代理层 (Data Connectors)            │
│  ES Client / PromQL Client / SQL Client                  │
│  统一查询接口: fetchData(source, query, time_range)      │
└─────────────────────────────────────────────────────────┘
                           │
                           ▼
┌─────────────────────────────────────────────────────────┐
│                  任务编排层 (Orchestrator)                │
│  1. 识别异常 (从 ELK 发现 Error)                         │
│  2. 关联查询 (Prometheus + Gerrit)                       │
│  3. 数据融合 (多维数据打平，准备给 AI)                    │
└─────────────────────────────────────────────────────────┘
                           │
                           ▼
┌─────────────────────────────────────────────────────────┐
│              LLM 适配层 (Multi-Model Support)           │
│                 本地 Ollama / 外部 DeepSeek              │
└─────────────────────────────────────────────────────────┘
```

### 2.2 架构优势

- **解耦性**：新增数据源（如 ClickHouse）只需编写对应 Connector，无需改动 AI 逻辑
- **智能性**：AI 从"复读机"升级为能跨平台调取证据的"侦探"

---

## 3. 核心功能设计

### 3.1 统一上下文视图 (Unified Context)

当日志报错时，系统自动执行"时空关联查询"：

| 关联类型 | 说明 | 示例 |
|---------|------|------|
| 空间关联 | 查询同一 Host/Pod 的所有相关日志 | System, App, Security 日志 |
| 指标关联 | 查询报错时刻的资源指标 | Connection Timeout 时检查连接池状态 |
| 变更关联 | 查询报错前是否有代码合入 | 通过 Gerrit API 查看 Merge 记录 |

### 3.2 分治逻辑 (ReAct 模式)

针对多源数据，采用 ReAct 模式实现智能诊断：

```
思考 (Thought) → 行动 (Action) → 观察 (Observation) → 结论 (Final Answer)
```

**示例流程**：
1. AI 发现 Gerrit 日志慢，思考"需要查主库磁盘 IO"
2. 调用 Prometheus Connector 执行查询
3. 观察到 IO 达到 100%
4. 给出诊断结论："因 Gerrit 主库磁盘 IO 到顶，建议扩容 SSD"

### 3.3 数据脱敏网关

- 在 Data Connectors 层强制执行 PII 脱敏
- 对敏感业务数据，只发送"异常统计特征"给公有云模型
- 原始日志片段留给内网 Ollama 处理

---

## 4. 技术选型

### 4.1 Java 技术栈

| 类别 | 推荐方案 | 说明 |
|------|---------|------|
| 后端框架 | Spring Boot | 成熟稳定的 Java 生态 |
| AI 框架 | LangChain4j | Java 版 LangChain，支持工具调用、RAG |
| 向量库 | ChromaDB (HTTP) | 轻量级，零运维，适合验证 |
| LLM | DeepSeek / OpenAI API | 远程 API 调用 |
| 配置管理 | application.yml | 轻量化配置 |
| 部署方式 | K3s | 轻量级 Kubernetes，生产环境部署 |

### 4.2 LangChain4j 支持的能力

| 功能 | 支持情况 |
|------|---------|
| 工具调用 (Tool Calling) | ✅ 完全支持 |
| ReAct 模式 | ✅ 完全支持 |
| RAG（检索增强生成） | ✅ 完全支持 |
| 多模型统一接口 | ✅ DeepSeek、OpenAI、Ollama 等 |
| 向量存储集成 | ✅ ChromaDB、Milvus、Qdrant、Pinecone 等 |

### 4.3 技术选型详解

**后端框架：Spring Boot**
- 成熟的 Java 生态，企业级应用首选
- 丰富的中间件集成能力

**AI 框架：LangChain4j**
- Java 版本的 LangChain
- 提供标准化组件（Chains, Tools, Memory, Agents）
- 支持 ReAct 模式实现多步骤诊断流程

**向量库：ChromaDB HTTP**
- 轻量级嵌入式数据库，只需 pip install chromadb
- HTTP 模式部署，Java 通过 REST API 调用
- 适合验证阶段，生产环境可切换 Milvus/Qdrant

**部署方式：K3s**
- 轻量级 Kubernetes 发行版，适合边缘和小型部署
- 用于生产环境服务编排和数据源联调
- 服务器配置信息见 skill 配置

---

## 5. 快速验证方案

### 5.1 推荐技术组合

**Spring Boot + LangChain4j + ChromaDB (HTTP) + DeepSeek API**

这是 Java 生态的"最小可行性架构 (MVP)"，可快速验证核心逻辑。

### 5.2 优势

| 特性 | 说明 |
|------|------|
| 企业级框架 | Spring Boot 提供完整的工程化能力 |
| 统一 AI 接口 | LangChain4j 封装多模型调用 |
| 轻量验证 | ChromaDB HTTP 模式无需额外部署 |
| API 调用 | DeepSeek/OpenAI 兼容，数据通过 API 调用 |

### 5.3 项目依赖 (pom.xml)

```xml
<dependencies>
    <!-- Spring Boot -->
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-web</artifactId>
    </dependency>

    <!-- LangChain4j -->
    <dependency>
        <groupId>dev.langchain4j</groupId>
        <artifactId>langchain4j</artifactId>
        <version>1.0.0</version>
    </dependency>
    
    <!-- LLM: DeepSeek / OpenAI API -->
    <dependency>
        <groupId>dev.langchain4j</groupId>
        <artifactId>langchain4j-open-ai</artifactId>
        <version>1.0.0</version>
    </dependency>

    <!-- 向量存储: ChromaDB HTTP -->
    <dependency>
        <groupId>dev.langchain4j</groupId>
        <artifactId>langchain4j-chroma</artifactId>
        <version>1.0.0</version>
    </dependency>

    <!-- HTTP 客户端 -->
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-webflux</artifactId>
    </dependency>
</dependencies>
```

### 5.4 配置文件 (application.yml)

```yaml
spring:
  application:
    name: ai-diagnostics

langchain4j:
  open-ai:
    api-key: ${DEEPSEEK_API_KEY}
    base-url: https://api.deepseek.com
    model-name: deepseek-chat

chroma:
  base-url: ${CHROMA_BASE_URL:http://localhost:8000}

datasource:
  mock:
    enabled: true  # 开发阶段使用 Mock 数据源
  # 真实环境配置（从 K3s ConfigMap 或环境变量读取）
  # elasticsearch:
  #   url: ${ELASTICSEARCH_URL:http://elasticsearch:9200}
  # prometheus:
  #   url: ${PROMETHEUS_URL:http://prometheus:9090}
  # gerrit:
  #   url: ${GERRIT_URL:http://gerrit:8080}
```

> 注：开发阶段使用 Mock 数据源，K3s 部署时通过 ConfigMap 管理配置。

### 5.5 Dockerfile

```dockerfile
FROM eclipse-temurin:17-jdk-alpine AS builder
WORKDIR /app
COPY pom.xml .
COPY src ./src
RUN apk add --no-cache maven && mvn package -DskipTests

FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
COPY --from=builder /app/target/*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
```

### 5.5 核心代码示例

**1. 配置 DeepSeek API 模型**

```java
@Configuration
public class LLMConfig {
    
    @Value("${langchain4j.open-ai.api-key}")
    private String apiKey;
    
    @Value("${langchain4j.open-ai.base-url}")
    private String baseUrl;

    @Bean
    public ChatLanguageModel chatModel() {
        return OpenAiChatModel.builder()
                .apiKey(apiKey)
                .baseUrl(baseUrl)
                .modelName("deepseek-chat")
                .temperature(0.7)
                .build();
    }

    @Bean
    public AiServices aiServices(ChatLanguageModel chatModel) {
        return AiServices.builder(Assistant.class)
                .chatLanguageModel(chatModel)
                .build();
    }

}
```

**2. 定义诊断工具 (Tool)**

```java
@Service
public class DiagnosticsTools {

    @Tool("从 ELK 查询错误日志")
    String searchErrorLogs(@P("查询条件") String query,
                          @P("时间范围") String timeRange) {
        return elasticsearchClient.search(query, timeRange);
    }

    @Tool("查询 Prometheus 指标")
    String queryPrometheusMetrics(@P("指标名称") String metric,
                                  @P("时间范围") String timeRange) {
        return prometheusClient.query(metric, timeRange);
    }

    @Tool("查询 Gerrit 代码变更")
    String queryGerritChanges(@P("项目名称") String project) {
        return gerritClient.queryChanges(project);
    }
}
```

**3. 构建 ReAct 诊断 Agent**
```java
interface Assistant {
    String diagnose(@UserMessage String logError);
}

@Service
public class DiagnosticsAgent {
    private final Assistant assistant;

    public DiagnosticsAgent(AiServices aiServices, DiagnosticsService tools) {
        this.assistant = aiServices
                .bindTools(tools)
                .build(Assistant.class);
    }

    public String diagnose(String errorLog) {
        return assistant.diagnose(errorLog);
    }
}
```

**4. RAG 向量检索 (ChromaDB HTTP)**

```java
@Service
public class VectorStoreService {

    @Value("${chroma.base-url}")
    private String chromaUrl;

    private EmbeddingModel embeddingModel;

    @PostConstruct
    public void init() {
        embeddingModel = new AllMiniLmL6V2EmbeddingModel();
    }

    public void initVectorStore(List<Document> documents) {
        ChromaEmbeddingStore store = ChromaEmbeddingStore.builder()
                .baseUrl(chromaUrl)
                .collectionName("diagnostics")
                .build();

        List<TextSegment> segments = documents.stream()
                .map(doc -> TextSegment.from(doc.getContent()))
                .toList();

        new Ingestor(embeddingModel, store).ingest(segments);
    }

    public List<String> retrieveSimilarCases(String query, int topK) {
        ChromaEmbeddingStore store = ChromaEmbeddingStore.builder()
                .baseUrl(chromaUrl)
                .collectionName("diagnostics")
                .build();

        Embedding queryEmbedding = embeddingModel.embed(query).content();
        
        return store.findRelevant(queryEmbedding, topK).stream()
                .map(r -> r.embedded().text())
                .toList();
    }
}
```

### 5.6 下一步：从"查数据"到"做诊断"

将 RAG 检索结果与当前日志结合，发送给 AI：

```
已知历史经验：{similar_docs}。当前报错：{current_log}。请给出详细的排查步骤。
```

### 5.7 Mock 数据源

为了简化开发和联调，系统提供 Mock 数据源：

```java
@Service
public class MockDataSource {

    @Value("${datasource.mock.enabled:false}")
    private boolean mockEnabled;

    public String searchErrorLogs(String query, String timeRange) {
        if (!mockEnabled) {
            throw new UnsupportedOperationException("Mock 已禁用，请配置真实数据源");
        }
        return """
            {
                "logs": [
                    {"timestamp": "2026-03-20T10:30:00Z", "level": "ERROR", "message": "Connection timeout to database"},
                    {"timestamp": "2026-03-20T10:30:05Z", "level": "ERROR", "message": "Failed to execute query: SELECT * FROM users"}
                ]
            }
            """;
    }

    public String queryPrometheusMetrics(String metric, String timeRange) {
        if (!mockEnabled) {
            throw new UnsupportedOperationException("Mock 已禁用，请配置真实数据源");
        }
        return """
            {
                "metric": "%s",
                "values": [0.85, 0.92, 0.95, 0.98, 1.0]
            }
            """.formatted(metric);
    }

    public String queryGerritChanges(String project) {
        if (!mockEnabled) {
            throw new UnsupportedOperationException("Mock 已禁用，请配置真实数据源");
        }
        return """
            {
                "changes": [
                    {"id": "I123abc", "project": "%s", "subject": "Fix database connection pool", "status": "MERGED"}
                ]
            }
            """.formatted(project);
    }
}
```

**配置说明**：
- 开发阶段：设置 `datasource.mock.enabled=true`
- 生产环境：设置 `datasource.mock.enabled=false` 并配置真实数据源地址

---

## 6. 实施建议

### 6.1 实施路线

| 阶段 | 后端 | AI 框架 | 向量库 | LLM | 部署方式 | 数据源 |
|------|------|---------|--------|-----|----------|--------|
| 快速验证 | Spring Boot | LangChain4j | ChromaDB (HTTP) | DeepSeek API | 本地运行 | Mock |
| 生产环境 | Spring Boot | LangChain4j | Milvus / Qdrant | DeepSeek / OpenAI | K3s | 真实服务 |

### 6.2 K3s 部署

#### 部署架构

```
┌─────────────────────────────────────────────────────────────┐
│                         K3s Cluster                         │
│  ┌─────────────┐  ┌─────────────┐  ┌─────────────┐          │
│  │ ai-diagnostics │ │  ChromaDB  │  │  Prometheus │          │
│  │   (Service)  │  │  (Vector)   │  │  (指标数据)  │          │
│  └─────────────┘  └─────────────┘  └─────────────┘          │
│                                                              │
│  ┌─────────────┐  ┌─────────────┐  ┌─────────────┐          │
│  │ Elasticsearch │ │   Gerrit   │  │ SkyWalking  │          │
│  │   (日志)    │  │  (代码)     │  │  (链路)     │          │
│  └─────────────┘  └─────────────┘  └─────────────┘          │
└─────────────────────────────────────────────────────────────┘
```

#### K3s 部署清单 (k3s-manifests/)

**1. ConfigMap - 应用配置**

```yaml
apiVersion: v1
kind: ConfigMap
metadata:
  name: ai-diagnostics-config
data:
  DEEPSEEK_API_KEY: "your-api-key"
  CHROMA_BASE_URL: "http://chroma:8000"
  # 数据源配置（开发阶段使用 Mock，无需配置）
  # ELASTICSEARCH_URL: "http://elasticsearch:9200"
  # PROMETHEUS_URL: "http://prometheus:9090"
  # GERRIT_URL: "http://gerrit:8080"
```

**2. Deployment - 应用服务**

```yaml
apiVersion: apps/v1
kind: Deployment
metadata:
  name: ai-diagnostics
spec:
  replicas: 2
  selector:
    matchLabels:
      app: ai-diagnostics
  template:
    metadata:
      labels:
        app: ai-diagnostics
    spec:
      containers:
        - name: ai-diagnostics
          image: ai-diagnostics:latest
          ports:
            - containerPort: 8080
          envFrom:
            - configMapRef:
                name: ai-diagnostics-config
          resources:
            requests:
              memory: "512Mi"
              cpu: "250m"
            limits:
              memory: "2Gi"
              cpu: "1000m"
```

**3. Service - 服务暴露**

```yaml
apiVersion: v1
kind: Service
metadata:
  name: ai-diagnostics-svc
spec:
  selector:
    app: ai-diagnostics
  ports:
    - protocol: TCP
      port: 8080
      targetPort: 8080
  type: ClusterIP
```

**4. Ingress - 外部访问**

```yaml
apiVersion: networking.k8s.io/v1
kind: Ingress
metadata:
  name: ai-diagnostics-ingress
spec:
  rules:
    - host: ai-diagnostics.local
      http:
        paths:
          - path: /
            pathType: Prefix
            backend:
              service:
                name: ai-diagnostics-svc
                port:
                  number: 8080
```

#### 部署命令

```bash
# 构建镜像
docker build -t ai-diagnostics:latest .

# 导入 K3s (如果使用 containerd)
docker save ai-diagnostics:latest | sudo k3s ctr images import -

# 应用部署清单
kubectl apply -f k3s-manifests/

# 查看部署状态
kubectl get pods -l app=ai-diagnostics

# 查看日志
kubectl logs -l app=ai-diagnostics -f
```

### 6.3 联调说明

**开发阶段**：本地运行应用，使用 Mock 数据源进行开发和调试，无需连接真实服务。

**K3s 联调流程**：
1. 通过 K3s 部署应用，验证服务编排
2. Mock 数据源以容器或 ConfigMap 形式提供
3. 验证 AI 诊断逻辑正确性

**K3s 操作**：
- **服务发现**：K3s 内置 CoreDNS 支持服务名解析
- **配置更新**：修改 ConfigMap 后自动生效，无需重启 Pod
- **日志查看**：`kubectl logs` 查看各服务日志

### 6.4 验证检查清单

- [ ] Spring Boot 项目本地编译通过
- [ ] LangChain4j 集成成功
- [ ] DeepSeek API 连通测试
- [ ] ChromaDB HTTP 服务启动
- [ ] Docker 镜像构建成功
- [ ] K3s 集群部署完成
- [ ] 数据源连接验证（ELK/Prometheus/Gerrit）
- [ ] 实现 ReAct 诊断流程
- [ ] 完成 RAG 向量检索集成

### 6.5 注意事项

1. **向量生成**：LangChain4j 使用 `AllMiniLmL6V2EmbeddingModel` 生成向量（本地计算，无需额外服务）
2. **ChromaDB 部署**：启动命令 `pip install chromadb && chroma run --host 0.0.0.0 --port 8000`
3. **Mock 数据源**：开发和联调阶段使用 Mock 数据源，设置 `datasource.mock.enabled=true`
4. **API 成本**：DeepSeek API 按 token 计费，建议在开发测试时控制调用频率
5. **K3s 资源**：确保集群有足够资源（建议 4核8G 起步）

---

## 7. 参考资源

| 资源 | 链接 |
|------|------|
| LangChain4j 官方文档 | https://docs.langchain4j.dev/ |
| LangChain4j GitHub | https://github.com/langchain4j/langchain4j |
| DeepSeek API 文档 | https://platform.deepseek.com/ |
| ChromaDB 官网 | https://www.trychroma.com/ |
| K3s 官方文档 | https://docs.k3s.io/ |
| Milvus 向量库 | https://milvus.io/ |
| Qdrant 向量库 | https://qdrant.tech/ |
