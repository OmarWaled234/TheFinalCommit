# TheFinalCommit
A language-independent source code line-tracking tool that compares file versions, maps unchanged, modified, moved, and split lines, and evaluates matching accuracy using benchmark datasets. Developed for COMP 3110.

## Requirements

- Java 17 or newer
- Maven 3.8+ (only needed to build and run the tests)

## Build

```
mvn package
```

This compiles the code, runs the JUnit tests and creates `target/linetracker.jar`.

## Run

Open the window (pick two files, press Run, optionally save the results):

```
java -jar target/linetracker.jar
```

Or use the command line:

```
java -jar target/linetracker.jar <old file> <new file> [options]

  -o, --output <file>   also save the mappings to <file>
  -i, --ignore-case     ignore upper/lower case when matching
  -h, --help            show help
```

Example:

```
java -jar target/linetracker.jar dataset/stock_tracker/StockTracker_old.java dataset/stock_tracker/StockTracker_new.java -o result.txt
```

Without building a jar:

```
mvn compile
java -cp target/classes linetracker.Main <old file> <new file>
```

## Output

One mapping per line, using one-based line numbers. A deleted line maps to `-1`, and an added line has `-` as its old line.

```
1 -> 1 UNCHANGED
3 -> 5,6 SPLIT
4 -> 8 MOVED
7 -> -1 DELETED
- -> 9 ADDED
```

If a file is missing, is a folder or cannot be read, the tool prints an error and exits with code 1. Wrong arguments print the usage and exit with code 2.

## Project layout

| Path | What it is |
|------|------------|
| `src/main/java/linetracker/FileLoader.java` | Loads and normalizes files |
| `src/main/java/linetracker/MappingExporter.java` | Prints and saves mappings |
| `src/main/java/linetracker/ExactMatcher.java` | Unchanged and moved lines (uses `UnchangedLineMatcher` and `MovedLineDetector`) |
| `src/main/java/linetracker/ModifiedSplitMatcher.java` | Modified and split lines (uses `Similarity`) |
| `src/main/java/linetracker/LineTracker.java` | Runs both passes in order and fills in deleted/added lines |
| `src/main/java/linetracker/Main.java` | Command line entry point |
| `src/main/java/linetracker/TrackerWindow.java` | Swing window |
| `dataset/` | Our file pairs and expected mappings (XML) |

See [docs/data-model.md](docs/data-model.md) for the shared classes.
