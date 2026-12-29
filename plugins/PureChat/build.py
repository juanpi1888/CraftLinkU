"""Builds PureChat.jar. Usage: python build.py <server folder> [output folder]
The server must be Paper 1.12.2 and must have been started at least once. PurePerms.jar must be in its plugins folder. You need a JDK (8 or newer)."""
import glob, os, shutil, subprocess, sys, tempfile, zipfile
if len(sys.argv) < 2:
    sys.exit(__doc__)
SRC = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(sys.argv[2] if len(sys.argv) > 2 else SRC, "PureChat.jar")
javac = shutil.which("javac") or max(glob.glob(r"C:\Program Files\Java\jdk*\bin\javac.exe"), default=None) or sys.exit("javac not found: install a JDK")
java = sorted(glob.glob(os.path.join(SRC, "purechat", "**", "*.java"), recursive=True))
old = ["-source", "8", "-target", "8"] if "1.8" in subprocess.run([javac, "-version"], capture_output=True, text=True).stderr else ["--release", "8"]
with tempfile.TemporaryDirectory() as d:
    subprocess.run([javac, *old, "-g:none", "-nowarn", "-encoding", "UTF-8", "-cp", os.pathsep.join((os.path.join(sys.argv[1], "cache", "patched_1.12.2.jar"), os.path.join(sys.argv[1], "plugins", "PurePerms.jar"))), "-d", d, *java], check=True)
    with zipfile.ZipFile(OUT, "w", zipfile.ZIP_DEFLATED) as z:
        extra = [os.path.join(SRC, n) for n in ("plugin.yml", "config.yml", "LICENSE", "PORT.txt")]
        for f in extra:
            z.write(f, os.path.basename(f))
        for f in sorted(glob.glob(os.path.join(d, "purechat", "**", "*.class"), recursive=True)):
            z.write(f, os.path.relpath(f, d).replace(os.sep, "/"))
        for f in extra + java:   # the source code travels with the plugin
            z.write(f, "source/" + os.path.relpath(f, SRC).replace(os.sep, "/"))
print("done:", OUT)
