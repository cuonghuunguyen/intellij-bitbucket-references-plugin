package com.atlassian.bitbucket.idea.configuration;

import com.intellij.ide.passwordSafe.PasswordSafe;
import com.intellij.ide.passwordSafe.PasswordSafeException;
import com.intellij.openapi.components.*;
import com.intellij.openapi.diagnostic.Logger;
import com.intellij.util.xmlb.XmlSerializerUtil;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

@State(name = "BitbucketSettings",
        storages = {
                @Storage(file = StoragePathMacros.APP_CONFIG + "/bitbucket.xml")
        }
)
public class DefaultBitbucketSettingsService implements BitbucketSettingsService, PersistentStateComponent<DefaultBitbucketSettingsService> {

    private static final Logger LOG = Logger.getInstance(BitbucketConfigurable.class.getName());
    public static final String PASSWORD_KEY = "BITBUCKET_AUTHENTICATION_SETTINGS";

    public String username = "";

    @NotNull
    @Override
    public BitbucketAuthentication getAuthentication() {
        return new DefaultBitbucketAuthentication(username, getPassword());
    }

    @Override
    public void saveAuthentication(BitbucketAuthentication authentication) {
        username = authentication.getUsername();
        try {
            PasswordSafe.getInstance().storePassword(null, getClass(), PASSWORD_KEY, authentication.getPassword());
        } catch (PasswordSafeException e) {
            LOG.warn("Couldn't save password.  Key: " + PASSWORD_KEY, e);
        }
    }

    @Override
    public DefaultBitbucketSettingsService getState() {
        return this;
    }

    @Override
    public void loadState(DefaultBitbucketSettingsService state) {
        XmlSerializerUtil.copyBean(state, this);
    }

    public static BitbucketSettingsService getInstance() {
        return ServiceManager.getService(BitbucketSettingsService.class);
    }

    @Nullable
    private String getPassword() {
        try {
            return PasswordSafe.getInstance().getPassword(null, this.getClass(), PASSWORD_KEY);
        }
        catch (PasswordSafeException e) {
            LOG.info("Couldn't get the Bitbucket password", e);
            return "";
        }
    }
}
