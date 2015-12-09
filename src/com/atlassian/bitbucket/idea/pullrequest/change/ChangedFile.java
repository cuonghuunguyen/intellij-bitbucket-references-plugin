package com.atlassian.bitbucket.idea.pullrequest.change;

import com.atlassian.bitbucket.idea.pullrequest.comment.CommentsProvider;

/**
 * Represents one changed file of the Pull Request:
 *
 * {
 *     "contentId": "15f4445ec5ef688d24c1344dec86bb7b6775b940",
 *     "executable": false,
 *     "fromContentId": "4f79c8d0cadc382b81729369bfe1fc8b2439fa07",
 *     "links": {
 *         "self": [
 *             null
 *         ]
 *     },
 *     "nodeType": "FILE",
 *     "path": {
 *         "components": [
 *             "plugins",
 *             "git",
 *             "src",
 *             "test",
 *             "java",
 *             "com",
 *             "atlassian",
 *             "stash",
 *             "internal",
 *             "scm",
 *             "git",
 *             "DefaultGitCompareCommandFactoryTest.java"
 *         ],
 *         "extension": "java",
 *         "name": "DefaultGitCompareCommandFactoryTest.java",
 *         "parent": "plugins/git/src/test/java/com/atlassian/stash/internal/scm/git",
 *         "toString": "plugins/git/src/test/java/com/atlassian/stash/internal/scm/git/DefaultGitCompareCommandFactoryTest.java"
 *     },
 *     "percentUnchanged": -1,
 *     "properties": {
 *         "activeComments": 3,
 *         "orphanedComments": 1
 *     },
 *     "srcExecutable": false,
 *     "type": "MODIFY"
 * }
 */
public interface ChangedFile extends CommentsProvider {

    enum ChangeType {
        ADD,
        DELETE,
        MODIFY
    }

    int getActiveCommentsNumber();

    ChangeType getChangeType();

    String getName();

    int getOrphanedCommentsNumber();

    String getRelativePath();
}
