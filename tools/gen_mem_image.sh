#!/usr/bin/env bash
set -euo pipefail

if [[ $# -lt 2 || $# -gt 4 ]]; then
  echo "Usage: $0 <image.bin> <out_dir> [irom_words] [dram_bank_words]" >&2
  exit 1
fi

IMAGE_BIN="$1"
OUT_DIR="$2"
IROM_WORDS="${3:-64}"
DRAM_BANK_WORDS="${4:-32}"

mkdir -p "$OUT_DIR"

od -An -tx4 -v -w4 "$IMAGE_BIN" | awk \
  -v out_dir="$OUT_DIR" \
  -v irom_words="$IROM_WORDS" \
  -v dram_bank_words="$DRAM_BANK_WORDS" '
  {
    gsub(/^[ \t]+|[ \t]+$/, "", $0)
    if ($0 == "") {
      next
    }
    words[count] = $1
    count++
  }
  END {
    irom_file = out_dir "/irom.mem"
    for (i = 0; i < irom_words; i++) {
      value = (i < count) ? words[i] : "00000000"
      print value > irom_file
    }
    close(irom_file)

    for (bank = 0; bank < 8; bank++) {
      dram_file = out_dir "/dram_bank" bank ".mem"
      for (row = 0; row < dram_bank_words; row++) {
        idx = row * 8 + bank
        value = (idx < count) ? words[idx] : "00000000"
        print value > dram_file
      }
      close(dram_file)
    }
  }
'
