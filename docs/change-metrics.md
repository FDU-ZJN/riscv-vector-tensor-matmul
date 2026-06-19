# RVV-CPU Change Metrics

This file records major architecture changes, the rough scope of each change, and the resulting verification/performance metrics.

## How To Update

For each major change, append one new section with:

- Date
- Change summary
- Main touched modules
- Functional regression result
- Key performance numbers
- Notes / open risk

Recommended command set:

```bash
make verilog
make sim
MAX_CYCLES=1000 build/sim/VCPU build/smoke.bin
MAX_CYCLES=2000 build/sim/VCPU build/rvv_smoke.bin
MAX_CYCLES=4000 build/sim/VCPU build/matmul8x8_rvv.bin
```

## 2026-06-17 - Vector Frontend Timing Fix

### Change Summary

- Fixed the vector frontend timing bug that skipped `vmacc.vx`
- Removed repeated decode / replay behavior for held vector instructions
- Stopped advancing PC again during vector capture

### Main Touched Modules

- `src/main/scala/CPU.scala`

### Functional Regression

- `matmul8x8_rvv`: PASS
- `mem_check`: PASS

### Key Metrics

| Workload | Cycles | Insts | IPC | Result |
| --- | ---: | ---: | ---: | --- |
| `matmul8x8_rvv` | 1629 | 330 | 0.202578 | PASS |

### Notes

- This fixed correctness first.
- Control logic was still based on mixed hold/pending behavior at this point.

## 2026-06-17 - Decoupled Two-Cycle Fetch/Memory Frontend Stabilization

### Change Summary

- Reworked the frontend around a decoupled fetch queue instead of single-buffer `pending` control
- Kept `IROM` and `DRAM` at two-cycle latency while allowing request-side pipelining
- Added explicit stale-load hazard handling for scalar instructions waiting on MEM-stage loads
- Fixed vector instruction loss under queued fetch responses
- Constrained branch prediction to `jal` only after removing decode-stage conditional-branch speculation from the critical path

### Main Touched Modules

- `src/main/scala/CPU.scala`
- `src/main/scala/Modules/PC_REG.scala`
- `src/main/scala/Modules/ID.scala`
- `src/main/scala/Modules/MEM.scala`
- `src/main/scala/Modules/VectorEngine.scala`
- `src/main/scala/Modules/BranchPredictor.scala`
- `csrc/main.cpp`

### Functional Regression

- `smoke`: PASS
- `rvv_smoke`: PASS
- `matmul8x8_rvv`: PASS
- `mem_check`: PASS

### Key Metrics

| Workload | Cycles | Insts | IPC | Result |
| --- | ---: | ---: | ---: | --- |
| `smoke` | 25 | 7 | 0.280000 | PASS |
| `rvv_smoke` | 353 | 98 | 0.277620 | PASS |
| `matmul8x8_rvv` | 1494 | 330 | 0.220884 | PASS |

### Notes

- Correctness is restored for the decoupled two-cycle memory frontend.
- Conditional branch prediction is temporarily disabled; only `jal` remains predicted.
- If conditional branch prediction is reintroduced, it should move to true fetch-side speculation rather than decode-side redirect.

## 2026-06-17 - Handshake Refactor For Scalar Pipeline And Vector Issue

### Change Summary

- Replaced vector `pending/issued/resume` control with handshake-based issue flow
- Added explicit fetch buffer control
- Converted scalar pipeline advance to `valid + ready`
- Changed `VectorEngine` command input from pulse-style `start` to `cmd_valid/cmd_ready`

### Main Touched Modules

- `src/main/scala/CPU.scala`
- `src/main/scala/Modules/VectorEngine.scala`
- `src/main/scala/Modules/PC_REG.scala`

### Functional Regression

- `smoke`: PASS
- `rvv_smoke`: PASS
- `matmul8x8_rvv`: PASS

### Key Metrics

| Workload | Cycles | Insts | IPC | Result |
| --- | ---: | ---: | ---: | --- |
| `smoke` | 17 | 7 | 0.411765 | PASS |
| `rvv_smoke` | 206 | 100 | 0.485437 | PASS |
| `matmul8x8_rvv` | 1050 | 330 | 0.314286 | PASS |

### Notes

- This was the first version that removed the old vector-special pending state.

## 2026-06-17 - Unified Pipeline Register And Decoupled Stage Interfaces

### Change Summary

- Added a reusable `PipelineRegister`
- Unified `ID/EX/MEM/WB` stage connections around handshake interfaces
- Removed old in-payload stage `valid` dependence
- Renamed ports to cleaner stage-oriented names such as `upstream/downstream`

### Main Touched Modules

- `src/main/scala/Modules/PipelineRegister.scala`
- `src/main/scala/Modules/ID.scala`
- `src/main/scala/Modules/EX.scala`
- `src/main/scala/Modules/MEM.scala`
- `src/main/scala/Modules/WB.scala`
- `src/main/scala/Modules/Bundle.scala`
- `src/main/scala/CPU.scala`
- `src/main/scala/Modules/Core.scala`

### Functional Regression

- `smoke`: PASS
- `rvv_smoke`: PASS
- `matmul8x8_rvv`: PASS

### Key Metrics

| Workload | Cycles | Insts | IPC | Result |
| --- | ---: | ---: | ---: | --- |
| `smoke` | 17 | 7 | 0.411765 | PASS |
| `rvv_smoke` | 206 | 100 | 0.485437 | PASS |
| `matmul8x8_rvv` | 1050 | 330 | 0.314286 | PASS |

### Notes

- During this refactor, stale payload bits caused a false load-use hazard until all old payload-valid assumptions were removed.

## 2026-06-17 - Issue Arbiter Extraction

### Change Summary

- Moved scalar/vector split out of `CPU.scala`
- Added a dedicated `IssueArbiter` for `ID` outputs
- Simplified top-level issue control

### Main Touched Modules

- `src/main/scala/Modules/IssueArbiter.scala`
- `src/main/scala/CPU.scala`

### Functional Regression

- `smoke`: PASS
- `rvv_smoke`: PASS
- `matmul8x8_rvv`: PASS

### Key Metrics

| Workload | Cycles | Insts | IPC | Result |
| --- | ---: | ---: | ---: | --- |
| `rvv_smoke` | 206 | 100 | 0.485437 | PASS |
| `matmul8x8_rvv` | 1059 | 332 | 0.313503 | PASS |

### Notes

- Functionally stable.
- Small metric shift versus the previous refactor baseline.

## 2026-06-17 - Dedicated Vector Issue Queue

### Change Summary

- Added a real vector issue queue between `IssueArbiter` and `VectorEngine`
- Decoupled vector backend acceptance from direct frontend timing
- Preserved branch flush behavior through the queue

### Main Touched Modules

- `src/main/scala/CPU.scala`
- `src/main/scala/Modules/PipelineRegister.scala`

### Functional Regression

- `smoke`: PASS
- `rvv_smoke`: PASS
- `matmul8x8_rvv`: PASS

### Key Metrics

| Workload | Cycles | Insts | IPC | Result |
| --- | ---: | ---: | ---: | --- |
| `smoke` | 17 | 7 | 0.411765 | PASS |
| `rvv_smoke` | 206 | 100 | 0.485437 | PASS |
| `matmul8x8_rvv` | 1059 | 332 | 0.313503 | PASS |

### Notes

- The current vector path is still conservatively gated by scalar pipeline drain (`vecPipeClear`).
- Next expected architecture change: replace drain gating with vector dependency tracking and explicit memory arbitration.

## 2026-06-17 - Vector Scoreboard And Dependency-Based Vector Issue

### Change Summary

- Added a dedicated `VectorScoreboard`
- Removed `vecPipeClear` drain gating from vector issue
- Switched vector issue admission to dependency-based checks
- Added scalar stall-on-vector-write hazard handling
- Added queue cancel handling so branch flush does not leak scoreboard busy state

### Main Touched Modules

- `src/main/scala/Modules/VectorScoreboard.scala`
- `src/main/scala/CPU.scala`
- `src/main/scala/Modules/ID.scala`
- `src/main/scala/Modules/Core.scala`

### Functional Regression

- `smoke`: PASS
- `rvv_smoke`: PASS
- `matmul8x8_rvv`: PASS
- `mem_check`: PASS

### Key Metrics

| Workload | Cycles | Insts | IPC | Result |
| --- | ---: | ---: | ---: | --- |
| `smoke` | 17 | 7 | 0.411765 | PASS |
| `rvv_smoke` | 198 | 97 | 0.489899 | PASS |
| `matmul8x8_rvv` | 879 | 329 | 0.374289 | PASS |

### Notes

- Vector issue no longer waits for scalar pipeline drain.
- Current dependency tracking covers vector writes to scalar registers and vector destination registers.
- Vector execution is still single-engine, in-order execution behind the issue queue.

## 2026-06-17 - Static Loop-Oriented Branch Predictor

### Change Summary

- Added a tiny static branch predictor module
- Predicts `backward branch -> taken`, `forward branch -> not taken`
- Predicts `jal` as taken
- Changed EX redirect semantics to redirect only on misprediction

### Main Touched Modules

- `src/main/scala/Modules/BranchPredictor.scala`
- `src/main/scala/CPU.scala`
- `src/main/scala/Modules/ID.scala`
- `src/main/scala/Modules/EX.scala`
- `src/main/scala/Modules/PC_REG.scala`
- `src/main/scala/Modules/Bundle.scala`
- `src/main/scala/Modules/Core.scala`

### Functional Regression

- `smoke`: PASS
- `rvv_smoke`: PASS
- `matmul8x8_rvv`: PASS
- `mem_check`: PASS

### Key Metrics

| Workload | Cycles | Insts | IPC | Result |
| --- | ---: | ---: | ---: | --- |
| `smoke` | 17 | 7 | 0.411765 | PASS |
| `rvv_smoke` | 174 | 97 | 0.557471 | PASS |
| `matmul8x8_rvv` | 771 | 329 | 0.426719 | PASS |

### Notes

- This predictor is intentionally biased toward loop-heavy code such as `matmul8x8_rvv`.
- It is static, not history-based, so hardware cost stays very low.
- This branch-predictor version was later constrained because decode-stage taken prediction does not compose cleanly with a decoupled fetch queue.

## 2026-06-17 - PC Request Decoupled Interface

### Change Summary

- Replaced the old `PC_REG.io.mem_valid` / `SlaveValid` style interface with a request-side `Decoupled` port
- PC now advances only when `req.fire`
- Fetch-side capacity is exposed as `pcReg.io.req.ready`
- `IROM.en` is driven only by accepted fetch requests
- Synchronized the legacy `Core.scala` connection with the new PC request interface

### Main Touched Modules

- `src/main/scala/Modules/PC_REG.scala`
- `src/main/scala/CPU.scala`
- `src/main/scala/Modules/Core.scala`

### Functional Regression

- `smoke`: PASS
- `rvv_smoke`: PASS
- `matmul8x8_rvv`: PASS
- `mem_check`: PASS

### Key Metrics

| Workload | Cycles | Insts | IPC | Result |
| --- | ---: | ---: | ---: | --- |
| `smoke` | 25 | 7 | 0.280000 | PASS |
| `rvv_smoke` | 353 | 98 | 0.277620 | PASS |
| `matmul8x8_rvv` | 1494 | 330 | 0.220884 | PASS |

### Notes

- This is a control-interface cleanup; performance is unchanged from the previous two-cycle frontend baseline.
- This change alone did not yet make a small fetch queue viable; the follow-up section below records the credit/flush tightening that made `FETCH_QUEUE_DEPTH=8` stable.

## 2026-06-17 - Parameterized Fetch Window And Tightened Credit/Flush

### Change Summary

- Parameterized the fetch queue depth as `FETCH_QUEUE_DEPTH`
- Parameterized the instruction response pipeline tracking as `FETCH_PIPE_STAGES`
- Replaced hand-written `fetchReqValidS0/S1/S2` bookkeeping with vectorized request-pipe tracking
- Tightened redirect handling so branch redirect or predicted redirect immediately clears queued fetch state and releases stale in-flight credit
- Kept `PC_REG` purely request-driven; all fetch throttling remains in `CPU.scala` through `pcReg.io.req.ready`

### Main Touched Modules

- `src/main/scala/Config/Config.scala`
- `src/main/scala/CPU.scala`

### Functional Regression

- `smoke`: PASS
- `rvv_smoke`: PASS
- `matmul8x8_rvv`: PASS
- `mem_check`: PASS

### Key Metrics

| Workload | Cycles | Insts | IPC | Result |
| --- | ---: | ---: | ---: | --- |
| `smoke` | 25 | 7 | 0.280000 | PASS |
| `rvv_smoke` | 353 | 98 | 0.277620 | PASS |
| `matmul8x8_rvv` | 1494 | 330 | 0.220884 | PASS |

### Notes

- `FETCH_QUEUE_DEPTH` is now set to `8` in the checked-in baseline.
- The critical fix was not in `PC_REG`; it was making fetch-side credit explicitly count only live in-flight requests and dropping stale credit immediately on redirect.

## 2026-06-17 - IROM/DRAM Reduced To One-Cycle Latency

### Change Summary

- Reduced `IROM` response latency from the existing multi-register pipeline to a single registered stage
- Reduced all 8 `DRAM` bank paths to a single registered stage for both read visibility and write commit timing
- Updated fetch-side bookkeeping so `FETCH_PIPE_STAGES = 1` remains valid and the request pipe logic still works for arbitrary configured depths

### Main Touched Modules

- `src/main/resources/IROM.v`
- `src/main/resources/DRAM.v`
- `src/main/scala/Config/Config.scala`
- `src/main/scala/CPU.scala`

### Functional Regression

- `smoke`: PASS
- `rvv_smoke`: PASS
- `matmul8x8_rvv`: PASS
- `mem_check`: PASS

### Key Metrics

| Workload | Cycles | Insts | IPC | Result |
| --- | ---: | ---: | ---: | --- |
| `smoke` | 25 | 7 | 0.280000 | PASS |
| `rvv_smoke` | 353 | 98 | 0.277620 | PASS |
| `matmul8x8_rvv` | 1494 | 330 | 0.220884 | PASS |

### Notes

- Functional timing now reflects one-cycle `IROM` and one-cycle banked `DRAM`.
- These three regressions show no cycle-count improvement yet, which indicates the current visible bottleneck is elsewhere in the frontend / issue / memory-request flow rather than the raw black-box latency alone.

## 2026-06-17 - VectorEngine Ready/Valid Memory Path

### Change Summary

- Reworked `VectorEngine` away from the old explicit memory-operation state sequencing
- Vector memory request now uses direct ready/valid issue semantics instead of `active/issued` stepping
- Added separate request-side and response-side memory views so response completion no longer depends on request combinational state
- A completed vector load/store now releases `cmd_ready` immediately on the completion cycle, so the next vector command can issue without an extra backend bubble

### Main Touched Modules

- `src/main/scala/Modules/VectorEngine.scala`
- `src/main/scala/CPU.scala`

### Functional Regression

- `smoke`: PASS
- `rvv_smoke`: PASS
- `matmul8x8_rvv`: PASS
- `mem_check`: PASS

### Key Metrics

| Workload | Cycles | Insts | IPC | Result |
| --- | ---: | ---: | ---: | --- |
| `smoke` | 19 | 7 | 0.368421 | PASS |
| `rvv_smoke` | 251 | 98 | 0.390438 | PASS |
| `matmul8x8_rvv` | 1062 | 330 | 0.310734 | PASS |

### Notes

- The main gain comes from removing the extra bubble between vector memory completion and the next vector issue.
- This keeps arithmetic commands on a simple registered active-command model, but the vector memory path itself is now handshake-driven rather than FSM-stepped.

## 2026-06-17 - Branch Prediction Moved To Fetch

### Change Summary

- Moved branch prediction from decode-side inspection to fetch-response time
- Fetch now predicts `jal` and backward conditional branches immediately when the instruction returns from `IROM`
- Prediction results are stored alongside fetched instructions in the fetch queue and passed into ID/EX as the authoritative `pred_taken`
- Fetch-side redirect now preserves older queued instructions and only kills younger in-flight fetch requests

### Main Touched Modules

- `src/main/scala/Modules/BranchPredictor.scala`
- `src/main/scala/CPU.scala`

### Functional Regression

- `smoke`: PASS
- `rvv_smoke`: PASS
- `matmul8x8_rvv`: PASS
- `mem_check`: PASS

### Key Metrics

| Workload | Cycles | Insts | IPC | Result |
| --- | ---: | ---: | ---: | --- |
| `smoke` | 19 | 7 | 0.368421 | PASS |
| `rvv_smoke` | 238 | 97 | 0.407563 | PASS |
| `matmul8x8_rvv` | 958 | 329 | 0.343424 | PASS |

### Notes

- This fetch-stage predictor composes cleanly with the decoupled fetch queue because prediction now happens before younger wrong-path instructions can accumulate deeply.
- The main visible gain is on loop-heavy code with frequent taken `bnez`, especially `matmul8x8_rvv`.

## 2026-06-17 - FPGA Target Config And Minimal Vector ISA

### Change Summary

- Added compile-time `sim/fpga` target mode selection in `Config`
- `CPU.main` now accepts `--target=sim|fpga` and also honors `RVV_TARGET_MODE`
- Wrapped `IROM` and `DRAM` behind mode-selected modules:
  - `sim` uses the existing DPI-oriented resources
  - `fpga` uses Xilinx XPM-backed initialized memories
- Added a 2-cycle `IMAC` module abstraction:
  - `sim` mode uses a small pipelined RTL implementation
  - `fpga` mode emits an `IMACFpga` black-box resource boundary
- Reduced the vector ISA and backend implementation to the minimal subset used by `matmul8x8_rvv`:
  - kept `vsetvli`, `vle32.v`, `vse32.v`, `vmacc.vx`
  - removed decode / scoreboard / execution support for unused vector arithmetic instructions

### Main Touched Modules

- `src/main/scala/Config/Config.scala`
- `src/main/scala/CPU.scala`
- `src/main/scala/Modules/IROM.scala`
- `src/main/scala/Modules/DRAM.scala`
- `src/main/scala/Modules/IMAC.scala`
- `src/main/scala/Modules/ID.scala`
- `src/main/scala/Modules/VectorEngine.scala`
- `src/main/scala/Modules/VectorScoreboard.scala`
- `src/main/scala/Hardcode/HARDCODE.scala`
- `src/main/resources/IROMFpga.sv`
- `src/main/resources/DRAMFpga.sv`
- `src/main/resources/IMACFpga.v`

### Functional Regression

- `smoke`: PASS
- `matmul8x8_rvv`: PASS
- `mem_check`: PASS
- `fpga verilog emit`: PASS

### Key Metrics

| Workload | Cycles | Insts | IPC | Result |
| --- | ---: | ---: | ---: | --- |
| `smoke` | 19 | 7 | 0.368421 | PASS |
| `matmul8x8_rvv` | 796 | 329 | 0.413317 | PASS |

### Notes

- `rvv_smoke` is no longer a valid regression after pruning unused vector instructions; the supported vector subset is now intentionally matmul-oriented.
- FPGA-mode generation was verified by emitting `build/FPGA`, which contains `IROMFpga.sv`, `DRAMFpga.sv`, and `IMACFpga.v`.
- Vivado synthesis / IP packaging was not run in this environment.

## 2026-06-18 - TensorEngine Switched To 16 IMAC Lanes

### Change Summary

- Reworked `TensorEngine` so `tmma` now uses 16 instantiated `IMAC` units, one per `4x4` output element
- Removed the previous hand-written systolic-style `a*b+c` update path from `TensorEngine`
- Kept the existing `tload/tstore` memory request / response pending structure intact
- Changed tensor accumulation storage to 32-bit values driven directly by IMAC outputs
- Sequenced `tmma` as four `k` phases with IMAC result-valid tracking, matching the current pipelined IMAC latency

### Main Touched Modules

- `src/main/scala/Modules/TensorEngine.scala`

### Functional Regression

- `matmul8x8_tensor`: PASS
- `matmul8x8_rvv`: PASS
- `mem_check`: PASS

### Key Metrics

| Workload | Cycles | Insts | IPC | Result |
| --- | ---: | ---: | ---: | --- |
| `matmul8x8_tensor` | 313 | 122 | 0.389776 | PASS |
| `matmul8x8_rvv` | 876 | 329 | 0.375571 | PASS |

### Notes

- This change intentionally aligns the tensor backend MAC implementation with the vector backend's `IMAC`-based execution model.
- The tensor memory path and pending-based control structure were preserved; only the `tmma` compute core was replaced.

## 2026-06-19 - Tensor TMMA Switched To Tagged Quadrant Context Pipeline

### Change Summary

- Reworked `TensorEngine` `tmma` into a tagged 4-quadrant context pipeline with internal accum scratch
- `tmma` now launches one `(quadrant, k)` step per cycle while active, with partial sums kept in quadrant-local context state instead of feeding back through `matrixC`
- Added a streaming MAC wrapper around `IMAC` so `(a, b, c)` tuples stay aligned under 1-cycle issue
- Tensor retire now updates the targeted quadrant context by tag, then materializes all four quadrants back to `matrixC` only after the full `tmma` drains
- `tload/tstore` memory beats are now issued as a streaming sequence driven directly by `memReqReady`, with load responses tracked by beat tag instead of request/response ping-pong

### Main Touched Modules

- `src/main/scala/Modules/TensorEngine.scala`

### Functional Regression

- `matmul8x8_tensor`: PASS
- `matmul8x8_rvv`: PASS
- `mem_check`: PASS

### Key Metrics

| Workload | Cycles | Insts | IPC | Result |
| --- | ---: | ---: | ---: | --- |
| `matmul8x8_tensor` | 116 | 7 | 0.060345 | PASS |
| `matmul8x8_rvv` | 876 | 329 | 0.375571 | PASS |

### Notes

- With one shared `4x4` MAC array, `8x8` matmul still requires `32` MAC issue steps in total; the gain comes from removing retire-to-reissue bubbles and keeping partial sums on-chip.
- The streaming wrapper is required because the base `IMAC` implementation does not align `c` with per-cycle streamed `a/b` tuples by itself.
- This stage only covers the tensor compute pipeline change; tensor memory streaming is tracked in the next entry.

## 2026-06-19 - Tensor Load Beat-Tag Pipeline Fixed

### Change Summary

- Reworked `TensorEngine` `tload` response tracking into a true beat-tag pipeline
- Each load beat now carries its beat index through response alignment instead of using a single shared response slot
- Kept the `tmma` quadrant context pipeline from the previous stage intact

### Main Touched Modules

- `src/main/scala/Modules/TensorEngine.scala`

### Functional Regression

- `matmul8x8_tensor`: PASS
- `matmul8x8_rvv`: PASS
- `mem_check`: PASS

### Key Metrics

| Workload | Cycles | Insts | IPC | Result |
| --- | ---: | ---: | ---: | --- |
| `matmul8x8_tensor` | 94 | 7 | 0.074468 | PASS |
| `matmul8x8_rvv` | 876 | 329 | 0.375571 | PASS |

### Notes

- This record is only for the tensor load response fix and the resulting cycle drop to `94`.
- The earlier `116` cycle measurement remains the correct record for the preceding `tmma` pipeline-only change.
