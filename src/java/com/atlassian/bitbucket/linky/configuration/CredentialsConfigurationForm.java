package com.atlassian.bitbucket.linky.configuration;

import com.atlassian.bitbucket.cloud.rest.BitbucketCloudApi;
import com.atlassian.bitbucket.linky.hosting.*;
import com.atlassian.bitbucket.server.rest.BitbucketServerApi;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.options.BaseConfigurable;
import com.intellij.openapi.options.Configurable;
import com.intellij.openapi.options.ConfigurationException;
import com.intellij.openapi.options.SearchableConfigurable;
import com.intellij.openapi.ui.Messages;
import com.intellij.openapi.util.text.StringUtil;
import com.intellij.ui.DocumentAdapter;
import com.intellij.ui.table.JBTable;
import icons.BitbucketLinkyIcons;
import org.jetbrains.annotations.Nls;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import rx.Completable;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.*;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Stream;

import static java.util.Objects.requireNonNull;
import static java.util.Optional.empty;
import static java.util.stream.Collectors.toList;

public class CredentialsConfigurationForm extends BaseConfigurable implements SearchableConfigurable, Configurable.NoScroll {
    private static final Color SUCCESS_COLOR = new Color(224, 250, 235);
    private static final Color FAILURE_COLOR = new Color(250, 185, 173);

    private final HostingCredentialsRegistry credentialsRegistry;
    private final BitbucketCloudRegistry bitbucketCloudRegistry;
    private final BitbucketServerRegistry bitbucketServerRegistry;
    private final HostingTableModel hostingTableModel;

    private JPanel mainPanel;
    private JBTable hostingsTable;
    private JTextField usernameField;
    private JPasswordField passwordField;
    private JButton checkConnectionButton;
    private JPanel authPanel;
    private JLabel allowPasswordSafeAccessLabel;
    private JLabel checkConnectionResultLabel;

    private List<? extends Hosting> hostings;
    private List<Optional<Credentials>> modifiableCredentials;

    private AtomicBoolean updatingState = new AtomicBoolean(false);

    public CredentialsConfigurationForm(@NotNull HostingCredentialsRegistry credentialsRegistry,
                                        @NotNull BitbucketCloudRegistry bitbucketCloudRegistry,
                                        @NotNull BitbucketServerRegistry bitbucketServerRegistry) {
        this.credentialsRegistry = requireNonNull(credentialsRegistry, "credentialsRegistry");
        this.bitbucketCloudRegistry = requireNonNull(bitbucketCloudRegistry, "bitbucketCloudRegistry");
        this.bitbucketServerRegistry = requireNonNull(bitbucketServerRegistry, "bitbucketServerRegistry");

        this.hostingTableModel = new HostingTableModel();
        configureComponents();
    }

    @Override
    public void apply() throws ConfigurationException {
        for (int i = 0; i < hostings.size(); i++) {
            Hosting hosting = hostings.get(i);
            Optional<Credentials> credentials = modifiableCredentials.get(i);
            if (credentials.isPresent()) {
                credentialsRegistry.setCredentials(hosting, credentials.get());
            } else {
                credentialsRegistry.removeCredentials(hosting);
            }
        }
        setModified(false);
    }

    @Nullable
    @Override
    public JComponent createComponent() {
        return mainPanel;
    }

    @Override
    public void disposeUIResources() {
    }

    @Nullable
    @Override
    public Runnable enableSearch(String option) {
        return null;
    }

    @Nls
    @Override
    public String getDisplayName() {
        return "Bitbucket Linky";
    }

    @Nullable
    @Override
    public String getHelpTopic() {
        return null;
    }

    @NotNull
    @Override
    public String getId() {
        return CredentialsConfigurationForm.class.getSimpleName();
    }

    @Override
    public void reset() {
        hostingsTable.setModel(hostingTableModel);
        hostingsTable.getColumnModel().getColumn(0).setPreferredWidth(350);
        hostingsTable.getColumnModel().getColumn(1).setPreferredWidth(50);
        hostingsTable.getColumnModel().getColumn(2).setPreferredWidth(100);

        DefaultTableCellRenderer centerRenderer = new DefaultTableCellRenderer();
        centerRenderer.setHorizontalAlignment(JLabel.CENTER);
        hostingsTable.getColumnModel().getColumn(1).setCellRenderer(centerRenderer);
        hostingsTable.getColumnModel().getColumn(2).setCellRenderer(centerRenderer);

        hostings = Stream.concat(bitbucketCloudRegistry.list().stream(), bitbucketServerRegistry.list().stream())
                .collect(toList());
        modifiableCredentials = hostings.stream()
                .map(credentialsRegistry::getCredentials)
                .map(Optional::ofNullable)
                .collect(toList());
        updateAuthPanel();
        setModified(false);
    }

    private Optional<Credentials> collectUsernamePassword() {
        String username = StringUtil.nullize(usernameField.getText(), true);
        char[] passwordChars = passwordField.getPassword();
        String password = passwordChars == null ? null : StringUtil.nullize(new String(passwordChars));

        if (username != null && password != null) {
            return Optional.of(new Credentials(username, password));
        } else {
            return empty();
        }
    }

    private void configureComponents() {
        enableComponents(authPanel, false);
        allowPasswordSafeAccessLabel.setVisible(false);

        hostingsTable.getEmptyText().setText("No Bitbucket Remotes discovered so far");
        hostingsTable.getSelectionModel().setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        hostingsTable.getSelectionModel().addListSelectionListener(e -> updateAuthPanel());
        hostingsTable.getTableHeader().setReorderingAllowed(false);

        DocumentAdapter credentialsListener = new DocumentAdapter() {
            @Override
            protected void textChanged(DocumentEvent e) {
                int selectedRow = hostingsTable.getSelectedRow();
                if (selectedRow >= 0) {
                    Optional<Credentials> credentials = collectUsernamePassword();
                    modifiableCredentials.set(selectedRow, credentials);
                    hostingTableModel.fireTableRowsUpdated(selectedRow, selectedRow);
                    checkConnectionButton.setEnabled(credentials.isPresent());
                    checkConnectionResultLabel.setIcon(null);
                    checkConnectionResultLabel.setText("");
                    clearUsernamePasswordFieldColor();
                    if (!updatingState.get()) {
                        setModified(true);
                    }
                }
            }
        };

        usernameField.getDocument().addDocumentListener(credentialsListener);
        passwordField.getDocument().addDocumentListener(credentialsListener);

        checkConnectionButton.addActionListener(event -> {
            onStartConnectionCheck();

            int selectedRow = hostingsTable.getSelectedRow();
            if (!modifiableCredentials.isEmpty() && selectedRow >= 0) {
                Optional<Credentials> maybeCredentials = collectUsernamePassword();

                if (!maybeCredentials.isPresent()) {
                    Messages.showInfoMessage(mainPanel, "Please enter username and password to check the connection", "Error");
                    return;
                }

                Credentials credentials = maybeCredentials.get();

                Hosting hosting = hostings.get(selectedRow);

                ApplicationManager.getApplication().executeOnPooledThread(() -> {
                    Completable checkCompletable;
                    if (hosting instanceof BitbucketCloud) {
                        checkCompletable = BitbucketCloudApi.Companion
                                .authenticated(hosting.getBaseUri().toString(), credentials.getUsername(), credentials.getPassword())
                                .testConnectivity();
                    } else if (hosting instanceof BitbucketServer) {
                        checkCompletable = BitbucketServerApi.Companion
                                .authenticated(hosting.getBaseUri().toString(), credentials.getUsername(), credentials.getPassword())
                                .testConnectivity();
                    } else {
                        throw new IllegalArgumentException(String.format("Unknown hosting type '%s'", hosting));
                    }
                    boolean success = checkCompletable
                            .doOnCompleted(() -> SwingUtilities.invokeLater(() -> onFinishConnectionCheck(empty())))
                            .doOnError(error -> SwingUtilities.invokeLater(() -> onFinishConnectionCheck(Optional.of("Error: " + error.getMessage()))))
                            .onErrorComplete()
                            .await(3, TimeUnit.SECONDS);
                    if (!success) {
                        SwingUtilities.invokeLater(() -> onFinishConnectionCheck(Optional.of("Error: connection timeout exceeded")));
                    }
                });
            }
        });
    }

    private void enableComponents(Container container, boolean enable) {
        Component[] components = container.getComponents();
        for (Component component : components) {
            component.setEnabled(enable);
            if (component instanceof Container) {
                enableComponents((Container) component, enable);
            }
        }
    }

    private void updateAuthPanel() {
        updatingState.set(true);

        int selectedRow = hostingsTable.getSelectedRow();
        if (modifiableCredentials.isEmpty()) {
            allowPasswordSafeAccessLabel.setVisible(true);
            authPanel.setVisible(false);
        } else {
            allowPasswordSafeAccessLabel.setVisible(false);
            authPanel.setVisible(true);

            checkConnectionResultLabel.setIcon(null);
            checkConnectionResultLabel.setText(null);

            clearUsernamePasswordFieldColor();

            if (selectedRow >= 0) {
                Optional<Credentials> credentials = modifiableCredentials.get(selectedRow);
                usernameField.setText(credentials.map(Credentials::getUsername).orElse(""));
                passwordField.setText(credentials.map(Credentials::getPassword).orElse(""));
                enableComponents(authPanel, true);
                checkConnectionButton.setEnabled(credentials.isPresent());
            } else {
                usernameField.setText("");
                passwordField.setText("");
                enableComponents(authPanel, false);
            }
        }

        updatingState.set(false);
    }

    /* Connection check */

    private void onStartConnectionCheck() {
        hostingsTable.setEnabled(false);
        usernameField.setEnabled(false);
        passwordField.setEnabled(false);
        checkConnectionButton.setEnabled(false);

        clearUsernamePasswordFieldColor();

        checkConnectionResultLabel.setIcon(BitbucketLinkyIcons.Settings.Loading);
        checkConnectionResultLabel.setText("In progress...");
    }

    private void onFinishConnectionCheck(Optional<String> errorMessage) {
        hostingsTable.setEnabled(true);
        usernameField.setEnabled(true);
        passwordField.setEnabled(true);
        checkConnectionButton.setEnabled(true);

        if (errorMessage.isPresent()) {
            checkConnectionResultLabel.setIcon(BitbucketLinkyIcons.Settings.Failure);
            checkConnectionResultLabel.setText(errorMessage.get());
            setUsernamePasswordFieldsColor(FAILURE_COLOR);
        } else {
            checkConnectionResultLabel.setIcon(BitbucketLinkyIcons.Settings.Success);
            checkConnectionResultLabel.setText("Connection successful");
            setUsernamePasswordFieldsColor(SUCCESS_COLOR);
        }
    }

    private void clearUsernamePasswordFieldColor() {
        setUsernamePasswordFieldsColor(null);
    }

    private void setUsernamePasswordFieldsColor(@Nullable Color color) {
        if (color == null) {
            color = UIManager.getColor("TextField.background");
        }
        usernameField.setBackground(color);
        passwordField.setBackground(color);
    }

    private class HostingTableModel extends AbstractTableModel {
        private final String[] COLUMNS = new String[]{"URL", "Type", "Username"};

        @Override
        public int getRowCount() {
            return hostings.size();
        }

        @Override
        public Class<?> getColumnClass(int columnIndex) {
            return String.class;
        }

        @Override
        public int getColumnCount() {
            return COLUMNS.length;
        }

        @Override
        public String getColumnName(int index) {
            return COLUMNS[index];
        }

        @Override
        public Object getValueAt(int rowIndex, int columnIndex) {
            Hosting hosting = hostings.get(rowIndex);
            String username = modifiableCredentials.isEmpty() ?
                    "\u2014" :
                    modifiableCredentials.get(rowIndex)
                            .map(Credentials::getUsername)
                            .orElse("");
            switch (columnIndex) {
                case 0:
                    return hosting.getBaseUri().toString();
                case 1:
                    if (hosting instanceof BitbucketCloud) {
                        return "Bitbucket Cloud";
                    } else if (hosting instanceof BitbucketServer) {
                        return "Bitbucket Server";
                    }
                    return "";
                case 2:
                    return username;
            }
            // Should never happen
            return null;
        }
    }
}
