#!/usr/bin/env python3
import os
import re
import subprocess

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
FIX = "404c74f"


def run(cmd, check=True):
    print("+", " ".join(cmd))
    return subprocess.run(cmd, cwd=ROOT, check=check)


def compiler(v):
    return "1.8" if int(v) == 8 else str(v)


def update_versions(fe, be, branch):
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
    branches = [
        b.strip().lstrip("* ").strip()
        for b in subprocess.check_output(["git", "branch"], cwd=ROOT, universal_newlines=True).splitlines()
        if b.strip()
    ]
    for branch in sorted(branches):
        if branch == "Java_FE8_BE11":
            continue
        m = re.match(r"^Java_FE(\d+)_BE(\d+)$", branch)
        fe, be = m.group(1), m.group(2)
        run(["git", "checkout", branch])
        # Prefer cherry-pick; on conflict, abort and copy sources from base.
        result = run(["git", "cherry-pick", FIX], check=False)
        if result.returncode != 0:
            run(["git", "cherry-pick", "--abort"], check=False)
            run([
                "git", "checkout", "Java_FE8_BE11", "--",
                "shared", "backend_java", "frontend_java", "streaming",
                "partitioning", "state", "errors", "output", "build.py", "pom.xml",
            ])
            update_versions(fe, be, branch)
            run(["git", "add", "-A"])
            run([
                "git", "-c", "user.email=dev@testable.local", "-c", "user.name=Streaming Builder",
                "commit", "-m", "Apply PIT/path fixes for %s." % branch,
            ])
        else:
            # Ensure version wiring remains correct after cherry-pick
            update_versions(fe, be, branch)
            update_versions(fe, be, branch)
            st = subprocess.check_output(["git", "status", "--porcelain"], cwd=ROOT, universal_newlines=True)
            if st.strip():
                run(["git", "add", "pom.xml", "config/streaming.properties"])
                run([
                    "git", "-c", "user.email=dev@testable.local", "-c", "user.name=Streaming Builder",
                    "commit", "-m", "Restore FE/BE version wiring after fix cherry-pick on %s." % branch,
                ], check=False)
    run(["git", "checkout", "Java_FE8_BE11"])


if __name__ == "__main__":
    main()
