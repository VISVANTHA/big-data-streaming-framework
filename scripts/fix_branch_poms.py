#!/usr/bin/env python3
import os
import re
import subprocess

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))


def compiler(v):
    return "1.8" if int(v) == 8 else str(v)


def run(cmd):
    print("+", " ".join(cmd))
    subprocess.check_call(cmd, cwd=ROOT)


def update_pom(fe, be):
    pom = os.path.join(ROOT, "pom.xml")
    text = open(pom, encoding="utf-8").read()
    text = re.sub(
        r"<frontend\.java\.version>\d+</frontend\.java\.version>",
        "<frontend.java.version>%s</frontend.java.version>" % fe,
        text,
    )
    text = re.sub(
        r"<backend\.java\.version>\d+</backend\.java\.version>",
        "<backend.java.version>%s</backend.java.version>" % be,
        text,
    )
    text = re.sub(
        r"<frontend\.compiler\.version>[^<]+</frontend\.compiler\.version>",
        "<frontend.compiler.version>%s</frontend.compiler.version>" % compiler(fe),
        text,
    )
    text = re.sub(
        r"<backend\.compiler\.version>[^<]+</backend\.compiler\.version>",
        "<backend.compiler.version>%s</backend.compiler.version>" % compiler(be),
        text,
    )
    open(pom, "w", encoding="utf-8").write(text)


def main():
    branches = [
        b.strip().lstrip("* ").strip()
        for b in subprocess.check_output(["git", "branch"], cwd=ROOT, universal_newlines=True).splitlines()
        if b.strip()
    ]
    for branch in sorted(branches):
        m = re.match(r"^Java_FE(\d+)_BE(\d+)$", branch)
        if not m:
            continue
        fe, be = m.group(1), m.group(2)
        run(["git", "checkout", branch])
        update_pom(fe, be)
        st = subprocess.check_output(["git", "status", "--porcelain"], cwd=ROOT, universal_newlines=True)
        if "pom.xml" in st:
            run(["git", "add", "pom.xml"])
            run([
                "git", "-c", "user.email=dev@testable.local", "-c", "user.name=Streaming Builder",
                "commit", "-m", "Fix pom FE/BE compiler versions for %s." % branch,
            ])
        else:
            print("no pom changes for", branch)
    run(["git", "checkout", "Java_FE8_BE11"])


if __name__ == "__main__":
    main()
