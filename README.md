> 📖 **项目总说明（先看这个）**：[项目总说明](OVERVIEW.md) —— 课题、四个仓库关系、运行步骤、核心成果

# 改动说明（相对上游）

# ***重点说明***
任务所要求的**错误报告**在前端选好对应skill链后，按下运行，会生成在"docs/reports"这个目录下，即目录下的那些txt文件，json文件是初步处理产生的


## 一、上游基线

| 项 | 值 |
|---|---|
| 上游仓库 | `https://github.com/ymxiong/rsi-skill-spring-boot` |
| 基线提交 | `ff6db08`（作者 root，2026-11-23，`feat[AUTO](normal): push by auto`） |
| 上游分支 | `origin/master` |
| 当前分支 | `master` |


---

## 二、改动规模

```
431 个文件变更，新增 156,795 行，删除 8 行
```

按区域分布：

| 区域 | 文件数 |
|---|---|
| `skill-data/` | 357 |
| `core-flow/` | 63 |
| `core-test/` | 8 |
| `core-web/` | 1 |
| 根目录 | 2 |

---

## 三、本次新增的 13 个提交

| 提交 | 说明 |
|---|---|
| `42be410` | feat:更新示例代码 |
| `e53e806` | feat:添加skill |
| `a0f1520` | feat:添加生成错误报告代码 |
| `635fb76` | feat:添加了用于通过java调用python的程序 |
| `609bf36` | feat:将python语言的skill加入库，以实现由java文件间接调用skill文件 |
| `8ac18c0` | fix:修改好了java文件调用skill的python文件的桥 |
| `12c1075` | feat:测试时生成的错误报告文件 |
| `bbea620` | feat:测试时生成的结果文件 |
| `54f1f0a` | feat:添加了几项缺失了的skill |
| `05b3073` | feat:添加了编排的操作说明，任务完成状态的说明 |
| `2d617a4` | feat:补充了缺失的skill |
| `af981ad` | feat:测试产生的文件 |
| `d2fced5` | feat:最终测试运行成果 |

---

## 四、新增的功能模块（Java）

### 1. Java 调 Python 的桥接层

```
core-flow/src/main/java/com/horsecoder/common/whuTalent/core/flow/bridge/
├─ PythonBridge.java           起 Python 子进程；支持脚本模式与函数模式
├─ PythonSkillException.java   携带 Python 完整 traceback
└─ SkillPaths.java             解析 skill-data 路径（四级回退）
```

作用：让 Java 能直接调用数据集里技能自带的 Python 脚本。

### 2. 错误报告生成模块（核心）

```
core-flow/src/main/java/com/horsecoder/common/whuTalent/core/flow/report/
├─ NodeRun.java            节点执行记录（模型）
├─ ChainRun.java           链路容器（模型）
├─ Finding.java            一条问题（模型）
├─ FindingCategory.java    问题分类常量（模型）
├─ ChainReport.java        报告成品（模型）
├─ ReportGenerator.java    规则引擎：执行事实 → 诊断结论
├─ ReportRenderer.java     渲染器：txt / json
└─ ChainRecorder.java      执行记录器：采集 + 出报告 + 落盘
```

作用：把技能链的执行信号映射成「问题分类 + 证据 + 修复建议」。

### 3. 任务注册与接口

```
core-flow/.../flow/task/
├─ TaskOrchestration.java   任务接口（name / title / run）
└─ TaskRegistry.java        Spring 自动注册表

core-web/.../flow/TaskController.java
  GET  /api/engine/task/list          任务列表
  POST /api/engine/task/run?name=xxx  运行任务并返回报告
```

### 4. 编排实现

```
core-flow/.../flow/orchestration/
├─ CourtFormFillingIteration.java   v1→v3 迭代演示（失败→失败→通过）
├─ CourtFormFillingTask.java        完整填表链路
├─ CourtFormFillingBrokenTask.java  故意出错的演示
├─ PptxFormattingTask.java          PPT 编辑链路
└─ PowerliftingTask.java            DOTS 计算 + Excel 重算
```

### 5. 21 个技能接入

```
core-flow/.../flow/Skill/code/FlowCodeSkill*.java     21 个
core-flow/src/main/resources/flow/Skill/flow-skill-*.json   21 个
```

每个技能一个 Java 类 + 一个流程定义，覆盖 10 个任务的 21 个技能实例。

### 6. 演示与测试类

```
core-test/src/test/java/.../task/
├─ MyChainTemplate.java        编排模板
└─ TaskCourtFormFilling.java   完整任务示例（含正确/出错两次运行）

core-test/src/test/java/.../report/
├─ ReportDemo.java             报告生成演示
├─ ChainDemo.java              编排闭环演示
├─ CourtFormFillingDemo.java   填表链路演示
└─ PptxDemo.java               PPT 链路演示

core-test/src/test/java/.../bridge/
├─ BridgeDemo.java             Python 桥接演示
└─ SkillSmokeTest.java         全部技能的冒烟测试
```

---

## 五、新增的数据目录

```
skill-data/                                约 263 MB（其中 .venv 256 MB，未提交）
├─ dataset/skills/          21 个技能（SKILL.md + scripts）
├─ dataset/tasks/           10 个任务题面
├─ samples/                 测试输入（pdf / docx / pptx / xlsx）
├─ tools/                   3 个自建脚本
│  ├─ xlsx_recalc.py        Windows 兼容的 Excel 重算
│  ├─ pdf_tables.py         PDF 表格提取
│  └─ classify_docs.py      文档主题分类
├─ reports/                 运行产生的报告与产物
├─ .venv/                   Python 虚拟环境（已忽略，未提交）
└─ README / WIRING-STATUS / HOW-TO-ORCHESTRATE / TASKS / MANIFEST
```

**源数据**：来自 skillsbench 数据集，原先放在 `D:\Projects\tmp\skillsbench-10`，为便于工程内引用而复制进来。

---

## 六、修改过的原有文件

| 文件 | 改动 |
|---|---|
| `core-flow/.../flow/Run/code/FlowCodeRun.java` | 从"调用 FLOW_ADD 算加法"改为"按 structure 里的 taskName 执行注册任务并返回报告 JSON" |
| `core-flow/.../flow/Skill/code/FlowCodeAdd.java` | 早期调试流程引擎时调整（加法示例） |
| `core-flow/src/main/resources/flow/Run/flow-run.json` | 配合 FlowCodeRun 的出入参 |
| `core-flow/src/main/resources/flow/Skill/flow-add.json` | 配合 FlowCodeAdd 的出入参 |
| `.idea/modules.xml`、`.idea/workspace.xml` | IDEA 自动生成（可忽略） |
| `core.iml` | IDEA 模块文件（可忽略） |

---

## 相关仓库

| 仓库 | 地址 | 说明 |
|---|---|---|
| 后端 | https://github.com/lingtengtang1-glitch/rsi-data-spring-boot | 技能桥接、错误报告生成、任务编排（本仓库） |
| 前端 | https://github.com/lingtengtang1-glitch/rsi-data-platform | 任务选择、运行触发、报告展示 |
| 画布框架 | https://github.com/lingtengtang1-glitch/rsi-data-visual | 技能链可视化组件库 |
| 流程框架 | https://github.com/lingtengtang1-glitch/rsi-flow | 流程引擎（`cc.eamon.open:flow-*`） |
---

## 环境依赖

### 运行环境

| 依赖 | 版本 | 说明 |
|---|---|---|
| JDK | 1.8.0_202 | 编译运行后端 |
| Maven | 3.6+ | 构建 |
| Python | 3.12 | 执行技能脚本 |
| LibreOffice | 26.8+ | `xlsx` 技能重算公式需要 |

### Python 依赖

虚拟环境 `skill-data/.venv` **未提交**（256 MB），需按下列清单重建：

```bash
cd skill-data
python -m venv .venv
.venv/Scripts/pip install -r requirements.txt
```

`skill-data/requirements.txt` 内容：

```
pypdf==5.1.0
fillpdf==0.7.3
pdfrw==0.4
PyPDF2==3.0.1
reportlab==4.2.5
cryptography==43.0.3
PyMuPDF==1.24.10
Pillow==11.1.0
python-pptx==1.0.2
defusedxml==0.7.1
openpyxl==3.1.5
pandas==2.2.3
python-docx==1.1.2
pdfplumber==0.11.4
tabula-py==2.9.3
lxml==5.3.0
six==1.17.0
```

> 版本来自数据集各任务的 `environment/<任务>/Dockerfile`，不要随意升级（`pypdf` 新版会因 AES 解密缺 `cryptography` 而失败）。

### 启动参数

```bash
# 必须指定 Python 解释器，否则技能调不起来
-Dskill.python=D:\skills_research\rsi-skill-spring-boot\skill-data\.venv\Scripts\python.exe
```

### 数据目录

`skill-data/` 已包含：21 个技能脚本、10 个任务题面、6 个任务的输入文件、样例、自建工具。
被忽略的大体积素材（`organize-messy-files` 36 MB、`paper-anonymizer` 7.3 MB）需要时从上游数据集获取。
