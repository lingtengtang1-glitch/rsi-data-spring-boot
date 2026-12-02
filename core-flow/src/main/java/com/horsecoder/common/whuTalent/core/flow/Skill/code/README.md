# 技能 Java 包装

本目录所有类都是「Java 调 Python」的包装（`PythonBridge` → `skill-data` 下的脚本），
或者纯 Java 实现。命名约定如下，**都在本目录，不分包**：

| 前缀 | 含义 | 有 `@Flow` 注解 | 有对应 flow JSON |
|---|---|---|---|
| `FlowCodeSkill<任务><技能>` | 数据集技能的包装（21 个） | ✅ | ✅ `resources/flow/Skill/*.json` |
| `FlowCodeAdd` | 上游自带示例（加法） | ✅ | ✅ |
| `Tool<功能>` | 我们自己写的工具（3 个） | ❌ | ❌ |

## 新增技能时

| 来源 | 放哪 | 命名 | 还要做什么 |
|---|---|---|---|
| 数据集里的技能 | 本目录 | `FlowCodeSkill<任务><技能>.java` | 加 flow JSON + 在 `skill-data/catalog/*.json` 登记 |
| 自己写的工具 | 本目录 | `Tool<功能>.java` | 在 `skill-data/catalog/*.json` 登记 |

**注意**：不管哪种，都要在 `skill-data/catalog/` 对应技能族的 JSON 里加一条，
否则大模型不知道它存在（`selfcheck?stage=4` 会反射校验清单里的类和方法是否真实存在）。
