"""Writes the world seed of a save's level.dat to a file, for the pack run to read.

Usage: python3 read_seed.py <level.dat> <seed-file>

The seed file holds the number alone, with mode 600. Nothing is printed, so the seed never reaches
the terminal or a log.
"""

import gzip
import os
import struct
import sys

(
    END,
    BYTE,
    SHORT,
    INT,
    LONG,
    FLOAT,
    DOUBLE,
    BYTE_ARRAY,
    STRING,
    LIST,
    COMPOUND,
    INT_ARRAY,
    LONG_ARRAY,
) = range(13)
FIXED = {
    BYTE: ">b",
    SHORT: ">h",
    INT: ">i",
    LONG: ">q",
    FLOAT: ">f",
    DOUBLE: ">d",
}
ARRAY_ITEM_BYTES = {BYTE_ARRAY: 1, INT_ARRAY: 4, LONG_ARRAY: 8}


class Nbt:
    """Reads one big-endian NBT document. Arrays are skipped, since the seed is not in one."""

    def __init__(self, data):
        self.data = data
        self.pos = 0

    def root(self):
        kind = self.take(">b")
        if kind != COMPOUND:
            raise ValueError("the root tag is not a compound")
        self.string()
        return self.payload(kind)

    def take(self, fmt):
        (value,) = struct.unpack_from(fmt, self.data, self.pos)
        self.pos += struct.calcsize(fmt)
        return value

    def string(self):
        length = self.take(">H")
        text = self.data[self.pos : self.pos + length].decode("utf-8")
        self.pos += length
        return text

    def payload(self, kind):
        if kind in FIXED:
            return self.take(FIXED[kind])
        if kind == STRING:
            return self.string()
        if kind in ARRAY_ITEM_BYTES:
            count = self.take(">i")
            self.pos += count * ARRAY_ITEM_BYTES[kind]
            return None
        if kind == LIST:
            item_kind = self.take(">b")
            return [self.payload(item_kind) for _ in range(self.take(">i"))]
        if kind == COMPOUND:
            values = {}
            while True:
                child = self.take(">b")
                if child == END:
                    return values
                name = self.string()
                values[name] = self.payload(child)
        raise ValueError("unknown tag type %d" % kind)


def read_seed(level_dat):
    with open(level_dat, "rb") as f:
        root = Nbt(gzip.decompress(f.read())).root()
    try:
        return int(root["Data"]["RandomSeed"])
    except (KeyError, TypeError):
        raise SystemExit("no Data.RandomSeed in %s" % level_dat)


def write_seed(seed, path):
    if os.path.exists(path):
        os.remove(path)
    fd = os.open(path, os.O_WRONLY | os.O_CREAT | os.O_EXCL, 0o600)
    with os.fdopen(fd, "w", encoding="ascii") as f:
        f.write("%d\n" % seed)


def main(argv):
    if len(argv) != 3:
        raise SystemExit(__doc__.strip())
    write_seed(read_seed(argv[1]), argv[2])


if __name__ == "__main__":
    main(sys.argv)
