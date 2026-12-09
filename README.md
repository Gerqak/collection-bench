# Collection Bench

A small console project that compares adding, searching, removing, and indexed access in `ArrayList`, `LinkedList`, `HashSet`, and `TreeSet`. It can generate integers, doubles, people, colors, books, or points, and print results or save them to `result.csv`.

## Requirements

- JDK 8 or newer
- No external libraries

## Build, test, and run

From this directory:

```sh
mkdir -p out
javac -d out CollectionBench.java tests/CollectionBenchTest.java
java -cp out CollectionBenchTest
java -cp out CollectionBench
```
