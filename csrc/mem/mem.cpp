#include <mem.h>

static uint8_t pmem[MEM_END - MEM_START + 1] = {};
static uint64_t image_size = 0;

static bool in_pmem(word_t addr) {
  return addr >= MEM_START && addr <= MEM_END;
}

static word_t host_read32(word_t addr) {
  return *(uint32_t *)guest_to_host(addr);
}

uint8_t *guest_to_host(word_t paddr) {
  assert(in_pmem(paddr));
  return pmem + paddr - MEM_START;
}

void load_image(const char *img_file) {
  if (img_file == nullptr) {
    fprintf(stderr, "Usage: VCPU IMAGE\n");
    exit(1);
  }

  FILE *fp = fopen(img_file, "rb");
  if (fp == nullptr) {
    perror(img_file);
    exit(1);
  }

  fseek(fp, 0, SEEK_END);
  long size = ftell(fp);
  fseek(fp, 0, SEEK_SET);

  if (size < 0 || (uint64_t)size > sizeof(pmem)) {
    fprintf(stderr, "image too large: %ld bytes\n", size);
    fclose(fp);
    exit(1);
  }

  size_t nread = fread(guest_to_host(MEM_START), 1, size, fp);
  fclose(fp);

  if (nread != (size_t)size) {
    fprintf(stderr, "failed to read image: expected %ld, got %zu\n", size, nread);
    exit(1);
  }
  image_size = nread;
}

extern "C" int unsigned irom_read(word_t addr) {
  if (!in_pmem(addr)) {
    return 0;
  }
  return *(uint32_t *)guest_to_host(addr);
}

extern "C" int unsigned dram_read(word_t addr) {
  if (!in_pmem(addr)) {
    return 0;
  }
  return *(uint32_t *)guest_to_host(addr);
}

extern "C" void dram_write(word_t addr, word_t data, uint8_t mask) {
  word_t base = addr & ~0x3u;
  if (!in_pmem(base) || !in_pmem(base + 3)) {
    return;
  }

  uint8_t *dst = guest_to_host(base);
  for (int i = 0; i < 4; i++) {
    if ((mask >> i) & 1) {
      dst[i] = (data >> (i * 8)) & 0xff;
    }
  }
}

bool verify_matmul8x8(bool *checked) {
  static const word_t expected_a[64] = {
    1, 2, 3, 4, 5, 6, 7, 8,
    2, 3, 4, 5, 6, 7, 8, 9,
    3, 4, 5, 6, 7, 8, 9, 10,
    4, 5, 6, 7, 8, 9, 10, 11,
    5, 6, 7, 8, 9, 10, 11, 12,
    6, 7, 8, 9, 10, 11, 12, 13,
    7, 8, 9, 10, 11, 12, 13, 14,
    8, 9, 10, 11, 12, 13, 14, 15,
  };
  static const word_t expected_b[64] = {
    1, 0, 2, 1, 0, 1, 2, 0,
    0, 1, 1, 0, 2, 1, 0, 2,
    2, 1, 0, 1, 1, 0, 1, 2,
    1, 0, 1, 2, 0, 2, 1, 0,
    0, 2, 1, 0, 1, 1, 2, 1,
    1, 1, 0, 2, 1, 0, 1, 1,
    2, 0, 1, 1, 2, 1, 0, 1,
    0, 2, 2, 0, 1, 1, 1, 0,
  };

  *checked = false;
  word_t image_end = MEM_START + image_size;
  for (word_t addr = MEM_START; addr + 768 <= image_end; addr += 4) {
    bool match = true;
    for (int i = 0; i < 64; i++) {
      if (host_read32(addr + i * 4) != expected_a[i] ||
          host_read32(addr + (64 + i) * 4) != expected_b[i]) {
        match = false;
        break;
      }
    }
    if (!match) {
      continue;
    }

    word_t mat_a = addr;
    word_t mat_b = mat_a + 64 * 4;
    word_t mat_c = mat_b + 64 * 4;
    *checked = true;

    for (int i = 0; i < 8; i++) {
      for (int j = 0; j < 8; j++) {
        word_t expected = 0;
        for (int k = 0; k < 8; k++) {
          expected += host_read32(mat_a + (i * 8 + k) * 4) *
                      host_read32(mat_b + (k * 8 + j) * 4);
        }

        word_t actual = host_read32(mat_c + (i * 8 + j) * 4);
        if (actual != expected) {
          printf("matmul mismatch: c[%d][%d] expected=0x%08x actual=0x%08x\n",
                 i, j, expected, actual);
          return false;
        }
      }
    }
    return true;
  }

  for (word_t addr = MEM_START; addr + 768 <= image_end; addr += 4) {
    bool match = true;
    for (int row = 0; row < 8 && match; row++) {
      for (int col = 0; col < 8; col++) {
        int tile_index = ((row / 4) * 2 + (col / 4)) * 16 +
                         (row % 4) * 4 + (col % 4);
        if (host_read32(addr + tile_index * 4) != expected_a[row * 8 + col] ||
            host_read32(addr + (64 + tile_index) * 4) != expected_b[row * 8 + col]) {
          match = false;
          break;
        }
      }
    }
    if (!match) {
      continue;
    }

    word_t mat_a = addr;
    word_t mat_b = mat_a + 64 * 4;
    word_t mat_c = mat_b + 64 * 4;
    *checked = true;

    for (int row = 0; row < 8; row++) {
      for (int col = 0; col < 8; col++) {
        word_t expected = 0;
        for (int k = 0; k < 8; k++) {
          int a_index = ((row / 4) * 2 + (k / 4)) * 16 +
                        (row % 4) * 4 + (k % 4);
          int b_index = ((k / 4) * 2 + (col / 4)) * 16 +
                        (k % 4) * 4 + (col % 4);
          expected += host_read32(mat_a + a_index * 4) *
                      host_read32(mat_b + b_index * 4);
        }

        int c_index = ((row / 4) * 2 + (col / 4)) * 16 +
                      (row % 4) * 4 + (col % 4);
        word_t actual = host_read32(mat_c + c_index * 4);
        if (actual != expected) {
          printf("tensor matmul mismatch: c[%d][%d] expected=0x%08x actual=0x%08x\n",
                 row, col, expected, actual);
          return false;
        }
      }
    }
    return true;
  }

  return true;
}

static const word_t expected_mat_a[64] = {
  1, 2, 3, 4, 5, 6, 7, 8,
  2, 3, 4, 5, 6, 7, 8, 9,
  3, 4, 5, 6, 7, 8, 9, 10,
  4, 5, 6, 7, 8, 9, 10, 11,
  5, 6, 7, 8, 9, 10, 11, 12,
  6, 7, 8, 9, 10, 11, 12, 13,
  7, 8, 9, 10, 11, 12, 13, 14,
  8, 9, 10, 11, 12, 13, 14, 15,
};

static const word_t expected_mat_b[64] = {
  1, 0, 2, 1, 0, 1, 2, 0,
  0, 1, 1, 0, 2, 1, 0, 2,
  2, 1, 0, 1, 1, 0, 1, 2,
  1, 0, 1, 2, 0, 2, 1, 0,
  0, 2, 1, 0, 1, 1, 2, 1,
  1, 1, 0, 2, 1, 0, 1, 1,
  2, 0, 1, 1, 2, 1, 0, 1,
  0, 2, 2, 0, 1, 1, 1, 0,
};

static int tensor_index(int row, int col) {
  return ((row / 4) * 2 + (col / 4)) * 16 + (row % 4) * 4 + (col % 4);
}

static bool find_matmul_layout(word_t *base, bool *tensor_layout) {
  word_t image_end = MEM_START + image_size;
  for (word_t addr = MEM_START; addr + 768 <= image_end; addr += 4) {
    bool match = true;
    for (int i = 0; i < 64; i++) {
      if (host_read32(addr + i * 4) != expected_mat_a[i] ||
          host_read32(addr + (64 + i) * 4) != expected_mat_b[i]) {
        match = false;
        break;
      }
    }
    if (match) {
      *base = addr;
      *tensor_layout = false;
      return true;
    }
  }

  for (word_t addr = MEM_START; addr + 768 <= image_end; addr += 4) {
    bool match = true;
    for (int row = 0; row < 8 && match; row++) {
      for (int col = 0; col < 8; col++) {
        int idx = tensor_index(row, col);
        if (host_read32(addr + idx * 4) != expected_mat_a[row * 8 + col] ||
            host_read32(addr + (64 + idx) * 4) != expected_mat_b[row * 8 + col]) {
          match = false;
          break;
        }
      }
    }
    if (match) {
      *base = addr;
      *tensor_layout = true;
      return true;
    }
  }

  return false;
}

static word_t read_matrix_word(word_t matrix_base, int row, int col, bool tensor_layout) {
  int idx = tensor_layout ? tensor_index(row, col) : row * 8 + col;
  return host_read32(matrix_base + idx * 4);
}

static word_t expected_c_word(int row, int col) {
  word_t sum = 0;
  for (int k = 0; k < 8; k++) {
    word_t a = expected_mat_a[row * 8 + k];
    word_t b = expected_mat_b[k * 8 + col];
    sum += a * b;
  }
  return sum;
}

static void print_matrix(const char *name, word_t matrix_base, bool tensor_layout) {
  printf("%s:\n", name);
  for (int row = 0; row < 8; row++) {
    printf("  ");
    for (int col = 0; col < 8; col++) {
      printf("%8u", read_matrix_word(matrix_base, row, col, tensor_layout));
    }
    printf("\n");
  }
}

static void print_expected_c(void) {
  printf("Expected C:\n");
  for (int row = 0; row < 8; row++) {
    printf("  ");
    for (int col = 0; col < 8; col++) {
      printf("%8u", expected_c_word(row, col));
    }
    printf("\n");
  }
}

void dump_matmul8x8_buffers(void) {
  word_t mat_a = 0;
  bool tensor_layout = false;
  if (!find_matmul_layout(&mat_a, &tensor_layout)) {
    printf("matmul_dump=SKIP (matrix buffers not found)\n");
    return;
  }

  word_t mat_b = mat_a + 64 * 4;
  word_t mat_c = mat_b + 64 * 4;
  printf("matmul_layout=%s base=0x%08x\n", tensor_layout ? "tensor-tiled" : "row-major", mat_a);
  print_matrix("Matrix A", mat_a, tensor_layout);
  print_matrix("Matrix B", mat_b, tensor_layout);
  print_matrix("Result C", mat_c, tensor_layout);
  print_expected_c();
}

void dump_rvv_smoke_buffers(void) {
  static const word_t vec_a[8] = {1, 2, 3, 4, 5, 6, 7, 8};
  static const word_t vec_b[8] = {8, 7, 6, 5, 4, 3, 2, 1};
  word_t image_end = MEM_START + image_size;
  for (word_t addr = MEM_START; addr + 6 * 8 * 4 <= image_end; addr += 4) {
    bool match = true;
    for (int i = 0; i < 8; i++) {
      if (host_read32(addr + i * 4) != vec_a[i] ||
          host_read32(addr + (8 + i) * 4) != vec_b[i]) {
        match = false;
        break;
      }
    }
    if (!match) {
      continue;
    }

    word_t vec_out = addr + 2 * 8 * 4;
    word_t vec_ref = addr + 3 * 8 * 4;
    word_t vec_mul_out = addr + 4 * 8 * 4;
    word_t vec_mul_ref = addr + 5 * 8 * 4;

    printf("rvv_smoke vec_out:");
    for (int i = 0; i < 8; i++) {
      printf(" %u", host_read32(vec_out + i * 4));
    }
    printf("\nrvv_smoke vec_ref:");
    for (int i = 0; i < 8; i++) {
      printf(" %u", host_read32(vec_ref + i * 4));
    }
    printf("\nrvv_smoke vec_mul_out:");
    for (int i = 0; i < 8; i++) {
      printf(" %u", host_read32(vec_mul_out + i * 4));
    }
    printf("\nrvv_smoke vec_mul_ref:");
    for (int i = 0; i < 8; i++) {
      printf(" %u", host_read32(vec_mul_ref + i * 4));
    }
    printf("\n");
    return;
  }
}
