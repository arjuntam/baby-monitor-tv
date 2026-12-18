"""Build with JDK 17, Android SDK 35 and Python 3.9+. Run from the project root."""
import os
from pathlib import Path
import shutil
import subprocess
import sys
import zipfile

ROOT = Path(__file__).resolve().parent
os.chdir(ROOT)
OUT = ROOT / "build"
OUT.mkdir(exist_ok=True)


def run(*args):
    subprocess.run([str(arg) for arg in args], check=True)


def fresh(name):
    path = OUT / name
    if path.exists():
        shutil.rmtree(path)
    path.mkdir()
    return path


def test():
    classes = fresh("tests")
    run("javac", "-encoding", "UTF-8", "-d", classes, "src/Lan.java",
        "src/Motion.java", "src/PreviewTimer.java", "src/Gesture.java", *sorted(Path("tests").glob("*.java")))
    for name in ("LanTest", "MotionTest", "PreviewTest"):
        run("java", "-cp", classes, "io.github.arjuntam.babymonitor." + name)


def build():
    sdk = Path(os.environ["ANDROID_HOME"])
    tools = sdk / "build-tools" / "35.0.0"
    jar = sdk / "platforms" / "android-35" / "android.jar"
    if not jar.is_file() or not tools.is_dir():
        sys.exit("Install platforms;android-35 and build-tools;35.0.0 under ANDROID_HOME")
    classes, dex, generated = fresh("classes"), fresh("dex"), fresh("generated")
    run(tools / "aapt2", "compile", "--dir", "res", "-o", OUT / "res.zip")
    run(tools / "aapt2", "link", "-o", OUT / "base.apk", "-I", jar,
        "--manifest", "AndroidManifest.xml", "--java", generated, OUT / "res.zip")
    run("javac", "-encoding", "UTF-8", "-source", "8", "-target", "8",
        "-bootclasspath", os.pathsep.join(map(str, (jar, tools / "core-lambda-stubs.jar"))),
        "-d", classes, *sorted(Path("src").glob("*.java")), *generated.rglob("R.java"))
    run(tools / "d8", "--min-api", "31", "--lib", jar, "--output", dex,
        *sorted(classes.rglob("*.class")))
    with zipfile.ZipFile(OUT / "base.apk", "a") as apk:
        apk.write(dex / "classes.dex", "classes.dex")
    run(tools / "zipalign", "-f", "4", OUT / "base.apk", OUT / "aligned.apk")

    # Per-checkout test key only. Do not use this key for distribution.
    key = OUT / "debug.keystore"
    if not key.exists():
        run("keytool", "-genkeypair", "-alias", "debug", "-keyalg", "RSA",
            "-keysize", "2048", "-validity", "3650", "-dname", "CN=Local Debug",
            "-keystore", key, "-storepass", "android", "-keypass", "android")
    target = OUT / "baby-monitor-tv.apk"
    run(tools / "apksigner", "sign", "--ks", key, "--ks-key-alias", "debug",
        "--ks-pass", "pass:android", "--out", target, OUT / "aligned.apk")
    run(tools / "apksigner", "verify", target)
    print("Verified", target)


if __name__ == "__main__":
    test()
    if sys.argv[1:] != ["--test"]:
        build()
