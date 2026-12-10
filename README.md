# TheFinalCommit
A language-independent source code line-tracking tool that compares file versions, maps unchanged, modified, moved, and split lines, and evaluates matching accuracy using benchmark datasets. Developed for COMP 3110.

## Building and testing

Plain Java 17+ with Maven. JUnit 5 is the only dependency, and only for tests.

```
mvn test
```

All code is in `src/main/java/linetracker`. See [docs/data-model.md](docs/data-model.md) for the shared classes and the output format.
