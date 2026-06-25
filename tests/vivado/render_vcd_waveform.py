#!/usr/bin/env python3
import argparse
import os
import re

import matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt


TARGET_SIGNALS = [
    "reset",
    "io_wreg_o",
    "id_io_vectorIssue_valid",
    "vectorScoreboard_io_issueFire",
    "vectorScoreboard_io_complete",
    "vecEngine_io_done",
    "io_debug_pc_o [31:0]",
    "io_debug_inst_o [31:0]",
]


def parse_vcd_header(path):
    signal_map = {}
    header_lines = []
    with open(path, "r", encoding="utf-8", errors="ignore") as f:
      for line in f:
        header_lines.append(line.rstrip("\n"))
        if line.startswith("$enddefinitions"):
          break
    var_re = re.compile(r"^\$var\s+\S+\s+\d+\s+(\S+)\s+(.+?)\s+\$end$")
    for line in header_lines:
      m = var_re.match(line.strip())
      if not m:
        continue
      code, name = m.group(1), m.group(2)
      if name in TARGET_SIGNALS and name not in signal_map:
        signal_map[name] = code
    return signal_map


def parse_vcd_values(path, signal_map):
    code_to_name = {code: name for name, code in signal_map.items()}
    values = {name: [] for name in signal_map}
    current_time = 0
    in_header = True

    with open(path, "r", encoding="utf-8", errors="ignore") as f:
      for raw in f:
        line = raw.strip()
        if not line:
          continue
        if in_header:
          if line.startswith("$enddefinitions"):
            in_header = False
          continue
        if line.startswith("$"):
          continue
        if line.startswith("#"):
          current_time = int(line[1:])
          continue

        if line[0] in "01xXzZ":
          value = line[0]
          code = line[1:]
        elif line[0] in "bBrR":
          parts = line.split()
          if len(parts) != 2:
            continue
          value = parts[0][1:]
          code = parts[1]
        else:
          continue

        name = code_to_name.get(code)
        if name is None:
          continue
        values[name].append((current_time, value))

    return values


def bit_series(events, final_time):
    times = [0]
    vals = [0]
    cur = 0
    for t, v in events:
      nxt = 0 if v in ("0", "x", "X", "z", "Z") else 1
      if t == times[-1]:
        vals[-1] = cur
      else:
        times.extend([t, t])
        vals.extend([cur, nxt])
      cur = nxt
    times.append(final_time)
    vals.append(cur)
    return times, vals


def bus_series(events, final_time):
    times = [0]
    vals = [0]
    cur = 0
    for t, v in events:
      try:
        nxt = int(v.replace("x", "0").replace("z", "0"), 2)
      except ValueError:
        nxt = cur
      times.append(t)
      vals.append(nxt)
      cur = nxt
    if times[-1] != final_time:
      times.append(final_time)
      vals.append(cur)
    return times, vals


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("vcd")
    parser.add_argument("png")
    args = parser.parse_args()

    os.environ.setdefault("MPLCONFIGDIR", "/tmp/matplotlib")

    signal_map = parse_vcd_header(args.vcd)
    missing = [name for name in TARGET_SIGNALS if name not in signal_map]
    if missing:
      raise SystemExit(f"missing signals: {missing}")

    values = parse_vcd_values(args.vcd, signal_map)
    final_time = 0
    for events in values.values():
      if events:
        final_time = max(final_time, events[-1][0])
    if final_time == 0:
      raise SystemExit("no waveform events found")

    fig, axes = plt.subplots(8, 1, figsize=(14, 10), sharex=True, constrained_layout=True)

    bit_names = TARGET_SIGNALS[:6]
    for ax, name in zip(axes[:6], bit_names):
      t, v = bit_series(values[name], final_time)
      ax.step(t, v, where="post", linewidth=1.5)
      ax.set_ylim(-0.2, 1.2)
      ax.set_yticks([0, 1])
      ax.set_ylabel(name, rotation=0, ha="right", va="center", fontsize=8, labelpad=40)
      ax.grid(True, axis="x", alpha=0.25)

    for ax, name in zip(axes[6:], TARGET_SIGNALS[6:]):
      t, v = bus_series(values[name], final_time)
      ax.step(t, v, where="post", linewidth=1.2)
      ax.set_ylabel(name.replace(" [31:0]", ""), rotation=0, ha="right", va="center", fontsize=8, labelpad=40)
      ax.grid(True, axis="x", alpha=0.25)

    axes[-1].set_xlabel("time (ps)")
    fig.suptitle("Tensor Matmul Waveform Summary", fontsize=14)
    fig.savefig(args.png, dpi=180)


if __name__ == "__main__":
    main()
