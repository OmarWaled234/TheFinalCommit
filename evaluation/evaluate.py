"""Run from the project root: python3 evaluation/evaluate.py /path/to/eclipseTest"""
import argparse
import csv
import re
import subprocess
import tempfile
import time
import xml.etree.ElementTree as ET
from pathlib import Path


def team_cases(root):
    for xml in sorted(root.glob("*/mappings.xml")):
        pair = ET.parse(xml).getroot()
        labels = [(int(m.attrib["old"]), m.attrib["new"].replace(" ", ""))
                  for m in pair.findall("mappings/mapping")]
        yield (xml.parent / pair.findtext("oldFile"), xml.parent / pair.findtext("newFile"), labels)


def instructor_cases(root):
    for xml in sorted(root.glob("*.xml")):
        test = ET.parse(xml).getroot()
        name = Path(test.attrib["FILE"]).stem
        for version in test.findall("VERSION"):
            number = int(version.attrib["NUMBER"])
            if number > 1:
                labels = [(int(row.attrib["ORIG"]), row.attrib["NEW"])
                          for row in version.findall("LOCATION")]
                yield root / f"{name}_1.java", root / f"{name}_{number}.java", labels


def run_pair(classes, old, new, labels):
    start = time.perf_counter()
    result = subprocess.run(["java", "-Xmx512m", "-cp", str(classes), "linetracker.Main",
                             str(old), str(new)], capture_output=True, text=True, check=True)
    seconds = time.perf_counter() - start
    actual = {}
    for line in result.stdout.splitlines():
        match = re.fullmatch(r"(-|\d+) -> (-?\d+(?:,\d+)*) (\w+)", line)
        if not match:
            raise ValueError(f"Unrecognized CLI row: {line}")
        source, targets, kind = match.groups()
        if source != "-":
            if int(source) in actual:
                raise ValueError(f"Duplicate prediction for {old}:{source}")
            actual[int(source)] = targets
    rows = [(source, expected, actual.get(source, "missing")) for source, expected in labels]
    return seconds, rows


def write_csv(path, header, rows):
    with path.open("w", newline="", encoding="utf-8") as out:
        writer = csv.writer(out)
        writer.writerow(header)
        writer.writerows(rows)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("eclipse", type=Path)
    parser.add_argument("--project", type=Path, default=Path("."))
    parser.add_argument("--output", type=Path, default=Path("evaluation/results"))
    args = parser.parse_args()
    summary, detail = [], []
    with tempfile.TemporaryDirectory() as classes:
        sources = sorted((args.project / "src/main/java/linetracker").glob("*.java"))
        subprocess.run(["java", "-m", "jdk.compiler/com.sun.tools.javac.Main",
                        "-encoding", "UTF-8", "-d", classes, *sources], check=True)
        for name, cases in [("Team", team_cases(args.project / "dataset")),
                            ("Instructor", instructor_cases(args.eclipse))]:
            pairs = list(cases)
            if not pairs:
                raise ValueError(f"No {name} cases found; check the input path.")
            for old, new, labels in pairs:
                seconds, rows = run_pair(classes, old, new, labels)
                correct = sum(expected == actual for _, expected, actual in rows)
                summary.append((name, old.name, new.name, len(rows), correct,
                                len(rows)-correct, round(seconds, 6)))
                detail.extend((name, new.name, *row) for row in rows)
            subset = [r for r in summary if r[0] == name]
            total = sum(r[3] for r in subset)
            hits = sum(r[4] for r in subset)
            print(f"{name}: {hits}/{total} ({100*hits/total:.2f}%), "
                  f"{sum(r[6] for r in subset):.3f} seconds", flush=True)
    args.output.mkdir(parents=True, exist_ok=True)
    write_csv(args.output / "pairs.csv", ["dataset","old_file","new_file","total","correct",
                                         "incorrect","seconds"], summary)
    write_csv(args.output / "mappings.csv", ["dataset","new_file","old_line","expected","actual"], detail)


if __name__ == "__main__":
    main()
