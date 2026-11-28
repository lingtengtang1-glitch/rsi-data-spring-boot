# 人工编排怎么做

目标：你自己决定「调哪些技能、按什么顺序」，跑完拿到一份「哪里出错、怎么改」的报告。

---

## 一、最小步骤（5 步）

### 步骤 1：新建一个 Java 类

位置：

```
core-flow\src\main\java\com\horsecoder\common\whuTalent\core\flow\orchestration\
```

文件名和类名一致，例如 `MyTask.java`。

### 步骤 2：实现 `TaskOrchestration`

```java
package com.horsecoder.common.whuTalent.core.flow.orchestration;

import com.horsecoder.common.whuTalent.core.flow.bridge.SkillPaths;
import com.horsecoder.common.whuTalent.core.flow.report.ChainRecorder;
import com.horsecoder.common.whuTalent.core.flow.report.ChainReport;
import com.horsecoder.common.whuTalent.core.flow.task.TaskOrchestration;
import org.springframework.stereotype.Component;

import java.io.File;

@Component                                   // ← 必须加，否则不会出现在下拉框
public class MyTask implements TaskOrchestration {

    @Override
    public String name() {                   // ← 唯一标识，也是报告目录名
        return "my-task";
    }

    @Override
    public String title() {                  // ← 前端下拉框显示的文字
        return "我的编排";
    }

    @Override
    public ChainReport run() throws Exception {
        File work = new File(new File(SkillPaths.root(), "reports"), name());
        work.mkdirs();

        String pdf = new File(SkillPaths.root(), "samples/sc100-blank.pdf").getAbsolutePath();
        String fieldsJson = new File(work, "fields.json").getAbsolutePath();
        String outPdf = new File(work, "filled.pdf").getAbsolutePath();

        ChainRecorder rec = new ChainRecorder(name(), "v1");   // 第二个参数是版本号，决定报告文件名

        // ① 第一步：确认能填
        rec.step("n1-检查", "pdf", pdf,
                () -> FlowCodeSkillCourtFormFillingPdf.checkFillable(pdf));

        // ② 第二步：导出字段（自动建立 n1 → n2 的上下游关系）
        rec.step("n2-导出字段", "pdf", pdf,
                () -> FlowCodeSkillCourtFormFillingPdf.extractFields(pdf, fieldsJson));

        // ③ 第三步：填表
        rec.step("n3-填表", "pdf", fieldsJson,
                () -> FlowCodeSkillCourtFormFillingPdf.fillForm(pdf, fieldsJson, outPdf));

        ChainReport report = rec.report();
        rec.writeReports(work);              // 落盘 txt + json
        return report;
    }
}
```

### 步骤 3：重启后端

新增的 `@Component` 只在启动时扫描。重启后任务会**自动出现在网页下拉框**里，不用改注册表、不用改前端。

### 步骤 4：网页上运行

打开 `http://localhost:3000` → 下拉选「我的编排」→ 点「运行」→ 弹窗显示报告。

### 步骤 5：看报告、改编排、再跑

报告会指出：

| 分类 | 含义 | 典型改法 |
|---|---|---|
| `INPUT_MISSING` | 输入文件不存在 | 改路径，或补一个上游步骤 |
| `PARAM_MISSING` | 参数为空 | 补参数，或从上一步取值 |
| `UPSTREAM_FAILED` | 上游失败拖累本节点 | 先修上游 |
| `CONFIG_ERROR` | 数据目录/脚本找不到 | 检查 `-Dskill.dataset` / `-Dskill.python` |
| `SKILL_NOT_FOUND` | 流程 id 或 reference 写错 | 查 flow id 与 JSON |
| `SKILL_ERROR` | 技能自身报错 | 看堆栈，可能不是编排问题 |
| `EMPTY_OUTPUT` | 成功但没产出 | 检查技能是否真干活 |

---

## 二、`ChainRecorder` 的四个方法

| 方法 | 用途 |
|---|---|
| `step(节点名, 技能名, 输入描述, () -> 调用)` | 执行并记录；**失败不中断**，返回 null |
| `stepOk(节点名, 技能名, 输入, 输出)` | 手动记一次成功（比如你自己写的映射逻辑） |
| `stepFailed(节点名, 技能名, 输入, 标题, 证据)` | 手动记一次失败 |
| `newBranch()` | 断开与上一步的上下游关系（独立步骤用它，避免误报 `UPSTREAM_FAILED`） |

收尾三件：

```java
ChainReport report = rec.report();          // 结构化报告
System.out.println(rec.reportText());       // 纯文本（人看）
rec.writeReports(work);                     // 落盘 txt + json
```

### 让后续步骤依赖上一步的返回值

```java
String out = rec.step("n1", "pdf", pdf, () -> ....extractFields(pdf, json));
if (out == null) {
    rec.stepFailed("n2", "pdf", "-", "跳过", "上游没产出，后续不执行");
} else {
    rec.step("n2", "pdf", out, () -> ....fillForm(...));
}
```

---

## 三、可调用的技能清单

| 技能 | 方法 | 说明 |
|---|---|---|
| `court-form-filling` / pdf | `FlowCodeSkillCourtFormFillingPdf.checkFillable(pdf)` | 判断可否填写 |
| | `.extractFields(pdf, outJson)` | 导出字段 → JSON |
| | `.fillForm(pdf, fieldsJson, outPdf)` | 按 JSON 填 → 新 PDF |
| `organize-messy-files` / pdf | `FlowCodeSkillOrganizeMessyFilesPdf.checkFillable(pdf)` | 同上（无填表） |
| `pdf-excel-diff` / pdf | `FlowCodeSkillPdfExcelDiffPdf.extractTables(pdf, outJson)` | 提取表格 → JSON |
| `organize-messy-files` / docx | `FlowCodeSkillOrganizeMessyFilesDocx.unpack(docx, outDir)` | 解包 docx |
| pptx（3 个任务各一份，类名不同） | `.inventory(pptx, outJson)` | 盘点结构 |
| | `.replace(pptx, editedJson, outPptx)` | 按 JSON 替换内容 |
| xlsx（3 个任务各一份） | `.recalc(xlsx, outDir)` | LibreOffice 重算 |
| `powerlifting` | `FlowCodeSkillPowerliftingCoefCalcPowerlifting.dots(sex, bw, total)` | DOTS 得分 |
| | `.dotsText(...)` | 返回两位小数字符串 |
| `file-organizer` | `FlowCodeSkillOrganizeMessyFilesFileOrganizer.organize(srcDir, outDir)` | 主题分类归档 |
| `senior-data-scientist` | `FlowCodeSkillPowerliftingCoefCalcSeniorDataScientist.experimentDesigner(in, out)` | 脚本是空模板 |

类名对照见 `WIRING-STATUS.md`。

---

## 四、路径怎么取

```java
SkillPaths.root()                          // skill-data 目录
SkillPaths.script("任务", "技能", "x.py")   // 技能脚本
SkillPaths.tool("pdf_tables.py")           // 自建工具
SkillPaths.taskFile("任务名")               // 题面 md
new File(SkillPaths.root(), "samples/xxx") // 样例输入
new File(SkillPaths.root(), "reports/" + name()) // 报告与产物
```

`skill-data/samples/` 现有：`sc100-blank.pdf`、`sample-blank.pdf`、`sample-table.pdf`、`sample.docx`、`sample.pptx`、`sample.xlsx`。

---

## 五、想看"出错时报告长什么样"

直接选下拉框里的 **`court-form-filling-broken`**（填表（故意出错，演示报告）），它故意写错了路径，会产出 4 条问题：

```
[error] INPUT_MISSING    node=n1-导出字段   技能需要的前置文件不存在
[error] INPUT_MISSING    node=n2-生成PDF    技能需要的前置文件不存在
[error] UPSTREAM_FAILED  node=n2-生成PDF    上游节点失败，导致本节点缺少输入
[error] PARAM_MISSING    node=n3-检查可填   技能入参没有绑定
```

---

## 六、常见坑

| 现象 | 原因 |
|---|---|
| 下拉框里没有我的任务 | 没加 `@Component`，或没重启后端 |
| 跑起来说找不到 Python | 后端启动没加 `-Dskill.python=<venv python>` |
| 说找不到 skill-data | 工程根目录下没有 `skill-data`，或用 `-Dskill.dataset=` 指定 |
| 报告里全是 `UPSTREAM_FAILED` | 独立步骤忘了 `newBranch()` |
| xlsx 技能卡住 | LibreOffice 的 PATH 变了，重启后端（或整个 IDEA） |
