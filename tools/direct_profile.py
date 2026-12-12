"""Apply the single-APK profile in an isolated CI checkout before downloading weights."""
import full_experimental as full
import specialists

# Same instruct models and parameter counts, with mobile GGUF quantizations.
ALTERNATES = {
    'math': ('mradermacher/Qwen2.5-Math-1.5B-Instruct-i1-GGUF',
        'Qwen2.5-Math-1.5B-Instruct.i1-IQ1_M.gguf',
        'a47481b06ac49795798a55e232798973b116950f92eb5e382a40f3d222587635', 464462048),
    'coder': ('bartowski/Qwen2.5-Coder-0.5B-Instruct-GGUF',
        'Qwen2.5-Coder-0.5B-Instruct-IQ4_XS.gguf',
        '170ec602b570205ce6e8ffc9dcdfec59ac813b93a7459bd74f34c45f6a46d5c8', 349402784),
    'smol': ('bartowski/SmolLM2-360M-Instruct-GGUF',
        'SmolLM2-360M-Instruct-IQ4_XS.gguf',
        '33bf63c32304b217f8bcc5b47dcb1d325b356e21282e42c758eee25c0dd83bf5', 226661280),
    'gemma': ('unsloth/gemma-3-270m-it-GGUF',
        'gemma-3-270m-it-UD-IQ3_XXS.gguf',
        'a406b0dbc761a841c522146168b4bd0589bcb739c444f45356105715d438d126', 184517664),
}


def select():
    full.enable(True)
    specialists.enable()
    specialists.CAT.write_text(specialists.CAT.read_text().replace(
        'static final boolean DIRECT=false;', 'static final boolean DIRECT=true;'))
    manifest = full.ROOT/'AndroidManifest.xml'
    manifest.write_text(manifest.read_text()
        .replace('package="com.bananalab.full12"', 'package="com.bananalab.direct12"')
        .replace('android:label="Banana Full"', 'android:label="Banana Full 12"'))
    rows = full.catalog()
    text = full.CAT.read_text()
    for ident, name, repo, filename, sha, size in rows:
        if ident not in ALTERNATES:
            continue
        new_repo, new_file, new_sha, new_size = ALTERNATES[ident]
        new_name = name.rsplit(' ',1)[0]+' '+new_file.rsplit('-',1)[-1].removesuffix('.gguf')
        old = f'"{ident}","{name}","{repo}","{filename}","{sha}",{size}L'
        new = f'"{ident}","{new_name}","{new_repo}","{new_file}","{new_sha}",{new_size}L'
        if text.count(old) != 1:
            raise ValueError('Unexpected catalog entry '+ident)
        text = text.replace(old,new)
    full.CAT.write_text(text)
    if not {r[2] for r in ALTERNATES.values()} <= {r[4] for r in full.catalog()}:
        raise ValueError('Wrong APK catalog')


if __name__ == '__main__':
    select()
