#!/usr/bin/env python3
"""
PPT 内嵌 Excel 表格的读写工具（补 exceltable-in-ppt 任务所需能力）。

数据集里的 pptx 技能没有"提取/回写内嵌 Excel"的脚本，这里补上。

用法：
    python pptx_embed.py extract <input.pptx> <out_dir>
        解压 ppt/embeddings/*.xlsx 到 out_dir，输出 JSON

    python pptx_embed.py replace <input.pptx> <new.xlsx> <output.pptx>
        把第一个内嵌 xlsx 替换为 new.xlsx，重新打包
"""

import json
import os
import shutil
import sys
import zipfile

EMBED_PREFIX = "ppt/embeddings/"
XLSX_SUFFIX = (".xlsx", ".xls")


def cmd_extract(pptx, out_dir):
    if not os.path.exists(pptx):
        return {"ok": False, "error": "文件不存在: " + pptx}
    os.makedirs(out_dir, exist_ok=True)
    files = []
    try:
        with zipfile.ZipFile(pptx) as z:
            for name in z.namelist():
                low = name.lower()
                if low.startswith(EMBED_PREFIX) and low.endswith(XLSX_SUFFIX):
                    target = os.path.join(out_dir, os.path.basename(name))
                    with z.open(name) as src, open(target, "wb") as dst:
                        shutil.copyfileobj(src, dst)
                    files.append(target)
    except Exception as e:
        return {"ok": False, "error": "%s: %s" % (type(e).__name__, e)}
    if not files:
        return {"ok": False, "error": "PPT 里没有内嵌 Excel（ppt/embeddings/*.xlsx）"}
    return {"ok": True, "files": files, "count": len(files)}


def cmd_replace(pptx, new_xlsx, out_pptx):
    if not os.path.exists(pptx):
        return {"ok": False, "error": "文件不存在: " + pptx}
    if not os.path.exists(new_xlsx):
        return {"ok": False, "error": "新表格不存在: " + new_xlsx}
    replaced = 0
    tmp = out_pptx + ".tmp"
    try:
        with zipfile.ZipFile(pptx) as zin, zipfile.ZipFile(tmp, "w", zipfile.ZIP_DEFLATED) as zout:
            for item in zin.infolist():
                data = zin.read(item.filename)
                low = item.filename.lower()
                if replaced == 0 and low.startswith(EMBED_PREFIX) and low.endswith(XLSX_SUFFIX):
                    with open(new_xlsx, "rb") as f:
                        data = f.read()
                    replaced += 1
                zout.writestr(item, data)
        if replaced == 0:
            os.remove(tmp)
            return {"ok": False, "error": "PPT 里没有可替换的内嵌 Excel"}
        if os.path.exists(out_pptx):
            os.remove(out_pptx)
        os.rename(tmp, out_pptx)
    except Exception as e:
        if os.path.exists(tmp):
            os.remove(tmp)
        return {"ok": False, "error": "%s: %s" % (type(e).__name__, e)}
    return {"ok": True, "output": out_pptx, "replaced": replaced}


def main():
    if len(sys.argv) < 4:
        print(json.dumps({"ok": False, "error": "用法见文件头说明"}, ensure_ascii=False))
        return
    action = sys.argv[1]
    if action == "extract":
        res = cmd_extract(sys.argv[2], sys.argv[3])
    elif action == "replace" and len(sys.argv) >= 5:
        res = cmd_replace(sys.argv[2], sys.argv[3], sys.argv[4])
    else:
        res = {"ok": False, "error": "未知动作: " + action}
    print(json.dumps(res, ensure_ascii=False))


if __name__ == "__main__":
    main()
