# 项目总说明

> 本文件是**整个项目的入口**，4 个仓库的 README 都会链接到这里。

**课题**：基于人工设计 skill 失败反馈的 skill 质量报告生成方法研究

---

## 一、一句话概括

人工把数据集里的 skill 编排成一条链去完成任务；链执行失败时，系统自动生成一份
**「指得出问题、给得出改法」**的错误报告，帮助使用者修复编排，直到链路通过。

报告生成是**确定性的**（规则匹配，不调用 AI），同一份执行记录必得同一份报告。

---

## 二、四个仓库

| 仓库 | 地址 | 职责 | 改动 |
|---|---|---|---|
| **后端**（主仓库） | https://github.com/lingtengtang1-glitch/rsi-data-spring-boot | 技能桥接、错误报告生成、任务编排、HTTP 接口 | ✅ 大量 |
| 前端 | https://github.com/lingtengtang1-glitch/rsi-data-platform | 任务选择、运行触发、报告展示、技能链可视化 | ✅ 2 个文件 |
| 画布框架 | https://github.com/lingtengtang1-glitch/rsi-data-visual | 技能链可视化组件库（`@horsecoder/visual-core`） | ⚠️ 源码 0 改动，仅 node_modules 补丁 |
| 流程框架 | https://github.com/lingtengtang1-glitch/rsi-flow | 流程引擎（`cc.eamon.open:flow-*:0.4.14`） | ❌ 无改动 |

### 仓库关系

```
┌────────────────────────────┐
│ 前端 rsi-data-platform      │  Next.js 页面：选任务 / 点运行 / 看报告 / 看技能链
└──────────┬─────────────────┘
           │ HTTP  /skillTesting-core/*  → 127.0.0.1:33477
           ▼
┌────────────────────────────┐
│ 后端 rsi-data-spring-boot   │  ★ 本课题主战场
│  · bridge   Java → Python   │
│  · report   错误报告引擎     │
│  · task     任务注册与接口   │
│  · orchestration  6 条任务链 │
│  · skill-data  技能与数据    │
└──────┬──────────────┬──────┘
       │ Maven 依赖    │ Maven 依赖
       ▼              ▼
┌─────────────┐  ┌──────────────────┐
│ rsi-flow    │  │ 画布库 rsi-data-visual │
│ 流程引擎     │  │ （前端通过 file: 引用） │
└─────────────┘  └──────────────────┘
```

---

## 三、核心成果

### 1. 报告长什么样

```
========== 编排执行报告 ==========
任务: court-form-filling-iteration
编排: v1
结论: 失败（2 个节点，失败 2 个）
摘要: 2 个节点中 2 个失败；根因定位在 n1-检查可填(pdf)：技能需要的前置文件不存在

---------- 节点执行 ----------
  n1-检查可填 pdf    fail    562ms
  n2-导出字段 pdf    fail    604ms

---------- 问题清单 ----------
[1] [ERROR] INPUT_MISSING  技能需要的前置文件不存在
    节点: n1-检查可填 (pdf)
    证据: FileNotFoundError: ... 'skill-data/samples/sc100-blank.pdf'
    建议: 检查该节点的输入路径是否写对；若该文件应由上游产出，说明缺少上游步骤
[2] [ERROR] UPSTREAM_FAILED  上游节点失败，导致本节点缺少输入
    节点: n2-导出字段 (pdf)   关联: [n1-检查可填]
    建议: 先修复上游节点 n1-检查可填，本节点通常无需改动
```

### 2. 能识别的 7 类问题

| 分类 | 含义 | 责任方 |
|---|---|---|
| `INPUT_MISSING` | 输入文件不存在 | 编排（路径 / 缺上游） |
| `PARAM_MISSING` | 参数没绑上 | 编排 |
| `UPSTREAM_FAILED` | 被上游拖累 | 编排（只需改上游） |
| `CONFIG_ERROR` | 数据目录 / 脚本找不到 | 环境配置 |
| `SKILL_NOT_FOUND` | 流程 id / reference 写错 | 编排 |
| `SKILL_ERROR` | 技能内部异常 | 技能本身 |
| `EMPTY_OUTPUT` | 成功但没产出 | 技能 |

### 3. 迭代验证

同一个任务连续三轮：

| 版本 | 编排写法 | 结论 | 问题数 |
|---|---|---|---|
| v1 | 用相对路径 | 失败 | 3 |
| v2 | 路径已改，但步骤顺序颠倒 | 失败 | 2 |
| v3 | 路径 + 顺序都正确 | **通过** | 0 |

报告原文见后端仓库 `docs/reports/`。

### 4. 可运行的任务（6 个）

| 任务 | 链路 |
|---|---|
| `court-form-filling` | 检查可填 → 导出字段 → 映射案件信息 → 生成PDF |
| `powerlifting-coef-calc` | 男子83kg → 女子60kg → 重算成绩表 |
| `pdf-excel-diff` | 提取PDF表格 → 重算Excel → 比对差异 → 汇总 |
| `organize-messy-files` | 主题分类归档 → 统计结果 |
| `exceltable-in-ppt` | 盘点PPT → 提取内嵌表格 → 重算表格 → 写回PPT → 校验 |
| `pptx-reference-formatting` | 盘点PPT → 替换内容 → 回读校验 |

另有两个演示任务：`court-form-filling-iteration`（v1→v3 迭代）、`court-form-filling-broken`（故意出错）。

---

## 四、怎么跑起来

### 1. 后端起服务（端口 33477）

```bash
# 1. 准备 Python 环境（首次）
cd skill-data
python -m venv .venv
.venv/Scripts/pip install -r requirements.txt

# 2. 启动（IDEA 运行 AppTestStarter，或命令行）
# VM options 必须加：
-Dskill.python=D:\skills_research\rsi-skill-spring-boot\skill-data\.venv\Scripts\python.exe
```

依赖：JDK 1.8、Maven 3.6+、Python 3.12、LibreOffice 26.8+（xlsx 重算需要）。

### 2. 前端起服务（端口 3000）

```bash
# 画布库需与前端同父目录，且目录名为 rsi-flow-visual
git clone https://github.com/lingtengtang1-glitch/rsi-data-visual.git rsi-flow-visual
git clone https://github.com/lingtengtang1-glitch/rsi-data-platform.git
cd rsi-data-platform
pnpm install
pnpm dev
```

### 3. 使用

打开 http://localhost:3000 →

1. 下拉框选任务 → 画布显示该任务的技能链
2. 点「运行」→ 弹窗显示错误报告
3. 报告同时落盘到 `skill-data/reports/<任务名>/<版本>.report.txt|json`

---

## 五、后端仓库结构

```
rsi-data-spring-boot/
├─ core-flow/
│  └─ src/main/java/.../flow/
│     ├─ bridge/          Java 调 Python 的桥接（3 个类）
│     ├─ report/          报告模型 + 规则引擎 + 渲染（8 个类）
│     ├─ task/            任务接口 + 自动注册表（2 个类）
│     ├─ orchestration/   6 条任务链 + 2 个演示（8 个类）
│     ├─ Skill/code/      21 个技能执行体
│     └─ Run/code/        FLOW_RUN 入口
├─ core-web/              TaskController（任务列表 / 运行 / 图结构）
├─ core-test/             演示与冒烟测试
├─ skill-data/
│  ├─ dataset/skills/     21 个技能脚本
│  ├─ dataset/tasks/      10 个任务题面
│  ├─ dataset/environment/ 任务输入文件
│  ├─ samples/            测试样例
│  ├─ tools/              自建工具（Excel 重算 / PDF 表格 / 文档分类 / PPT 内嵌表）
│  ├─ requirements.txt    Python 依赖
│  └─ reports/            运行产物（gitignore）
└─ docs/reports/          关键报告证据（v1~v3 + broken）
```

---

## 六、诚实声明

| 内容 | 来源 |
|---|---|
| 报告生成方案（规则、模型、渲染） | **本研究自研** |
| Java 调 Python 的桥接 | **本研究自研** |
| 任务接口 / 注册表 / HTTP 接口 | **本研究自研** |
| 技能 Python 脚本（pypdf / openpyxl 等） | 数据集 skillsbench 原生 |
| 任务题面、技能说明书 | 数据集 skillsbench 原生 |
| `xlsx_recalc.py` / `pdf_tables.py` / `classify_docs.py` / `pptx_embed.py` / `table_diff.py` | **本研究补充**（原生技能缺少对应能力） |
