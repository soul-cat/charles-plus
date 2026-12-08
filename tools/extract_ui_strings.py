#!/usr/bin/env python3
"""从 charles.jar 的常量池里抽取疑似界面文案的字符串，输出 TSV 供翻译。"""
import re
import struct
import sys
import zipfile

SIZES = {3: 4, 4: 4, 9: 4, 10: 4, 11: 4, 12: 4, 17: 4, 18: 4, 5: 8, 6: 8,
         7: 2, 8: 2, 16: 2, 19: 2, 20: 2, 15: 3}
UI_LIKE = re.compile(r"^[A-Z][A-Za-z0-9 ,.'&()!?+\-…]+$")
EXCLUDE_WORDS = {"L", "Z", "I", "V", "D", "J", "F", "S", "B", "C", "A"}


def utf8_constants(data):
    count = struct.unpack(">H", data[8:10])[0]
    i = 10
    index = 1
    while index < count:
        tag = data[i]
        i += 1
        if tag == 1:
            length = struct.unpack(">H", data[i:i + 2])[0]
            i += 2
            yield data[i:i + length].decode("utf-8", "replace")
            i += length
        else:
            i += SIZES[tag]
            if tag in (5, 6):
                index += 1
        index += 1


def is_ui_text(text):
    if not 2 <= len(text) <= 70 or not UI_LIKE.match(text):
        return False
    if text.strip() != text or "  " in text:
        return False
    if text in EXCLUDE_WORDS or text.isupper() and len(text) <= 3:
        return False
    if any(ch.isdigit() for ch in text) and not any(ch.isalpha() for ch in text):
        return False
    return True


def main(jar_path, out_path):
    seen = {}
    with zipfile.ZipFile(jar_path) as jar:
        for name in jar.namelist():
            if not name.startswith("com/charlesproxy/") or not name.endswith(".class"):
                continue
            for text in utf8_constants(jar.read(name)):
                if is_ui_text(text):
                    seen.setdefault(text, name)
    with open(out_path, "w", encoding="utf-8") as out:
        for text in sorted(seen, key=str.lower):
            out.write(f"{text}\t{seen[text]}\n")
    print(f"候选 {len(seen)} 条 -> {out_path}")


if __name__ == "__main__":
    main(sys.argv[1], sys.argv[2])
