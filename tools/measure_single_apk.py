"""Read-only size survey for a single classic-ZIP Android APK. Do not change the catalog."""
import concurrent.futures as cf
import json
import os
from pathlib import Path
import full_experimental as full
import specialists

def measure(row):
    ident, _, repo, filename, sha, approx = row
    f = specialists.get(repo, filename, sha, approx, Path(os.environ['RUNNER_TEMP'])/'weights')
    import zlib
    total = 0
    with f.open('rb') as stream:
        while True:
            data = stream.read(4*1024*1024)
            if not data:
                break
            total += min(len(data),len(zlib.compress(data, 6)))
    estimated = total
    print('SIZE',ident,f.stat().st_size,estimated,flush=True)
    return estimated


if __name__ == '__main__':
    import direct_profile
    direct_profile.select()
    if not full.extended():
        raise RuntimeError('Select extended in the temporary checkout first')
    with cf.ThreadPoolExecutor(max_workers=4) as pool:
        print('DEFLATE weights:',sum(pool.map(measure,full.catalog()+specialists.assets())))
