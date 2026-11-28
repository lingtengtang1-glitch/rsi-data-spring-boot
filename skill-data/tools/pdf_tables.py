#!/usr/bin/env python3
"""
PDF 表格提取工具（补 pdf-excel-diff 任务所需的能力）。

数据集的 pdf 技能脚本偏“表单”，没有表格提取；这里用 pdfplumber 补上。

用法：
    python pdf_tables.py <input.pdf> <output.json>

输出 JSON：
    {
      "ok": true,
      "pages": 3,
      "total_tables": 2,
      "tables": [ {"page": 1, "rows": [["a","b"],["1","2"]]}, ... ]
    }
"""

import json
import sys


def main():
    if len(sys.argv) < 3:
        print(json.dumps({"ok": False, "error": "用法: pdf_tables.py <input.pdf> <output.json>"},
                         ensure_ascii=False))
        return

    pdf_path, out_path = sys.argv[1], sys.argv[2]

    try:
        import pdfplumber
    except ImportError as e:
        print(json.dumps({"ok": False, "error": "缺少 pdfplumber: %s" % e}, ensure_ascii=False))
        return

    try:
        tables = []
        with pdfplumber.open(pdf_path) as pdf:
            page_count = len(pdf.pages)
            for i, page in enumerate(pdf.pages, start=1):
                found = page.extract_tables() or []
                if not found:
                    # 没有表格线时，按文字位置推断表格结构
                    found = page.extract_tables({
                        "vertical_strategy": "text",
                        "horizontal_strategy": "text",
                    }) or []
                for t in found:
                    rows = [[(c if c is not None else "") for c in row] for row in t]
                    rows = [r for r in rows if any(str(c).strip() for c in r)]
                    if rows:
                        tables.append({"page": i, "rows": rows})
    except FileNotFoundError:
        print(json.dumps({"ok": False, "error": "文件不存在: " + pdf_path}, ensure_ascii=False))
        return
    except Exception as e:
        print(json.dumps({"ok": False, "error": "%s: %s" % (type(e).__name__, e)}, ensure_ascii=False))
        return

    result = {"ok": True, "pages": page_count, "total_tables": len(tables), "tables": tables}
    try:
        with open(out_path, "w", encoding="utf-8") as f:
            json.dump(result, f, ensure_ascii=False, indent=2)
    except Exception as e:
        print(json.dumps({"ok": False, "error": "写结果失败: %s" % e}, ensure_ascii=False))
        return

    print(json.dumps({"ok": True, "output": out_path, "pages": page_count,
                      "total_tables": len(tables)}, ensure_ascii=False))


if __name__ == "__main__":
    main()
