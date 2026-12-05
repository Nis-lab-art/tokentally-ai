#!/bin/sh
# builds the upload files: source as .java and .txt (by member and side by side)
# the report, slides and algorithm map are Google files, linked from the README
cd "$(dirname "$0")/.."
python3 - <<'PY'
import glob, os, re, shutil
files = sorted(f for m in ('core', 'cli', 'api') for f in glob.glob(m + '/src/**/*.java', recursive=True))
web = sorted(glob.glob('api/src/main/resources/static/**/*.*', recursive=True))
web = [f for f in web if not f.endswith('tailwind.js')] + ['api/src/main/resources/application.properties']
for d in ('source_java', 'source_txt', 'presentation_code'):
    shutil.rmtree('submission/' + d, ignore_errors=True)
def owners(f):
    return re.findall(r'@author ([^\n*]+?)\s*$', open(f, encoding='utf-8').read(), re.M) or ['unknown']
def folder(names):
    if len(names) >= 5:
        return 'shared_by_all_five'
    return '_and_'.join(n.replace(' ', '_') for n in names)
by = {}
for f in files + web:
    names = owners(f) if f.endswith(('.java', '.js')) else ['Abhinav Pandey', 'Nishan Giri']
    by.setdefault(folder(names), []).append(f)
for group, fs in by.items():
    for f in fs:
        name = os.path.basename(f)
        base, ext = os.path.splitext(name)
        if ext == '.java':
            os.makedirs('submission/source_java/' + group, exist_ok=True)
            shutil.copy(f, 'submission/source_java/%s/%s' % (group, name))
        os.makedirs('submission/source_txt/' + group, exist_ok=True)
        shutil.copy(f, 'submission/source_txt/%s/%s' % (group, base + ('.txt' if ext == '.java' else ext.replace('.', '_') + '.txt')))
# presentation copy: every java file side by side, not split by member or package
for d, ext in (('presentation_code/java', '.java'), ('presentation_code/txt', '.txt')):
    os.makedirs('submission/' + d)
    for f in files:
        shutil.copy(f, 'submission/%s/%s' % (d, os.path.basename(f)[:-5] + ext))
out = ['# source files by member', '', 'Made by `submission/build.sh` from the `@author` lines of every file.', '']
for group in sorted(by):
    out += ['## ' + group.replace('_', ' '), ''] + ['- `%s`' % f for f in by[group]] + ['']
open('submission/FILES.md', 'w').write('\n'.join(out))
for g, fs in sorted(by.items()):
    print(len(fs), g)
PY
ls submission
