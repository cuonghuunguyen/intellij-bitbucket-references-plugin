package com.atlassian.bitbucket.linky.util;

public enum Scheme {
    HTTP("http"),
    HTTPS("https"),
    SSH("ssh");

    private final String presentation;

    Scheme(String presentation) {
        this.presentation = presentation;
    }

    public static Scheme forName(String presentation) {
        for (Scheme type : values()) {
            if (type.presentation.equals(presentation)) {
                return type;
            }
        }
        throw new IllegalArgumentException("Unknown connection scheme " + presentation);
    }

    @Override
    public String toString() {
        return presentation;
    }
}