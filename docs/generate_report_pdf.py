from __future__ import annotations

from dataclasses import dataclass
from pathlib import Path
from typing import Iterable

from reportlab.lib import colors
from reportlab.lib.enums import TA_CENTER, TA_JUSTIFY, TA_LEFT
from reportlab.lib.pagesizes import A4
from reportlab.lib.styles import ParagraphStyle, getSampleStyleSheet
from reportlab.lib.units import cm
from reportlab.pdfbase import pdfmetrics
from reportlab.pdfbase.ttfonts import TTFont
from reportlab.platypus import (
    BaseDocTemplate,
    Frame,
    ListFlowable,
    ListItem,
    PageBreak,
    PageTemplate,
    Paragraph,
    Spacer,
    Table,
    TableStyle,
)


ROOT = Path(__file__).resolve().parent
OUTPUT = ROOT / "CS599_大作业报告.pdf"


def register_fonts() -> None:
    pdfmetrics.registerFont(TTFont("YaHei", r"C:\Windows\Fonts\msyh.ttc"))
    pdfmetrics.registerFont(TTFont("YaHeiBold", r"C:\Windows\Fonts\msyhbd.ttc"))
    pdfmetrics.registerFont(TTFont("SimHei", r"C:\Windows\Fonts\simhei.ttf"))


def build_styles():
    styles = getSampleStyleSheet()
    styles.add(
        ParagraphStyle(
            name="CnTitle",
            fontName="SimHei",
            fontSize=21,
            leading=28,
            alignment=TA_CENTER,
            textColor=colors.HexColor("#2D2217"),
            spaceAfter=18,
        )
    )
    styles.add(
        ParagraphStyle(
            name="CnSubtitle",
            fontName="YaHeiBold",
            fontSize=11,
            leading=16,
            alignment=TA_CENTER,
            textColor=colors.HexColor("#6A5844"),
            spaceAfter=14,
        )
    )
    styles.add(
        ParagraphStyle(
            name="Section1",
            fontName="SimHei",
            fontSize=15,
            leading=22,
            textColor=colors.HexColor("#7F3C21"),
            spaceBefore=14,
            spaceAfter=8,
        )
    )
    styles.add(
        ParagraphStyle(
            name="Section2",
            fontName="YaHeiBold",
            fontSize=12,
            leading=18,
            textColor=colors.HexColor("#3D2C20"),
            spaceBefore=10,
            spaceAfter=6,
        )
    )
    styles.add(
        ParagraphStyle(
            name="BodyCn",
            fontName="YaHei",
            fontSize=10.3,
            leading=18,
            alignment=TA_LEFT,
            firstLineIndent=20,
            textColor=colors.HexColor("#222222"),
            spaceAfter=5,
        )
    )
    styles.add(
        ParagraphStyle(
            name="BodyNoIndent",
            fontName="YaHei",
            fontSize=10.3,
            leading=18,
            alignment=TA_LEFT,
            textColor=colors.HexColor("#222222"),
            spaceAfter=5,
        )
    )
    styles.add(
        ParagraphStyle(
            name="SmallCn",
            fontName="YaHei",
            fontSize=9.3,
            leading=15,
            textColor=colors.HexColor("#4A4A4A"),
        )
    )
    styles.add(
        ParagraphStyle(
            name="TocItem",
            fontName="YaHei",
            fontSize=10.5,
            leading=18,
            leftIndent=8,
            textColor=colors.HexColor("#333333"),
        )
    )
    return styles


def p(text: str, style_name: str, styles):
    return Paragraph(text.replace("\n", "<br/>"), styles[style_name])


def bullet_list(items: Iterable[str], styles):
    return ListFlowable(
        [
            ListItem(p(item, "BodyNoIndent", styles), leftIndent=8)
            for item in items
        ],
        bulletType="bullet",
        bulletFontName="YaHei",
        bulletFontSize=9,
        leftIndent=18,
        bulletOffsetY=2,
    )


def numbered_list(items: Iterable[str], styles):
    return ListFlowable(
        [
            ListItem(p(item, "BodyNoIndent", styles), value=i + 1)
            for i, item in enumerate(items)
        ],
        bulletType="1",
        bulletFontName="YaHei",
        bulletFontSize=9.5,
        leftIndent=16,
    )


def simple_table(rows, col_widths, styles):
    normalized = []
    for row in rows:
        normalized.append([p(cell, "BodyNoIndent", styles) for cell in row])
    table = Table(normalized, colWidths=col_widths, repeatRows=1)
    table.setStyle(
        TableStyle(
            [
                ("BACKGROUND", (0, 0), (-1, 0), colors.HexColor("#EEE2D2")),
                ("TEXTCOLOR", (0, 0), (-1, 0), colors.HexColor("#2E2318")),
                ("FONTNAME", (0, 0), (-1, 0), "YaHeiBold"),
                ("FONTSIZE", (0, 0), (-1, -1), 9.5),
                ("LEADING", (0, 0), (-1, -1), 14),
                ("GRID", (0, 0), (-1, -1), 0.4, colors.HexColor("#B89E82")),
                ("BACKGROUND", (0, 1), (-1, -1), colors.white),
                ("VALIGN", (0, 0), (-1, -1), "TOP"),
                ("LEFTPADDING", (0, 0), (-1, -1), 6),
                ("RIGHTPADDING", (0, 0), (-1, -1), 6),
                ("TOPPADDING", (0, 0), (-1, -1), 6),
                ("BOTTOMPADDING", (0, 0), (-1, -1), 6),
            ]
        )
    )
    return table


def add_page_number(canvas, doc):
    canvas.saveState()
    canvas.setStrokeColor(colors.HexColor("#D1C2B3"))
    canvas.line(doc.leftMargin, 1.55 * cm, A4[0] - doc.rightMargin, 1.55 * cm)
    canvas.setFont("YaHei", 9)
    canvas.setFillColor(colors.HexColor("#705B47"))
    canvas.drawRightString(A4[0] - doc.rightMargin, 0.95 * cm, f"第 {canvas.getPageNumber()} 页")
    canvas.restoreState()


def build_story(styles):
    story = []

    story.append(Spacer(1, 3.2 * cm))
    story.append(p("《企业级应用软件设计与开发》", "CnTitle", styles))
    story.append(p("期末大作业报告", "CnTitle", styles))
    story.append(Spacer(1, 0.6 * cm))
    story.append(p("劳动法律助手：基于 DeepSeek + RAG 的劳动法咨询智能体 Web 应用", "CnSubtitle", styles))
    story.append(Spacer(1, 1.4 * cm))

    cover_rows = [
        ["课程名称", "企业级应用软件设计与开发"],
        ["项目名称", "劳动法律助手：基于 DeepSeek + RAG 的劳动法咨询智能体 Web 应用"],
        ["方向", "方向二：企业级应用软件的 Agent 改造"],
        ["学号", "请填写"],
        ["姓名", "请填写"],
        ["专业", "计算机技术 / 软件工程"],
        ["指导教师", "戚欣"],
        ["提交日期", "2026 年 6 月 22 日"],
    ]
    story.append(simple_table([["字段", "内容"], *cover_rows], [3.2 * cm, 11.8 * cm], styles))
    story.append(Spacer(1, 1.2 * cm))
    story.append(
        p(
            "说明：本报告用于《企业级应用软件设计与开发》课程期末大作业提交，建议在导出最终版 PDF 前补全封面中的个人信息，并补入答辩截图或录屏索引。",
            "SmallCn",
            styles,
        )
    )
    story.append(PageBreak())

    story.append(p("目录", "Section1", styles))
    toc_items = [
        "一、选题背景与设计思想",
        "二、Specs 规格文档",
        "三、系统架构与设计",
        "四、关键实现与代码展示",
        "五、测试与评估",
        "六、系统升级与扩展",
        "七、课程总结",
    ]
    for item in toc_items:
        story.append(p(item, "TocItem", styles))
    story.append(Spacer(1, 0.3 * cm))
    story.append(
        p(
            "注：正式打印版建议在 Markdown 或 Word 导出 PDF 时开启书签与导航窗格，以满足课程文档要求。",
            "SmallCn",
            styles,
        )
    )

    sections = build_sections(styles)
    story.extend(sections)
    return story


def build_sections(styles):
    story = []

    story.append(PageBreak())
    story.append(p("一、选题背景与设计思想", "Section1", styles))
    story.append(p("1.1 原始系统现状", "Section2", styles))
    story.append(
        p(
            "本项目的原始基础是一个早期完成的“法律条文助手”原型。原系统能够读取劳动法相关条文，并根据用户输入返回若干法律条文条目，但整体上仍停留在原型验证阶段，主要面向开发者或课堂演示，存在一定局限。",
            "BodyCn",
            styles,
        )
    )
    story.append(
        bullet_list(
            [
                "只有简单问答原型，缺少前后端分离的正式用户端。",
                "返回内容偏向法条罗列，普通用户难以直接理解结论与行动建议。",
                "缺少会话记忆，难以处理“那我这种情况呢”“需要赔偿吗”等短追问。",
                "缺少可观测性，无法展示系统内部工作流、工具调用与评测结果。",
                "缺少安全规范与工程规范，例如模型接入、配置管理与报告化输出等。",
            ],
            styles,
        )
    )
    story.append(
        p(
            "因此，本次大作业的重点并非从零编写一个聊天界面，而是围绕既有原型完成一次较为完整的 Agent 化改造，使其更接近可交付的企业应用形态。",
            "BodyCn",
            styles,
        )
    )

    story.append(p("1.2 问题定义", "Section2", styles))
    story.append(
        p(
            "本项目试图解决的核心问题是：如何将一个只能返回法条条目的原始法律助手，升级为一个面向普通用户、具备 RAG 检索增强、多轮记忆、状态化工作流、可观测性与评测能力的劳动法咨询智能体 Web 应用。",
            "BodyCn",
            styles,
        )
    )
    story.append(
        numbered_list(
            [
                "用户能够通过网页端自然提问，而不是依赖命令行或开发接口。",
                "系统回答不能只停留在法条罗列，而要给出结论、解释和下一步建议。",
                "回答必须尽量基于本地法律知识库，以保持可追溯性。",
                "当用户连续追问时，系统能够利用上下文补全问题语义。",
                "系统具备 Trace、Metrics 与 Evaluation 等工程化能力，便于展示和调试。",
            ],
            styles,
        )
    )

    story.append(p("1.3 原始方案不足与改造目标", "Section2", styles))
    story.append(
        simple_table(
            [
                ["维度", "改造前", "改造后"],
                ["交互方式", "原型式问答 / 开发视角", "Vue 用户网页端"],
                ["回答方式", "关键词命中后给出法条条目", "DeepSeek + RAG 生成通俗解释"],
                ["上下文能力", "基本没有", "支持 session 级会话记忆"],
                ["工作流", "黑盒式处理", "多步骤状态化工作流"],
                ["工具能力", "代码内部逻辑未显式抽象", "领域判断、检索、追问、LLM 生成均有工具轨迹"],
                ["可观测性", "无", "Trace、Metrics、Evaluation"],
                ["安全配置", "容易走向硬编码", "API Key 使用环境变量"],
            ],
            [2.4 * cm, 5.0 * cm, 8.1 * cm],
            styles,
        )
    )
    story.append(Spacer(1, 0.2 * cm))

    story.append(p("1.4 项目价值", "Section2", styles))
    story.append(
        bullet_list(
            [
                "业务价值：劳动法咨询是高频且真实的民生场景，试用期辞退、拖欠工资、加班费、经济补偿等问题均具有明显需求。",
                "课程价值：项目能够自然覆盖 SDD、记忆机制、状态管理、RAG、工具使用、可观测性与评估等课程重点。",
                "工程价值：通过前后端分离、配置隔离、模型安全接入、可观测性设计，体现了 AI 原生企业应用开发思路。",
            ],
            styles,
        )
    )

    story.append(p("1.5 技术路线", "Section2", styles))
    story.append(
        numbered_list(
            [
                "前端使用 Vue 3 + Vite 构建用户网页端。",
                "后端使用 Spring Boot 提供问答、检索、追踪、评测等接口。",
                "本地劳动法知识库使用 articles.tsv 作为可检索语料。",
                "后端先进行本地法条检索，再把命中的法条摘要作为上下文发送给 DeepSeek v4 Flash，生成面向普通用户的答案。",
                "通过 SessionMemoryService、TraceStoreService、EvaluationService 形成记忆、可观测性与评测闭环。",
            ],
            styles,
        )
    )

    story.append(p("1.6 核心技术要素覆盖情况", "Section2", styles))
    story.append(
        simple_table(
            [
                ["核心技术要素", "本项目实现"],
                ["SDD 规格驱动开发", "编写 Product Spec、Architecture Spec、API Spec，并据此重构系统"],
                ["工具使用 / Function Calling", "将领域判断、法条检索、追问生成、DeepSeek RAG 生成抽象为工具步骤并记录调用轨迹"],
                ["记忆机制", "基于 sessionId 保存最近问题，自动补全短追问上下文"],
                ["状态管理与多步骤推理", "问答过程拆分为接收问题、加载记忆、领域判断、检索、生成回答、更新记忆、保存 trace"],
                ["可观测性与评估", "提供 /api/traces/{traceId}、/api/metrics/summary、/api/evaluation/run"],
            ],
            [4.2 * cm, 11.3 * cm],
            styles,
        )
    )
    story.append(
        p(
            "此外，项目已经具备明显的 Agentic RAG 特征，在课程加分项所强调的前沿技术方向上也具有一定体现。",
            "BodyCn",
            styles,
        )
    )

    story.append(p("二、Specs 规格文档", "Section1", styles))
    story.append(p("2.1 SDD 方法的使用方式", "Section2", styles))
    story.append(
        p(
            "本项目采用 SDD（Specification-Driven Development）思路推进，而不是先完成编码、再补写文档。在项目重构前，优先明确产品目标与用户价值、架构模块与职责边界、前后端接口与数据结构。这样做的目的，是使“改造一个原始法律助手”从零散的功能拼接，转化为一个可说明、可扩展、可验证的工程过程。",
            "BodyCn",
            styles,
        )
    )
    story.append(p("2.2 规格文档清单", "Section2", styles))
    story.append(
        bullet_list(
            [
                "Product_Spec.md",
                "Architecture_Spec.md",
                "API_Spec.md",
            ],
            styles,
        )
    )
    story.append(p("2.3 Product Spec 摘要", "Section2", styles))
    story.append(
        bullet_list(
            [
                "将原始法律条文助手改造为面向普通用户的劳动法问答 Web 应用。",
                "目标用户包括普通劳动者、课程答辩评审和开发者。",
                "核心场景包括劳动法问答、多轮追问、法条展示、Trace 查询和评测运行。",
                "成功标准不是“模型能说话”，而是“系统能稳定完成问答、展示依据、保留上下文并可被追踪和评估”。",
            ],
            styles,
        )
    )
    story.append(p("2.4 Architecture Spec 摘要", "Section2", styles))
    story.append(
        bullet_list(
            [
                "LegalKnowledgeService：主工作流与问答调度。",
                "SessionMemoryService：会话记忆管理。",
                "TraceStoreService：Trace 与 Metrics 统计。",
                "EvaluationService：默认测试集评测。",
                "DeepSeekFallbackService：DeepSeek RAG 生成与兜底生成。",
                "前端负责用户输入、多轮消息展示、法条依据卡片展示、推荐追问展示与 traceId 展示。",
            ],
            styles,
        )
    )
    story.append(p("2.5 API Spec 摘要", "Section2", styles))
    story.append(
        simple_table(
            [
                ["接口", "作用"],
                ["GET /api/health", "服务健康检查与数据文件定位"],
                ["GET /api/articles", "手动查询法条检索结果"],
                ["GET /api/suggestions", "获取默认推荐问题"],
                ["POST /api/chat", "主问答接口"],
                ["GET /api/traces/{traceId}", "查看本次工作流追踪"],
                ["GET /api/metrics/summary", "查看累计指标"],
                ["POST /api/evaluation/run", "运行默认评测集"],
            ],
            [6.0 * cm, 9.5 * cm],
            styles,
        )
    )
    story.append(p("2.6 SDD 对项目改造的实际作用", "Section2", styles))
    story.append(
        bullet_list(
            [
                "帮助将“法律助手网页化”拆解成产品、架构、接口三个清晰问题。",
                "避免把所有逻辑堆在 Controller 中，推动形成 Service 分层。",
                "使“改造前后的差异”不只是 UI 改版，而是完整的系统能力升级。",
                "为最终课程报告、答辩演示与 PDF 输出提供稳定骨架。",
            ],
            styles,
        )
    )
    story.append(p("2.7 仓库与交付物对应关系", "Section2", styles))
    story.append(
        p(
            "根据最新大作业要求，最终交付以 GitHub 仓库为准，报告只是其中一部分材料。就本项目而言，建议将交付物组织为 docs/CS599_大作业报告.pdf、docs/specs/ 下的规格文档、前后端源代码，以及 README.md 中的项目简介、技术栈、环境配置与启动说明。报告负责展示设计思想、架构与评估闭环，README 负责让评阅者快速拉起项目并理解目录结构。",
            "BodyCn",
            styles,
        )
    )

    story.append(PageBreak())
    story.append(p("三、系统架构与设计", "Section1", styles))
    story.append(p("3.1 系统总体架构", "Section2", styles))
    story.append(
        simple_table(
            [
                ["层次", "主要模块", "职责说明"],
                ["用户交互层", "Vue 前端", "负责问题输入、对话展示、命中法条展示与 traceId 展示"],
                ["接口层", "Spring Boot Controller", "负责健康检查、问答、检索、Trace、Metrics、Evaluation 接口"],
                ["核心编排层", "LegalKnowledgeService", "负责主工作流编排、检索、RAG 调度与结果生成"],
                ["记忆与观测层", "SessionMemoryService / TraceStoreService", "负责会话记忆、流程追踪与指标统计"],
                ["外部能力层", "本地法条知识库 / DeepSeek v4 Flash", "负责法律依据提供与通俗化生成"],
            ],
            [2.8 * cm, 4.3 * cm, 8.4 * cm],
            styles,
        )
    )
    story.append(
        p(
            "该总体架构体现出两个关键原则：一是前后端分离，前端负责交互，后端负责智能逻辑；二是知识库检索与模型生成结合，既保留法条依据，又提高回答可读性。",
            "BodyCn",
            styles,
        )
    )
    story.append(p("3.2 Agent 交互流程", "Section2", styles))
    story.append(
        numbered_list(
            [
                "接收用户问题。",
                "加载当前会话记忆。",
                "结合历史消息补全问题。",
                "进行劳动法领域判断。",
                "检索本地法条。",
                "若命中法条，则调用 DeepSeek 基于法条摘要生成 RAG 回答；若未命中，则进入兜底回答路径。",
                "生成下一步追问建议。",
                "更新会话记忆，并保存 Trace 与 Metrics。",
                "将最终答案与法条依据返回前端。",
            ],
            styles,
        )
    )
    story.append(
        p(
            "该流程的重点并不只是“接入了模型”，而在于回答前后的每个步骤都具备可解释、可记录、可验证的特征。",
            "BodyCn",
            styles,
        )
    )
    story.append(p("3.3 数据流设计", "Section2", styles))
    story.append(
        bullet_list(
            [
                "前端发送：message、history、sessionId。",
                "后端返回：answer、references、matchedCount、mode、followUpQuestions、sessionId、traceId。",
                "前端据此展示答案、命中的法律依据、推荐追问以及当前请求对应的 Trace 标识。",
            ],
            styles,
        )
    )
    story.append(p("3.4 RAG 设计", "Section2", styles))
    story.append(
        numbered_list(
            [
                "先使用本地知识库进行相关法条检索。",
                "筛选高分法条摘要，构造成结构化上下文。",
                "将上下文发送给 deepseek-v4-flash。",
                "通过提示词要求模型面向普通用户输出结论、解释和依据。",
            ],
            styles,
        )
    )
    story.append(
        bullet_list(
            [
                "保留法条依据，降低大模型无依据生成风险。",
                "不再只返回条目，而是给出可理解的法律说明。",
            ],
            styles,
        )
    )
    story.append(p("3.5 记忆机制设计", "Section2", styles))
    story.append(
        p(
            "记忆机制由 SessionMemoryService 实现，采用会话窗口记忆方案。每个会话通过 sessionId 识别，系统保存最近 6 个用户问题；当用户问题较短或明显依赖上下文时，会对问题进行重写补全。例如，用户先问“试用期被辞退，公司需要说明理由吗？”，再问“如果没说明，需要赔偿吗？”，系统会将第二问与近期问题组合，形成更完整的检索语义，从而提升回答准确性。",
            "BodyCn",
            styles,
        )
    )
    story.append(p("3.6 工具调用与可观测性设计", "Section2", styles))
    story.append(
        simple_table(
            [
                ["工具名", "功能"],
                ["domain_scope_checker", "判断是否属于劳动法咨询范围"],
                ["article_search_tool", "从本地知识库检索相关法条"],
                ["deepseek_rag_tool", "基于检索结果生成 RAG 回答"],
                ["deepseek_fallback_tool", "在未命中场景下提供兜底解释"],
                ["follow_up_generator_tool", "生成下一步追问建议"],
            ],
            [5.5 * cm, 10.0 * cm],
            styles,
        )
    )
    story.append(
        p(
            "这使系统具备了基础的 Tracing 能力，也为后续接入更完整的 LLMOps 平台保留了良好的接口习惯。",
            "BodyCn",
            styles,
        )
    )

    story.append(p("四、关键实现与代码展示", "Section1", styles))
    story.append(p("4.1 项目结构", "Section2", styles))
    story.append(
        p(
            "项目当前由 backend-springboot、frontend-vue、data、docs 四个核心部分组成。后端负责问答、检索、记忆、追踪与评测；前端负责对话交互与法条展示；data 存储本地法律知识库；docs 存储规格文档与课程报告。",
            "BodyCn",
            styles,
        )
    )
    story.append(p("4.2 Agent 核心循环", "Section2", styles))
    story.append(
        numbered_list(
            [
                "接收问题并读取会话记忆。",
                "结合历史消息补全当前问题。",
                "先进行劳动法领域判断。",
                "从本地知识库检索相关法条。",
                "若命中法条，则优先走 DeepSeek RAG 生成解释型答案。",
                "若未命中，则走 DeepSeek 兜底回答或本地提示。",
                "生成追问建议。",
                "更新会话记忆并保存 Trace。",
            ],
            styles,
        )
    )
    story.append(
        p(
            "这一实现体现了系统从“检索工具”向“状态化智能体系统”的转变。",
            "BodyCn",
            styles,
        )
    )
    story.append(p("4.3 关键服务实现", "Section2", styles))
    story.append(
        simple_table(
            [
                ["服务", "作用"],
                ["LegalKnowledgeService", "编排问答主流程"],
                ["SessionMemoryService", "保存最近会话问题并生成摘要"],
                ["DeepSeekFallbackService", "调用 DeepSeek，负责 RAG 生成和兜底生成"],
                ["TraceStoreService", "保存 trace、统计请求和工具调用次数"],
                ["EvaluationService", "执行默认基准测试"],
            ],
            [5.0 * cm, 10.5 * cm],
            styles,
        )
    )
    story.append(
        bullet_list(
            [
                "通过 RestClient 调用 DeepSeek API。",
                "先将本地命中的法条摘要拼接为上下文。",
                "通过 system prompt 要求模型先给结论，再用通俗语言解释，再给法律依据。",
                "API Key 只从环境变量 DEEPSEEK_API_KEY 中读取，不在代码中硬编码。",
            ],
            styles,
        )
    )
    story.append(p("4.4 前端实现", "Section2", styles))
    story.append(
        bullet_list(
            [
                "对话区展示用户与助手消息。",
                "浏览器本地保存 sessionId。",
                "调用 /api/chat 发起问答。",
                "右侧展示命中的法条依据。",
                "展示推荐追问与 traceId。",
            ],
            styles,
        )
    )
    story.append(
        p(
            "这使项目从一个“后端可运行”的课程原型，升级为一个能够直接面向用户演示的 Web 产品。",
            "BodyCn",
            styles,
        )
    )
    story.append(p("4.5 配置文件与安全设计", "Section2", styles))
    story.append(
        bullet_list(
            [
                "服务端口 8080。",
                "本地法条数据路径。",
                "最低命中阈值。",
                "DeepSeek 基础地址、模型名与超时时间。",
                "不在代码中硬编码 API Key。",
                "不在仓库中提交密钥文件。",
                "通过本地环境变量 DEEPSEEK_API_KEY 提供模型访问令牌。",
            ],
            styles,
        )
    )
    story.append(p("4.6 AI IDE 在开发中的作用", "Section2", styles))
    story.append(
        bullet_list(
            [
                "辅助梳理规格文档结构。",
                "快速搭建 Vue 与 Spring Boot 工程骨架。",
                "重构原始问答逻辑为 RAG + 工作流形式。",
                "协助定位前后端启动问题与接口问题。",
                "生成和修正文档描述。",
            ],
            styles,
        )
    )
    story.append(
        p(
            "最终提交版建议补充以下截图：AI IDE 中的代码重构过程截图、前后端联调截图、页面问答截图，以及 /api/traces/{traceId} 与 /api/evaluation/run 的响应截图。",
            "BodyCn",
            styles,
        )
    )

    story.append(PageBreak())
    story.append(p("五、测试与评估", "Section1", styles))
    story.append(p("5.1 功能测试", "Section2", styles))
    story.append(
        simple_table(
            [
                ["测试项", "说明", "结果"],
                ["后端构建测试", "mvn -q test", "通过"],
                ["后端打包测试", "mvn -q package -DskipTests", "通过"],
                ["前端构建测试", "npm run build", "通过"],
                ["健康检查", "GET /api/health", "通过"],
                ["主问答接口", "POST /api/chat", "通过"],
                ["推荐问题接口", "GET /api/suggestions", "通过"],
                ["Trace 查询接口", "GET /api/traces/{traceId}", "通过"],
                ["Evaluation 接口", "POST /api/evaluation/run", "通过"],
            ],
            [4.5 * cm, 7.0 * cm, 3.5 * cm],
            styles,
        )
    )
    story.append(p("5.2 Agent 行为评估", "Section2", styles))
    story.append(
        numbered_list(
            [
                "是否能命中正确法条。",
                "是否能在多轮追问中理解上下文。",
                "是否能把法条转化为普通用户可理解的说明。",
            ],
            styles,
        )
    )
    story.append(
        p(
            "与原始系统相比，当前系统在第三点上的提升最明显。原系统主要输出法条标题和内容片段，而改造后的版本会优先生成结论、通俗解释、法律依据以及仍需补充的事实，由此系统更接近真实咨询助手，而不再只是一个法条搜索结果页面。",
            "BodyCn",
            styles,
        )
    )
    story.append(p("5.3 Benchmark 设计", "Section2", styles))
    story.append(
        bullet_list(
            [
                "试用期辞退",
                "拖欠工资",
                "休息日加班费",
                "解除劳动合同后的经济补偿",
            ],
            styles,
        )
    )
    story.append(
        numbered_list(
            [
                "调用本地检索。",
                "检查返回法条标题或内容中是否包含预期关键词。",
                "统计通过数和通过率。",
            ],
            styles,
        )
    )
    story.append(
        p(
            "虽然该 Benchmark 仍然较为轻量，但它已经完成了从“仅供演示”到“能够重复评测”的关键一步。",
            "BodyCn",
            styles,
        )
    )
    story.append(p("5.4 可观测性与 Trace", "Section2", styles))
    story.append(
        bullet_list(
            [
                "每次调用 /api/chat 后，系统都会返回 traceId。",
                "通过 Trace 可查看当前 session 的记忆快照、工作流步骤、工具调用记录以及命中法条数量。",
                "通过 /api/metrics/summary 可查看总问答请求数、总工具调用次数、活跃会话数与当前保存的 Trace 数。",
            ],
            styles,
        )
    )
    story.append(
        p(
            "这部分能力对于课程答辩尤为重要，因为它能够证明系统并非不可解释的黑盒式生成过程。",
            "BodyCn",
            styles,
        )
    )
    story.append(p("5.5 Demo 展示方案", "Section2", styles))
    story.append(
        numbered_list(
            [
                "打开前端页面。",
                "输入“试用期被辞退，公司需要说明理由吗？”。",
                "展示通俗解释与命中法条。",
                "继续追问“如果没说明理由，需要赔偿吗？”。",
                "展示会话记忆带来的上下文理解效果。",
                "打开 traceId 对应的 /api/traces/{traceId}。",
                "演示 /api/evaluation/run 的评测结果。",
            ],
            styles,
        )
    )
    story.append(p("5.6 Demo 截图与录屏清单", "Section2", styles))
    story.append(
        numbered_list(
            [
                "首页或主对话界面截图。",
                "一次完整问答的结果截图。",
                "多轮追问体现会话记忆的截图。",
                "右侧法条命中卡片截图。",
                "/api/traces/{traceId} 返回结果截图。",
                "/api/evaluation/run 评测结果截图。",
                "若现场网络不稳定，额外准备一段 1 到 2 分钟录屏作为保底。",
            ],
            styles,
        )
    )
    story.append(p("5.7 当前不足", "Section2", styles))
    story.append(
        bullet_list(
            [
                "Benchmark 规模较小，还没有形成人工标注数据集。",
                "尚未对 DeepSeek 生成质量做单独打分。",
                "缺少并发、稳定性和异常恢复测试。",
                "尚未完成真实云部署环境下的日志评估。",
            ],
            styles,
        )
    )

    story.append(p("六、系统升级与扩展", "Section1", styles))
    story.append(p("6.1 当前版本定位", "Section2", styles))
    story.append(
        p(
            "综合当前功能边界与实现深度，系统可以定位为：一个面向劳动法咨询场景、具备前后端分离、Agentic RAG、多轮记忆、可观测性和评测能力的课程级智能体 Web MVP。它已经明显超出“法律条文检索小工具”的范围，但距离生产级法律服务系统仍存在持续演进空间。",
            "BodyCn",
            styles,
        )
    )
    story.append(p("6.2 下一阶段升级方向", "Section2", styles))
    story.append(
        simple_table(
            [
                ["方向", "升级内容"],
                ["检索升级", "将当前文本匹配升级为向量检索或混合检索"],
                ["重排序", "加入 reranker，提高多条法条的排序质量"],
                ["案例增强", "引入真实劳动争议案例库，提高解释能力"],
                ["表单化追问", "把是否签合同、是否在试用期、工作年限等缺失事实做成结构化采集"],
                ["部署升级", "云服务器部署并提供公网访问 URL"],
                ["安全升级", "增加访问限流、异常监控、日志脱敏"],
            ],
            [4.0 * cm, 11.5 * cm],
            styles,
        )
    )
    story.append(p("6.3 AI 能力演进路径", "Section2", styles))
    story.append(
        numbered_list(
            [
                "当前阶段：本地法条检索 + DeepSeek RAG 生成 + 会话记忆 + Trace。",
                "下一阶段：混合检索 + 重排序 + 结构化事实采集 + 更稳定的评测体系。",
                "进一步阶段：引入多角色协作，例如检索 Agent、法条解释 Agent、风险提示 Agent、证据清单 Agent。",
                "高级阶段：接入 MCP 或更规范的 Tool Calling 协议，让智能体可以调用外部法规库、文书模板服务、仲裁流程查询服务等。",
            ],
            styles,
        )
    )
    story.append(p("6.4 生产化改造建议", "Section2", styles))
    story.append(
        bullet_list(
            [
                "用户认证与权限控制。",
                "会话长期持久化。",
                "标准化日志与告警。",
                "失败重试与超时熔断。",
                "生成内容审核与风险提示。",
                "更细粒度的评测看板。",
            ],
            styles,
        )
    )

    story.append(PageBreak())
    story.append(p("七、课程总结", "Section1", styles))
    story.append(p("7.1 个人收获", "Section2", styles))
    story.append(
        p(
            "通过本次大作业，我最深的体会是：AI 项目的真正难点并不在于“把模型接入系统”，而在于如何将模型、知识库、工具、状态、评测与用户体验组织为一个完整的软件系统。过去我更容易将任务理解为“完成一个功能”，而本次项目促使我开始从“设计一条完整的智能体工作链路”的角度思考问题。",
            "BodyCn",
            styles,
        )
    )
    story.append(p("7.2 工程思维转变", "Section2", styles))
    story.append(
        bullet_list(
            [
                "从“能不能答”转向“为什么这样答、如何追踪这次答复”。",
                "从“把页面做出来”转向“接口、状态、配置、安全是否完整”。",
                "从“模型效果好不好”转向“系统是否可控、可评估、可扩展”。",
            ],
            styles,
        )
    )
    story.append(
        p(
            "尤其是在改造原始法律助手的过程中，我更加明确地认识到：一个真正可交付的 AI 应用，不能只依赖模型能力本身，还必须同时具备知识边界、行为约束与工程化支撑。",
            "BodyCn",
            styles,
        )
    )
    story.append(p("7.3 对课程的理解", "Section2", styles))
    story.append(
        p(
            "我对这门课程的理解是：它不是单纯教会学生如何调用一个大模型 API，而是在训练学生形成 AI 原生软件工程能力。课程中强调的 SDD、记忆机制、状态管理、工具使用、可观测性与评估，本质上是在帮助我们跨越“代码编写者”到“智能体编排者”的角色转变。",
            "BodyCn",
            styles,
        )
    )
    story.append(p("7.4 对课程的建议", "Section2", styles))
    story.append(
        numbered_list(
            [
                "可以提供一到两个高质量参考仓库，让学生更直观理解课程级工程完成度。",
                "可以增加一次中期规格评审，帮助大家更早发现系统边界和文档问题。",
                "可以在课堂中增加 LangGraph、MCP、LLMOps 相关最小实战示例，降低同学上手门槛。",
            ],
            styles,
        )
    )
    story.append(p("7.5 总结", "Section2", styles))
    story.append(
        p(
            "本项目将一个原始的法律条文助手，升级为一个面向普通用户的劳动法律智能体 Web 应用。它不仅完成了前后端分离和网页交互，更重要的是形成了基于本地法条的 RAG 问答能力、面向多轮咨询的会话记忆、状态化工作流、工具调用轨迹、可观测性与评测接口，以及环境变量驱动的安全配置。虽然它仍然属于课程项目级别的 MVP，但已经较为完整地体现了本课程强调的 Agentic AI 软件开发思路，也让我对“如何将 AI 能力真正沉淀为软件系统”形成了更具体的理解。",
            "BodyCn",
            styles,
        )
    )
    return story


def build_pdf():
    register_fonts()
    styles = build_styles()
    doc = BaseDocTemplate(
        str(OUTPUT),
        pagesize=A4,
        leftMargin=2.2 * cm,
        rightMargin=2.2 * cm,
        topMargin=2.2 * cm,
        bottomMargin=2.2 * cm,
        title="CS599 大作业报告",
        author="OpenAI Codex",
    )
    frame = Frame(doc.leftMargin, doc.bottomMargin, doc.width, doc.height, id="normal")
    doc.addPageTemplates([PageTemplate(id="report", frames=[frame], onPage=add_page_number)])
    story = build_story(styles)
    doc.build(story)


if __name__ == "__main__":
    build_pdf()
