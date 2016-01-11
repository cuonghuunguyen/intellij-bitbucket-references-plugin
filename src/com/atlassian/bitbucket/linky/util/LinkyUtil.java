package com.atlassian.bitbucket.linky.util;

import com.atlassian.bitbucket.idea.LinesSelection;

import java.util.List;

import static java.util.stream.Collectors.joining;

public class LinkyUtil {

    private LinkyUtil() {
        throw new UnsupportedOperationException(getClass().getSimpleName() + " only contains static utility methods " +
                "and should not be instantiated.");
    }

    public static String collectLinesSelections(List<LinesSelection> linesSelections,
                                                CharSequence prefix,
                                                CharSequence selectionsDelimiter,
                                                CharSequence intervalSymbol) {
        return linesSelections.stream()
                .map(selection -> {
                    int start = selection.getFirstLineNumber();
                    int end = selection.getLastLineNumber();
                    if (start < end) {
                        return String.format("%d%s%d", start, intervalSymbol, end);
                    }
                    return String.valueOf(start);
                })
                .distinct()
                .collect(joining(selectionsDelimiter, prefix, ""));
    }
}
