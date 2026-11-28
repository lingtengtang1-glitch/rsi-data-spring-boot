# 技能与任务数据（精简版）

只保留**技能脚本**和**任务题面**，供后端 Java 技能类通过 `PythonBridge` 调用，以及人工编排时参考任务要求。

## 来源

| 项 | 值 |
|---|---|
| 上游原始数据集 | `D:\Projects\research\data\skillsbench` |
| 本次副本来源 | `D:\Projects\tmp\skillsbench-10\dataset` |
| 保留内容 | `dataset/skills/`（21 个技能）+ `dataset/tasks/`（10 个题面） |
| 已删除 | `environment/`、`verifier/`、`oracle/`、`experiment/`、`index.json`、`dataset.json`（原目录仍完整保留） |

## 目录结构

```
skill-data/
├─ .venv/                      技能脚本的独立 Python 环境（勿提交）
├─ dataset/
│  ├─ skills/<任务>/<技能>/     技能本体
│  │  ├─ SKILL.md               说明书（描述用法与脚本命令）
│  │  └─ scripts/*.py           Java 通过 PythonBridge 调用的脚本
│  └─ tasks/<任务>.md           10 个任务的题面与元信息
├─ TASKS.md                     任务 → 技能 对照表
├─ MANIFEST.txt                 原始清单
└─ README.md                    本文件
```

## 10 个任务与技能

见 [TASKS.md](TASKS.md)。

## Python 环境

```
skill-data\.venv\Scripts\python.exe
```

按各任务 Dockerfile 锁定的版本安装，主要包：

```
pypdf 5.1.0 · PyPDF2 3.0.1 · PyMuPDF 1.24.10 · pdfplumber 0.11.4 · pdfrw 0.4
fillpdf 0.7.3 · reportlab 4.2.5 · cryptography 43.0.3
python-pptx 1.0.2 · python-docx 1.1.2 · openpyxl 3.1.5 · pandas 2.2.3
Pillow 11.1.0 · lxml 5.3.0 · tabula-py 2.9.3 · defusedxml 0.7.1 · six 1.17.0
```

Java 侧指定解释器：

```
-Dskill.python=D:\skills_research\rsi-skill-spring-boot\skill-data\.venv\Scripts\python.exe
```

## 外部依赖

- **LibreOffice 26.8.3**：`C:\Program Files\LibreOffice\program\soffice.exe`（已加入用户 PATH）
  仅 `xlsx/recalc.py` 需要；注意该脚本为 Linux/macOS 设计（宏路径不兼容 Windows），本地建议改用 `soffice --headless --convert-to`。

## 路径解析

Java 侧统一用 `SkillPaths`：

```java
File script = SkillPaths.script("court-form-filling", "pdf", "check_fillable_fields.py");
File taskMd = SkillPaths.taskFile("court-form-filling");
```
