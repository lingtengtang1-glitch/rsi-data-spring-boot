# 后端：LLM 生成技能编排（flow JSON）并由流程引擎执行

> 本项目把「自然语言需求」翻译成一份 **flow JSON 编排**，注册进流程引擎后由引擎执行；
> 运行失败时自动把错误回喂模型修复。底层技能仍是 **Java 调用 Python 脚本**。

---

## 一、做什么

```
自然语言需求
   ↓  取示例 flow + 检索可用技能
大模型生成 flow JSON
   ↓  校验 + addFlow 注册 + 落盘
流程引擎执行（flow 节点可嵌套其它 flow）
   ↓  失败则回喂错误，生成修复版本，重跑（最多 3 轮）
结果 + 产物文件
```

与上游相比，最大的变化是**编排队列从「手写 Java 类」变成「大模型生成的 flow JSON」**，由引擎原生调度。

---

## 二、与上游的差异

| 项 | 上游 | 现在 |
|---|---|---|
| 编排载体 | 手写 `TaskOrchestration` 实现类 | 模型生成的 flow JSON + 引擎执行 |
| 流程引擎 | `cc.eamon.open:flow-*:0.4.14`（无动态注册） | 升级版（含 `addFlow` / `getFlows`） |
| 技能粒度 | 每个技能一个 flow，只收一个 `input` 字符串 | 13 个技能流程，参数/返回显式命名 |
| 编排执行 | 直接 `task.run()` | `FlowEngine.run(flowId)` |
| 生成物落盘 | `skill-data/generated/<任务>/Xxx.java` | `skill-data/generated/flows/<FLOW_GEN_*.json>` |
| 手写编排类 | 8 个（court-form-filling 等） | **已移除**（备份在 `D:\skills_research\backup`） |

---

## 三、目录与关键文件

```
core-flow/src/main/java/com/horsecoder/common/whuTalent/core/flow/
├─ Run/code/
│  ├─ FlowCodeRun.java              ★ 生成编排的总控制（示例→检索→LLM→注册→落盘）
│  └─ FlowCodeSkillRetrieve.java    ★ 技能检索（遍历引擎里的 flow）
├─ Skill/code/
│  ├─ FlowCodeOffice.java           ★ 13 个技能的多参数 Java 入口
│  ├─ ToolTableDiff.java / ToolPptxEmbed.java / ToolClassifyDocs.java
│  ├─ FlowCodeSkill*.java           数据集技能包装（21 个，保留）
│  └─ README.md                     命名约定
├─ bridge/
│  ├─ PythonBridge.java             Java → Python 子进程
│  └─ SkillPaths.java               数据根目录/脚本定位
├─ codegen/
│  ├─ GeneratedFlowStore.java       ★ 生成链落盘 + 启动恢复
│  ├─ FlowRepairer.java             ★ 失败修复环（回喂错误，最多 3 轮）
│  ├─ FlowDefaults.java             参数默认值（样例文件映射）
│  └─ JavaTaskCompiler / JavaTaskGenerator / DynamicTaskLoader   旧 Java 生成路径（遗留，不再使用）
├─ llm/
│  ├─ LlmClient.java                大模型客户端（OpenAI / Anthropic 双协议）
│  └─ LlmProperties.java            配置（base-url / model / key / 超时）
└─ AppContext.java                  流程类静态获取 Spring Bean

core-flow/src/main/resources/flow/
├─ Op/*.json          15 个：13 个技能流程 + 2 个示例链
├─ Run/*.json          2 个：FLOW_RUN（总入口）、FLOW_RETRIEVE（技能检索）
└─ Skill/*.json       22 个：早期单参数技能流程（不参与检索）

core-web/src/main/java/com/horsecoder/common/whuTalent/core/flow/
├─ FlowEngineController.java        POST /api/engine/flow
├─ FlowDynamicController.java       GET  /api/engine/flow/dynamic/{list,get,graph,run} + POST repair
└─ CorsConfig.java                  允许前端直连 33477

core-test/src/test/java/.../starter/AppTestStarter.java   启动入口
```

---

## 四、怎么跑

### 1. 环境

| 依赖 | 版本 |
|---|---|
| JDK | 1.8 |
| Maven | 3.6+ |
| Python | 3.12（`skill-data/.venv`） |
| LibreOffice | 26.8+（`xlsx.recalc` 需要） |

Python 依赖见 `skill-data/requirements.txt`（拆分在 `skill-data/requirements.d/`）。

### 2. 启动

```
主类：com.horsecoder.common.whuTalent.core.test.starter.AppTestStarter
VM options：-Dskill.python=D:\skills_research\rsi-skill-spring-boot\skill-data\.venv\Scripts\python.exe
环境变量：LLM_API_KEY=<你的 key>
端口：33477
```

可选环境变量：`LLM_BASE_URL`、`LLM_MODEL`（默认 `https://api.deepseek.com` + `deepseek-v4-pro`）。

### 3. 起完检查

```
GET http://127.0.0.1:33477/api/engine/flow/dynamic/list
→ {"count": 39~42, "flows": [...]}
```

---

## 五、一次生成的内部流程

| 步 | 做什么 | 文件 |
|---|---|---|
| 1 | 解析 structure，取 `requirement` | `FlowCodeRun` |
| 2 | 取示例 flow（`FLOW_OP_CHAIN_V2`） | `resources/flow/Op/flow-op-chain-v2.json` |
| 3 | 跑 `FLOW_RETRIEVE` 得技能清单 | `flow-retrieve.json` + `FlowCodeSkillRetrieve` |
| 4 | 拼提示词调模型 | `LlmClient` |
| 5 | 校验 reference → `addFlow` | `FlowCodeRun` |
| 6 | 落盘 | `GeneratedFlowStore` |

**产物**：

```
skill-data/generated/flows/FLOW_GEN_<时间戳>.json        生成的链
skill-data/generated/flows/FLOW_GEN_<时间戳>.meta.json   原始需求
```

**运行产物**：

```
skill-data/reports/flow-<id>/...     自动运行的中间/最终文件
skill-data/reports/run-<id>/...      手动点「运行」的产物
```

---

## 六、接口

| 方法 | 路径 | 作用 |
|---|---|---|
| POST | `/api/engine/flow` | 入口：`{flowId: FLOW_RUN, params:{structure}}`，生成编排 |
| GET | `/api/engine/flow/dynamic/list` | 列出所有流程 |
| GET | `/api/engine/flow/dynamic/get?flowId=` | 取完整 flow JSON |
| GET | `/api/engine/flow/dynamic/graph?flowId=` | 取图结构（nodes/edges），前端画图 |
| GET | `/api/engine/flow/dynamic/run?flowId=&params=&resultName=` | 运行（缺参数自动补默认值） |
| POST | `/api/engine/flow/dynamic/repair?flowId=&maxRounds=3` | 失败修复并重跑 |

---

## 七、技能清单（13 个）

| 技能 | 方法 | 参数 | 输出 |
|---|---|---|---|
| `pdf.checkFillable` | `FlowCodeOffice.pdfCheckFillable` | pdfPath | result |
| `pdf.extractFields` | `pdfExtractFields` | pdfPath, outJsonPath | outJsonPath |
| `pdf.fillForm` | `pdfFillForm` | pdfPath, fieldsJsonPath, outPdfPath | outPdfPath |
| `pdf.extractTables` | `pdfExtractTables` | pdfPath, outJsonPath | outJsonPath |
| `xlsx.recalc` | `xlsxRecalc` | xlsxPath, outDir | outputPath |
| `pptx.inventory` | `pptxInventory` | pptxPath, outJsonPath | outJsonPath |
| `pptx.replace` | `pptxReplace` | pptxPath, replacementsJsonPath, outPptxPath | outPptxPath |
| `docx.unpack` | `docxUnpack` | docxPath, outDir | outDir |
| `tool.tableDiff` | `ToolTableDiff.compare` | tablesJson, xlsx, outJson | summary |
| `tool.pptxEmbed.extract` | `ToolPptxEmbed.extract` | pptx, outDir | xlsxPath |
| `tool.pptxEmbed.replace` | `ToolPptxEmbed.replace` | pptx, xlsx, outPptx | outPptx |
| `tool.classifyDocs` | `ToolClassifyDocs.organize` | srcDir, outDir | outDir |
| `powerlifting.dots` | `pdf...` → `Powerlifting.dotsText` | sex, bodyweightKg, totalKg | score |

底层脚本：

```
skill-data/dataset/skills/<任务>/<技能>/scripts/*.py    数据集原生
skill-data/tools/*.py                                 自建（xlsx_recalc / pdf_tables / classify_docs / pptx_embed / table_diff）
```

---

## 八、已知限制

| 限制 | 说明 |
|---|---|
| 只有 13 个技能 | 数据集其余技能未接入 |
| 参数默认值写死样例 | 支持接口传参，前端暂无输入框 |
| 无结果判分 | 只有“跑通/报错”，没有“结果对不对” |
| 生成链只在 `generated/flows/` | 重启靠该目录恢复；删文件即丢失 |
| 修复环依赖模型 | 环境类错误（缺包/缺文件）修不了 |
| 旧 Java 生成路径残留 | `codegen/JavaTask*` 不再被调用 |

---

## 九、相关仓库

| 仓库 | 地址 |
|---|---|
| 后端（本仓库） | https://github.com/lingtengtang1-glitch/rsi-data-spring-boot |
| 前端 | https://github.com/lingtengtang1-glitch/rsi-data-platform |
| 画布库 | https://github.com/lingtengtang1-glitch/rsi-data-visual |
| 流程引擎 | https://github.com/lingtengtang1-glitch/rsi-flow |
