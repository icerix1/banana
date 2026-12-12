"""Check the actual standalone APK on a fresh offline Android emulator."""
from pathlib import Path
import os
import sys
import time

from InstallCheck import adb, shell, find, snapshot, label, HELPER

APP = 'com.bananalab.direct12'


def run(apk):
    assert os.environ.get('GITHUB_ACTIONS') == 'true'
    assert adb('get-serialno').startswith('emulator-')
    assert 'BananaTest' in adb('emu','avd','name')
    assert shell('getprop','ro.kernel.qemu')=='1' or shell('getprop','ro.boot.qemu')=='1'
    assert 'arm64-v8a' in shell('getprop','ro.product.cpu.abilist')
    assert not shell('pm','list','packages','com.bananalab')
    shell('input', 'keyevent', 'KEYCODE_WAKEUP')
    shell('wm', 'dismiss-keyguard')
    shell('wm', 'density', '360')
    shell('svc','wifi','disable')
    shell('svc','data','disable')
    shell('cmd','connectivity','airplane-mode','enable')
    print('Android',shell('getprop','ro.build.version.release'),'airplane mode',
          shell('settings','get','global','airplane_mode_on'))
    remote='/data/local/tmp/Banana-Full-12.apk'
    print(adb('push','-Z',str(apk),remote,timeout=400))
    print(shell('df','-h','/data'))
    result=adb('shell','pm','install',remote,timeout=300)
    print(result)
    assert 'Success' in result
    paths=shell('pm','path',APP).splitlines()
    assert len(paths)==1 and paths[0].endswith('/base.apk'), paths
    assert HELPER not in shell('pm','list','packages','com.bananalab')
    print('Single APK installed without helper or splits')
    print(shell('am','start','-W','-n',APP+'/com.bananalab.lite.StartActivity'))
    if find(r'Allow Banana Full.*notifications|Banana Full.*enviar.*notificaciones',
            timeout=12, optional=True):
        find(r"^Don.t allow$|^No permitir$|^Denegar$",tap=True)
    find('Las 12 IA están incluidas',timeout=60)
    # First ordinary message, before opening any model menu or settings screen.
    for node in snapshot():
        if node.get('class')=='android.widget.EditText':
            import re
            l,t,r,b=map(int,re.findall(r'\d+',node['bounds']))
            shell('input','tap',str((l+r)//2),str((t+b)//2))
            break
    else:
        raise AssertionError('Missing chat input')
    time.sleep(1)
    shell('input','text','Clasifica%sen%suna%spalabra%sel%ssentimiento%sde%sEstoy%sfeliz')
    find('^Enviar$',tap=True)
    find(r'\[Offline · Gemma 3', timeout=245)
    print('First chat message routed to Gemma automatically and answered')
    find('IA local',tap=True)
    find('Ver modelos y elegir modo de chat',tap=True)
    find(r'12 modelos\s+Disponibles en este dispositivo')
    find('Automático · según la consulta')
    assert not any('Instalar todas' in label(n) or 'Importar GGUF' in label(n) for n in snapshot())
    print('All twelve models ready without imports or network')


if __name__=='__main__':
    run(Path(sys.argv[1]))
