# 技能 Java 包装

本目录所有类都是「技能入口」：要么调用 `PythonBridge` 执行 Python 脚本，要么是纯 Java 实现。
**所有包装都放在本目录，不再分子包。**

## 命名约定

| 前缀 | 含义 | 有 `@Flow` | 说明 |
|---|---|---|---|
| `FlowCodeOffice` | 13 个技能的多参数入口（**主流**） | ✅ | 方法名如 `pdfExtractTables`、`xlsxRecalc`，参数与返回值显式命名 |
| `Tool<功能>` | 自建工具包装 | ✅ | `ToolTableDiff` / `ToolPptxEmbed` / `ToolClassifyDocs` |
| `FlowCodeSkill<任务><技能>` | 数据集技能包装（21 个，保留） | ✅ | 方法只收一个 `input` 字符串，旧流程用 |
| `FlowCodeAdd` | 上游示例 | ✅ | 未使用 |

## 与 flow JSON 的对应

每个 `@Flow("FLOW_CODE_XXX")` 会被引擎注册成一个可执行方法；
`core-flow/src/main/resources/flow/Op/*.json` 里的节点用 `reference: "FLOW_CODE_XXX"` 指向它。

```
flow-op-pdf-extract-tables.json
   └─ node.reference = FLOW_CODE_OP_PDF_EXTRACT_TABLES
        └─ FlowCodeOffice.pdfExtractTables(String pdfPath, String outJsonPath)
             └─ FlowCodeSkillPdfExcelDiffPdf.extractTables(...)
                  └─ PythonBridge.runScript(pdf_tables.py, ...)
```

## 新增一个技能

| 步骤 | 做什么 |
|---|---|
| 1 | 写/复用 Python 脚本（`skill-data/tools/*.py` 或 `dataset/skills/.../scripts/`） |
| 2 | 在本目录加一个方法：`@Flow("FLOW_CODE_OP_XXX")`，参数顺序 = flow 节点 params 顺序 |
| 3 | 方法结束用 `FlowEngine.instance().register("输出名", 值)` 发布结果 |
| 4 | 在 `resources/flow/Op/` 加一个技能 flow JSON（params/results/reference） |
| 5 | 重启后端，`/api/engine/flow/dynamic/list` 能看到它 |

> 技能是否出现在大模型的候选里，取决于它在引擎里注册且未被 `FlowCodeSkillRetrieve` 过滤
> （当前只暴露 `FLOW_OP_*` 与 `FLOW_GEN_*`）。
