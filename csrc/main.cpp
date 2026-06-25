#include <monitor.h>
#include <mem.h>
#include <verilator-sim.h>

int main(int argc, char *argv[]) {
  init_monitor(argc, argv);
  const char *max_cycles_env = getenv("MAX_CYCLES");
  uint64_t max_cycles = max_cycles_env == nullptr ? (uint64_t)-1 : strtoull(max_cycles_env, nullptr, 0);
  SimResult result = execute(max_cycles);
  bool mem_checked = false;
  bool mem_ok = verify_matmul8x8(&mem_checked);
  result.passed = result.passed && mem_ok;

  double ipc = result.cycles == 0 ? 0.0 : (double)result.insts / (double)result.cycles;
  printf("RESULT: %s\n", result.passed ? "PASS" : "FAIL");
  printf("mem_check=%s\n", mem_checked ? (mem_ok ? "PASS" : "FAIL") : "SKIP");
  printf("halt_pc=0x%08x a0=0x%08x\n", result.halt_pc, result.a0);
  printf("cycles=%lu insts=%lu IPC=%.6f\n", result.cycles, result.insts, ipc);
  dump_matmul8x8_buffers();
  sim_exit();

  return result.passed ? 0 : 1;
}
