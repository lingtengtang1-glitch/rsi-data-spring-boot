# 技能接线状态

最近更新：2026-11-27

图例：✅ 已接线并实测通过　⚠️ 能调但需注意　⏳ 待接线　⛔ 无脚本（纯说明书）

## 一、技能层面（15/21 可用）

| # | 任务 / 技能 | 已接操作 | 状态 |
|---|---|---|---|
| 1 | court-form-filling / pdf | `check` / `extractFields` / `fillForm` | ✅ 实测填出 PDF |
| 2 | organize-messy-files / pdf | `check` | ✅ |
| 3 | pdf-excel-diff / pdf | `check` / `extractTables` | ✅ 表格提取 1 个表 4 行 |
| 4 | organize-messy-files / docx | `unpack` | ✅ 解出 17 个 OOXML 文件 |
| 5 | exceltable-in-ppt / pptx | `inventory` / `replace` | ✅ 实测改标题 |
| 6 | organize-messy-files / pptx | `inventory` / `replace` | ✅ |
| 7 | pptx-reference-formatting / pptx | `inventory` / `replace` | ✅ 实测改标题 |
| 8 | powerlifting-coef-calc / powerlifting | `dots`（Java 实现） | ✅ 男 83/600 = 405.05 |
| 9 | powerlifting-coef-calc / senior-data-scientist | `experimentDesigner` | ⚠️ 脚本是模板，0 项处理 |
| 10 | exceltable-in-ppt / xlsx | `recalc` | ✅ LibreOffice 重算成功 |
| 11 | pdf-excel-diff / xlsx | `recalc` | ✅ |
| 12 | powerlifting-coef-calc / xlsx | `recalc` | ✅ |
| 13 | organize-messy-files / file-organizer | `organize`（主题分类） | ✅ 5 个样例 5/5 分对 |
| 14 | organize-messy-files / planning-with-files | — | ⏳ 仅 `.sh`，需要 bash |
| 15 | edit-pdf / pdf-editing | — | ⛔ 仅 SKILL.md |
| 16 | edit-pdf / text-parser | — | ⛔ 仅 SKILL.md |
| 17 | offer-letter-generator / docx | — | ⛔ 仅 SKILL.md |
| 18 | paper-anonymizer / academic-pdf-redaction | — | ⛔ 仅 SKILL.md |
| 19 | paper-anonymizer / pdf | — | ⛔ 仅文档 |
| 20 | sales-pivot-analysis / pdf | — | ⛔ 仅 SKILL.md |
| 21 | sales-pivot-analysis / xlsx | — | ⛔ 仅 SKILL.md |

## 二、任务层面

| 任务 | 结论 | 说明 |
|---|---|---|
| court-form-filling | ✅ 可完成 | 提取 103 字段 → 填值 → 输出 PDF |
| pptx-reference-formatting | ✅ 可完成 | inventory + replace |
| powerlifting-coef-calc | ✅ 可完成 | DOTS 公式 + xlsx 重算 |
| organize-messy-files | ✅ 可完成（启发式） | 关键词分类，非语义理解 |
| pdf-excel-diff | ⚠️ 接近 | 表格提取 + 重算已备，还缺“比对差异”逻辑 |
| exceltable-in-ppt | ⚠️ 部分 | 缺“把 Excel 表格插进 PPT”的操作 |
| edit-pdf | ⛔ | 两个技能都无脚本 |
| offer-letter-generator | ⛔ | docx 无脚本 |
| paper-anonymizer | ⛔ | 两个技能都无脚本 |
| sales-pivot-analysis | ⛔ | 两个技能都无脚本 |

## 三、自建工具（数据集原本没有）

| 工具 | 作用 | 替代/补充 |
|---|---|---|
| `tools/xlsx_recalc.py` | LibreOffice 重算 + 错误扫描 | 替代 Linux/macOS 专用的 `recalc.py` |
| `tools/pdf_tables.py` | PDF 表格提取（pdfplumber） | 补齐 pdf 技能缺失能力 |
| `tools/classify_docs.py` | 文档主题分类（关键词打分） | 补齐 file-organizer 无脚本的问题 |

## 四、调用方式

```java
// court-form-filling
String fields = FlowCodeSkillCourtFormFillingPdf.extractFields(blankPdf, fieldsJson);
FlowCodeSkillCourtFormFillingPdf.fillForm(blankPdf, filledFieldsJson, outPdf);

// pptx
FlowCodeSkillExceltableInPptPptx.inventory(pptx, invJson);
FlowCodeSkillExceltableInPptPptx.replace(pptx, editedJson, outPptx);

// xlsx
String recalced = FlowCodeSkillExceltableInPptXlsx.recalc(xlsx, outDir);

// pdf 表格
FlowCodeSkillPdfExcelDiffPdf.extractTables(pdf, tablesJson);

// 分类
FlowCodeSkillOrganizeMessyFilesFileOrganizer.organize(srcDir, outDir);

// 公式
double score = FlowCodeSkillPowerliftingCoefCalcPowerlifting.dots("M", 83, 600);

// 报告
ChainRecorder rec = new ChainRecorder("task", "try-01");
rec.step("n1", "pdf", path, () -> ...);
System.out.println(rec.reportText());
```

## 五、前置条件

```
-Dskill.python=D:\skills_research\rsi-skill-spring-boot\skill-data\.venv\Scripts\python.exe
```

样例文件：`skill-data/samples/`
（sample-blank.pdf、sc100-blank.pdf、sample-table.pdf、sample.docx、sample.pptx、sample.xlsx）
