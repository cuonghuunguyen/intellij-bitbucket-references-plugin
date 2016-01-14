package com.atlassian.bitbucket.linky.service.hosting;

import com.intellij.util.xmlb.annotations.Tag;

import java.util.Objects;
import java.util.Optional;

public class BitbucketServerKeyBean {
    private String host;
    private int port;
    private String path;

    public static BitbucketServerKeyBean of(String host, Optional<Integer> port, Optional<String> path) {
        BitbucketServerKeyBean bitbucketServerKeyBean = new BitbucketServerKeyBean();
        bitbucketServerKeyBean.setHost(host);
        bitbucketServerKeyBean.setPort(port.orElse(-1));
        bitbucketServerKeyBean.setPath(path.orElse(""));
        return bitbucketServerKeyBean;
    }

    @Tag("host")
    public String getHost() {
        return host;
    }

    public void setHost(String host) {
        this.host = host;
    }

    @Tag("port")
    public int getPort() {
        return port;
    }

    public void setPort(int port) {
        this.port = port;
    }

    @Tag("path")
    public String getPath() {
        return path;
    }

    public void setPath(String path) {
        this.path = path;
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
