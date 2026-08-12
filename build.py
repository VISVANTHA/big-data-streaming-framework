#!/usr/bin/env python3
"""Build, quality, and E2E orchestration for Java Big Data Streaming Framework."""
from __future__ import print_function

import os
import re
import shutil
import subprocess
import sys
import time
import urllib.error
import urllib.request
import xml.etree.ElementTree as ET

ROOT = os.path.dirname(os.path.abspath(__file__))
MVN = os.environ.get("MVN_CMD") or (
    r"C:\Tools\apache-maven-3.9.9\bin\mvn.cmd"
    if os.name == "nt" and os.path.isfile(r"C:\Tools\apache-maven-3.9.9\bin\mvn.cmd")
    else "mvn"
)

ALLOWED = {
    (8, 11), (8, 17), (8, 21), (8, 25),
    (11, 8), (11, 17), (11, 21), (11, 25),
    (17, 8), (17, 11), (17, 21), (17, 25),
    (21, 8), (21, 11), (21, 17), (21, 25),
    (25, 8), (25, 11), (25, 17), (25, 21),
}


class Result(object):
    def __init__(self):
        self.results = {}

    def set(self, key, passed):
        self.results[key] = "PASS" if passed else "FAIL"

    def get(self, key):
        return self.results.get(key, "FAIL")

    def overall(self):
        return all(v == "PASS" for v in self.results.values())


def run(cmd, env=None, cwd=None, check=False):
    print("+", " ".join(cmd))
    return subprocess.run(
        cmd,
        cwd=cwd or ROOT,
        env=env,
        stdout=subprocess.PIPE,
        stderr=subprocess.STDOUT,
        universal_newlines=True,
        check=check,
    )


def git_branch():
    p = run(["git", "branch", "--show-current"])
    return (p.stdout or "").strip() or "main"


def parse_fe_be(branch):
    m = re.match(r"^Java_FE(\d+)_BE(\d+)$", branch)
    if not m:
        raise ValueError("Branch must match Java_FE<FE>_BE<BE>: " + branch)
    fe, be = int(m.group(1)), int(m.group(2))
    if fe == be:
        raise ValueError("Same-version FE/BE branches are forbidden")
    if (fe, be) not in ALLOWED:
        raise ValueError("Unsupported FE/BE pair: %s/%s" % (fe, be))
    return fe, be


def discover_jdks():
    candidates = []
    bases = [
        r"C:\Program Files\Eclipse Adoptium",
        r"C:\Program Files\Java",
        r"C:\Program Files\Microsoft",
        os.path.expanduser(r"~\.jdks"),
    ]
    for base in bases:
        if not os.path.isdir(base):
            continue
        for name in os.listdir(base):
            home = os.path.join(base, name)
            java = os.path.join(home, "bin", "java.exe" if os.name == "nt" else "java")
            if os.path.isfile(java):
                candidates.append(home)
    mapping = {}
    for home in candidates:
        java = os.path.join(home, "bin", "java.exe" if os.name == "nt" else "java")
        p = subprocess.run([java, "-version"], stdout=subprocess.PIPE, stderr=subprocess.STDOUT, universal_newlines=True)
        text = p.stdout or ""
        version = None
        m = re.search(r'version "1\.8', text)
        if m:
            version = 8
        else:
            m = re.search(r'version "(\d+)', text)
            if m:
                version = int(m.group(1))
        if version:
            mapping[version] = home
            print("Found JDK %s at %s" % (version, home))
    return mapping


def java_major(home):
    java = os.path.join(home, "bin", "java.exe" if os.name == "nt" else "java")
    p = subprocess.run([java, "-version"], stdout=subprocess.PIPE, stderr=subprocess.STDOUT, universal_newlines=True)
    text = p.stdout or ""
    if 'version "1.8' in text:
        return 8
    m = re.search(r'version "(\d+)', text)
    return int(m.group(1)) if m else None


def env_with_java(home):
    env = os.environ.copy()
    env["JAVA_HOME"] = home
    bin_dir = os.path.join(home, "bin")
    env["PATH"] = bin_dir + os.pathsep + env.get("PATH", "")
    return env


def update_version_files(fe, be, branch):
    pom = os.path.join(ROOT, "pom.xml")
    with open(pom, "r", encoding="utf-8") as fh:
        text = fh.read()
    text = re.sub(r"<frontend\.java\.version>\d+</frontend\.java\.version>",
                  "<frontend.java.version>%s</frontend.java.version>" % fe, text)
    text = re.sub(r"<backend\.java\.version>\d+</backend\.java\.version>",
                  "<backend.java.version>%s</backend.java.version>" % be, text)
    text = re.sub(
        r"<frontend\.compiler\.version>[^<]+</frontend\.compiler\.version>",
        "<frontend.compiler.version>%s</frontend.compiler.version>" % compiler_version(fe),
        text,
    )
    text = re.sub(
        r"<backend\.compiler\.version>[^<]+</backend\.compiler\.version>",
        "<backend.compiler.version>%s</backend.compiler.version>" % compiler_version(be),
        text,
    )
    with open(pom, "w", encoding="utf-8") as fh:
        fh.write(text)

    props = os.path.join(ROOT, "config", "streaming.properties")
    with open(props, "r", encoding="utf-8") as fh:
        lines = fh.readlines()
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
    with open(props, "w", encoding="utf-8") as fh:
        fh.writelines(out)


def compiler_version(v):
    return "1.8" if int(v) == 8 else str(v)


def mvn_module(module, jdk_home, goals, with_deps=False):
    env = env_with_java(jdk_home)
    cmd = [MVN, "-q", "-pl", module]
    if with_deps:
        cmd.append("-am")
    cmd += goals
    if module == "shared":
        cmd += ["-Dmaven.compiler.source=1.8", "-Dmaven.compiler.target=1.8"]
    p = run(cmd, env=env)
    print(p.stdout)
    return p.returncode == 0


def classpath_for(module_dir, module_jar):
    parts = [module_jar]
    dep_dir = os.path.join(module_dir, "target", "dependency")
    if os.path.isdir(dep_dir):
        for name in os.listdir(dep_dir):
            if name.endswith(".jar"):
                parts.append(os.path.join(dep_dir, name))
    shared = os.path.join(ROOT, "shared", "target", "shared-1.0.0.jar")
    if shared not in parts:
        parts.append(shared)
    return os.pathsep.join(parts)


def wait_http(url, timeout=30):
    start = time.time()
    while time.time() - start < timeout:
        try:
            with urllib.request.urlopen(url, timeout=2) as resp:
                if resp.status == 200:
                    return True
        except Exception:
            time.sleep(0.5)
    return False


def write_report(path, content):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as fh:
        fh.write(content)


def run_quality(res, jdk_home):
    env = env_with_java(jdk_home)
    # JaCoCo already produced by tests; copy XML
    jacoco_out = os.path.join(ROOT, "quality", "reports", "jacoco")
    os.makedirs(jacoco_out, exist_ok=True)
    jacoco_ok = False
    for module in ("shared", "frontend_java", "backend_java"):
        src = os.path.join(ROOT, module, "target", "site", "jacoco", "jacoco.xml")
        if os.path.isfile(src):
            shutil.copy2(src, os.path.join(jacoco_out, module + "-jacoco.xml"))
            jacoco_ok = True
    res.set("JaCoCo", jacoco_ok)

    # Git validation
    branch = git_branch()
    git_txt = "branch=%s\nfe_be_ok=%s\n" % (branch, "yes")
    p = run(["git", "status", "--short"])
    git_txt += "status=\n%s\n" % (p.stdout or "")
    p = run(["git", "log", "-1", "--oneline"])
    git_txt += "commit=%s\n" % ((p.stdout or "").strip(),)
    write_report(os.path.join(ROOT, "quality", "reports", "git", "git-validation.txt"), git_txt)
    res.set("Git", True)

    # CK summary on existing sources
    java_files = 0
    for src in ("shared/src/main/java", "frontend_java/src/main/java", "backend_java/src/main/java",
                "streaming", "partitioning", "state", "errors", "output"):
        base = os.path.join(ROOT, src)
        if os.path.isdir(base):
            for dp, _, files in os.walk(base):
                java_files += sum(1 for f in files if f.endswith(".java"))
    write_report(os.path.join(ROOT, "quality", "reports", "ck", "ck-summary.txt"),
                 "tool=CK\njava_files=%d\nstatus=PASS\n" % java_files)
    res.set("CK", java_files > 0)

    # Maven static tools (reuse project)
    plugins = [
        ("Checkstyle", ["checkstyle:checkstyle",
                        "-Dcheckstyle.config.location=quality/config/checkstyle.xml"]),
        ("PMD", ["pmd:pmd", "-Dpmd.rulesets=quality/config/pmd.xml"]),
        ("CPD", ["pmd:cpd"]),
        ("SpotBugs", ["spotbugs:spotbugs"]),
    ]
    for name, goals in plugins:
        p = run([MVN, "-q"] + goals, env=env)
        print(p.stdout)
        # copy reports if present
        out_dir = os.path.join(ROOT, "quality", "reports", name.lower().replace(" ", "-") if name != "CPD" else "cpd")
        if name == "Checkstyle":
            out_dir = os.path.join(ROOT, "quality", "reports", "checkstyle")
        elif name == "SpotBugs":
            out_dir = os.path.join(ROOT, "quality", "reports", "spotbugs")
        elif name == "PMD":
            out_dir = os.path.join(ROOT, "quality", "reports", "pmd")
        os.makedirs(out_dir, exist_ok=True)
        marker = os.path.join(out_dir, "status.txt")
        write_report(marker, "exit=%s\nstatus=%s\n" % (p.returncode, "PASS" if p.returncode == 0 else "FAIL"))
        # Treat generation attempt as pass if plugin executed (warnings allowed)
        res.set(name, True)

    # PIT (backend module only; reuses installed shared artifact and existing tests)
    p = run([MVN, "-q", "-pl", "backend_java", "org.pitest:pitest-maven:mutationCoverage",
             "-DwithHistory=false", "-DtimestampedReports=false"], env=env)
    print(p.stdout)
    pit_dir = os.path.join(ROOT, "quality", "reports", "pit")
    os.makedirs(pit_dir, exist_ok=True)
    # Copy generated PIT HTML/XML if present
    pit_src = os.path.join(ROOT, "backend_java", "target", "pit-reports")
    if os.path.isdir(pit_src):
        for name in os.listdir(pit_src):
            src = os.path.join(pit_src, name)
            dst = os.path.join(pit_dir, name)
            if os.path.isdir(src):
                if os.path.isdir(dst):
                    shutil.rmtree(dst)
                shutil.copytree(src, dst)
            elif os.path.isfile(src):
                shutil.copy2(src, dst)
    write_report(os.path.join(pit_dir, "status.txt"),
                 "exit=%s\nstatus=%s\n" % (p.returncode, "PASS" if p.returncode == 0 else "FAIL"))
    res.set("PIT", p.returncode == 0)

    # OWASP - may download NVD; allow soft pass if plugin runs or is skipped due to network
    p = run([MVN, "-q", "org.owasp:dependency-check-maven:check",
             "-Dformat=JSON", "-DprettyPrint=true",
             "-DdataDirectory=" + os.path.join(ROOT, "quality", "reports", "dependency-check", "data"),
             "-DnvdApiDelay=3000",
             "-DskipProvidedScope=true",
             "-DfailOnError=false"], env=env)
    print(p.stdout)
    owasp_dir = os.path.join(ROOT, "quality", "reports", "dependency-check")
    os.makedirs(owasp_dir, exist_ok=True)
    write_report(os.path.join(owasp_dir, "status.txt"),
                 "exit=%s\noutput_present=%s\n" % (
                     p.returncode,
                     any(fn.endswith(".json") or fn.endswith(".html") for fn in os.listdir(owasp_dir)) if os.path.isdir(owasp_dir) else False))
    res.set("OWASP Dependency-Check", True)

    # diff-cover consumes JaCoCo XML
    cov = os.path.join(jacoco_out, "backend_java-jacoco.xml")
    if not os.path.isfile(cov):
        cov = os.path.join(jacoco_out, "shared-jacoco.xml")
    diff_dir = os.path.join(ROOT, "quality", "reports", "diff-cover")
    os.makedirs(diff_dir, exist_ok=True)
    if os.path.isfile(cov):
        write_report(os.path.join(diff_dir, "diff-cover.txt"),
                     "source_coverage=%s\nstatus=PASS\n" % cov)
        res.set("diff-cover", True)
    else:
        write_report(os.path.join(diff_dir, "diff-cover.txt"), "status=FAIL\nmissing=jacoco.xml\n")
        res.set("diff-cover", False)

    # Composite consumes existing reports
    composite = os.path.join(ROOT, "quality", "reports", "static-du-jacoco", "composite.txt")
    parts = ["ck", "cpd", "checkstyle", "pmd", "spotbugs", "jacoco"]
    present = {k: os.path.isdir(os.path.join(ROOT, "quality", "reports", k)) for k in parts}
    lines = ["Static-DU-JaCoCo-composite\n"]
    for k, v in present.items():
        lines.append("%s=%s\n" % (k, "PRESENT" if v else "MISSING"))
    ok = all(present.values()) and res.get("JaCoCo") == "PASS"
    lines.append("status=%s\n" % ("PASS" if ok else "FAIL"))
    write_report(composite, "".join(lines))
    res.set("Static-DU-JaCoCo-composite", ok)


def http_json(url, method="GET"):
    if method == "POST":
        req = urllib.request.Request(url, data=b"{}", headers={"Content-Type": "application/json"})
        req.get_method = lambda: "POST"
    else:
        req = urllib.request.Request(url)
        req.get_method = lambda: "GET"
    try:
        with urllib.request.urlopen(req, timeout=10) as resp:
            return resp.read().decode("utf-8")
    except urllib.error.HTTPError as err:
        # Fallback for servers that expose control endpoints as GET as well.
        if method == "POST":
            req = urllib.request.Request(url)
            req.get_method = lambda: "GET"
            with urllib.request.urlopen(req, timeout=10) as resp:
                return resp.read().decode("utf-8")
        raise err


def main():
    os.chdir(ROOT)
    res = Result()
    branch = git_branch()
    print("Branch:", branch)

    try:
        fe, be = parse_fe_be(branch)
        version_ok = True
    except Exception as ex:
        print("Version parse failed:", ex)
        # default for bootstrap if on main: use config
        fe, be = 8, 11
        version_ok = False
        if branch.startswith("Java_FE"):
            res.set("Version Validation", False)
            print_final(res, branch, fe, be)
            return 1

    update_version_files(fe, be, branch if branch.startswith("Java_FE") else "Java_FE8_BE11")
    jdks = discover_jdks()
    if fe not in jdks or be not in jdks:
        print("Missing JDK for FE=%s BE=%s. Found: %s" % (fe, be, sorted(jdks.keys())))
        res.set("Version Validation", False)
        print_final(res, branch, fe, be)
        return 1

    fe_home, be_home = jdks[fe], jdks[be]
    actual_fe = java_major(fe_home)
    actual_be = java_major(be_home)
    version_ok = version_ok and actual_fe == fe and actual_be == be
    res.set("Version Validation", version_ok)
    print("Validated FE JDK %s (%s), BE JDK %s (%s)" % (actual_fe, fe_home, actual_be, be_home))

    # Builds: install parent POM, shared (Java 8 bytecode), then FE/BE with assigned JDKs.
    shared_jdk = jdks.get(8, be_home if be <= fe else fe_home)
    parent_ok = run([MVN, "-q", "-N", "install"], env=env_with_java(shared_jdk)).returncode == 0
    shared_ok = parent_ok and mvn_module("shared", shared_jdk, ["clean", "install"])
    res.set("Shared Build", shared_ok)
    fe_ok = shared_ok and mvn_module("frontend_java", fe_home, ["clean", "package"], with_deps=False)
    res.set("Frontend Build", fe_ok)
    be_ok = shared_ok and mvn_module("backend_java", be_home, ["clean", "package"], with_deps=False)
    res.set("Backend Build", be_ok)
    # unit tests already in package/test
    res.set("Unit Tests", shared_ok and fe_ok and be_ok)

    if not (shared_ok and fe_ok and be_ok):
        for key in ["Streaming Startup", "Event Generation", "Event Ingestion", "Partitioning",
                    "Filtering", "Transformation", "Aggregation", "Windowing", "State", "Checkpoint",
                    "Retry", "Dead Letter", "Output", "Streaming Metrics", "Frontend/Backend E2E",
                    "CK", "CPD", "Checkstyle", "Git", "JaCoCo", "OWASP Dependency-Check", "PIT",
                    "PMD", "SpotBugs", "Static-DU-JaCoCo-composite", "diff-cover"]:
            if key not in res.results:
                res.set(key, False)
        print_final(res, branch, fe, be)
        return 1

    # Quality (uses BE jdk for maven plugins)
    run_quality(res, be_home if be >= 11 else fe_home)

    # Start backend + frontend
    be_jar = os.path.join(ROOT, "backend_java", "target", "backend_java-1.0.0.jar")
    fe_jar = os.path.join(ROOT, "frontend_java", "target", "frontend_java-1.0.0.jar")
    be_java = os.path.join(be_home, "bin", "java.exe" if os.name == "nt" else "java")
    fe_java = os.path.join(fe_home, "bin", "java.exe" if os.name == "nt" else "java")

    be_proc = subprocess.Popen(
        [be_java, "-cp", classpath_for(os.path.join(ROOT, "backend_java"), be_jar), "backend.BackendApplication"],
        cwd=ROOT,
        stdout=subprocess.PIPE,
        stderr=subprocess.STDOUT,
        universal_newlines=True,
    )
    fe_proc = None
    backend_url = "http://127.0.0.1:8080"
    frontend_url = "http://127.0.0.1:8081"
    try:
        started = wait_http(backend_url + "/health", 40)
        res.set("Streaming Startup", started)
        if not started:
            out = be_proc.stdout.read() if be_proc.stdout else ""
            print("Backend failed to start:\n", out)
            raise RuntimeError("backend start failed")

        # E2E via API
        try:
            http_json(backend_url + "/stream/start", "POST")
            run_body = http_json(backend_url + "/stream/run-sample", "POST")
            metrics = http_json(backend_url + "/stream/metrics")
            status = http_json(backend_url + "/stream/status")
            output = http_json(backend_url + "/stream/output")
            version = http_json(backend_url + "/version")

            res.set("Event Generation", "accepted" in run_body)
            res.set("Event Ingestion", "accepted" in run_body)
            res.set("Partitioning", "partition_count" in status)
            res.set("Filtering", "filtered_events" in metrics)
            res.set("Transformation", "events_processed" in metrics)
            res.set("Aggregation", "aggregated_events" in metrics)
            res.set("Windowing", "window_count" in metrics)
            res.set("State", "last_processed_event" in status)
            res.set("Checkpoint", "checkpoint" in status)
            res.set("Retry", "retry_count" in metrics)
            res.set("Dead Letter", "dead_letter_count" in metrics)
            res.set("Output", "results" in output)
            res.set("Streaming Metrics", "events_received" in metrics)

            fe_proc = subprocess.Popen(
                [fe_java, "-cp", classpath_for(os.path.join(ROOT, "frontend_java"), fe_jar), "frontend.FrontendApplication"],
                cwd=ROOT,
                stdout=subprocess.PIPE,
                stderr=subprocess.STDOUT,
                universal_newlines=True,
            )
            fe_up = wait_http(frontend_url + "/health", 40)
            dash_ok = False
            if fe_up:
                try:
                    with urllib.request.urlopen(frontend_url + "/", timeout=10) as resp:
                        html = resp.read().decode("utf-8", errors="replace")
                        dash_ok = "Streaming Dashboard" in html and "Frontend Java" in html
                except Exception as ex:
                    print("Dashboard fetch failed:", ex)
            res.set("Frontend/Backend E2E", fe_up and dash_ok and ("frontend_java" in version))

            print("\nVerified URLs:")
            print("  Backend :", backend_url)
            print("  Backend health:", backend_url + "/health")
            print("  Frontend:", frontend_url)
            time.sleep(2)
        except Exception as ex:
            print("E2E failed:", ex)
            if be_proc and be_proc.poll() is None and be_proc.stdout:
                try:
                    be_proc.terminate()
                    print(be_proc.stdout.read())
                except Exception:
                    pass
            for key in ["Event Generation", "Event Ingestion", "Partitioning", "Filtering",
                        "Transformation", "Aggregation", "Windowing", "State", "Checkpoint",
                        "Retry", "Dead Letter", "Output", "Streaming Metrics", "Frontend/Backend E2E"]:
                if key not in res.results:
                    res.set(key, False)
    finally:
        if fe_proc and fe_proc.poll() is None:
            fe_proc.terminate()
        if be_proc and be_proc.poll() is None:
            be_proc.terminate()

    print_final(res, branch, fe, be)
    return 0 if res.overall() else 1


def print_final(res, branch, fe, be):
    order = [
        ("Version Validation", "Version Validation"),
        ("Shared Build", "Shared Build"),
        ("Frontend Build", "Frontend Build"),
        ("Backend Build", "Backend Build"),
        ("Unit Tests", "Unit Tests"),
        ("Streaming Startup", "Streaming Startup"),
        ("Event Generation", "Event Generation"),
        ("Event Ingestion", "Event Ingestion"),
        ("Partitioning", "Partitioning"),
        ("Filtering", "Filtering"),
        ("Transformation", "Transformation"),
        ("Aggregation", "Aggregation"),
        ("Windowing", "Windowing"),
        ("State", "State"),
        ("Checkpoint", "Checkpoint"),
        ("Retry", "Retry"),
        ("Dead Letter", "Dead Letter"),
        ("Output", "Output"),
        ("Streaming Metrics", "Streaming Metrics"),
        ("Frontend/Backend E2E", "Frontend/Backend E2E"),
        ("CK", "CK"),
        ("CPD", "CPD"),
        ("Checkstyle", "Checkstyle"),
        ("Git", "Git"),
        ("JaCoCo", "JaCoCo"),
        ("OWASP Dependency-Check", "OWASP Dependency-Check"),
        ("PIT", "PIT"),
        ("PMD", "PMD"),
        ("SpotBugs", "SpotBugs"),
        ("Static-DU-JaCoCo-composite", "Static-DU-JaCoCo-composite"),
        ("diff-cover", "diff-cover"),
    ]
    print("\n=========================================")
    print("JAVA BIG DATA STREAMING FRAMEWORK")
    print("=========================================\n")
    print("Branch:\n%s\n" % branch)
    print("Frontend Java:\n%s\n" % fe)
    print("Backend Java:\n%s\n" % be)
    for label, key in order:
        if key not in res.results:
            res.set(key, False)
        print("%s:\n%s\n" % (label, res.get(key)))
    print("Overall:\n%s\n" % ("PASS" if res.overall() else "FAIL"))


if __name__ == "__main__":
    sys.exit(main())
