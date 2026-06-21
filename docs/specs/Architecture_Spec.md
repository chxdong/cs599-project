# Architecture Spec

## 总体架构

系统采用前后端分离结构：

- 前端：Vue 3 + Vite
- 后端：Spring Boot
- 数据层：本地劳动法律条文知识库 `articles.tsv`

## 后端模块

### 1. Controller 层

- `LegalAssistantController`
- 提供 `/api/chat`、`/api/articles`、`/api/health`、`/api/suggestions`、`/api/traces/{id}`、`/api/metrics/summary`、`/api/evaluation/run`

### 2. Service 层

- `LegalKnowledgeService`
  - 多步骤问答工作流
  - 检索、过滤、回答生成
  - 工具调用轨迹记录
- `SessionMemoryService`
  - 会话记忆
  - 保存最近问题与摘要
- `TraceStoreService`
  - 保存 trace
  - 汇总 metrics
- `EvaluationService`
  - 执行基准测试问题

### 3. 数据层

- `data/data1.json`：原始法律条文
- `data/articles.tsv`：后端检索使用的数据文件

## Agent 工作流

1. 接收问题
2. 加载会话记忆
3. 结合历史重写问题
4. 判断是否属于劳动法范围
5. 调用检索工具获取法条
6. 过滤低分法条
7. 生成结构化回答
8. 生成追问建议
9. 更新会话记忆
10. 保存 trace

## 课程核心技术要素映射

### SDD 规格驱动开发

- 通过 `Product_Spec.md`、`Architecture_Spec.md`、`API_Spec.md` 明确系统规格

### 工具使用 / Function Calling

- 后端内部实现了结构化工具调用轨迹
- 当前工具包括：
  - `domain_scope_checker`
  - `article_search_tool`
  - `follow_up_generator_tool`

### 记忆机制

- 使用会话窗口记忆保存最近若干问题
- 对短追问进行上下文补全

### 状态管理与多步骤推理

- 后端工作流被拆成多个明确状态步骤
- 每一步都会记录到 trace 中

### 可观测性与评估

- 提供 trace 查询接口
- 提供 metrics 汇总接口
- 提供 evaluation 基准测试接口
