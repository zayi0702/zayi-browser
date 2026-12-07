#!/usr/bin/env python3
"""Generate CrashReport.kt into the objdir without mach.

Needs sparse dirs: toolkit/crashreporter/annotations plus the single
file toolkit/crashreporter/CrashAnnotations.yaml (git show from the
pinned commit). Run with a Python that has PyYAML. Edit the two
paths for your machine.
"""
import pathlib
import sys

SRC = pathlib.Path(r"C:\Users\zenis\zayi-browser-ff")
OBJ = pathlib.Path(r"C:\Users\zenis\zayi-browser-obj")

sys.path.insert(0, str(SRC / "toolkit/crashreporter/annotations"))
import generate  # noqa: E402
import load  # noqa: E402

validated = OBJ / "toolkit/crashreporter/annotations/validated.yaml"
validated.parent.mkdir(parents=True, exist_ok=True)
with open(validated, "w") as f:
    load.main(f)

out = (
    OBJ
    / "mobile/android/android-components/components/lib/crash/src/main/java"
    / "mozilla/components/lib/crash/service/CrashReport.kt"
)
out.parent.mkdir(parents=True, exist_ok=True)


class Out:
    # generate.py derives package/class from a forward-slash path.
    name = out.as_posix()

    def __init__(self, fh):
        self.fh = fh

    def write(self, s):
        return self.fh.write(s)


with open(out, "w") as f:
    generate.main(Out(f), str(validated))
print("generated", out, out.stat().st_size)
