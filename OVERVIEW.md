# 项目总说明

> 本文件是**整个项目的入口**，4 个仓库的 README 都会链接到这里。
>
> **课题**：基于人工设计 skill 失败反馈的 skill 质量报告生成方法研究
> **本周方向**：让大模型把自然语言需求翻译成技能编排（flow JSON），交给流程引擎执行，失败时用报告驱动自动修复。

---

## 一、一句话概括

人工或大模型把数据集里的 skill 编排成一条链；链执行失败时，系统给出**指得出问题、给得出改法**的错误信息，并**把错误回喂大模型自动修复**，直到链能跑通。

---

## 二、现在的架构（2025-12 改造后）

```
前端：输入自然语言 + 画布
        ↓  POST /api/engine/flow  (flowId = FLOW_RUN)
后端：FlowCodeRun
        ① 取一个已注册的 flow 当示例
        ② 跑 FLOW_RETRIEVE 检索可用技能（遍历引擎里的 flow）
        ③ 拼提示词 → 调大模型
        ④ 校验 → FlowEngine.addFlow 注册 → 落盘
        ↓  GET /dynamic/run
流程引擎：按 flow JSON 调度
        节点 type=flow → 调用子流程（可以是历史生成的链）
        节点 type=event → Java FlowCode
        ↓
Java → PythonBridge → python 脚本（读写 PDF/Excel/PPT）
        ↓  失败
修复环：错误 + 当前 flow + 需求 回喂模型 → 生成 _r2 → 重跑（≤3 轮）
        ↓
结果 + 产物文件 + 前端画布
```

**关键点**：编排的载体是 **flow JSON**，不是手写 Java 类；引擎原生执行，节点可以嵌套组合。

---

## 三、四个仓库

| 仓库 | 地址 | 职责 | 改动 |
|---|---|---|---|
| **后端**（主仓库） | https://github.com/lingtengtang1-glitch/rsi-data-spring-boot | 生成编排、引擎接入、Java 调 Python、修复环、落盘 | ✅ 大量 |
| 前端 | https://github.com/lingtengtang1-glitch/rsi-data-platform | 需求输入、生成、运行、画布展示 | ✅ 1 个页面文件 |
| 画布框架 | https://github.com/lingtengtang1-glitch/rsi-data-visual | 技能链可视化组件库 | ⚠️ 源码 0 改动 |
| 流程框架 | https://github.com/lingtengtang1-glitch/rsi-flow | 流程引擎（需含 `addFlow` / `getFlows` 的版本） | ⚠️ 使用其新版本 |

---

## 四、核心文件在哪

### 4.1 技能（三层）

| 层 | 位置 |
|---|---|
| **Python 脚本** | `rsi-skill-spring-boot/skill-data/dataset/skills/<任务>/<技能>/scripts/*.py`<br>`rsi-skill-spring-boot/skill-data/tools/*.py`（自建 5 个） |
| **Java 调 Python** | `core-flow/src/main/java/.../flow/Skill/code/FlowCodeOffice.java`（13 个技能入口）<br>`.../Skill/code/Tool*.java`（3 个工具）<br>`.../Skill/code/FlowCodeSkill*.java`（21 个数据集技能包装） |
| **技能 flow 定义** | `core-flow/src/main/resources/flow/Op/*.json`（13 个技能 + 2 个示例链） |

### 4.2 编排与执行

| 内容 | 位置 |
|---|---|
| 总入口 flow | `resources/flow/Run/flow-run.json` |
| 生成控制 | `.../flow/Run/code/FlowCodeRun.java` |
| 技能检索 | `.../flow/Run/code/FlowCodeSkillRetrieve.java` + `flow-retrieve.json` |
| 失败修复 | `.../flow/codegen/FlowRepairer.java` |
| 落盘与恢复 | `.../flow/codegen/GeneratedFlowStore.java` |
| 参数默认值 | `.../flow/codegen/FlowDefaults.java` |
| 大模型客户端 | `.../flow/llm/LlmClient.java` |

### 4.3 生成的链与产物

```
rsi-skill-spring-boot/skill-data/
├─ generated/flows/FLOW_GEN_<时间戳>.json       生成的链（可被其它链引用）
├─ generated/flows/FLOW_GEN_<时间戳>.meta.json  原始需求
├─ generated/flows/FLOW_GEN_..._r2.json         修复版本
├─ reports/flow-<id>/...                        自动运行产物
└─ reports/run-<id>/...                         手动运行产物
```

---

## 五、怎么跑起来

### 1. 后端（端口 33477）

```
主类：com.horsecoder.common.whuTalent.core.test.starter.AppTestStarter
VM：  -Dskill.python=<repo>\skill-data\.venv\Scripts\python.exe
环境：LLM_API_KEY=<key>   可选 LLM_BASE_URL / LLM_MODEL
```

依赖：JDK 1.8、Maven、Python 3.12、LibreOffice（xlsx 重算）。

### 2. 前端（端口 3000）

```bash
# 画布库要与前端同父目录，且目录名 rsi-flow-visual
git clone https://github.com/lingtengtang1-glitch/rsi-data-visual.git rsi-flow-visual
git clone https://github.com/lingtengtang1-glitch/rsi-data-platform.git
cd rsi-data-platform && pnpm install && pnpm dev
```

### 3. 使用

```
1. 打开 http://localhost:3000，强刷（Ctrl+Shift+R）
2. 输入：提取 PDF 表格，重算 Excel，再比对出差异
3. 点「生成编排」→ 等 1~3 分钟
4. 弹窗显示 flow JSON + 运行结果；画布自动画出流程图
5. 下拉框可选中已生成的链 → 点「运行」直接重跑（约 7 秒）
```

---

## 六、已验证的结果

| 需求 | 生成的链 | 结果 |
|---|---|---|
| PDF 员工表 ↔ Excel 对比 | 3 节点（提取→重算→比对） | ✅ 删除 1 / 新增 1 / 修改 1 |
| PPT 内嵌 Excel 重算写回 | 3 节点（提取→重算→写回） | ✅ PPT 有效，内嵌表已更新 |
| 盘点 PPT + 重算写回 | **2 节点（复用上一条链）** | ✅ 递归组合成功 |

**第三条的意义**：上一次生成的链自动进入技能池，下一次被当成一个节点复用——这就是“递归自进化”。

---

## 七、接口一览

| 方法 | 路径 | 作用 |
|---|---|---|
| POST | `/api/engine/flow` | 生成编排（`FLOW_RUN`） |
| GET | `/api/engine/flow/dynamic/list` | 列出所有流程 |
| GET | `/api/engine/flow/dynamic/get?flowId=` | 取 flow JSON |
| GET | `/api/engine/flow/dynamic/graph?flowId=` | 取图结构（前端画图） |
| GET | `/api/engine/flow/dynamic/run?flowId=&params=&resultName=` | 运行（自动补默认参数） |
| POST | `/api/engine/flow/dynamic/repair?flowId=&maxRounds=3` | 失败修复并重跑 |

---

## 八、能力边界（诚实声明）

| 有 | 没有 |
|---|---|
| 13 个技能可被编排（pdf/xlsx/pptx/docx/工具/DOTS） | 数据集其余技能未接入 |
| 生成链落盘 + 重启恢复 | 没有跨机器的链版本管理 |
| 失败后自动修复（≤3 轮） | 环境类错误（缺包/缺文件）修不了 |
| 递归复用（链引用链） | 不能自己“发明”新的 Python 能力 |
| 前端画流程图 | 画布暂不支持手工拖拽后回灌 |

---

## 九、责任说明

| 内容 | 来源 |
|---|---|
| flow JSON 生成、检索、注册、修复环、落盘 | **本研究自研** |
| Java 调 Python 桥接 | **本研究自研** |
| 技能 Python 脚本（pypdf/openpyxl/python-pptx…） | 数据集 skillsbench 原生 |
| `xlsx_recalc.py` / `pdf_tables.py` / `classify_docs.py` / `pptx_embed.py` / `table_diff.py` | **本研究补充** |
| 流程引擎、画布组件库 | 团队框架 |

---

## 十、实验结果与正确性证据（2026-12-03）

### 10.1 三次实验

| # | 需求（自然语言） | 生成的链 | 节点 | 结果 |
|---|---|---|---|---|
| 1 | 把 old_records.pdf 的表格提取出来，和重算后的 current.xlsx 比对 | `FLOW_GEN_20261203_130951` | 3 | ✅ 删除 1 / 新增 1 / 修改 1 |
| 2 | 先把 input.pptx 里内嵌的 Excel 抽出来，重算完再写回 PPT | `FLOW_GEN_20261203_131833` | 3 | ✅ PPT 有效、内嵌表已更新 |
| 3 | 先盘点 input.pptx 的结构，再把内嵌的 Excel 重算写回 PPT | `FLOW_GEN_20261203_133317` | **2（N2 引用第 2 条链）** | ✅ 递归复用 + 产物齐全 |

生成链文件：

```
rsi-skill-spring-boot\skill-data\generated\flows\
├─ FLOW_GEN_20261203_130951.json (+ .meta.json)
├─ FLOW_GEN_20261203_131833.json (+ .meta.json)
└─ FLOW_GEN_20261203_133317.json (+ .meta.json)
```

### 10.2 实验 1 的正确性证据（强证据，三方对照）

**PDF 原始内容**（`old_records.pdf`，pypdf 抽文本）：

```
E001 Alice HR 5000
E002 Bob   Eng 7000
E003 Carol Eng 7200
E004 Dave  Sales 6000
```

**Excel 原始内容**（`current.xlsx`，openpyxl 读单元格）：

```
E001 Alice HR 5000
E003 Carol Eng 7800
E004 Dave  Sales 6000
E005 Eve   Eng 6800
```

**本次运行产出的差异**（`diff.json`）：

```
summary : PDF 4 行 / Excel 4 行；删除 1，新增 1，修改 1 处
deleted : ['E002']                             ← PDF 有、Excel 没有 ✅
added   : ['E005']                             ← Excel 有、PDF 没有 ✅
modified: E003.Salary  pdf=7200 → excel=7800   ← 两边确实不同 ✅
```

**结论：三条差异与源数据逐条对应，不多不少——这是“结果正确”的确凿证据。**

### 10.3 实验 2 / 3 的证据（结构有效，非语义正确）

| 检查项 | 结果 |
|---|---|
| 写回的 pptx 能否解析 | ✅ 40 个 zip 条目 |
| 内嵌表是否存在 | ✅ `ppt/embeddings/Microsoft_Excel_Worksheet.xlsx` |
| 公式是否保留 | ✅ `=ROUND(1/B3,3)` 等原样保留 |
| 文件大小变化 | 原始 10,206 B → 写回 7,524 B（LibreOffice 重存导致） |
| 单元格缓存值 | 前后一致（数据未变，重算结果本应相同） |

**局限：只能证明“PPT 没坏、表还在、公式保留”，不能证明“重算结果正确”——缺少判分标准。**

### 10.4 证据分级

| 任务 | 证据强度 | 能证明什么 |
|---|---|---|
| PDF ↔ Excel 比对 | **强** | 差异清单与源数据完全一致 |
| PPT 内嵌表回写 | 中 | 结构有效、公式保留 |
| 盘点 + 复用链 | 弱 | 产物齐全、递归复用成立，无内容判分 |

### 10.5 产物位置

```
rsi-skill-spring-boot\skill-data\reports\
├─ flow-FLOW_GEN_20261203_130951\   outJsonPath / recalcDir / diffJson
├─ flow-FLOW_GEN_20261203_131833\   extractDir / recalcDir / outPptxPath
└─ flow-FLOW_GEN_20261203_133317\   outJsonPath / extractDir / recalcDir / outPptxPath
```

### 10.6 复现方法

```python
import pdfplumber, openpyxl, json
# 1) PDF 表格：pdfplumber / pypdf 抽文本
# 2) Excel 数据：openpyxl.load_workbook(...)
# 3) 差异结果：json.load(open(r"...\diff.json", encoding="utf-8"))
```

三项对照即可验证实验 1 的正确性；实验 2/3 需额外写判分脚本才能判定语义正确。
