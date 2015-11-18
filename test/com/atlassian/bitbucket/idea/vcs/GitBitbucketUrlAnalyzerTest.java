package com.atlassian.bitbucket.idea.vcs;

import com.atlassian.bitbucket.idea.BitbucketRemoteInfo;
import com.atlassian.bitbucket.idea.server.BitbucketServerChecker;
import org.junit.Before;
import org.junit.Test;

import java.net.URI;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

public class GitBitbucketUrlAnalyzerTest {
    public static final URI CLOUD_PROJECT_URI_STRING = URI.create("https://bitbucket.org/atlas/some-project/");
    public static final URI STAGING_CLOUD_PROJECT_URI_STRING = URI.create("https://staging.bitbucket.org/atlas/some-project/");
    public static final String SERVER_HOST = "some-host.com";
    public static final String SERVER_APP_PATH = "/some/path";

    private GitBitbucketUrlAnalyzer gitBitbucketUrlAnalyzer;
    private BitbucketServerChecker serverChecker;

    @Before
    public void setUp() throws Exception {
        serverChecker = mock(BitbucketServerChecker.class);
        gitBitbucketUrlAnalyzer = new GitBitbucketUrlAnalyzer(serverChecker);
    }

    @Test
    public void testCloudHttp() {
        BitbucketRemoteInfo remoteInfo = gitBitbucketUrlAnalyzer.getRemoteInfo("http://user@bitbucket.org/atlas/some-project.git");
        URI baseBitbucketUri = getNotNullBaseUri(remoteInfo);
        assertEquals(CLOUD_PROJECT_URI_STRING, baseBitbucketUri);
    }

    @Test
    public void testCloudHttps() {
        BitbucketRemoteInfo remoteInfo = gitBitbucketUrlAnalyzer.getRemoteInfo("https://user@bitbucket.org/atlas/some-project.git");
        URI baseBitbucketUri = getNotNullBaseUri(remoteInfo);
        assertEquals(CLOUD_PROJECT_URI_STRING, baseBitbucketUri);
    }

    @Test
    public void testCloudSsh() {
        BitbucketRemoteInfo remoteInfo = gitBitbucketUrlAnalyzer.getRemoteInfo("ssh://git@bitbucket.org:atlas/some-project.git");
        URI baseBitbucketUri = getNotNullBaseUri(remoteInfo);
        assertEquals(CLOUD_PROJECT_URI_STRING, baseBitbucketUri);
    }

    @Test
    public void testCloudSshWithoutScheme() {
        BitbucketRemoteInfo remoteInfo = gitBitbucketUrlAnalyzer.getRemoteInfo("git@bitbucket.org:atlas/some-project.git");
        URI baseBitbucketUri = getNotNullBaseUri(remoteInfo);
        assertEquals(CLOUD_PROJECT_URI_STRING, baseBitbucketUri);
    }

    @Test
    public void testCloudSshWithoutSuffix() {
        BitbucketRemoteInfo remoteInfo = gitBitbucketUrlAnalyzer.getRemoteInfo("ssh://git@bitbucket.org:atlas/some-project");
        URI baseBitbucketUri = getNotNullBaseUri(remoteInfo);
        assertEquals(CLOUD_PROJECT_URI_STRING, baseBitbucketUri);
    }

    @Test
    public void testCloudSshWithoutSchemeWithCustomUser() {
        BitbucketRemoteInfo remoteInfo = gitBitbucketUrlAnalyzer.getRemoteInfo("git-staging@bitbucket.org:atlas/some-project");
        URI baseBitbucketUri = getNotNullBaseUri(remoteInfo);
        assertEquals(CLOUD_PROJECT_URI_STRING, baseBitbucketUri);
    }

    @Test
    public void testCloudSshWithoutSchemeWithCustomUserAndSubdomain() {
        BitbucketRemoteInfo remoteInfo = gitBitbucketUrlAnalyzer.getRemoteInfo("git-staging@staging.bitbucket.org:atlas/some-project");
        URI baseBitbucketUri = getNotNullBaseUri(remoteInfo);
        assertEquals(STAGING_CLOUD_PROJECT_URI_STRING, baseBitbucketUri);
    }

    @Test
    public void testCloudSshWithSubdomain() {
        BitbucketRemoteInfo remoteInfo = gitBitbucketUrlAnalyzer.getRemoteInfo("git@staging.bitbucket.org:atlas/some-project");
        URI baseBitbucketUri = getNotNullBaseUri(remoteInfo);
        assertEquals(STAGING_CLOUD_PROJECT_URI_STRING, baseBitbucketUri);
    }

    @Test
    public void testServerHttp() {
        gitBitbucketUrlAnalyzer.getRemoteInfo("http://user@some-host.com/atlas/some-project.git");
        verify(serverChecker).getBitbucketServerUriIfExists(
                BitbucketServerChecker.Scheme.HTTP,
                SERVER_HOST,
                -1,
                "");
    }

    @Test
    public void testServerHttpWithoutSuffix() {
        gitBitbucketUrlAnalyzer.getRemoteInfo("http://user@some-host.com/atlas/some-project");
        verify(serverChecker).getBitbucketServerUriIfExists(
                BitbucketServerChecker.Scheme.HTTP,
                SERVER_HOST,
                -1,
                "");
    }

    @Test
    public void testServerHttpWithAppPath() {
        gitBitbucketUrlAnalyzer.getRemoteInfo("http://git@some-host.com/some/path/atlas/some-project.git");
        verify(serverChecker).getBitbucketServerUriIfExists(
                BitbucketServerChecker.Scheme.HTTP,
                SERVER_HOST,
                -1,
                SERVER_APP_PATH);
    }

    @Test
    public void testServerHttpWithPortAndAppPath() {
        gitBitbucketUrlAnalyzer.getRemoteInfo("http://git@some-host.com:7999/some/path/atlas/some-project.git");
        verify(serverChecker).getBitbucketServerUriIfExists(
                BitbucketServerChecker.Scheme.HTTP,
                SERVER_HOST,
                7999,
                SERVER_APP_PATH);
    }

    @Test
    public void testServerHttps() {
        gitBitbucketUrlAnalyzer.getRemoteInfo("https://git@some-host.com/atlas/some-project.git");
        verify(serverChecker).getBitbucketServerUriIfExists(
                BitbucketServerChecker.Scheme.HTTPS,
                SERVER_HOST,
                -1,
                "");
    }

    @Test
    public void testServerSsh() {
        gitBitbucketUrlAnalyzer.getRemoteInfo("ssh://git@some-host.com/atlas/some-project.git");
        verify(serverChecker).getBitbucketServerUriIfExists(
                BitbucketServerChecker.Scheme.SSH,
                SERVER_HOST,
                -1,
                "");
    }

    @Test
    public void testServerSshWithoutScheme() {
        gitBitbucketUrlAnalyzer.getRemoteInfo("git@some-host.com/atlas/some-project.git");
        verify(serverChecker).getBitbucketServerUriIfExists(
                BitbucketServerChecker.Scheme.SSH,
                SERVER_HOST,
                -1,
                "");
    }

    @Test
    public void testServerSshWithoutSchemeWithCustomUser() {
        gitBitbucketUrlAnalyzer.getRemoteInfo("user@some-host.com/atlas/some-project.git");
        verify(serverChecker).getBitbucketServerUriIfExists(
                BitbucketServerChecker.Scheme.SSH,
                SERVER_HOST,
                -1,
                "");
    }

    @Test
    public void testServerSshWithoutSuffix() {
        gitBitbucketUrlAnalyzer.getRemoteInfo("ssh://git@some-host.com/atlas/some-project");
        verify(serverChecker).getBitbucketServerUriIfExists(
                BitbucketServerChecker.Scheme.SSH,
                SERVER_HOST,
                -1,
                "");
    }

    @Test
    public void testServerSshWithAndAppPath() {
        gitBitbucketUrlAnalyzer.getRemoteInfo("ssh://git@some-host.com/some/path/atlas/some-project.git");
        verify(serverChecker).getBitbucketServerUriIfExists(
                BitbucketServerChecker.Scheme.SSH,
                SERVER_HOST,
                -1,
                SERVER_APP_PATH);
    }

    @Test
    public void testServerSshWithPortAndAppPath() {
        gitBitbucketUrlAnalyzer.getRemoteInfo("ssh://git@some-host.com:1234/some/path/atlas/some-project.git");
        verify(serverChecker).getBitbucketServerUriIfExists(
                BitbucketServerChecker.Scheme.SSH,
                SERVER_HOST,
                1234,
                SERVER_APP_PATH);
    }

    private URI getNotNullBaseUri(BitbucketRemoteInfo remoteInfo) {
        assertNotNull("remote info should not be null", remoteInfo);
        URI baseBitbucketUri = remoteInfo.getBaseBitbucketUri();
        assertNotNull("cloud URI should not be null", baseBitbucketUri);
        return baseBitbucketUri;
    }
}