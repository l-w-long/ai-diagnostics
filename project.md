# AI 智能诊断系统 - 需求设计文档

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

### 4.1 技术栈概览

| 类别 | 推荐方案 | 说明 |
|------|---------|------|
| 后端框架 | LangChain / LangGraph | AI 应用开发框架，负责"调工具"和"走流程" |
| 配置中心 | Nacos / Apollo | 多环境配置管理，支持动态修改 |
| 向量库 | Milvus | 海量向量数据存储，支持 RAG |
| 本地向量 | ChromaDB / FAISS | 轻量级替代方案，适合初期验证 |

### 4.2 技术选型详解

**后端框架：LangChain / LangGraph**
- LangChain：提供标准化组件（Chains, Memory, Agents），快速连接各类工具
- LangGraph：进阶版，支持循环逻辑和状态管理，可视化定义 AI 思考路径

**配置中心：Nacos / Apollo**
- Nacos（阿里）：服务发现 + 配置管理，支持动态修改 Prompt 和模型地址
- Apollo（携程）：细粒度权限控制，适合生产环境

**向量库：Milvus**
- 专为海量向量数据设计
- 支持毫秒级相似度检索
- 适用于 RAG（检索增强生成）

---

## 5. 快速验证方案

### 5.1 推荐技术组合

**Python + ChromaDB + LangChain**

这是目前业界公认的"最小可行性架构 (MVP)"，可在一小时内完成搭建。

### 5.2 优势

| 特性 | 说明 |
|------|------|
| 零部署 | 嵌入式数据库，类似 SQLite |
| 原生集成 | LangChain 对 Chroma 支持完善 |
| 内存模式 | 支持 in-memory 运行，适合调试 |

### 5.3 开发步骤

**第一步：环境准备**

```bash
pip install langchain langchain-community chromadb sentence-transformers
```

**第二步：核心代码示例**

```python
from langchain_community.vectorstores import Chroma
from langchain_community.embeddings import HuggingFaceEmbeddings
from langchain.docstore.document import Document

# 初始化本地向量化模型（免费、离线）
embeddings = HuggingFaceEmbeddings(model_name="all-MiniLM-L6-v2")

# 准备历史故障文档
docs = [
    Document(page_content="Gerrit 数据库连接超时，通常是因为 DB 最大连接数配置太小", metadata={"source": "wiki"}),
    Document(page_content="Git Push 报错 500，检查磁盘空间是否已满", metadata={"source": "ops_manual"})
]

# 创建本地向量库
vectorstore = Chroma.from_documents(documents=docs, embedding=embeddings, persist_directory="./chroma_db")

# 执行检索
current_log = "Fatal: connection pool exhausted in Gerrit master"
similar_docs = vectorstore.similarity_search(current_log, k=1)
print(f"最匹配的历史经验: {similar_docs[0].page_content}")
```

### 5.4 接入多模型

- 本地 Ollama：`from langchain_community.llms import Ollama`
- 远程 DeepSeek：`from langchain_openai import ChatOpenAI`（兼容 OpenAI 协议）

### 5.5 下一步：从"查数据"到"做诊断"

将检索结果塞入 Prompt 模板：
```
已知历史经验：{similar_docs}。当前报错：{current_log}。请给出详细的排查步骤。
```

---

## 6. 实施建议

### 6.1 初学者路线

| 阶段 | 后端 | 配置 | 向量库 |
|------|------|------|--------|
| 初期 | LangChain | 本地 YAML | ChromaDB |
| 后期 | LangGraph | Nacos | Milvus |

### 6.2 资源建议

- 数据量 < 万级：使用 ChromaDB 或 FAISS 降低运维成本
- 数据量 > 万级：使用 Milvus 支持生产级向量检索
