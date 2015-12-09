/*
 * Copyright 2000-2013 JetBrains s.r.o.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.atlassian.bitbucket.idea.dialog;

import com.atlassian.bitbucket.idea.model.PullRequest;
import com.atlassian.bitbucket.idea.model.PullRequestService;
import com.intellij.openapi.diagnostic.Logger;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.ui.DialogWrapper;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.ui.ListCellRendererWrapper;
import com.intellij.ui.table.JBTable;
import git4idea.commands.GitCommand;
import git4idea.commands.GitLineHandler;
import git4idea.i18n.GitBundle;
import git4idea.repo.GitRemote;
import org.jetbrains.annotations.NotNull;

import javax.swing.*;
import javax.swing.table.TableColumnModel;
import javax.swing.table.TableModel;
import javax.swing.table.TableRowSorter;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.Collections;

public class GitPullRequestDialog extends DialogWrapper {

    private static final Logger LOG = Logger.getInstance(GitPullRequestDialog.class);
    private final VirtualFile gitRoot;

    private JPanel myPanel;
    private JTextArea messages;
    private JScrollPane pullRequestScrollPane;
    private JBTable pullRequestTable;

    private final Project project;
    private final PullRequestTableModel pullRequestTableModel;
    private final TableRowSorter<TableModel> pullRequestTableSorter;

    public GitPullRequestDialog(Project project, PullRequestService pullRequestService, VirtualFile gitRoot) {
        super(project, true);
        this.gitRoot = gitRoot;
        this.project = project;

        setTitle("Review Pull Request");

        pullRequestTableModel = new PullRequestTableModel(pullRequestService, gitRoot);
        pullRequestTable.setModel(pullRequestTableModel);
        pullRequestTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        pullRequestTable.setStriped(true);
        pullRequestTable.setExpandableItemsEnabled(false);

        final TableColumnModel columnModel = pullRequestTable.getColumnModel();
        columnModel.getColumn(0).setMinWidth(50);
        columnModel.getColumn(0).setMaxWidth(50);
        columnModel.getColumn(1).setMinWidth(200);
        columnModel.getColumn(1).setPreferredWidth(200);
        columnModel.getColumn(2).setMinWidth(100);
        columnModel.getColumn(2).setMaxWidth(100);
        columnModel.getColumn(3).setMinWidth(100);
        columnModel.getColumn(3).setMaxWidth(100);

        pullRequestTableSorter = new TableRowSorter<>(pullRequestTableModel);
        pullRequestTableSorter.setSortKeys(Collections.singletonList(new RowSorter.SortKey(3, SortOrder.ASCENDING)));
        pullRequestTableSorter.sort();
        pullRequestTable.setRowSorter(pullRequestTableSorter);

        pullRequestTable.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent e) {
                validateDialog();
            }
        });

        validateDialog();


        // TODO: This is what to do when "OK" is clicked
//        ChangeListManager changeListManager = ChangeListManager.getInstance(project);
//        Collection<Change> allChanges = changeListManager.getAllChanges();
//        if (allChanges.size() != 0) {
//            showError("You have unsaved changes.  Please save/stash your work first.");
//            return;
//        }
//
//        GitVcs vcs = GitVcs.getInstance(project);
//        List<VirtualFile> roots = GitRepositoryAction.getGitRoots(project, vcs);
//        if (roots == null) {
//            showError("This project has no git roots.");
//            return;
//        }
//
//        DataContext dataContext = DataManager.getInstance().getDataContext(this);
//
//        GitPullRequestAction action = new GitPullRequestAction();
//        action.actionPerformed(new AnActionEvent(null, dataContext,
//                ActionPlaces.UNKNOWN, action.getTemplatePresentation(),
//                ActionManager.getInstance(), 0));

        // TODO: Then, there was this code, too
//        VirtualFile projectRoot = project.getBaseDir();
//        GitRepository repository = repositoryManager.getRepositoryForRoot(projectRoot);
//        if (repository == null) {
//            LOG.error("Unable to get repository for the given root");
//            return;
//        }
//
//        GitRemote remote = GitUtil.findRemoteByName(repository, REMOTE_NAME);
//        if (remote == null) {
//            LOG.error("Couldn't find remote with the name " + REMOTE_NAME);
//            return;
//        }
//
//        String url = remote.getFirstUrl();
//        if (url == null) {
//            LOG.error("URL is null for remote " + remote.getName());
//            return;
//        }
//
//        Git git = ServiceManager.getService(Git.class);
//
//        // TODO: branch is the pull request branch
//        // git fetch origin refs/pull-requests/6990/merge:pull-requests/6990/merge
//        // TODO: Fuck it... is this it???
//        git.fetch(repository, url, remote.getName(), Collections.<GitLineHandlerListener>singletonList(new LineHandler()),
//                String.format("refs/pull-requests/%d/merge:pull-requests/%d/merge", pullRequest.getId(), pullRequest.getId()));


//    GitUIUtil.setupRootChooser(myProject, roots, defaultRoot, myGitRoot, myCurrentBranch);
//    myGitRoot.addActionListener(new ActionListener() {
//      public void actionPerformed(final ActionEvent e) {
//        updateRemotes();
//      }
//    });
//    setOKButtonText("Review Pull Request");
//
//    updateRemotes();
//    updateBranches();
//    myRemote.addActionListener(new ActionListener() {
//      @Override
//      public void actionPerformed(ActionEvent e) {
//        updateBranches();
//      }
//    });
//    final ElementsChooser.ElementsMarkListener<String> listener = new ElementsChooser.ElementsMarkListener<String>() {
//      public void elementMarkChanged(final String element, final boolean isMarked) {
//        validateDialog();
//      }
//    };
//    myPullRequestChooser.addElementsMarkListener(listener);
//    listener.elementMarkChanged(null, true);
//    GitUIUtil.imply(mySquashCommitCheckBox, true, myNoCommitCheckBox, true);
//    GitUIUtil.imply(mySquashCommitCheckBox, true, myAddLogInformationCheckBox, false);
//    GitUIUtil.exclusive(mySquashCommitCheckBox, true, myNoFastForwardCheckBox, true);
//    GitMergeUtil.setupStrategies(myPullRequestChooser, myStrategy);


        init();
    }


//    private void showError(String message) {
//        LOG.error(message);
//        Messages.showMessageDialog(project, message, "Error", Messages.getWarningIcon());
//    }


    private void validateDialog() {
        PullRequest pullRequest = getPullRequest();
        setOKActionEnabled(pullRequest != null);
    }

    private PullRequest getPullRequest() {
        final int sortedRowIndex = pullRequestTable.getSelectedRow();
        if (sortedRowIndex >= 0 && sortedRowIndex < pullRequestTable.getRowCount()) {
            final int modelIndex = pullRequestTableSorter.convertRowIndexToModel(sortedRowIndex);
            return pullRequestTableModel.getPullRequest(modelIndex);
        }
        return null;
    }

    public GitLineHandler makeHandler(@NotNull String url) {
        GitLineHandler h = new GitLineHandler(project, gitRoot, GitCommand.PULL);
        // ignore merge failure for the pull
        h.ignoreErrorCode(1);
        h.setUrl(url);
        h.addProgressParameter();
        h.addParameters("--no-stat");
//    if (myNoCommitCheckBox.isSelected()) {
//      h.addParameters("--no-commit");
//    }
//    else {
//      if (myAddLogInformationCheckBox.isSelected()) {
//        h.addParameters("--log");
//      }
//    }
//    if (mySquashCommitCheckBox.isSelected()) {
//      h.addParameters("--squash");
//    }
//    if (myNoFastForwardCheckBox.isSelected()) {
//      h.addParameters("--no-ff");
//    }
//    String strategy = (String)myStrategy.getSelectedItem();
//    if (!GitMergeUtil.DEFAULT_STRATEGY.equals(strategy)) {
//      h.addParameters("--strategy", strategy);
//    }
        h.addParameters("-v");
        h.addProgressParameter();

//    final List<String> markedBranches = myPullRequestChooser.getMarkedElements();
//        String remote = getRemote();
//        LOG.assertTrue(remote != null, "Selected remote can't be null here.");
//        // git pull origin master (remote branch name in the format local to that remote)
//        h.addParameters(remote);
//    for (String branch : markedBranches) {
//      h.addParameters(removeRemotePrefix(branch, remote));
//    }
        return h;
    }

    @NotNull
    private static String removeRemotePrefix(@NotNull String branch, @NotNull String remote) {
        String prefix = remote + "/";
        if (branch.startsWith(prefix)) {
            return branch.substring(prefix.length());
        }
        LOG.error(String.format("Remote branch name seems to be invalid. Branch: %s, remote: %s", branch, remote));
        return branch;
    }


    /**
     * Create list cell renderer for remotes. It shows both name and url and highlights the default
     * remote for the branch with bold.
     *
     * @param defaultRemote a default remote
     * @return a list cell renderer for virtual files (it renders presentable URL
     */
    public ListCellRendererWrapper<GitRemote> getGitRemoteListCellRenderer(final String defaultRemote) {
        return new ListCellRendererWrapper<GitRemote>() {
            @Override
            public void customize(final JList list, final GitRemote remote, final int index, final boolean selected, final boolean hasFocus) {
                final String text;
                if (remote == null) {
                    text = GitBundle.getString("util.remote.renderer.none");
                } else if (".".equals(remote.getName())) {
                    text = GitBundle.getString("util.remote.renderer.self");
                } else {
                    String key;
                    if (defaultRemote != null && defaultRemote.equals(remote.getName())) {
                        key = "util.remote.renderer.default";
                    } else {
                        key = "util.remote.renderer.normal";
                    }
                    text = GitBundle.message(key, remote.getName(), remote.getFirstUrl());
                }
                setText(text);
            }
        };
    }

    private void createUIComponents() {
        //myPullRequestChooser = new ElementsChooser<String>(true);
    }

    protected JComponent createCenterPanel() {
        return myPanel;
    }

    @Override
    protected String getDimensionServiceKey() {
        return getClass().getName();
    }

    @Override
    protected String getHelpId() {
        return "reference.VersionControl.Git.Pull";
    }

    @Override
    public JComponent getPreferredFocusedComponent() {
        return pullRequestScrollPane;
    }
}
