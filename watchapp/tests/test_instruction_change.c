// Host-compiled unit tests for the new-instruction decision (REQ-WATCH-009, REQ-WATCH-028).
// Run with scripts/test-watchapp-unit.sh — no Pebble SDK or emulator needed.

#include "../src/c/instruction_change.h"

#include <stdio.h>

enum { LEFT = 3, RIGHT = 6, REROUTING = 13 };

static int failures;
static InstructionMemory memory;

static void check(const char *what, int maneuver, const char *text, InstructionChange want) {
  const InstructionChange got = instruction_change_update(&memory, maneuver, text, maneuver == REROUTING);
  if (got != want) {
    printf("  FAIL  %s: expected %d, got %d\n", what, want, got);
    failures++;
  } else {
    printf("  ok    %s\n", what);
  }
}

int main(void) {
  printf("instructions\n");
  instruction_memory_reset(&memory);
  check("the first instruction is new", RIGHT, "Example Street", INSTRUCTION_NEW_MANEUVER);
  check("a resend is not", RIGHT, "Example Street", INSTRUCTION_SAME);
  check("another road, same maneuver", RIGHT, "Sample Avenue", INSTRUCTION_NEW_TEXT);
  check("another maneuver, same road", LEFT, "Sample Avenue", INSTRUCTION_NEW_MANEUVER);

  printf("rerouting\n");
  check("rerouting is never new", REROUTING, "Rerouting...", INSTRUCTION_SAME);
  check("nor is a second rerouting card", REROUTING, "Rerouting", INSTRUCTION_SAME);
  check("the same instruction after it is not new", LEFT, "Sample Avenue", INSTRUCTION_SAME);
  check("rerouting again", REROUTING, "Rerouting...", INSTRUCTION_SAME);
  check("a different maneuver after it is new", RIGHT, "Sample Avenue", INSTRUCTION_NEW_MANEUVER);
  check("rerouting again", REROUTING, "Rerouting...", INSTRUCTION_SAME);
  check("a different road after it is new", RIGHT, "Example Street", INSTRUCTION_NEW_TEXT);

  printf("reset\n");
  instruction_memory_reset(&memory);
  check("rerouting first", REROUTING, "Rerouting...", INSTRUCTION_SAME);
  check("the first instruction of a route that starts rerouting is new", RIGHT, "Example Street", INSTRUCTION_NEW_MANEUVER);

  if (failures != 0) {
    printf("\n%d assertion(s) FAILED\n", failures);
    return 1;
  }
  printf("\nAll instruction_change assertions passed.\n");
  return 0;
}
