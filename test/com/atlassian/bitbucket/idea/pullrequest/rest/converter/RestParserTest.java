package com.atlassian.bitbucket.idea.pullrequest.rest.converter;

import com.atlassian.bitbucket.idea.pullrequest.rest.*;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.Test;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.Date;

import static org.hamcrest.core.Is.is;
import static org.hamcrest.core.IsNull.notNullValue;
import static org.junit.Assert.assertThat;

public class RestParserTest {

    @Test
    public void testParseChangedFile() {
        JsonObject json = readJsonFromResource("changed-file.json");
        RestChangedFile restChangedFile = RestParser.parseChangedFile(json);

        assertThat(restChangedFile.getName(), is("DefaultGitCompareCommandFactoryTest.java"));
        assertThat(restChangedFile.getRelativePath(), is("plugins/git/src/test/java/com/atlassian/stash/internal/scm/git/DefaultGitCompareCommandFactoryTest.java"));
        assertThat(restChangedFile.getChangeType(), is("MODIFY"));
        assertThat(restChangedFile.getActiveCommentsNumber(), is(3));
        assertThat(restChangedFile.getOrphanedCommentsNUmber(), is(1));
    }

    @Test
    public void testParseComment() {
        JsonObject json = readJsonFromResource("comment.json");
        RestComment restComment = RestParser.parseComment(json);

        assertThat(restComment.getId(), is(131668L));
        assertThat(restComment.getVersion(), is(8));
        assertThat(restComment.getText(), is("IDEA misunderstands the generics here and shows an error on the `thenReturn`"));

        RestUser author = restComment.getAuthor();
        assertThat(author, is(notNullValue()));
        assertThat(author.getName(), is("bturner"));
        assertThat(author.getSlug(), is("bturner"));
        assertThat(author.getDisplayName(), is("Bryan Turner"));
        assertThat(author.getLink(), is("https://stash.dev.internal.atlassian.com/users/bturner"));

        assertThat(restComment.getCreatedDate(), is(new Date(1449528407000L)));
        assertThat(restComment.getUpdatedDate(), is(new Date(1449528409000L)));

        assertThat(restComment.getReplies(), is(notNullValue()));
        assertThat(restComment.getReplies().isEmpty(), is(true));

        RestCommentAnchor anchor = restComment.getAnchor();
        assertThat(anchor, is(notNullValue()));
        assertThat(anchor.getFileType(), is("TO"));
        assertThat(anchor.getLine(), is(38));
        assertThat(anchor.getPath(), is("plugins/git/src/test/java/com/atlassian/stash/internal/scm/git/pull/task/PullRequestTaskListenerTest.java"));

        assertThat(restComment.isEditable(), is(false));
        assertThat(restComment.isDeletable(), is(true));
    }

    @Test
    public void testParsePullRequest() {
        JsonObject json = readJsonFromResource("pull-request.json");
        RestPullRequest restPullRequest = RestParser.parsePullRequest(json);

        assertThat(restPullRequest.getId(), is(2L));
    }

    @Test
    public void testParseUser() {
        JsonObject json = readJsonFromResource("user.json");
        RestUser restUser = RestParser.parseUser(json);

        assertThat(restUser.getName(), is("dpenkin"));
        assertThat(restUser.getDisplayName(), is("Daniil Penkin"));
        assertThat(restUser.getSlug(), is("dpenkin"));
        assertThat(restUser.getLink(), is("https://stash.dev.internal.atlassian.com/users/dpenkin"));
    }

    protected JsonObject readJsonFromResource(String resourcePath) {
        JsonParser parser = new JsonParser();
        Class clazz = getClass();
        InputStream resourceAsStream = clazz.getResourceAsStream(resourcePath);
        if (resourceAsStream == null) {
            throw new IllegalStateException(String.format("Resource '%s' not found for class '%s'", resourcePath, clazz.getName()));
        }
        return parser.parse(new BufferedReader(new InputStreamReader(resourceAsStream))).getAsJsonObject();
    }
}