# 改动说明（相对上游）

本文件说明：本仓库相对**从上游（xiong）拉取时的原始状态**，做了哪些添加与修改。

---

## 一、上游基线

| 项 | 值 |
|---|---|
| 上游仓库 | `https://github.com/ymxiong/rsi-skill-spring-boot` |
| 基线提交 | `ff6db08`（作者 root，2026-11-23，`feat[AUTO](normal): push by auto`） |
| 上游分支 | `origin/master` |
| 当前分支 | `master` |
| 当前 HEAD | `d2fced5`（作者 niki，2026-11-27） |

**分界线**：`ff6db08` 之前是上游的代码，之后 13 个提交（作者 niki）全部是本次工作。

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

## 七、当前未提交的改动（14 项）

| 类型 | 内容 |
|---|---|
| 已修改 | `CourtFormFillingIteration.java`（每个版本运行前清理产物，修复可复现性） |
| 已修改 | `skill-data/reports/court-form-filling-iteration/v1~v3.report.txt|json`（重新生成） |
| 未跟踪 | `skill-data/dataset/skills/*/scripts/__pycache__/`（应忽略） |
| 未跟踪 | `skill-data/reports/court-form-filling-broken/`、`court-form-filling/`、`pptx-reference-formatting/` 下的新报告 |

---

## 八、如何验证

```powershell
# 1. 看相对上游的全部改动
git diff --stat ff6db08..HEAD

# 2. 看自己的 13 个提交
git log --oneline ff6db08..HEAD

# 3. 启动后端（必须带 Python 解释器参数）
#    VM options:
#    -Dskill.python=D:\skills_research\rsi-skill-spring-boot\skill-data\.venv\Scripts\python.exe

# 4. 查看已注册任务
Invoke-RestMethod 'http://127.0.0.1:33477/api/engine/task/list'

# 5. 运行一个任务
Invoke-RestMethod 'http://127.0.0.1:33477/api/engine/task/run?name=court-form-filling-iteration' -Method Post
```

---

## 九、注意事项

1. **`.venv` 未被提交**（已跟踪文件数 0），换机器需要重建：
   ```powershell
   python -m venv skill-data\.venv
   skill-data\.venv\Scripts\pip install pypdf==5.1.0 cryptography==43.0.3 ...（版本见 skill-data\README.md）
   ```

2. **`skill-data/reports/` 已被提交 33 个文件** —— 这些是运行产物，反复运行会产生大量 diff 噪音，建议后续加入 `.gitignore` 并把已提交的移出索引。

3. **`__pycache__` 目录未忽略** —— Python 脚本执行后会生成，建议加入 `.gitignore`。

4. **外部依赖**：LibreOffice（xlsx 重算需要）需单独安装，不在仓库内。
