#!/usr/bin/env python3
"""过滤抽取结果：去掉混淆类名、环境变量、HTTP 头等明显非界面文案，并切成若干批次。"""
import math
import re
import sys

OBFUSCATED = re.compile(r"^[A-Za-z]{1,5}$")
HAS_LOWER_THEN_UPPER = re.compile(r"[a-z][A-Z]")
HTTP_HEADER = re.compile(r"^[A-Z][A-Za-z]+-[A-Z][A-Za-z]+$")
VOWEL = re.compile(r"[aeiouAEIOU]")
ALL_CAPS = re.compile(r"^[A-Z0-9 _-]+$")
PROTOCOL_WORDS = {"HTTP", "HTTPS", "HTTP/1", "WebSocket", "gRPC", "AMF", "JSON", "XML", "SSL", "TLS",
                  "Protobuf", "URL", "URI", "DNS", "TCP", "UDP", "IPv", "SSH", "SOCKS", "PAC", "HAR", "PCAP"}


def is_noise(text):
    if "." in text or "_" in text or ":" in text or "/" in text:
        return True
    if OBFUSCATED.match(text) and (len(text) <= 2 or HAS_LOWER_THEN_UPPER.search(text) or not VOWEL.search(text)):
        return True
    if ALL_CAPS.match(text) and len(text) <= 5:
        return True
    if HAS_LOWER_THEN_UPPER.search(text) and " " not in text and len(text) <= 6:
        return True
    if HTTP_HEADER.match(text):
        return True
    if "-" in text and " " not in text:
        return True
    return False


def main(src, out_dir, batches):
    rows = [line.rstrip("\n").split("\t") for line in open(src, encoding="utf-8")]
    kept = [r[0] for r in rows if r and not is_noise(r[0])]
    size = math.ceil(len(kept) / batches)
    for index in range(batches):
        chunk = kept[index * size:(index + 1) * size]
        with open(f"{out_dir}/batch{index + 1}.tsv", "w", encoding="utf-8") as out:
            out.writelines(f"{text}\n" for text in chunk)
    print(f"过滤后 {len(kept)} 条，每批约 {size} 条")


if __name__ == "__main__":
    main(sys.argv[1], sys.argv[2], int(sys.argv[3]))
