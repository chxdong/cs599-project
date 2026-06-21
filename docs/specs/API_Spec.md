# API Spec

## Base URL

`http://127.0.0.1:8080/api`

## 1. 健康检查

### `GET /health`

响应示例：

```json
{
  "status": "ok",
  "articles": 205,
  "mode": "springboot-rule-rag",
  "dataFile": "D:\\...\\articles.tsv"
}
```

## 2. 法条检索

### `GET /articles?query=...&limit=5`

响应示例：

```json
{
  "query": "拖欠工资怎么办",
  "results": [
    {
      "title": "中华人民共和国劳动合同法 第三十条",
      "lawName": "中华人民共和国劳动合同法",
      "article": "第三十条",
      "score": 0.98,
      "excerpt": "..."
    }
  ]
}
```

## 3. 问答接口

### `POST /chat`

请求体：

```json
{
  "message": "试用期被辞退，公司需要说明理由吗？",
  "sessionId": "session-123",
  "history": [
    { "role": "user", "content": "..." }
  ]
}
```

响应体：

```json
{
  "answer": "结论：...",
  "references": [],
  "matchedCount": 3,
  "mode": "springboot-rule-rag",
  "followUpQuestions": [],
  "sessionId": "session-123",
  "traceId": "trace-xxx"
}
```

## 4. 建议问题

### `GET /suggestions`

响应体：

```json
{
  "suggestions": [
    "试用期被辞退，公司需要说明理由吗？"
  ]
}
```

## 5. Trace 查询

### `GET /traces/{traceId}`

返回工作流步骤、工具调用和记忆快照。

## 6. Metrics 汇总

### `GET /metrics/summary`

返回累计请求数、工具调用数、活跃会话数和 trace 数量。

## 7. 评测接口

### `POST /evaluation/run`

运行默认测试集，输出通过率和逐题结果。
