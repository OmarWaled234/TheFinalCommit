"""Build disposable Git histories and compare trace results with known introductions."""
from pathlib import Path
import tempfile
from trace_fix import git, compile_tracker, trace

FILE = "example.py"


def commit(repo, content, message):
    (repo / FILE).write_text(content, encoding="utf-8")
    git(repo, "add", FILE)
    git(repo, "-c", "user.name=Demo", "-c", "user.email=demo@example.org",
        "-c", "commit.gpgsign=false", "commit", "-qm", message)
    return git(repo, "rev-parse", "HEAD").decode().strip()


def check_behavior(code, argument, expected, should_pass):
    namespace = {}
    exec(code, namespace)
    passed = namespace["calculate"](argument) == expected
    if passed != should_pass:
        raise AssertionError("Fixture behavior differs from its specification")


def run(repo, classes, name, base, bug, maintenance, fixed, argument, expected, outcome):
    repo.mkdir()
    git(repo, "init", "-q")
    for code, good in [(base, True), (bug, False), (maintenance, False), (fixed, True)]:
        check_behavior(code, argument, expected, good)
    commit(repo, base, "Correct baseline")
    intro = commit(repo, bug, "Introduce regression")
    middle = commit(repo, maintenance, "Maintenance while regression persists")
    fix = commit(repo, fixed, "Fix regression")
    rows = trace(repo, fix, FILE, classes)
    candidates = {r[-1] for r in rows}
    actual = ("correct" if candidates == {intro} else "no candidate" if not candidates
              else "maintenance" if candidates == {middle} else "other")
    print(f"{name}: {actual}; expected introduction {intro[:10]}; "
          f"reported {', '.join(sorted(h[:10] for h in candidates)) or 'none'}")
    if actual != outcome:
        raise AssertionError(f"Unexpected result for {name}")


if __name__ == "__main__":
    header = "def calculate(amount):\n"
    base = header + "    return amount * 2\n"
    bug = base.replace("* 2", "* 3")
    deleted_bug = base.replace("    return", "    amount += 1\n    return")
    signed = header + "    amount = abs(amount)\n    return amount\n"
    absent = signed.replace("    amount = abs(amount)\n", "")
    comment = "# Compute the displayed amount.\n"
    restyled = header + "    return (amount * 3)\n"
    tests = [
        ("edited expression", base, bug, comment + bug, comment + base, 4, 8, "correct"),
        ("deleted extra update", base, deleted_bug, comment + deleted_bug, comment + base, 4, 8, "correct"),
        ("addition-only fix", signed, absent, comment + absent, comment + signed, -3, 3, "no candidate"),
        ("intervening rewrite", base, bug, restyled, restyled.replace("* 3", "* 2"), 4, 8, "maintenance"),
    ]
    with tempfile.TemporaryDirectory() as work:
        classes = Path(work) / "classes"
        compile_tracker(Path(__file__).resolve().parents[1], classes)
        for i, test in enumerate(tests):
            run(Path(work) / str(i), classes, *test)
