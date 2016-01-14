package com.atlassian.bitbucket.linky.service.hosting;

import com.atlassian.bitbucket.linky.util.UriScheme;
import com.intellij.util.xmlb.annotations.Tag;

import java.util.Locale;
import java.util.Objects;

public class BitbucketServerKeyBean {
    @Tag
    private UriScheme scheme;
    @Tag
    private String host;
    @Tag
    private int port;
    @Tag
    private String path;

    public static BitbucketServerKeyBean of(UriScheme scheme, String host, int port, String path) {
        BitbucketServerKeyBean bitbucketServerKeyBean = new BitbucketServerKeyBean();
        bitbucketServerKeyBean.scheme = scheme;
        bitbucketServerKeyBean.host = host.toLowerCase(Locale.ROOT);
        bitbucketServerKeyBean.port = port;
        bitbucketServerKeyBean.path = path.toLowerCase(Locale.ROOT);
        return bitbucketServerKeyBean;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        BitbucketServerKeyBean that = (BitbucketServerKeyBean) o;
        return port == that.port &&
                Objects.equals(host, that.host) &&
                Objects.equals(path, that.path);
    }

    @Override
    public int hashCode() {
        return Objects.hash(host, port, path);
    }
}
