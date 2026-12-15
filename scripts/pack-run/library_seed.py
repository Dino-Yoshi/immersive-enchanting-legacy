"""Decides whether the library seed search runs, and checks the cap on its tries.

Usage: python3 library_seed.py needs-search <seed-file> <again: 0|1>
       python3 library_seed.py tries <count>

needs-search exits 0 when the search must run and 1 when an earlier seed file can be reused. A
seed file is reused when it is a regular file with mode 600 that holds one integer. Nothing here
prints a seed. The tries command prints the count when it is in range and exits 1 otherwise.
"""

import os
import re
import stat
import sys

MAX_TRIES = 1000
SEED_LINE = re.compile(r"-?[0-9]+\n\Z")


def reusable(path):
    try:
        mode = os.stat(path).st_mode
        if not stat.S_ISREG(mode) or stat.S_IMODE(mode) != 0o600:
            return False
        with open(path, encoding="ascii") as f:
            return SEED_LINE.match(f.read()) is not None
    except (OSError, UnicodeDecodeError):
        return False


def needs_search(path, again):
    return again or not reusable(path)


def parse_tries(text):
    try:
        count = int(text)
    except ValueError:
        raise SystemExit("the try cap must be a whole number, not %r" % text)
    if not 1 <= count <= MAX_TRIES:
        raise SystemExit("the try cap must be from 1 to %d, not %d" % (MAX_TRIES, count))
    return count


def main(argv):
    if len(argv) == 4 and argv[1] == "needs-search" and argv[3] in ("0", "1"):
        return 0 if needs_search(argv[2], argv[3] == "1") else 1
    if len(argv) == 3 and argv[1] == "tries":
        print(parse_tries(argv[2]))
        return 0
    raise SystemExit(__doc__.strip())


if __name__ == "__main__":
    sys.exit(main(sys.argv))
