#!/usr/bin/env python3
"""
Excel 公式重算工具（Windows 兼容版）。

数据集里的 recalc.py 是给 Linux/macOS 写的（LibreOffice 宏路径写死 + 调 soffice 无超时），
在 Windows 上会挂起。这个脚本用等价但更稳的方式实现：

  1. 用 soffice --headless --convert-to xlsx 让 LibreOffice 重新计算并写回缓存值
  2. 用 openpyxl 读回计算后的值，扫描 Excel 错误（#VALUE! 等）
  3. 输出 JSON 摘要：{ok, output, total_formulas, total_errors, errors[]}

用法：
    python xlsx_recalc.py <input.xlsx> <output_dir> [timeout_seconds]
"""

import json
import os
import shutil
import subprocess
import sys
import tempfile

ERROR_TOKENS = ["#VALUE!", "#DIV/0!", "#REF!", "#NAME?", "#NULL!", "#NUM!", "#N/A"]


def find_soffice():
    """优先 PATH，其次常见安装位置（Windows）"""
    for name in ("soffice", "soffice.exe"):
        p = shutil.which(name)
        if p:
            return p
    candidates = [
        r"C:\Program Files\LibreOffice\program\soffice.exe",
        r"C:\Program Files (x86)\LibreOffice\program\soffice.exe",
        "/Applications/LibreOffice.app/Contents/MacOS/soffice",
        "/usr/bin/soffice",
    ]
    for c in candidates:
        if os.path.exists(c):
            return c
    return None


def convert(input_path, out_dir, timeout):
    soffice = find_soffice()
    if not soffice:
        return None, "找不到 LibreOffice（soffice），无法重算"
    os.makedirs(out_dir, exist_ok=True)
    cmd = [soffice, "--headless", "--norestore", "--convert-to", "xlsx",
           "--outdir", out_dir, input_path]
    try:
        r = subprocess.run(cmd, capture_output=True, text=True, timeout=timeout)
    except subprocess.TimeoutExpired:
        return None, "LibreOffice 转换超时（%s 秒）" % timeout
    if r.returncode != 0:
        return None, "LibreOffice 退出码 %s: %s" % (r.returncode, (r.stderr or r.stdout)[:300])
    base = os.path.splitext(os.path.basename(input_path))[0] + ".xlsx"
    out_path = os.path.join(out_dir, base)
    if not os.path.exists(out_path):
        return None, "转换后找不到输出文件: " + out_path
    return out_path, None


def scan_errors(path):
    from openpyxl import load_workbook
    wb = load_workbook(path, data_only=True)
    errors = []
    total_formulas = 0
    for sheet in wb.sheetnames:
        ws = wb[sheet]
        for row in ws.iter_rows():
            for cell in row:
                v = cell.value
                if isinstance(v, str) and v in ERROR_TOKENS:
                    errors.append({"sheet": sheet, "cell": cell.coordinate, "error": v})
    # 统计公式数量（data_only=False 才能看到公式）
    wb2 = load_workbook(path)
    for sheet in wb2.sheetnames:
        for row in wb2[sheet].iter_rows():
            for cell in row:
                if isinstance(cell.value, str) and cell.value.startswith("="):
                    total_formulas += 1
    return total_formulas, errors


def main():
    if len(sys.argv) < 3:
        print(json.dumps({"ok": False, "error": "用法: xlsx_recalc.py <input.xlsx> <output_dir> [timeout]"}))
        return
    input_path = sys.argv[1]
    out_dir = sys.argv[2]
    timeout = int(sys.argv[3]) if len(sys.argv) > 3 else 120

    if not os.path.exists(input_path):
        print(json.dumps({"ok": False, "error": "输入文件不存在: " + input_path}, ensure_ascii=False))
        return

    out_path, err = convert(input_path, out_dir, timeout)
    if err:
        print(json.dumps({"ok": False, "error": err}, ensure_ascii=False))
        return

    try:
        total, errors = scan_errors(out_path)
    except Exception as e:
        print(json.dumps({"ok": False, "error": "读回重算结果失败: %s: %s" % (type(e).__name__, e)},
                         ensure_ascii=False))
        return

    print(json.dumps({
        "ok": True,
        "output": out_path,
        "total_formulas": total,
        "total_errors": len(errors),
        "errors": errors[:50],
    }, ensure_ascii=False))


if __name__ == "__main__":
    main()
