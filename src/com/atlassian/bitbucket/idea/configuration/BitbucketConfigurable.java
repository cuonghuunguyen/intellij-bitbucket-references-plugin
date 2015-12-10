package com.atlassian.bitbucket.idea.configuration;

import com.intellij.openapi.options.ConfigurationException;
import com.intellij.openapi.options.SearchableConfigurable;
import com.intellij.openapi.util.text.StringUtil;
import org.jetbrains.annotations.Nls;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import javax.swing.*;

public class BitbucketConfigurable implements SearchableConfigurable {

    private JPanel mainPanel;
    private JTextField usernameField;
    private JPasswordField passwordField;

    private final BitbucketSettingsService settingsService;

    public BitbucketConfigurable() {
        settingsService = DefaultBitbucketSettingsService.getInstance();
    }

    private void saveSettings() {
        BitbucketAuthentication settings = new DefaultBitbucketAuthentication(usernameField.getText(), new String(passwordField.getPassword()));
        settingsService.saveAuthentication(settings);
    }

    @NotNull
    @Override
    public String getId() {
        return BitbucketConfigurable.class.getSimpleName();
    }

    @Nullable
    @Override
    public Runnable enableSearch(String option) {
        return null;
    }

    @Nls
    @Override
    public String getDisplayName() {
        return "Bitbucket";
    }

    @Nullable
    @Override
    public String getHelpTopic() {
        return null;
    }

    @Nullable
    @Override
    public JComponent createComponent() {
        return mainPanel;
    }

    @Override
    public boolean isModified() {
        final BitbucketAuthentication oldAuth = settingsService.getAuthentication();

        return !StringUtil.equals(oldAuth.getUsername(), usernameField.getText()) ||
                !StringUtil.equals(oldAuth.getPassword(), new String(passwordField.getPassword()));
    }

    @Override
    public void apply() throws ConfigurationException {
        saveSettings();
    }

    @Override
    public void reset() {
        BitbucketAuthentication auth = settingsService.getAuthentication();
        usernameField.setText(auth.getUsername());
        passwordField.setText(auth.getPassword());
    }

    @Override
    public void disposeUIResources() {
    }
}
