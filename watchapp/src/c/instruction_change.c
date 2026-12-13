#include "instruction_change.h"

void instruction_memory_reset(InstructionMemory *memory) {
  memory->maneuver = -1;
}

InstructionChange instruction_change_update(InstructionMemory *memory, int maneuver,
                                            const char *text, bool rerouting) {
  if (rerouting) {
    return INSTRUCTION_SAME;
  }
  uint32_t hash = 0;
  while (*text != '\0') {
    hash = hash * 31 + (uint8_t)*text++;
  }
  InstructionChange change = INSTRUCTION_SAME;
  if (maneuver != memory->maneuver) {
    change = INSTRUCTION_NEW_MANEUVER;
  } else if (hash != memory->text_hash) {
    change = INSTRUCTION_NEW_TEXT;
  }
  memory->maneuver = maneuver;
  memory->text_hash = hash;
  return change;
}
