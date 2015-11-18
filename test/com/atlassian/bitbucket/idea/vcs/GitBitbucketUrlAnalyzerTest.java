package com.atlassian.bitbucket.idea.vcs;

import com.atlassian.bitbucket.idea.BitbucketRemoteInfo;
import com.atlassian.bitbucket.idea.server.BitbucketServerChecker;
import org.junit.Before;
import org.junit.Test;

import java.net.URI;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.mockito.Mockito.mock;

public class GitBitbucketUrlAnalyzerTest {
    public static final URI CLOUD_PROJECT_URI_STRING = URI.create("https://bitbucket.org/atlas/some-project/");
    public static final URI STAGING_CLOUD_PROJECT_URI_STRING = URI.create("https://staging.bitbucket.org/atlas/some-project/");

    private GitBitbucketUrlAnalyzer gitBitbucketUrlAnalyzer;
    private BitbucketServerChecker serverChecker;

    @Before
    public void setUp() throws Exception {
        serverChecker = mock(BitbucketServerChecker.class);
        gitBitbucketUrlAnalyzer = new GitBitbucketUrlAnalyzer(serverChecker);
    }

    @Test
    public void testCloudHttpsWithSuffix() {
        BitbucketRemoteInfo remoteInfo = gitBitbucketUrlAnalyzer.getRemoteInfo("https://dpenkin@bitbucket.org/atlas/some-project.git");
        URI baseBitbucketUri = getNotNullBaseUri(remoteInfo);
        assertEquals(CLOUD_PROJECT_URI_STRING, baseBitbucketUri);
    }

    @Test
    public void testCloudSshFull() {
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
    public void testCloudSshWithSubdomain() {
        BitbucketRemoteInfo remoteInfo = gitBitbucketUrlAnalyzer.getRemoteInfo("git@staging.bitbucket.org:atlas/some-project");
        URI baseBitbucketUri = getNotNullBaseUri(remoteInfo);
        assertEquals(STAGING_CLOUD_PROJECT_URI_STRING, baseBitbucketUri);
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

    private URI getNotNullBaseUri(BitbucketRemoteInfo remoteInfo) {
        assertNotNull("remote info should not be null", remoteInfo);
        URI baseBitbucketUri = remoteInfo.getBaseBitbucketUri();
        assertNotNull("cloud URI should not be null", baseBitbucketUri);
        return baseBitbucketUri;
    }
}