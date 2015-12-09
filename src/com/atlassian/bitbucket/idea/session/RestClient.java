package com.atlassian.bitbucket.idea.session;

import com.google.gson.JsonObject;

import java.io.IOException;

public interface RestClient {

    JsonObject get(String path) throws IOException;
}
