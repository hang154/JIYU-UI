"""Package upstream artifacts. No crypto sources are generated or patched."""

import os
import subprocess
import sys
import tempfile
import zipfile
from pathlib import Path

version = sys.argv[1]
base = Path("build/signal")
strip = sorted(
    Path(os.environ["ANDROID_HOME"]).glob(
        "ndk/*/toolchains/llvm/prebuilt/linux-x86_64/bin/llvm-strip"
    )
)[-1]
with (
    zipfile.ZipFile(base / f"libsignal-client-{version}.jar") as source,
    zipfile.ZipFile(base / "client.jar", "w", 8) as dest,
):
    for name in source.namelist():
        if name == "libsignal_jni_amd64.so":
            with (base / "libsignal_jni.so").open("wb") as out:
                out.write(source.read(name))
        if not name.endswith((".dylib", ".dll", ".so")):
            dest.writestr(name, source.read(name))
with (
    zipfile.ZipFile(base / f"libsignal-android-{version}.aar") as source,
    zipfile.ZipFile(base / "android.aar", "w", 8, compresslevel=1) as dest,
):
    for name in source.namelist():
        if "testing" in name:
            continue
        if name.endswith(".so"):
            with tempfile.TemporaryDirectory() as folder:
                target = Path(folder) / "libsignal_jni.so"
                target.write_bytes(source.read(name))
                subprocess.run([strip, "--strip-debug", str(target)], check=True)
                dest.write(target, name)
        else:
            dest.writestr(name, source.read(name))
