# How the modules share data

Everything is in the package `linetracker`. Line numbers always start at 1.

## Classes

- `Line`: one line of a file. Fields: `number`, `text` (original), `normalized` (use this for matching).
- `MappingType`: `UNCHANGED`, `MOVED`, `MODIFIED`, `SPLIT`, `DELETED`, `ADDED`.
- `LineMapping`: one result. Fields: `oldLine`, `newLines` (a list), `type`.
- `FileLoader` (Person 1): `FileLoader.load(path)` returns a `List<Line>`.
- `MappingExporter` (Person 1): prints or saves a `List<LineMapping>`.

## Flow

```java
List<Line> oldLines = FileLoader.load("Foo_v1.java");
List<Line> newLines = FileLoader.load("Foo_v2.java");

// ExactMatcher (UNCHANGED, MOVED), then ModifiedSplitMatcher (MODIFIED, SPLIT),
// then any old line left over is DELETED and any new line left over is ADDED
List<LineMapping> mappings = new LineTracker().track(oldLines, newLines);

MappingExporter.print(mappings);
MappingExporter.save(mappings, "Foo_result.txt");
```

## Making mappings

```java
new LineMapping(4, 8, MappingType.MOVED)                 // old 4 -> new 8
new LineMapping(3, List.of(5, 6), MappingType.SPLIT)     // old 3 -> new 5 and 6
new LineMapping(7, List.of(), MappingType.DELETED)       // old 7 is gone
new LineMapping(0, 9, MappingType.ADDED)                 // new 9 is new (0 = no old line)
```

## Output format

```
1 -> 1 UNCHANGED
3 -> 5,6 SPLIT
4 -> 8 MOVED
7 -> -1 DELETED
- -> 9 ADDED
```

## Notes on loading

- Works with Windows (`\r\n`) and Unix (`\n`) line endings. Blank lines are kept.
- Reads UTF-8, and falls back to Latin-1 for older files.
- Missing files, folders and unreadable files throw an `IOException` with a clear message.
- `normalize` trims each line and turns runs of spaces/tabs into one space. Set
  `FileLoader.ignoreCase = true` to also ignore upper/lower case.
