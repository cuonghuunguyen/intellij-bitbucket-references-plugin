package com.atlassian.bitbucket.idea.toolwindow;

import com.atlassian.bitbucket.idea.model.PullRequest;
import com.atlassian.bitbucket.idea.model.PullRequestService;
import com.atlassian.bitbucket.idea.model.PullRequestServiceImpl;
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
    private final PullRequestService pullRequestService;

    public PullRequestPanel(final Project project) {
        super(false);

        this.project = project;

        pullRequestService = new PullRequestServiceImpl();
        pullRequestTableModel = new PullRequestTableModel(pullRequestService);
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

        final TableRowSorter<TableModel> rowSorter = new TableRowSorter<>(pullRequestTableModel);
        rowSorter.setSortKeys(Collections.singletonList(new RowSorter.SortKey(3, SortOrder.ASCENDING)));
        rowSorter.sort();
        pullRequestTable.setRowSorter(rowSorter);

        pullRequestTable.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    final int selectedRow = pullRequestTable.getSelectedRow();
                    if (selectedRow >= 0 && selectedRow < pullRequestTable.getRowCount()) {
                        int modelIndex = rowSorter.convertRowIndexToModel(selectedRow);
                        final PullRequest pr = pullRequestTableModel.getPullRequest(modelIndex);
                        ApplicationManager.getApplication().invokeLater(() -> {
                            openPullRequest(pr);
                        }, ModalityState.stateForComponent(pullRequestTable));
                    }
                }
            }
        });

        final JScrollPane detailsScrollPane = ScrollPaneFactory.createScrollPane(pullRequestTable);
        setContent(detailsScrollPane);
    }

    public void openPullRequest(PullRequest pullRequest) {

        Messages.showMessageDialog(project, "You clicked a PR: " + pullRequest.getDescription(), "PR clicked", Messages.getInformationIcon());

//        final GitPullDialog dialog = new GitPullDialog(project, gitRoots, defaultRoot);
//        dialog.show();
//        if (!dialog.isOK()) {
//            return null;
//        }
//
//        GitRepositoryManager repositoryManager = GitUtil.getRepositoryManager(project);
//        GitRepository repository = repositoryManager.getRepositoryForRoot(dialog.gitRoot());
//        assert repository != null : "Repository can't be null for root " + dialog.gitRoot();
//        String remoteOrUrl = dialog.getRemote();
//
//        GitRemote remote = GitUtil.findRemoteByName(repository, remoteOrUrl);
//        final String url = (remote == null) ? remoteOrUrl : remote.getFirstUrl();
//        if (url == null) {
//            return null;
//        }
//
//        Computable<GitLineHandler> handlerProvider = new Computable<GitLineHandler>() {
//            @Override
//            public GitLineHandler compute() {
//                return dialog.makeHandler(url);
//            }
//        };
//        return new GitMergeAction.DialogState(dialog.gitRoot(), GitBundle.message("pulling.title", dialog.getRemote()), handlerProvider);

    }
}