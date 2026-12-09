import hashlib
import os
from pathlib import Path
import random
import subprocess
import sys
import tempfile
import unittest
sys.path.insert(0,str(Path(__file__).resolve().parents[1]/'tools'))
import bnc

class NeuralArchiveCheck(unittest.TestCase):
    def test_transforms(self):
        rng=random.Random(123)
        for size in [0,1,7,8,15,16,31,32,513,4096]:
            raw=bytes(rng.randrange(256) for _ in range(size))
            for name in ['none','bits','delta','shuffle16']:
                self.assertEqual(bnc.transform(bnc.transform(raw,name),name,True),raw)
    def test_codec_roundtrip(self):
        raw=(bytes(range(256))*256)+b'XYZ'
        for trans in ['none','bits','delta','shuffle16']:
            work=bnc.transform(raw,trans)
            for codec,packed in [('raw',work),('zlib',bnc.zlib.compress(work)),('xz',bnc.lzma.compress(work)),('rans',bnc.rans_encode(work))]:
                item=dict(size=len(raw),codec=codec,transform=trans,sha256=bnc.digest(raw))
                self.assertEqual(bnc.unpack_block(packed,item),raw)
    def test_archive(self):
        with tempfile.TemporaryDirectory() as td:
            folder=Path(td)
            a,b=folder/'a.gguf',folder/'b.gguf'
            common=b'GGUF'+b'A'*(bnc.BLOCK-4)
            a.write_bytes(common+b'x'*1000)
            b.write_bytes(common+b'y'*1000)
            archive=folder/'test.bnc'
            bnc.pack([a,b],archive,True)
            with archive.open('rb') as f:
                m,base=bnc.header(f)
                self.assertEqual(len(m['chunks']),3)
                self.assertEqual(m['files'][0]['blocks'][0],m['files'][1]['blocks'][0])
            dest=folder/'decoded';dest.mkdir()
            bnc.read_archive(archive,'unpack',dest)
            self.assertEqual(a.read_bytes(),(dest/a.name).read_bytes())
            self.assertEqual(b.read_bytes(),(dest/b.name).read_bytes())
            with self.assertRaises(FileExistsError):bnc.pack([a],archive,False)
            data=bytearray(archive.read_bytes());data[-1]^=1;archive.write_bytes(data)
            with self.assertRaises((ValueError,EOFError,OSError,bnc.zlib.error,bnc.lzma.LZMAError)):
                bnc.read_archive(archive,'verify')
    def test_incompressible(self):
        data=os.urandom(4096)
        result,codec,trans=bnc.compress(data,True)
        self.assertLessEqual(len(result),len(data))
        self.assertEqual(bnc.unpack_block(result,dict(size=len(data),codec=codec,transform=trans,sha256=bnc.digest(data))),data)
if __name__=='__main__':unittest.main()
