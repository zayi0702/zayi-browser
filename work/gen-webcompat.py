import sys, os, pathlib, types, posixpath
mozpack = types.ModuleType("mozpack"); mozpack.__path__ = []
mpath = types.ModuleType("mozpack.path")
for _n in dir(posixpath):
    setattr(mpath, _n, getattr(posixpath, _n))
mpath.join = lambda *a: posixpath.join(*[x.replace("\\", "/") for x in a])
mpath.dirname = lambda p: posixpath.dirname(p.replace("\\", "/"))
mpath.basename = lambda p: posixpath.basename(p.replace("\\", "/"))
mfiles = types.ModuleType("mozpack.files")
class FileFinder:
    def __init__(self, base): self.base = base
    def find(self, pattern="**"):
        import fnmatch
        for root, dirs, files in os.walk(self.base):
            for fn in files:
                full = os.path.join(root, fn)
                rel = os.path.relpath(full, self.base).replace(os.sep, "/")
                if fnmatch.fnmatch(rel, pattern) or pattern in ("**", "*"):
                    yield rel, open(full, "rb")
mfiles.FileFinder = FileFinder
mozpack.path = mpath; mozpack.files = mfiles
sys.modules["mozpack"] = mozpack
sys.modules["mozpack.path"] = mpath
sys.modules["mozpack.files"] = mfiles
mozbuild = types.ModuleType("mozbuild"); mozbuild.__path__ = []
mutil = types.ModuleType("mozbuild.util")
class FileAvoidWrite:
    def __init__(self, path):
        self.path = path
        pathlib.Path(path).parent.mkdir(parents=True, exist_ok=True)
        self.fh = open(path, "w", encoding="utf-8", newline="\n")
    def __enter__(self): return self.fh
    def __exit__(self, *a): self.fh.close()
mutil.FileAvoidWrite = FileAvoidWrite
mozbuild.util = mutil
sys.modules["mozbuild"] = mozbuild
sys.modules["mozbuild.util"] = mutil
src = pathlib.Path(r"C:\Users\zenis\zayi-browser-ff\browser\extensions\webcompat")
sys.path.insert(0, str(src))
import codegen
outdir = pathlib.Path(r"C:\Users\zenis\zayi-browser-obj\mobile\android\webcompat_addon_generated_files")
outdir.mkdir(parents=True, exist_ok=True)
ns = {}
exec((src / "preprocessed_intervention_files.mozbuild").read_text(), ns)
files = ns["preprocessed_intervention_files"]
run_js = outdir / "run.js"
with open(run_js, "w", encoding="utf-8", newline="\n") as fd:
    codegen.generate_run_js_and_files(fd, str(src / "run.js"), str(src / "data" / "interventions"), *files)
gen = list((outdir / "injections" / "generated").glob("*"))
print("run.js", run_js.stat().st_size, "generated", len(gen))
