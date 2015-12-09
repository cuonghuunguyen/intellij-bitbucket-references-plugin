package com.atlassian.bitbucket.idea.dialog;

import com.atlassian.bitbucket.idea.pullrequest.PullRequest;
import com.atlassian.bitbucket.idea.pullrequest.PullRequestService;
import com.intellij.dvcs.repo.Repository;
import com.intellij.util.Function;

import javax.swing.table.AbstractTableModel;
import java.util.Date;
import java.util.List;

public class PullRequestTableModel extends AbstractTableModel {

    private final Repository repository;
    private final PullRequestService pullRequestService;

    private List<PullRequest> openPullRequests;

    public PullRequestTableModel(PullRequestService pullRequestService, Repository repository) {
        this.repository = repository;
        this.pullRequestService = pullRequestService;
        updateData();
    }

    @Override
    public int getColumnCount() {
        return Columns.values().length;
    }

    @Override
    public String getColumnName(int column) {
        return Columns.values()[column].name;
    }

    @Override
    public Class<?> getColumnClass(int column) {
        return Columns.values()[column].clazz;
    }

    @Override
    public boolean isCellEditable(int row, int column) {
        return false;
    }

    @Override
    public int getRowCount() {
        return openPullRequests.size();
    }

    public PullRequest getPullRequest(int row) {
        return openPullRequests.get(row);
    }

    private void updateData() {
        openPullRequests = pullRequestService.getOpenPullRequests(repository);
        fireTableDataChanged();
    }

    @Override
    public Object getValueAt(int row, int column) {
        PullRequest pr = getPullRequest(row);
        return Columns.values()[column].valueFunction.fun(pr);
    }

    @Override
    public void setValueAt(Object value, int row, int column) {
        throw new UnsupportedOperationException("setValueAt");
    }

    private enum Columns {
        ID("ID", Integer.class, ID_FUNCTION),
        DESCRIPTION("Title", String.class, TITLE_FUNCTION),
        AUTHOR("Author", String.class, AUTHOR_DISPLAY_NAME_FUNCTION),
        DATE("Created", Date.class, CREATED_DATE_FUNCTION);

        private final String name;
        private final Class<?> clazz;
        private final Function<PullRequest, Object> valueFunction;

        Columns(String description, Class<?> clazz, Function<PullRequest, Object> valueFunction) {
            this.name = description;
            this.clazz = clazz;
            this.valueFunction = valueFunction;
        }
    }

    private static final Function<PullRequest, Object> AUTHOR_DISPLAY_NAME_FUNCTION = new Function<PullRequest, Object>() {
        @Override
        public Object fun(PullRequest pullRequest) {
            return pullRequest.getAuthor().getDisplayName();
        }
    };

    private static final Function<PullRequest, Object> CREATED_DATE_FUNCTION = new Function<PullRequest, Object>() {
        @Override
        public Object fun(PullRequest pullRequest) {
            return pullRequest.getCreatedDate();
        }
    };

    private static final Function<PullRequest, Object> ID_FUNCTION = new Function<PullRequest, Object>() {
        @Override
        public Object fun(PullRequest pullRequest) {
            return pullRequest.getId();
        }
    };

    private static final Function<PullRequest, Object> TITLE_FUNCTION = new Function<PullRequest, Object>() {
        @Override
        public Object fun(PullRequest pullRequest) {
            return pullRequest.getTitle();
        }
    };
}
