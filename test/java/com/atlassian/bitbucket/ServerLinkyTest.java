package com.atlassian.bitbucket;

import com.atlassian.bitbucket.linky.BitbucketRepository;
import com.atlassian.bitbucket.linky.LinesSelection;
import com.atlassian.bitbucket.linky.LinkyFile;
import com.atlassian.bitbucket.linky.ServerLinky;
import com.atlassian.bitbucket.linky.blame.LineBlamer;
import com.atlassian.bitbucket.linky.hosting.BitbucketServer;
import com.atlassian.bitbucket.linky.repository.BitbucketRepositorySettings;
import com.google.common.collect.ImmutableList;
import com.intellij.dvcs.repo.Repository;
import com.intellij.mock.MockVirtualFile;
import kotlin.Pair;
import okhttp3.HttpUrl;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnit;
import org.mockito.junit.MockitoRule;

import java.net.URI;
import java.util.Collections;
import java.util.Optional;
import java.util.UUID;

import static org.hamcrest.Matchers.hasToString;
import static org.hamcrest.Matchers.is;
import static org.junit.Assert.assertThat;
import static org.mockito.Mockito.when;

public class ServerLinkyTest {
    @Rule
    public MockitoRule rule = MockitoJUnit.rule();

    @Mock
    private BitbucketRepositorySettings settings;
    @Mock
    private LineBlamer lineBlamer;
    @Mock
    private Repository repository;

    private LinkyFile linkyFile;
    private ServerLinky linky;

    @Before
    public void setUp() throws Exception {
        MockVirtualFile virtualFile = new MockVirtualFile("file");
        linkyFile = new LinkyFile(virtualFile, repository, "someRevision", "dir/file", lineBlamer);

        BitbucketServer hosting = new BitbucketServer(UUID.randomUUID(), HttpUrl.parse("http://example.com:1234/path").uri());
        BitbucketRepository.Server server = new BitbucketRepository.Server(repository, hosting, "someProject", "someSlug");
        linky = new ServerLinky(server, settings);

        when(lineBlamer.blameLine(linkyFile, 239)).thenReturn(null);
    }

    @Test
    public void testGetCommitViewUriWithLinesSelected() {
        when(lineBlamer.blameLine(linkyFile, 239)).thenReturn(new Pair<>("some/File", 405));

        URI commitUri = linky.getCommitViewUri("sha", linkyFile, 239);

        assertThat(commitUri, hasToString("http://example.com:1234/path/projects/someProject/repos/someSlug/commits/sha#some/File"));
    }

    @Test
    public void testGetCommitViewUriWithBranchReference() {
        URI commitUri = linky.getCommitViewUri("commit/ref", linkyFile, 239);

        assertThat(commitUri, hasToString("http://example.com:1234/path/projects/someProject/repos/someSlug/commits/commit%2Fref"));
    }

    @Test
    public void testGetCommitViewUriWithShaReference() {
        URI commitUri = linky.getCommitViewUri("abcdef", linkyFile, 239);

        assertThat(commitUri, hasToString("http://example.com:1234/path/projects/someProject/repos/someSlug/commits/abcdef"));
    }

    @Test
    public void testGetSourceViewUri() {
        URI sourceUri = linky.getSourceViewUri();

        assertThat(sourceUri, hasToString("http://example.com:1234/path/projects/someProject/repos/someSlug/browse"));
    }

    @Test
    public void testGetSourceViewUriForFile() {
        URI sourceUri = linky.getSourceViewUri(linkyFile, Collections.emptyList());

        assertThat(sourceUri, hasToString("http://example.com:1234/path/projects/someProject/repos/someSlug/browse/dir/file?at=someRevision"));
    }

    @Test
    public void testGetSourceViewUriForFileWithSelections() {
        URI sourceUri = linky.getSourceViewUri(linkyFile, ImmutableList.of(LinesSelection.of(1, 7), LinesSelection.of(239, 405)));

        assertThat(sourceUri, hasToString("http://example.com:1234/path/projects/someProject/repos/someSlug/browse/dir/file?at=someRevision#1-7,239-405"));
    }

    @Test
    public void testGetPullRequestUriWhenBranchAbsent() {
        when(repository.getCurrentBranchName()).thenReturn(null);

        Optional<URI> maybePullRequestUri = linky.getPullRequestUri();

        assertThat(maybePullRequestUri.isPresent(), is(false));
    }

    @Test
    public void testGetPullRequestUriWhenBranchPresent() {
        when(repository.getCurrentBranchName()).thenReturn("someBranch");

        Optional<URI> maybePullRequestUri = linky.getPullRequestUri();

        assertThat(maybePullRequestUri.isPresent(), is(true));
        maybePullRequestUri.ifPresent(url ->
                assertThat(url, hasToString("http://example.com:1234/path/projects/someProject/repos/someSlug/pull-requests?create&sourceBranch=someBranch")));
    }

    @Test
    public void testBranchNameEscaped() {
        when(repository.getCurrentBranchName()).thenReturn("branch#5><|.hello!&])({}@.@$&+_-`'\"");
        String encodedBranch = "branch%235%3E%3C%7C.hello!%26])(%7B%7D@.@$%26%2B_-%60%27%22";

        Optional<URI> maybePullRequestUri = linky.getPullRequestUri();

        assertThat(maybePullRequestUri.isPresent(), is(true));
        maybePullRequestUri.ifPresent(url ->
                assertThat(url, hasToString("http://example.com:1234/path/projects/someProject/repos/someSlug/pull-requests?create&sourceBranch=" + encodedBranch)));
    }
}
