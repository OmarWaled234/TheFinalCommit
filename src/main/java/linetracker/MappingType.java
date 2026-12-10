package linetracker;

/** What happened to a line between the old and the new file. */
public enum MappingType {
    UNCHANGED, // same text, same place
    MOVED,     // same text, different place
    MODIFIED,  // text was edited
    SPLIT,     // one old line became several new lines
    DELETED,   // old line is gone (no new lines)
    ADDED      // new line that was not in the old file (no old line)
}
