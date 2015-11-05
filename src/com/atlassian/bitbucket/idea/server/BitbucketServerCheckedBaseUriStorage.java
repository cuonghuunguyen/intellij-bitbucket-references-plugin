package com.atlassian.bitbucket.idea.server;

import com.atlassian.bitbucket.idea.Constants;
import com.intellij.ide.util.PropertiesComponent;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URI;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/*package-local*/ class BitbucketServerCheckedBaseUriStorage {

    public static final Logger log = LoggerFactory.getLogger(Constants.LOGGER_NAME);
    private static final String PLUGIN_KEY = "com.atlassian.bitbucket.references";
    private static final String BBS_URIS_KEY = PLUGIN_KEY + ".server.uris";

    @NotNull
    public Map<String, URI> getCheckedBitbucketServerUriMap() {
        PropertiesComponent propertiesComponent = PropertiesComponent.getInstance();
        String serializedUris = propertiesComponent.getValue(BBS_URIS_KEY);

        if (serializedUris == null) {
            log.info("No global serialized URIs found");
            return Collections.emptyMap();
        }
        log.debug("Loaded global serialized URIs '{}'", serializedUris);

        String[] split = serializedUris.split(";");
        if (split.length % 2 != 0) {
            // invalid record, discard
            log.warn("Discarding invalid global serialized URIs value '{}'", serializedUris);
            propertiesComponent.unsetValue(BBS_URIS_KEY);
            return Collections.emptyMap();
        }

        Map<String, URI> uriMap = new HashMap<String, URI>();
        for (int i = 0; i < split.length; i += 2) {
            uriMap.put(split[i], URI.create(split[i + 1]));
        }

        log.info("Loaded resolved key->URI cache '{}'", uriMap);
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

        log.info("Saving resolved key->URI cache '{}', serialized as '{}'", uriMap, serializedMap);
        PropertiesComponent propertiesComponent = PropertiesComponent.getInstance();
        propertiesComponent.setValue(BBS_URIS_KEY, serializedMap);
    }

}
