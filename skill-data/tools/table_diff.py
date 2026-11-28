#!/usr/bin/env python3
"""
表格差异比对（补 pdf-excel-diff 任务所需能力）。

读取 pdf_tables.py 产出的 JSON，与 Excel 文件按 key 列比对，输出：
    {ok, deleted:[key], added:[key], modified:[{key, field, pdf, excel}], summary}

用法：
    python table_diff.py <tables.json> <current.xlsx> <output.json>
"""

import json
import sys


def load_pdf_rows(tables_json):
    with open(tables_json, "r", encoding="utf-8") as f:
        data = json.load(f)
    tables = data.get("tables") or []
    if not tables:
        return []
    return tables[0].get("rows") or []


def load_xlsx_rows(xlsx_path):
    from openpyxl import load_workbook
    wb = load_workbook(xlsx_path, data_only=True)
    ws = wb[wb.sheetnames[0]]
    rows = []
    for row in ws.iter_rows(values_only=True):
        if row is None:
            continue
        vals = ["" if v is None else str(v).strip() for v in row]
        if any(vals):
            rows.append(vals)
    return rows


def to_dict(rows):
    """首行当表头，返回 {key: {字段: 值}} 与表头"""
    if not rows:
        return [], {}
    header = [str(h).strip() for h in rows[0]]
    out = {}
    for r in rows[1:]:
        if not any(str(c).strip() for c in r):
            continue
        key = str(r[0]).strip()
        if not key:
            continue
        rec = {}
        for i, h in enumerate(header):
            rec[h] = str(r[i]).strip() if i < len(r) else ""
        out[key] = rec
    return header, out


def main():
    if len(sys.argv) < 4:
        print(json.dumps({"ok": False, "error": "用法: table_diff.py <tables.json> <xlsx> <out.json>"},
                         ensure_ascii=False))
        return

    tables_json, xlsx_path, out_path = sys.argv[1], sys.argv[2], sys.argv[3]
    try:
        pdf_rows = load_pdf_rows(tables_json)
        xls_rows = load_xlsx_rows(xlsx_path)
    except Exception as e:
        print(json.dumps({"ok": False, "error": "%s: %s" % (type(e).__name__, e)}, ensure_ascii=False))
        return

    pdf_header, pdf = to_dict(pdf_rows)
    xls_header, xls = to_dict(xls_rows)

    deleted = sorted([k for k in pdf if k not in xls])
    added = sorted([k for k in xls if k not in pdf])
    modified = []
    for key in sorted(set(pdf) & set(xls)):
        fields = set(pdf[key]) & set(xls[key])
        for field in sorted(fields):
            if pdf[key][field] != xls[key][field]:
                modified.append({
                    "key": key, "field": field,
                    "pdf": pdf[key][field], "excel": xls[key][field],
                })

    result = {
        "ok": True,
        "pdf_rows": len(pdf),
        "excel_rows": len(xls),
        "deleted": deleted,
        "added": added,
        "modified": modified,
        "summary": "PDF %d 行 / Excel %d 行；删除 %d，新增 %d，修改 %d 处" % (
            len(pdf), len(xls), len(deleted), len(added), len(modified)),
    }
    try:
        with open(out_path, "w", encoding="utf-8") as f:
            json.dump(result, f, ensure_ascii=False, indent=2)
    except Exception as e:
        print(json.dumps({"ok": False, "error": "写结果失败: %s" % e}, ensure_ascii=False))
        return

    print(json.dumps({"ok": True, "output": out_path, "summary": result["summary"]}, ensure_ascii=False))


if __name__ == "__main__":
    main()
