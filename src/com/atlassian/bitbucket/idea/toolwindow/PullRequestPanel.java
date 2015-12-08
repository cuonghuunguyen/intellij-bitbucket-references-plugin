package com.atlassian.bitbucket.idea.toolwindow;

import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.application.ModalityState;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.ui.Messages;
import com.intellij.openapi.ui.SimpleToolWindowPanel;
import com.intellij.ui.ScrollPaneFactory;
import com.intellij.ui.table.JBTable;

import javax.swing.*;
import javax.swing.table.TableColumnModel;
import javax.swing.table.TableModel;
import javax.swing.table.TableRowSorter;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.Collections;

public class PullRequestPanel extends SimpleToolWindowPanel {
    private final PullRequestTableModel pullRequestTableModel;
    private final JBTable pullRequestTable;
    private final Project project;

    public PullRequestPanel(final Project project) {
        super(false);

        this.project = project;

        pullRequestTableModel = new PullRequestTableModel();
        pullRequestTable = new JBTable(pullRequestTableModel);
        pullRequestTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        pullRequestTable.setStriped(true);
        pullRequestTable.setExpandableItemsEnabled(false);

        final TableColumnModel columnModel = pullRequestTable.getColumnModel();
        columnModel.getColumn(0).setMinWidth(250);
        columnModel.getColumn(0).setMaxWidth(250);
        columnModel.getColumn(1).setMinWidth(400);
        columnModel.getColumn(1).setPreferredWidth(400);
        columnModel.getColumn(2).setMinWidth(150);
        columnModel.getColumn(2).setMaxWidth(150);
        columnModel.getColumn(3).setMinWidth(130);
        columnModel.getColumn(3).setMaxWidth(130);

        pullRequestTable.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    final int viewRow = pullRequestTable.getSelectedRow();
                    if (viewRow >= 0 && viewRow < pullRequestTable.getRowCount()) {
                        ApplicationManager.getApplication().invokeLater(() -> {
                            // TODO: Use a real key/slug
                            openPullRequest("KEY", "SLUG", viewRow);
                        }, ModalityState.stateForComponent(pullRequestTable));
                    }
                }
            }
        });

        final TableRowSorter<TableModel> rowSorter = new TableRowSorter<>(pullRequestTableModel);
        rowSorter.setSortKeys(Collections.singletonList(new RowSorter.SortKey(3, SortOrder.ASCENDING)));
        rowSorter.sort();
        pullRequestTable.setRowSorter(rowSorter);

        final JScrollPane detailsScrollPane = ScrollPaneFactory.createScrollPane(pullRequestTable);
        setContent(detailsScrollPane);
    }

    public void openPullRequest(String projectKey, String repoSlug, int pullRequestId) {
        Messages.showMessageDialog(project, "You clicked a PR row: " + pullRequestId, "PR clicked", Messages.getInformationIcon());
    }
}