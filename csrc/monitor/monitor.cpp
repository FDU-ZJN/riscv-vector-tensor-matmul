#include <mem.h>
#include <monitor.h>
#include <verilator-sim.h>

void init_monitor(int argc, char *argv[]) {
  const char *img_file = argc > 1 ? argv[1] : nullptr;
  sim_init();
  load_image(img_file);
}
