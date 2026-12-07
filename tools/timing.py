"""Timing harness: measures admire duration and post-barter standstill precisely."""
import re
import sys
import time

sys.path.insert(0, "tools")
from rcon import Rcon  # noqa: E402

POS = re.compile(r"\[([-0-9.]+)d, ([-0-9.]+)d, ([-0-9.]+)d\]")
COUNT = re.compile(r"count: (\d+), id: \"minecraft:gold_ingot\"")


def main():
    r = Rcon()
    tag = sys.argv[1] if len(sys.argv) > 1 else "timing"
    ingots = sys.argv[2] if len(sys.argv) > 2 else "8"

    for c in (
        "kill @e[type=piglin]",
        "kill @e[type=item]",
        f'summon piglin 0 -59 0 {{Tags:["{tag}"],IsImmuneToZombification:1b}}',
        f'summon item 1 -58 0 {{Item:{{id:"minecraft:gold_ingot",count:{ingots}}},PickupDelay:0s}}',
    ):
        r.cmd(c)

    t0 = time.time()
    held = None
    held_since = None
    released_at = None
    moved_at = None
    prev_pos = None

    while time.time() - t0 < 16:
        hands = r.cmd(f"data get entity @e[tag={tag},limit=1] HandItems")
        m = COUNT.search(hands)
        now = time.time() - t0

        if m and held is None:
            held = int(m.group(1))
            held_since = now
            print(f"{now:5.2f}s  holding {held} ingots")
        elif m is None and held is not None and released_at is None:
            released_at = now
            print(f"{now:5.2f}s  gold consumed  -> admire lasted {now - held_since:4.2f}s")

        pos = POS.search(r.cmd(f"data get entity @e[tag={tag},limit=1] Pos"))
        if pos:
            p = tuple(float(x) for x in pos.groups())
            if prev_pos and prev_pos != p and moved_at is None and released_at is not None:
                moved_at = now
                print(f"{now:5.2f}s  started walking -> stood still {now - released_at:4.2f}s after barter")
            prev_pos = p

        time.sleep(0.1)

    print(f"held={held} released_at={released_at} moved_at={moved_at}")
    r.close()


if __name__ == "__main__":
    main()
