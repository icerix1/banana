import hashlib
from pathlib import Path
import shutil
import sys
from tempfile import TemporaryDirectory
import unittest
from unittest.mock import patch
import zipfile

sys.path.insert(0,str(Path(__file__).resolve().parents[1]/'tools'))
import direct_profile
import full_experimental as full
import single_apk
import specialists


class SingleAPK(unittest.TestCase):
    def test_defaults_and_manifest(self):
        with TemporaryDirectory() as tmp:
            root=Path(tmp)
            for file in (full.CAT,specialists.CAT,full.ROOT/'AndroidManifest.xml'):
                shutil.copyfile(file,root/file.name)
            with patch.object(full,'CAT',root/full.CAT.name), patch.object(full,'ROOT',root), \
                 patch.object(specialists,'CAT',root/specialists.CAT.name):
                direct_profile.select()
                self.assertTrue(specialists.enabled())
                self.assertIn('DIRECT=true',specialists.CAT.read_text())
                self.assertEqual(len(full.catalog()),8)
                self.assertEqual(len(specialists.assets()),5)
                manifest=(root/'AndroidManifest.xml').read_text()
                self.assertIn('package="com.bananalab.direct12"',manifest)
                self.assertNotIn('REQUEST_INSTALL_PACKAGES',manifest)
                self.assertNotIn('android:name=".',manifest)

    def test_embedded_asset_roundtrip(self):
        with TemporaryDirectory() as tmp, patch.object(single_apk,'CHUNK',4096):
            root=Path(tmp)
            base=root/'base.apk'
            output=root/'combined.apk'
            (root/'model-report.json').write_text('[]')
            notices=root/'notices'
            notices.mkdir()
            (notices/'Notice.txt').write_text('test')
            with zipfile.ZipFile(base,'w') as z:
                z.writestr('classes.dex',b'dex')
                z.writestr('assets/e5.vocab',b'vocab')
            data=b'GGUF'+bytes(9000)+b'last'
            row=('demo','','','model.gguf',hashlib.sha256(data).hexdigest(),len(data))
            (root/'model.gguf').write_bytes(data)
            single_apk.build(base,root,notices,output,[row])
            with zipfile.ZipFile(output) as z:
                self.assertEqual(len([p for p in z.namelist() if p.endswith('.z')]),3)
                self.assertEqual(z.read('assets/licenses/Notice.txt'),b'test')
                self.assertIsNone(z.testzip())
            (root/'model.gguf').write_bytes(data+b'!')
            with self.assertRaises(ValueError):
                single_apk.build(base,root,notices,output,[row])
