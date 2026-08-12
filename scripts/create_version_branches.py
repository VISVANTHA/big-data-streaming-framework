#!/usr/bin/env python3
import os
import re
import subprocess

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
PAIRS = [
    (8, 11), (8, 17), (8, 21), (8, 25),
    (11, 8), (11, 17), (11, 21), (11, 25),
    (17, 8), (17, 11), (17, 21), (17, 25),
    (21, 8), (21, 11), (21, 17), (21, 25),
    (25, 8), (25, 11), (25, 17), (25, 21),
]


def compiler(v):
    return "1.8" if int(v) == 8 else str(v)


def run(cmd):
    print("+", " ".join(cmd))
    subprocess.check_call(cmd, cwd=ROOT)


def update(fe, be, branch):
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

    props = os.path.join(ROOT, "config", "streaming.properties")
    lines = open(props, encoding="utf-8").readlines()
    out = []
    for line in lines:
        if line.startswith("frontend.java="):
            out.append("frontend.java=%s\n" % fe)
        elif line.startswith("backend.java="):
            out.append("backend.java=%s\n" % be)
        elif line.startswith("branch="):
            out.append("branch=%s\n" % branch)
        else:
            out.append(line)
    open(props, "w", encoding="utf-8").writelines(out)


def main():
    for d in [
        "ck", "cpd", "checkstyle", "git", "jacoco", "dependency-check",
        "pit", "pmd", "spotbugs", "static-du-jacoco", "diff-cover",
    ]:
        path = os.path.join(ROOT, "quality", "reports", d, ".gitkeep")
        os.makedirs(os.path.dirname(path), exist_ok=True)
        open(path, "a", encoding="utf-8").close()

    run(["git", "checkout", "Java_FE8_BE11"])
    run(["git", "add", "quality/reports"])
    st = subprocess.check_output(["git", "status", "--porcelain"], cwd=ROOT, universal_newlines=True)
    if st.strip():
        run([
            "git", "-c", "user.email=dev@testable.local", "-c", "user.name=Streaming Builder",
            "commit", "-m", "Add quality report placeholders.",
        ])

    for fe, be in PAIRS:
        branch = "Java_FE%s_BE%s" % (fe, be)
        run(["git", "checkout", "Java_FE8_BE11"])
        existing = subprocess.check_output(
            ["git", "branch", "--list", branch], cwd=ROOT, universal_newlines=True
        ).strip()
        if branch == "Java_FE8_BE11":
            update(fe, be, branch)
            st = subprocess.check_output(["git", "status", "--porcelain"], cwd=ROOT, universal_newlines=True)
            if st.strip():
                run(["git", "add", "pom.xml", "config/streaming.properties"])
                run([
                    "git", "-c", "user.email=dev@testable.local", "-c", "user.name=Streaming Builder",
                    "commit", "-m", "Set version wiring for %s." % branch,
                ])
            continue
        if existing:
            run(["git", "branch", "-D", branch])
        run(["git", "checkout", "-b", branch])
        update(fe, be, branch)
        run(["git", "add", "pom.xml", "config/streaming.properties"])
        run([
            "git", "-c", "user.email=dev@testable.local", "-c", "user.name=Streaming Builder",
            "commit", "-m", "Set FE=%s BE=%s version wiring for %s." % (fe, be, branch),
        ])

    run(["git", "checkout", "Java_FE8_BE11"])
    print(subprocess.check_output(["git", "branch"], cwd=ROOT, universal_newlines=True))


if __name__ == "__main__":
    main()
