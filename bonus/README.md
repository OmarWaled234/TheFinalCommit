# Identifying candidate bug-introducing changes

Place this bonus directory beside pom.xml. From the project root, with Python 3.8+, Git and a JDK 17+ on PATH, run the four controlled examples:

    python3 bonus/demo.py

The demo creates temporary Git repositories and deletes them afterward. Each output line shows the known introducing commit and the candidate returned. Short hashes vary between runs. To analyze a known fix in another local Git checkout, pass its directory, fixing revision, and repository-relative file path:

    python3 bonus/trace_fix.py /path/to/repository FIX_COMMIT path/to/file.java

The file must exist at the same path in the fix and its single parent. Output is CSV with the old line, new line(s), tracker classification, and candidate commit. A header alone means no candidate.

## Report section

Given a known bug-fixing commit and a file, we ran the project's Java line tracker on the parent and fixed versions. For each old line labeled MODIFIED or DELETED, we used Git blame on that line in the parent revision. This identifies the commit that last touched the pre-fix line. We report it as a candidate for human review. Multiple affected lines may implicate the same commit. The analysis skips additions, moves, unchanged lines, and splits. It does not model file renames across the fix or merge commits.

We evaluated four controlled Git histories. In each, a behavior check passed before the introducing commit, failed after introduction and after maintenance, and passed after the fix. We compared the reported commit IDs with the recorded introduction. An exact recovery required the set of reported candidates to contain only the known introduction.

| Fix scenario | Observed result |
|---|---|
| Correct an arithmetic expression after an unrelated comment shifted its line number | Recovered the introduction |
| Delete an extra arithmetic update after an unrelated comment shifted its line number | Recovered the introduction |
| Restore an omitted absolute-value operation by adding a line | No candidate |
| Correct an expression after a later commit added parentheses without fixing the bug | Reported the intervening maintenance commit |

The technique recovered the known introducing commit in two of four histories. The addition-only fix had no modified or deleted pre-fix line to trace. In the fourth history, blame correctly identified the last editor of the line, but the regression was already present before that edit. These deliberately constructed cases demonstrate behavior under specific conditions. Four examples do not establish accuracy on real project histories.
