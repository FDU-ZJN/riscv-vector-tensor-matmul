#pragma once

#include <common.h>

#define MEM_START 0x80000000u
#define MEM_END   0x8fffffffu

uint8_t *guest_to_host(word_t paddr);
void load_image(const char *img_file);
bool verify_matmul8x8(bool *checked);
void dump_matmul8x8_buffers(void);
void dump_rvv_smoke_buffers(void);
