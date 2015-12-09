package com.atlassian.bitbucket.idea.pullrequest;

import java.net.URI;

/**
 * Represents the commentator (so far):
 *
 * "author": {
 *     "name": "dpenkin",
 *     "emailAddress": "dpenkin@atlassian.com",
 *     "id": 59458,
 *     "displayName": "Daniil Penkin",
 *     "active": true,
 *     "slug": "dpenkin",
 *     "type": "NORMAL",
 *     "links": {
 *         "self": [
 *             {
 *                 "href": "https://stash.dev.internal.atlassian.com/users/dpenkin"
 *             }
 *         ]
 *     }
 * }
 *
 */
public interface BitbucketUser {

    String getDisplayName();

    String getSlug();

    URI getUserUrl();

    URI getAvatarUrl(int avatarSize);
}
