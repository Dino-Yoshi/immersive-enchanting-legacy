import os
import tempfile
import unittest

from library_seed import needs_search, parse_tries


class SeedFileReuseTest(unittest.TestCase):
    def setUp(self):
        self.dir = tempfile.TemporaryDirectory()
        self.addCleanup(self.dir.cleanup)
        self.path = os.path.join(self.dir.name, "library-seed.txt")

    def writeSeedFile(self, content, mode=0o600):
        with open(self.path, "w", encoding="ascii") as f:
            f.write(content)
        os.chmod(self.path, mode)

    def test_missingFileNeedsSearch(self):
        self.assertTrue(needs_search(self.path, again=False))

    def test_privateFileWithASeedIsReused(self):
        self.writeSeedFile("-1234567890123\n")
        self.assertFalse(needs_search(self.path, again=False))

    def test_againFlagSearchesEvenWhenFileExists(self):
        self.writeSeedFile("42\n")
        self.assertTrue(needs_search(self.path, again=True))

    def test_fileReadableByOthersNeedsSearch(self):
        self.writeSeedFile("42\n", mode=0o644)
        self.assertTrue(needs_search(self.path, again=False))

    def test_fileWithoutASeedNeedsSearch(self):
        self.writeSeedFile("forty-two\n")
        self.assertTrue(needs_search(self.path, again=False))

    def test_fileWithTrailingTextNeedsSearch(self):
        self.writeSeedFile("42\nextra\n")
        self.assertTrue(needs_search(self.path, again=False))

    def test_directoryNeedsSearch(self):
        os.mkdir(self.path)
        self.assertTrue(needs_search(self.path, again=False))


class TryCapTest(unittest.TestCase):
    def test_wholeNumberInRangeIsKept(self):
        self.assertEqual(parse_tries("40"), 40)

    def test_zeroIsRejected(self):
        with self.assertRaises(SystemExit):
            parse_tries("0")

    def test_capAboveTheLimitIsRejected(self):
        with self.assertRaises(SystemExit):
            parse_tries("1001")

    def test_textIsRejected(self):
        with self.assertRaises(SystemExit):
            parse_tries("many")


if __name__ == "__main__":
    unittest.main()
