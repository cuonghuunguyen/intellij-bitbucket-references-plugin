package com.atlassian.bitbucket;

import com.atlassian.bitbucket.linky.BitbucketRepository;
import com.atlassian.bitbucket.linky.CloudLinky;
import com.atlassian.bitbucket.linky.LinesSelection;
import com.atlassian.bitbucket.linky.LinkyFile;
import com.atlassian.bitbucket.linky.blame.LineBlamer;
import com.atlassian.bitbucket.linky.hosting.BitbucketCloud;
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

public class CloudLinkyTest {
    @Rule
    public MockitoRule rule = MockitoJUnit.rule();

    @Mock
    private BitbucketRepositorySettings settings;
    @Mock
    private LineBlamer lineBlamer;
    @Mock
    private Repository repository;

    private LinkyFile linkyFile;
    private CloudLinky linky;

    @Before
    public void setUp() throws Exception {
        MockVirtualFile virtualFile = new MockVirtualFile("file");
        linkyFile = new LinkyFile(virtualFile, repository, "someRevision", "dir/file", lineBlamer);

        BitbucketCloud hosting = new BitbucketCloud(UUID.randomUUID(), HttpUrl.parse("http://example.com:1234/path").uri());
        BitbucketRepository.Cloud cloud = new BitbucketRepository.Cloud(repository, hosting, "someOwner", "someSlug");
        linky = new CloudLinky(cloud, settings);

        when(lineBlamer.blameLine(linkyFile, 239)).thenReturn(null);
    }

    @Test
    public void testGetCommitViewUriWithLinesSelected() {
        when(lineBlamer.blameLine(linkyFile, 239)).thenReturn(new Pair<>("some/File", 405));

        URI commitUri = linky.getCommitViewUri("sha", linkyFile, 239);

        assertThat(commitUri, hasToString("http://example.com:1234/path/someOwner/someSlug/commits/sha#Lsome/FileT405"));
    }

    // TODO this doesn't actually work in Cloud, should be commits/branch/commit%2Fref
    @Test
    public void testGetCommitViewUriWithBranchReference() {
        URI commitUri = linky.getCommitViewUri("branch-name", linkyFile, 239);

        assertThat(commitUri, hasToString("http://example.com:1234/path/someOwner/someSlug/commits/branch-name"));
    }

    @Test
    public void testGetCommitViewUriWithShaReference() {
        URI commitUri = linky.getCommitViewUri("abcdef", linkyFile, 239);

        assertThat(commitUri, hasToString("http://example.com:1234/path/someOwner/someSlug/commits/abcdef"));
    }

    @Test
    public void testGetSourceViewUri() {
        URI sourceUri = linky.getSourceViewUri();

        assertThat(sourceUri, hasToString("http://example.com:1234/path/someOwner/someSlug/src"));
    }

    @Test
    public void testGetSourceViewUriForFile() {
        URI sourceUri = linky.getSourceViewUri(linkyFile, Collections.emptyList());

        assertThat(sourceUri, hasToString("http://example.com:1234/path/someOwner/someSlug/src/someRevision/dir/file"));
    }

    @Test
    public void testGetSourceViewUriForFileWithSelections() {
        URI sourceUri = linky.getSourceViewUri(linkyFile, ImmutableList.of(LinesSelection.of(1, 7), LinesSelection.of(239, 405)));

        assertThat(sourceUri, hasToString("http://example.com:1234/path/someOwner/someSlug/src/someRevision/dir/file#file-1:7,239:405"));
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
        maybePullRequestUri.ifPresent(uri ->
                assertThat(uri, hasToString("http://example.com:1234/path/someOwner/someSlug/pull-requests/new?source=someBranch")));
    }

    @Test
    public void testBranchNameEscaped() {
        when(repository.getCurrentBranchName()).thenReturn("branch#5><|.hello!&])({}@.@$&+_-`'\"");
        String encodedBranch = "branch%235%3E%3C%7C.hello!%26])(%7B%7D@.@$%26%2B_-%60%27%22";

        Optional<URI> maybePullRequestUri = linky.getPullRequestUri();

        assertThat(maybePullRequestUri.isPresent(), is(true));
        maybePullRequestUri.ifPresent(url ->
                assertThat(url, hasToString("http://example.com:1234/path/someOwner/someSlug/pull-requests/new?source=" + encodedBranch)));
    }
}
