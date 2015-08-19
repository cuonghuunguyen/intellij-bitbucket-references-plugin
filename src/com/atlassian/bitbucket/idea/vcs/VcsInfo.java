package com.atlassian.bitbucket.idea.vcs;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class VcsInfo {

    public static final VcsInfo UNSUPPORTED = new VcsInfo(Hosting.UNSUPPORTED, Type.UNKNOWN, null);
    @NotNull
    private final Hosting hosting;
    @NotNull
    private final Type type;
    @Nullable
    private final String url;
    public VcsInfo(Hosting hosting, Type type, String url) {
        this.hosting = hosting;
        this.type = type;
        this.url = url;
    }

    public Hosting getHosting() {
        return hosting;
    }

    public Type getType() {
        return type;
    }

    public String getRepositoryUrl() {
        return url;
    }

    public boolean isSupported() {
        return hosting != Hosting.UNSUPPORTED && type != Type.UNKNOWN;
    }

    public enum Hosting {CLOUD, SERVER, UNSUPPORTED;}

    public enum Type {GIT, HG, UNKNOWN}

}
