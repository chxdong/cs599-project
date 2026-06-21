# 劳动法律助手

## 项目简介

劳动法律助手是一个面向劳动法咨询场景的智能体 Web 应用。本项目基于本地法律知识库、会话记忆与 DeepSeek RAG 生成能力，为普通用户提供更易理解的劳动法问答服务，并通过前后端分离方式完成企业应用智能化改造展示。

## 方向

方向二：企业级应用软件的 Agent 改造

## 技术栈

- AI IDE：Trae CN / AI 编程辅助工作流
- LLM：DeepSeek API（`deepseek-v4-flash`）
- 后端框架：Spring Boot 3
- 前端框架：Vue 3 + Vite
- 知识库：本地 `TSV` 法条数据
- 能力设计：Agentic RAG、会话记忆、状态化工作流、Trace、Benchmark
- 构建工具：Maven、npm

## 目录结构

```text
demo_23/
├─ backend-springboot/        # Spring Boot 后端，负责问答、检索、记忆、追踪与评测
├─ frontend-vue/              # Vue 用户网页端，负责对话交互与法条展示
├─ data/                      # 本地法律知识库与原始数据
├─ docs/                      # 报告与规格文档
│  ├─ CS599_大作业报告.md
│  └─ specs/
│     ├─ Product_Spec.md
│     ├─ Architecture_Spec.md
│     └─ API_Spec.md
└─ README.md                  # 项目说明与启动指南
```

## 项目功能

- 劳动法问题问答
- 本地法律知识库检索
- DeepSeek + RAG 通俗化回答生成
- 多轮对话会话记忆
- 命中法条展示与推荐追问
- Trace 查询与指标统计
- 默认 Benchmark 评测接口

## 环境搭建

### 1. 依赖安装

前置环境建议：

- JDK 17
- Maven 3.9+
- Node.js 18+
- npm 9+

安装前端依赖：

```powershell
cd frontend-vue
npm install
```

### 2. 环境变量配置

根据课程要求，`API Key` 不得硬编码到代码或配置文件中，必须通过环境变量提供：

```text
DEEPSEEK_API_KEY
```

PowerShell 临时配置：

```powershell
$env:DEEPSEEK_API_KEY="sk-你的DeepSeekKey"
```

Windows 永久配置：

```powershell
setx DEEPSEEK_API_KEY "sk-你的DeepSeekKey"
```

设置完成后，请重新打开终端。

### 3. 启动步骤

启动后端：

```powershell
cd backend-springboot
mvn spring-boot:run
```

后端默认地址：

```text
http://127.0.0.1:8080
```

启动前端：

```powershell
cd frontend-vue
npm run dev
```

前端默认地址：

```text
http://127.0.0.1:5173
```

## 主要接口

- `GET /api/health`
- `GET /api/articles?query=...&limit=5`
- `GET /api/suggestions`
- `POST /api/chat`
- `GET /api/traces/{traceId}`
- `GET /api/metrics/summary`
- `POST /api/evaluation/run`

## 项目状态

- [x] Proposal
- [x] MVP
- [x] Final

## 说明

- 当前系统采用“本地法条检索 + DeepSeek RAG 生成”的回答方式。
- 当本地知识库未命中或命中不足时，系统会进行模型兜底说明。
- 所有模型访问令牌均通过环境变量读取，不写入仓库。
