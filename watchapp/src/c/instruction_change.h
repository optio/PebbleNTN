// What counts as a new instruction (REQ-WATCH-009, REQ-WATCH-028).
//
// The phone resends the current step as the distance counts down, so the watch only buzzes for an
// update whose maneuver or road text differs from the last instruction. A REROUTING state is not an
// instruction: it is never new, and it leaves the remembered one alone, so the same step after the
// reroute doesn't buzz again.
//
// The text is remembered as a hash rather than a copy, which keeps the heap use small on aplite.
//
// Pure functions with no Pebble dependencies, so they compile on the host and are unit-tested there
// (watchapp/tests/test_instruction_change.c).

#pragma once

#include <stdbool.h>
#include <stdint.h>

// The last instruction shown, reroutes aside.
typedef struct {
  int maneuver;        // -1 when none
  uint32_t text_hash;
} InstructionMemory;

// What an update changed. Ordered: a maneuver change is new info too.
typedef enum {
  INSTRUCTION_SAME = 0,      // a resend, or rerouting
  INSTRUCTION_NEW_TEXT = 1,  // same maneuver, another road
  INSTRUCTION_NEW_MANEUVER = 2,
} InstructionChange;

void instruction_memory_reset(InstructionMemory *memory);

// Compare an update with the last instruction and remember it. `rerouting` marks a REROUTING state.
InstructionChange instruction_change_update(InstructionMemory *memory, int maneuver,
                                            const char *text, bool rerouting);
