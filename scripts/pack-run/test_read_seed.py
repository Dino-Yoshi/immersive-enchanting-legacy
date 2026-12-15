import gzip
import os
import stat
import struct
import tempfile
import unittest

from read_seed import read_seed, write_seed

FAKE_SEED = 1234567890123


def string(text):
    raw = text.encode("utf-8")
    return struct.pack(">H", len(raw)) + raw


def level_dat(seed=FAKE_SEED, data_name="Data"):
    """A gzipped level.dat shaped like a save's, with the seed under Data and a list and an array
    before it, so the reader has to step over both."""
    body = (
        b"\x09" + string("Spawn") + b"\x03" + struct.pack(">i", 2) + struct.pack(">ii", 1, 2)
        + b"\x0b" + string("Heights") + struct.pack(">i", 2) + struct.pack(">ii", 5, 6)
        + b"\x0a" + string(data_name)
        + b"\x04" + string("RandomSeed") + struct.pack(">q", seed)
        + b"\x00"
        + b"\x00"
    )
    return gzip.compress(b"\x0a" + string("") + body)


class ReadSeedTest(unittest.TestCase):
    def setUp(self):
        self.dir = tempfile.TemporaryDirectory()
        self.addCleanup(self.dir.cleanup)
        self.path = os.path.join(self.dir.name, "level.dat")

    def writeLevel(self, content):
        with open(self.path, "wb") as f:
            f.write(content)

    def test_readsTheSeedUnderData(self):
        self.writeLevel(level_dat())
        self.assertEqual(read_seed(self.path), FAKE_SEED)

    def test_levelWithoutDataIsRejected(self):
        self.writeLevel(level_dat(data_name="Other"))
        with self.assertRaises(SystemExit):
            read_seed(self.path)

    def test_seedFileHoldsOnlyTheNumberAndModeIs600(self):
        seed_file = os.path.join(self.dir.name, "seed.txt")
        write_seed(FAKE_SEED, seed_file)
        with open(seed_file, encoding="ascii") as f:
            self.assertEqual(f.read(), "%d\n" % FAKE_SEED)
        self.assertEqual(stat.S_IMODE(os.stat(seed_file).st_mode), 0o600)

    def test_seedFileIsReplacedByALaterWrite(self):
        seed_file = os.path.join(self.dir.name, "seed.txt")
        write_seed(1, seed_file)
        write_seed(2, seed_file)
        with open(seed_file, encoding="ascii") as f:
            self.assertEqual(f.read(), "2\n")


if __name__ == "__main__":
    unittest.main()
