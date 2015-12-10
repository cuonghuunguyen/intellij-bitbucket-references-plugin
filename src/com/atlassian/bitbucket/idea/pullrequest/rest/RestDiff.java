package com.atlassian.bitbucket.idea.pullrequest.rest;

import com.google.common.base.Function;
import com.google.common.base.Predicate;
import com.google.common.collect.FluentIterable;

import java.util.ArrayList;
import java.util.List;

public class RestDiff {
    private List<Diff> diffs;

    public List<RestComment> getComments() {
        ArrayList<RestComment> comments = new ArrayList<RestComment>();

        if (diffs != null) {
            for (final Diff diff : diffs) {
                List<RestComment> diffComments = diff.lineComments;
                if (diffComments != null) {
                    for (Hunk hunk : diff.hunks) {
                        for (final Segment segment : hunk.segments) {
                            for (final Line line : segment.lines) {
                                final List<Long> commentIds = line.commentIds;
                                comments.addAll(FluentIterable.from(diffComments)
                                        .filter(new Predicate<RestComment>() {
                                            @Override
                                            public boolean apply(RestComment restComment) {
                                                return commentIds != null && commentIds.contains(restComment.getId());
                                            }
                                        })
                                        .transform(new Function<RestComment, RestComment>() {
                                            @Override
                                            public RestComment apply(RestComment restComment) {
                                                RestCommentAnchor anchor = RestCommentAnchor.build(
                                                        line.destination,
                                                        "TO",
                                                        segment.type,
                                                        diff.getRelativeFilePath());
                                                restComment.setAnchor(anchor);
                                                return restComment;
                                            }
                                        })
                                        .toList());
                            }
                        }
                    }
                }
            }
        }

        return comments;
    }

    private static class Diff {
        private Destination destination;
        private List<Hunk> hunks;
        private List<RestComment> lineComments;

        public String getRelativeFilePath() {
            return destination == null ? null : destination.toString;
        }
    }

    private static class Destination {
        private String toString;
    }

    private static class Hunk {
        private List<Segment> segments;
    }

    private static class Segment {
        private String type;
        private List<Line> lines;
    }

    private static class Line {
        private int source;
        private int destination;
        private List<Long> commentIds;
    }
}
