package com.atlassian.bitbucket.idea.rest;

import com.google.gson.JsonObject;

import java.io.IOException;

public interface RestClient {

    JsonObject get(String path) throws IOException;

    void post(String path, String jsonBody) throws IOException;
}
