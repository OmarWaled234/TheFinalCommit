# COMP 3110 evaluation

## Reproduce the results

Extract the instructor’s dataset ZIP. From the project root (the directory containing `pom.xml`), run the following command with Python 3 and a JDK 17 or newer. Replace the example path with the location of the extracted `eclipseTest` folder.

```sh
python3 evaluation/evaluate.py "/path/to/eclipseTest" --output evaluation/rerun
```

The script compiles the project and runs the command-line tracker on each file pair. The original measurements are in `evaluation/results/`. The command above writes a new set of measurements to `evaluation/rerun/`. In each directory, `pairs.csv` gives totals and runtime by pair, and `mappings.csv` lists the expected and predicted destinations for every labeled line.

## Evaluation results

We evaluated the default, case-sensitive line tracker on seven team-created Java pairs and 28 comparisons from the instructor's Eclipse dataset. Each labeled old line contributed one observation. A split earned one point only if the predicted sequence exactly matched the expected destination lines in order. An explicit deletion earned credit when the expected target was -1. Missing predictions counted as incorrect. Unlabeled source lines and additions without an old line were outside the denominator. We scored destination line numbers independently of predicted change type.

| Dataset | Comparisons | Labeled | Correct | Incorrect | Accuracy | CLI time |
|---|---:|---:|---:|---:|---:|---:|
| Team | 7 | 164 | 160 | 4 | 97.56% | 0.884 s |
| Instructor | 28 | 298 | 246 | 52 | 82.55% | 11.113 s |

Each timing is the sum of one wall-clock run per file pair on OpenJDK 21. It includes a fresh JVM, file reading, matching, and output for each comparison. Compilation and scoring are excluded. Repeated runs may yield different times.

The tracker recovered all three labeled splits in the team dataset, including the five-line split in TemperatureConverter. In the same file, old line 14 returned c + 273.15. The revised implementation at line 15 uses KELVIN_OFFSET in place of the literal. The tracker classified the original line as deleted. An opposite error occurred in LibraryCatalog, where old line 34 belonged to a removed method but the tracker paired it with a different loop at new line 37.

For the instructor dataset we compared version 1 to each later version using that later version's ORIG and NEW labels. DoubleCache contributed 12 misses. Its XML marks the labels CHECKED="FALSE" and maps several source lines to each of two destination lines. Such many-to-one mappings conflict with the tracker's one-to-one assignment of destination lines across different sources. The headline result includes these labels. Excluding this one flagged comparison gives 246/286 (86.01%). The seven small team pairs and the selectively labeled Eclipse files cover different changes, limiting conclusions about performance on other projects.
