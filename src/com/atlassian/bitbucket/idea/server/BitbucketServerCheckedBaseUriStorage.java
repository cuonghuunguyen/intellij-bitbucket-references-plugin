package com.atlassian.bitbucket.idea.server;

import com.atlassian.bitbucket.idea.Constants;
import com.intellij.ide.util.PropertiesComponent;
import com.intellij.openapi.diagnostic.Logger;
import org.jetbrains.annotations.NotNull;

import java.net.URI;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/*package-local*/ class BitbucketServerCheckedBaseUriStorage {
    private static final String PLUGIN_KEY = "com.atlassian.bitbucket.references";
    private static final String BBS_URIS_KEY = PLUGIN_KEY + ".server.uris";

    private static final Logger log = Logger.getInstance(Constants.LOGGER_NAME);

    @NotNull
    public Map<String, URI> getCheckedBitbucketServerUriMap() {
        PropertiesComponent propertiesComponent = PropertiesComponent.getInstance();
        String serializedUris = propertiesComponent.getValue(BBS_URIS_KEY);

        if (serializedUris == null) {
            log.debug("No global serialized URIs defined yet");
            return Collections.emptyMap();
        }
        log.debug(String.format("Loaded global serialized URIs '%s'", serializedUris));

        String[] split = serializedUris.split(";");
        if (split.length % 2 != 0) {
            // invalid record, discard
            log.warn(String.format("Discarding invalid global serialized URIs value '%s'", serializedUris));
            propertiesComponent.unsetValue(BBS_URIS_KEY);
            return Collections.emptyMap();
        }

        Map<String, URI> uriMap = new HashMap<String, URI>();
        for (int i = 0; i < split.length; i += 2) {
            uriMap.put(split[i], URI.create(split[i + 1]));
        }

        log.debug(String.format("Loaded resolved key->URI cache '%s'", uriMap));
        return uriMap;
    }

    public void setCheckedUri(@NotNull String key, @NotNull URI uri) {
        Map<String, URI> updatedMap = new HashMap<String, URI>(getCheckedBitbucketServerUriMap());
        updatedMap.put(key, uri);
        saveBitbucketServerUriMap(updatedMap);
    }

    private void saveBitbucketServerUriMap(@NotNull Map<String, URI> uriMap) {
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, URI> entry : uriMap.entrySet()) {
            sb.append(entry.getKey()).append(";").append(entry.getValue()).append(";");
        }
        String serializedMap = sb.toString();

        log.debug(String.format("Saving resolved key->URI cache '%s', serialized as '%s'", uriMap, serializedMap));
        PropertiesComponent propertiesComponent = PropertiesComponent.getInstance();
        propertiesComponent.setValue(BBS_URIS_KEY, serializedMap);
    }

}
