#!/usr/bin/env bash
set -euo pipefail

if [[ $# -ne 2 ]]; then
  echo "Usage: $0 <fpga_build_dir> <output_sv>" >&2
  exit 1
fi

BUILD_DIR="$1"
OUT_SV="$2"
FILELIST="$BUILD_DIR/firrtl_black_box_resource_files.f"
TOP_SV="$BUILD_DIR/CPU.v"

if [[ ! -f "$TOP_SV" ]]; then
  echo "missing top verilog: $TOP_SV" >&2
  exit 1
fi

if [[ ! -f "$FILELIST" ]]; then
  echo "missing blackbox file list: $FILELIST" >&2
  exit 1
fi

mkdir -p "$(dirname "$OUT_SV")"

emit_module() {
  local path="$1"
  local name="$2"
  sed "0,/^module ${name}(/s//(* DONT_TOUCH = \\\"yes\\\", KEEP_HIERARCHY = \\\"yes\\\" *)\\
module ${name}(/" "$path"
}

{
  echo "// Auto-generated FPGA bundle for Vivado"
  echo "// Source dir: $BUILD_DIR"
  echo

  while IFS= read -r resource; do
    [[ -z "$resource" ]] && continue
    echo "// BEGIN $(basename "$resource")"
    cat "$resource"
    echo
  echo "// END $(basename "$resource")"
  echo
  done < "$FILELIST"

  echo "// BEGIN $(basename "$TOP_SV")"
  cat "$TOP_SV"
  echo
  echo "// END $(basename "$TOP_SV")"
  echo
  cat <<'EOF'
(* DONT_TOUCH = "yes", KEEP_HIERARCHY = "yes" *)
module RVVCPU_FPGA_TOP (
  input  wire clock_p,
  input  wire clock_n,
  input  wire reset
);
  wire [31:0] unused_debug_pc;
  wire        unused_wreg;
  wire        cpu_clk;

  pll pll_inst(
    .clk_in1_p(clock_p),
    .clk_in1_n(clock_n),
    .clk_out1(cpu_clk),
    .reset(1'b0)
  );

  CPU cpu_u (
    .clock(cpu_clk),
    .reset(reset),
    .io_debug_pc_o(unused_debug_pc),
    .io_wreg_o(unused_wreg)
  );
endmodule
EOF
} > "$OUT_SV"

echo "Bundled FPGA RTL: $OUT_SV"
