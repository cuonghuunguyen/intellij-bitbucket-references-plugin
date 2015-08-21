package com.atlassian.bitbucket.idea;

public class LinesSelection {
    private final int firstLineNumber;
    private final int lastLineNumber;

    private LinesSelection(int firstLineNumber, int lastLineNumber) {
        this.firstLineNumber = firstLineNumber;
        this.lastLineNumber = lastLineNumber;
    }

    private LinesSelection(int firstLineNumber, int lastLineNumber) {
        this.firstLineNumber = firstLineNumber;
        this.lastLineNumber = lastLineNumber;
    }

    public static LinesSelection of(int firstLineNumber, int lastLineNumber) {
        return new LinesSelection(firstLineNumber, lastLineNumber);
    }

    public int getFirstLineNumber() {
        return firstLineNumber;
    }

    public int getLastLineNumber() {
        return lastLineNumber;
    }
}
