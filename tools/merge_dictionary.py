#!/usr/bin/env python3
"""把各批次翻译 TSV 合并成一份 UTF-8 properties 词典；跳过 "-" 与空译文，报告冲突。"""
import glob
import sys


def escape_key(text):
    out = text.replace("\\", "\\\\").replace("=", "\\=").replace(":", "\\:").replace(" ", "\\ ")
    if out and out[0] in "#!":
        out = "\\" + out[0] + out[1:]
    return " " + out[1:] if out.startswith(" ") and out else out


def escape_value(text):
    body = text.replace("\\", "\\\\").replace("\n", "\\n").replace("\r", "")
    return "\\" + body if body.startswith(" ") else body


def main(res_dir, out_path):
    entries = {}
    conflicts = []
    paths = sorted(glob.glob(f"{res_dir}/ui_zh_batch*.tsv")) + [f"{res_dir}/ui_zh_manual.tsv"]
    for path in paths:
        override = path.endswith("_manual.tsv")
        with open(path, encoding="utf-8") as source:
            for number, line in enumerate(source, 1):
                parts = line.rstrip("\n").split("\t")
                if len(parts) != 2:
                    print(f"{path}:{number} 列数异常，跳过", file=sys.stderr)
                    continue
                english, chinese = parts[0], parts[1].strip()
                if not chinese or chinese == "-":
                    continue
                if english in entries and entries[english] != chinese:
                    if not override:
                        conflicts.append((english, entries[english], chinese))
                        continue
                    conflicts = [c for c in conflicts if c[0] != english]
                entries[english] = chinese
    with open(out_path, "w", encoding="utf-8", newline="\n") as out:
        for key in sorted(entries, key=str.lower):
            out.write(f"{escape_key(key)}={escape_value(entries[key])}\n")
    print(f"词典 {len(entries)} 条 -> {out_path}；同词不同译 {len(conflicts)} 处")
    for english, first, second in conflicts:
        print(f"  冲突 {english!r}: {first!r} / {second!r}")


if __name__ == "__main__":
    main(sys.argv[1], sys.argv[2])
