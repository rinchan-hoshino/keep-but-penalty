#!/usr/bin/env python3
"""Run deliverable-level packaged-JAR real Minecraft 1.21.1 NeoForge E2E + ConfigScreen lifecycle checks."""
import os
from pathlib import Path
import subprocess

ROOT = Path(__file__).resolve().parents[1]


def discover_jdk(major: int) -> str:
    env_key = f"JAVA_{major}_HOME"
    env_val = os.environ.get(env_key)
    if env_val and Path(env_val, "bin/java").is_file():
        return env_val
    candidates = [
        Path(f"/opt/jdks/{major}"),
        Path(f"/opt/homebrew/opt/openjdk@{major}/libexec/openjdk.jdk/Contents/Home"),
        Path(f"/Users/rin/Library/Java/JavaVirtualMachines/temurin-{major}.jdk/Contents/Home"),
    ]
    for pattern in (
        f"/usr/lib/jvm/temurin-{major}-jdk-*",
        f"/opt/homebrew/Cellar/openjdk@{major}/*/libexec/openjdk.jdk/Contents/Home",
        f"{Path.home()}/.gradle/jdks/*-{major}-*/Contents/Home",
    ):
        for p in sorted(Path("/").glob(pattern.lstrip("/")), reverse=True):
            candidates.append(p)
    for c in candidates:
        if (c / "bin/java").is_file():
            return str(c)
    raise RuntimeError(f"Could not find JDK {major}; set {env_key}")


def main():
    jdk21 = discover_jdk(21)
    jdk25 = discover_jdk(25)
    env = os.environ.copy()
    env["JAVA_HOME"] = jdk25

    cmd = [
        str(ROOT / "gradlew"),
        ":neoforge:jar",
        ":neoforge:test",
        ":neoforge:runGameTestServer",
        "-Pminecraft_version=1.21.1",
        "-Ploader=neoforge",
        f"-Porg.gradle.java.installations.paths={jdk21},{jdk25}",
        "--no-configuration-cache",
        "--max-workers=2",
    ]
    print("Running packaged-JAR E2E + ConfigScreen + Property + Architecture verification (1.21.1 NeoForge)...", flush=True)
    subprocess.run(cmd, cwd=ROOT, env=env, check=True)
    print("E2E VERIFICATION PASSED.", flush=True)


if __name__ == "__main__":
    main()
