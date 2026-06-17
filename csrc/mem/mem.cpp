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

  return true;
}
