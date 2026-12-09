# 依赖分族说明

一个技能族一个文件，避免互相污染（例如装 `jax` 会升 `numpy` 版本，可能弄坏 pptx 相关包）。

## 文件

| 文件 | 内容 | 谁用 |
|---|---|---|
| `base.txt` | 当前全部 17 个包（pdf / pptx / xlsx / docx 都能用） | 所有任务 |
| `<族>.txt`（按需新增） | 该族独占的依赖 | 只跑该族时 |

## 装法

```bash
cd skill-data
python -m venv .venv
.venv/Scripts/pip install -r requirements.txt              # 基础
.venv/Scripts/pip install -r requirements.d/mesh.txt       # 需要时再加
```

## 新增一个技能族的依赖

1. 新建 `requirements.d/<族>.txt`，只写该族新增的包（带版本）
2. 在 `requirements.txt` 里决定是否默认带上（重型依赖建议不带，按需装）
3. 记到 `skill-data/dataset/skills/<任务>/<技能>/` 的说明里

## 已知的重型依赖（不要默认装）

| 包 | 影响 |
|---|---|
| `jax` / `jaxlib` | 会拉动特定版本的 numpy |
| `torch` | 体积大（>2 GB） |
| `rdkit` | 化学专用，体积大 |
| `pymatgen` | 材料学专用 |
| `lean4` / `elan` | 不是 pip 包，需要独立安装 |
