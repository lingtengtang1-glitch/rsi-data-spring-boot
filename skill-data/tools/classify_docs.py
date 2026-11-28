#!/usr/bin/env python3
"""
文档主题分类工具（补 organize-messy-files 任务所需的能力）。

数据集里的 file-organizer 技能只有说明书（整理建议），没有可执行代码；
这里用一个**关键词打分**的粗糙分类器补上：读文档文本 → 按主题关键词命中数打分 → 归入得分最高的目录。

注意：这是启发式实现，效果取决于关键词命中，不等价于语义理解。

用法：
    python classify_docs.py <source_dir> <output_dir>

输出 JSON：
    {
      "ok": true,
      "moved": [{"file": "a.pdf", "topic": "black_hole", "score": 3}],
      "unclassified": ["b.pdf"],
      "topics": {...}
    }
"""

import json
import os
import re
import shutil
import sys

TOPICS = {
    "LLM": ["large language model", "llm", "transformer", "attention", "gpt", "bert",
            "fine-tun", "prompt", "token", "neural network", "language model"],
    "trapped_ion_and_qc": ["ion trap", "trapped ion", "quantum comput", "qubit", "entangle",
                           "superconduct", "quantum circuit", "decoherence", "quantum error"],
    "black_hole": ["black hole", "event horizon", "accretion", "gravitational wave",
                   "singularity", "schwarzschild", "hawking", "kerr"],
    "DNA": ["dna", "genome", "sequenc", "protein", "gene", "chromosome", "rna",
            "crispr", "mutation", "nucleotide"],
    "music_history": ["music", "composer", "symphon", "classical", "baroque", "melody",
                      "orchestra", "opera", "jazz", "harmon"],
}


def read_text(path, limit=200000):
    ext = os.path.splitext(path)[1].lower()
    try:
        if ext == ".pdf":
            import pdfplumber
            with pdfplumber.open(path) as pdf:
                parts = [(p.extract_text() or "") for p in pdf.pages[:20]]
            return "\n".join(parts)[:limit]
        if ext == ".docx":
            from docx import Document
            return "\n".join(p.text for p in Document(path).paragraphs)[:limit]
        if ext == ".pptx":
            from pptx import Presentation
            out = []
            for slide in Presentation(path).slides:
                for shape in slide.shapes:
                    if getattr(shape, "has_text_frame", False):
                        out.append(shape.text_frame.text)
            return "\n".join(out)[:limit]
        if ext in (".txt", ".md", ".csv", ".json"):
            with open(path, "r", encoding="utf-8", errors="ignore") as f:
                return f.read(limit)
    except Exception:
        return ""
    return ""


def classify(text):
    low = text.lower()
    scores = {}
    for topic, kws in TOPICS.items():
        s = 0
        for kw in kws:
            s += len(re.findall(re.escape(kw), low))
        scores[topic] = s
    best = max(scores, key=scores.get) if scores else None
    return best, scores


SUPPORTED = (".pdf", ".docx", ".pptx", ".txt", ".md", ".csv")


def main():
    if len(sys.argv) < 3:
        print(json.dumps({"ok": False, "error": "用法: classify_docs.py <source_dir> <output_dir>"},
                         ensure_ascii=False))
        return

    src, out = sys.argv[1], sys.argv[2]
    if not os.path.isdir(src):
        print(json.dumps({"ok": False, "error": "源目录不存在: " + src}, ensure_ascii=False))
        return

    moved, unclassified = [], []
    for name in sorted(os.listdir(src)):
        path = os.path.join(src, name)
        if not os.path.isfile(path):
            continue
        if os.path.splitext(name)[1].lower() not in SUPPORTED:
            continue
        text = read_text(path)
        topic, scores = classify(text)
        if not topic or scores.get(topic, 0) == 0:
            unclassified.append(name)
            continue
        target_dir = os.path.join(out, topic)
        os.makedirs(target_dir, exist_ok=True)
        shutil.copy2(path, os.path.join(target_dir, name))
        moved.append({"file": name, "topic": topic, "score": scores[topic]})

    print(json.dumps({"ok": True, "moved": moved, "unclassified": unclassified,
                      "total_moved": len(moved), "total_unclassified": len(unclassified)},
                     ensure_ascii=False))


if __name__ == "__main__":
    main()
