#!/usr/bin/env python3
"""Make a 1.20.5+ target from an existing one.
clone-target.py <loader> <mc> <loaderVersion> <pack> <base: root|1.21.11>
neoforge targets hold a full copy of the code; forge and fabric sync it from neoforge-<mc> (or the root for 1.21.1)."""
import os, re, shutil, sys
loader, mc, lv, pack, base = sys.argv[1:6]
T = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'targets')
tpl = {'neoforge': 'neoforge-1.21.11', 'forge': 'forge-1.21.11',
       'fabric': 'fabric-1.21.1' if base == 'root' else 'fabric-1.21.11'}[loader]
old_mc = tpl.split('-', 1)[1]
dst = os.path.join(T, f'{loader}-{mc}')
shutil.rmtree(dst, ignore_errors=True)
shutil.copytree(os.path.join(T, tpl), dst, ignore=shutil.ignore_patterns('build', '.gradle', 'run*'))
code_src = '../src/main/java' if (base == 'root' and mc == '1.21.1') else f'neoforge-{mc}/src/main/java'
if loader == 'neoforge':
    j = os.path.join(dst, 'src', 'main', 'java')
    shutil.rmtree(j)
    shutil.copytree(os.path.join(T, '..', 'src', 'main', 'java') if base == 'root' else os.path.join(T, 'neoforge-1.21.11', 'src', 'main', 'java'), j)
else:
    # Loader overrides come from the template; drop those that only exist for a newer API when cloning from the root code.
    if loader == 'forge' or base != 'root':
        pass
for d, _, files in os.walk(dst):
    for n in files:
        p = os.path.join(d, n)
        if not n.endswith(('.gradle', '.toml', '.json', '.mcmeta')): continue
        s = open(p, encoding='utf-8').read()
        s = s.replace(old_mc, mc)
        s = re.sub(r"version = '\d+\.\d+\.\d+(-beta)?'\n    runs", f"version = '{lv}'\n    runs", s)
        s = re.sub(r"forge:" + re.escape(mc) + r"-[\d.]+", f"forge:{mc}-{lv}", s)
        s = re.sub(r"fabric-api:[\d.]+\+" + re.escape(mc), f"fabric-api:{lv}", s)
        s = re.sub(r'versionRange="\[[\d.]+(-beta)?,\)"', f'versionRange="[{lv},)"', s, count=1)
        s = re.sub(r'"pack_format": \d+', f'"pack_format": {pack}', s)
        s = s.replace("rootProject.file('../src/main/java')", f"rootProject.file('{code_src}')")
        s = s.replace("rootProject.file('neoforge-1.21.11/src/main/java')", f"rootProject.file('{code_src}')")
        s = s.replace("rootProject.file('../src/main')", "rootProject.file('../src/main')")
        open(p, 'w', encoding='utf-8').write(s)
if loader == 'fabric' and base == 'root' and mc != '1.21.1':
    g = os.path.join(dst, 'build.gradle'); s = open(g).read()
    s = s.replace('from("$upstream/java")', f"from(rootProject.file('{code_src}'))")
    open(g, 'w').write(s)
print('ok', dst)
