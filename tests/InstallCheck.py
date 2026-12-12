"""End-to-end phone installation check for a fresh, disposable GitHub Actions AVD."""
from pathlib import Path
import os
import re
import subprocess
import sys
import time
import xml.etree.ElementTree as ET
import zipfile

HELPER = 'com.bananalab.setup12'
APP = 'com.bananalab.full12'
FILE = 'Banana-Full-12.apks'


def adb(*args, timeout=40):
    result = subprocess.run(['adb', *args], check=True, timeout=timeout,
                            stdout=subprocess.PIPE, text=True)
    return result.stdout.strip()


def shell(*args):
    return adb('shell', *args)


def snapshot():
    try:
        report = shell('uiautomator', 'dump', '/data/local/tmp/banana.xml')
        if 'dumped' in report:
            doc = ET.fromstring(shell('cat', '/data/local/tmp/banana.xml'))
            return [n.attrib for n in doc.iter('node')]
    except (subprocess.SubprocessError, ET.ParseError):
        pass
    return []


def label(node):
    return node.get('text') or node.get('content-desc') or ''


def find(pattern, timeout=30, tap=False, optional=False):
    end = time.monotonic() + timeout
    last = []
    while time.monotonic() < end:
        screen = snapshot()
        if screen:
            last = [label(n)[:160] for n in screen if label(n)]
        for n in screen:
            if re.search(pattern, label(n), re.I | re.S) and n.get('enabled') == 'true':
                print('Found', label(n)[:100])
                if tap:
                    l, t, r, b = map(int, re.findall(r'\d+', n['bounds']))
                    shell('input', 'tap', str((l+r)//2), str((t+b)//2))
                    time.sleep(.8)
                return True
        if any(re.search('No se pudo instalar|Android no completó|Instalación cancelada|No hay espacio suficiente', v) for v in last):
            raise AssertionError('Installation failed: '+str(last))
        time.sleep(1.2)
    if optional:
        return False
    raise AssertionError(f'Missing {pattern}. Last visible text: {last}')


def check(folder):
    assert os.environ.get('GITHUB_ACTIONS') == 'true'
    assert folder == Path(os.environ['RUNNER_TEMP'])/'full'
    assert adb('get-serialno').startswith('emulator-')
    assert 'BananaTest' in adb('emu', 'avd', 'name')
    assert shell('getprop', 'ro.kernel.qemu') == '1' or shell('getprop', 'ro.boot.qemu') == '1'
    abis = shell('getprop', 'ro.product.cpu.abilist')
    print('Android', shell('getprop', 'ro.build.version.release'), 'ABIs', abis)
    assert 'arm64-v8a' in abis
    assert 'com.bananalab' not in shell('pm', 'list', 'packages', 'com.bananalab')
    shell('input', 'keyevent', 'KEYCODE_WAKEUP')
    shell('wm', 'dismiss-keyguard')
    shell('wm', 'density', '360')
    print(shell('df', '-h', '/data'))
    bundle = folder/FILE
    with zipfile.ZipFile(bundle) as archive:
        expected = {Path(f).name for f in archive.namelist() if f.endswith('.apk')}
    assert len(expected) >= 14
    print(adb('install', str(folder/'Instalar-Banana.apk'), timeout=90))
    print(adb('push', '-Z', str(bundle), '/sdcard/Download/'+FILE, timeout=420))
    bundle.unlink()  # Drop the runner's temporary copy to leave room for the installed APKs.
    shell('am', 'broadcast', '-a', 'android.intent.action.MEDIA_SCANNER_SCAN_FILE',
          '-d', 'file:///sdcard/Download/'+FILE)
    print('Space after extraction', shell('df', '-h', '/data'))
    print(shell('am', 'start', '-W', '-n', HELPER+'/.Setup'))
    find('Elegir paquete e instalar', tap=True)
    # Exercise the normal Android source permission page before DocumentsUI.
    if find('Allow from this source|Permitir desde esta fuente', timeout=10, optional=True):
        settings = snapshot()
        assert any(label(n)=='Instalar Banana Full' for n in settings)
        toggles = [n for n in settings if n.get('checkable') == 'true']
        if not any(n.get('checked') == 'true' for n in toggles):
            find('Allow from this source|Permitir desde esta fuente', tap=True)
        time.sleep(1)
        if find('Allow from this source|Permitir desde esta fuente', timeout=4, optional=True):
            print('Permission controls', [(n.get('class'), n.get('checked')) for n in snapshot() if n.get('checkable')=='true'])
            shell('input', 'keyevent', 'KEYCODE_BACK')
            time.sleep(1.5)
        # Some system images recreate the helper after the permission changes.
        find('Elegir paquete e instalar', timeout=4, optional=True, tap=True)
    if not find(r'Banana-Full-12', timeout=8, tap=True, optional=True):
        find(r'Show roots|Show navigation drawer|Mostrar raíces|Mostrar ubicaciones', tap=True)
        find('^Downloads$|^Descargas$', tap=True)
        find(r'Banana-Full-12', tap=True)
    print('Verifying package inside Android...')
    find('^Install$|^Instalar$', timeout=480)
    print('Space with installation session staged', shell('df', '-h', '/data'))
    find('^Install$|^Instalar$', tap=True)
    find('Abrir Banana Full', timeout=300, tap=True)
    installed = {Path(line).name.removeprefix('split_') for line in shell('pm','path',APP).splitlines()}
    assert installed == expected, (installed, expected)
    print('Verified all', len(installed), 'installed APK paths')
    print('Free after installation', shell('df', '-h', '/data'))
    # The chat works without granting the optional notifications permission.
    if find(r'Allow Banana Full to send you notifications|Banana Full.*enviar.*notificaciones',
            timeout=18, optional=True):
        find(r"^Don.t allow$|^No permitir$|^Denegar$", tap=True)
    find('IA local', timeout=75, tap=True)
    find('Ver modelos y elegir modo de chat', tap=True)
    find(r'12 modelos\s+Disponibles en este dispositivo')
    print('Android opened Banana Full and found 12 models in the installed splits.')


if __name__ == '__main__':
    check(Path(sys.argv[1]))
