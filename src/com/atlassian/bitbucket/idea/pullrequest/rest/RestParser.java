package com.atlassian.bitbucket.idea.pullrequest.rest;

import com.google.gson.*;
import org.jetbrains.annotations.NotNull;

import java.lang.reflect.Type;
import java.util.Date;

public class RestParser {

    private static final Gson gson = initGson();

    public static RestChangedFile parseChangedFile(JsonObject jsonObject) {
        return gson.fromJson(jsonObject, RestChangedFile.class);
    }

    public static RestComment parseComment(JsonObject jsonObject) {
        return gson.fromJson(jsonObject, RestComment.class);
    }

    public static RestPullRequest parsePullRequest(JsonObject jsonObject) {
        return gson.fromJson(jsonObject, RestPullRequest.class);
    }

    public static RestUser parseUser(JsonObject jsObject) {
        return gson.fromJson(jsObject, RestUser.class);
    }

    @NotNull
    private static Gson initGson() {
        GsonBuilder builder = new GsonBuilder();

        // Register an adapter to manage the date types as long values
        builder.registerTypeAdapter(Date.class, new JsonDeserializer<Date>() {
            @Override
            public Date deserialize(JsonElement json, Type type, JsonDeserializationContext ctx) throws JsonParseException {
                return new Date(json.getAsJsonPrimitive().getAsLong());
            }
        });

        return builder.create();
    }
}
