package com.atlassian.bitbucket.linky.service.hosting;

import com.atlassian.bitbucket.linky.hosting.Hosting;
import com.intellij.util.containers.HashMap;
import com.intellij.util.xmlb.annotations.MapAnnotation;
import com.intellij.util.xmlb.annotations.Tag;

import java.util.Map;

import static java.util.stream.Collectors.toMap;

public class HostingRegistryState {
    @Tag("clouds")
    @MapAnnotation(surroundWithTag = false, surroundKeyWithTag = false, surroundValueWithTag = false, keyAttributeName = "hostname")
    private Map<String, HostingBean> clouds = new HashMap<>();

    @Tag("servers")
    @MapAnnotation(surroundWithTag = false, surroundKeyWithTag = false, surroundValueWithTag = false)
    private Map<BitbucketServerKeyBean, HostingBean> servers = new HashMap<>();

    public static HostingRegistryState with(Map<String, Hosting> clouds,
                                            Map<BitbucketServerKeyBean, Hosting> servers) {
        HostingRegistryState state = new HostingRegistryState();
        state.clouds = clouds.entrySet().stream()
                .collect(toMap(
                        Map.Entry::getKey,
                        e -> HostingBean.of(e.getValue())));
        state.servers = servers.entrySet().stream()
                .collect(toMap(
                        Map.Entry::getKey,
                        e -> HostingBean.of(e.getValue())));
        return state;
    }


    Map<String, Hosting> getConvertedClouds() {
        return convert(clouds);
    }

    Map<BitbucketServerKeyBean, Hosting> getConvertedServers() {
        return convert(servers);
    }

    private static <T> Map<T, Hosting> convert(Map<T, HostingBean> map) {
        return map.entrySet().stream()
                .collect(toMap(
                        Map.Entry::getKey,
                        e -> e.getValue().toHosting()));
    }
}
