"""Find candidate introducing commits for one file in a known fixing commit."""
import argparse
import csv
from pathlib import Path
import subprocess
import sys
import tempfile


def git(repo, *args):
    return subprocess.check_output(["git", "-C", str(repo), *args])


def compile_tracker(project, classes):
    sources = sorted((project / "src/main/java/linetracker").glob("*.java"))
    if not sources:
        raise ValueError("Project must contain src/main/java/linetracker")
    subprocess.run(["java", "-m", "jdk.compiler/com.sun.tools.javac.Main",
                    "-encoding", "UTF-8", "-d", str(classes), *sources], check=True)


def trace(repo, revision, path, classes):
    fix = git(repo, "rev-parse", "--verify", "--end-of-options", revision + "^{commit}").decode().strip()
    parents = git(repo, "show", "-s", "--format=%P", fix).decode().split()
    if len(parents) != 1:
        raise ValueError("Choose a fix with exactly one parent")
    parent = parents[0]
    with tempfile.TemporaryDirectory() as folder:
        old, new = [Path(folder) / name for name in ("old", "new")]
        for output, commit in [(old, parent), (new, fix)]:
            output.write_bytes(git(repo, "show", commit + ":" + path))
        mappings = subprocess.check_output(
            ["java", "-cp", str(classes), "linetracker.Main", old, new], text=True)
    rows = []
    for mapping in mappings.splitlines():
        source, arrow, dest, kind = mapping.split()
        if arrow != "->":
            raise ValueError("Unexpected tracker output: " + mapping)
        if kind in {"MODIFIED", "DELETED"}:
            blame = git(repo, "blame", "--line-porcelain", "-L", f"{source},{source}",
                        parent, "--", path)
            candidate = blame.splitlines()[0].split()[0].decode()
            rows.append((source, dest, kind, candidate))
    return rows


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("repo", type=Path, help="Path to a Git repository")
    parser.add_argument("fix", help="Known bug-fixing commit")
    parser.add_argument("file", help="Repository-relative path present in both revisions")
    args = parser.parse_args()
    try:
        with tempfile.TemporaryDirectory() as classes:
            compile_tracker(Path(__file__).resolve().parents[1], classes)
            rows = trace(args.repo, args.fix, args.file, classes)
        writer = csv.writer(sys.stdout)
        writer.writerow(["old_line", "new_lines", "change", "candidate_commit"])
        writer.writerows(rows)
    except (ValueError, OSError, subprocess.CalledProcessError) as exc:
        sys.exit(str(exc))
