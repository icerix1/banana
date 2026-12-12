import hashlib
import json
from pathlib import Path
import sys
from tempfile import TemporaryDirectory
import unittest
from unittest.mock import patch

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / 'tools'))
import full_experimental as full


class FullProfiles(unittest.TestCase):
    def setUp(self):
        folder = TemporaryDirectory()
        self.addCleanup(folder.cleanup)
        self.root = Path(folder.name)
        cat = self.root / full.CAT.name
        cat.write_bytes(full.CAT.read_bytes())
        swap = patch.object(full, 'CAT', cat)
        swap.start()
        self.addCleanup(swap.stop)

    def test_compact(self):
        full.enable()
        self.assertEqual(tuple(row[0] for row in full.catalog()), full.COMPACT)
        self.assertEqual(full.target(), 2_500_000_000)
        with self.assertRaises(RuntimeError):
            full.enable(True)

    def test_extended(self):
        original = full.catalog()
        full.enable(True)
        rows = full.catalog()
        self.assertEqual(rows[:4], original)
        self.assertEqual(len(rows), 8)
        self.assertEqual(full.target(), 5_000_000_000)
        self.assertLess(sum(int(r[5]) for r in rows) + 70_000_000, full.target())

    def test_reject_catalog_drift(self):
        text = full.CAT.read_text()
        for bad in (text.replace('"coder"', '"smol"'), text.replace('COUNT=4', 'COUNT=3'),
                    text.replace(full.catalog()[1][4], full.catalog()[0][4])):
            full.CAT.write_text(bad)
            with self.assertRaises(RuntimeError):
                full.catalog()
            full.CAT.write_text(text)

    def test_fetch_all_and_reject_damage(self):
        full.enable(True)
        payload = {r[3]: b'GGUF'+r[0].encode() for r in full.catalog()}
        rows = [(*r[:4], hashlib.sha256(payload[r[3]]).hexdigest(), str(len(payload[r[3]])))
                for r in full.catalog()]

        def local(url, path, limit):
            path.write_bytes(payload[url.split('?')[0].split('/')[-1]])

        with patch.object(full, 'catalog', return_value=rows), patch.object(full, 'download', local):
            full.fetch(self.root)
            self.assertEqual(len(json.loads((self.root/'model-report.json').read_text())), 8)
            f = self.root / rows[-1][3]
            f.write_bytes(b'GGUFcorrupt')
            with self.assertRaisesRegex(RuntimeError, 'SHA-256'):
                full.fetch(self.root)
            f.unlink()
            payload[f.name] = b'bad!'
            with self.assertRaisesRegex(RuntimeError, 'Invalid GGUF'):
                full.fetch(self.root)
            self.assertFalse(f.exists() or f.with_suffix('.part').exists())

    def test_extended_notices(self):
        full.enable(True)
        with patch.object(full, 'download', lambda url, path, limit: path.write_bytes(b'-'*600)):
            full.notices(self.root)
        self.assertIn('section 3.2', (self.root/'Notice.txt').read_text())
        self.assertTrue((self.root/'Gemma-Terms.html').is_file())
        text = (self.root/'MODEL-ATTRIBUTIONS.txt').read_text()
        for r in full.catalog():
            self.assertIn(r[4], text)


if __name__ == '__main__':
    unittest.main()
