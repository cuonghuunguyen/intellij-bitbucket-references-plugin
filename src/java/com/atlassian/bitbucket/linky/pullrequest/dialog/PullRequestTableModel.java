package com.atlassian.bitbucket.linky.pullrequest.dialog;

import com.atlassian.bitbucket.linky.BitbucketRepository;
import com.atlassian.bitbucket.linky.pullrequest.PullRequestService;
import com.atlassian.bitbucket.server.rest.PullRequest;

import javax.swing.table.AbstractTableModel;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.function.Function;

public class PullRequestTableModel extends AbstractTableModel {

    private final BitbucketRepository bitbucketRepository;
    private final PullRequestService pullRequestService;

    private List<PullRequest> openPullRequests;

    PullRequestTableModel(PullRequestService pullRequestService, BitbucketRepository bitbucketRepository) {
        this.bitbucketRepository = bitbucketRepository;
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
        openPullRequests = pullRequestService.getOpenPullRequests(bitbucketRepository);
        fireTableDataChanged();
    }

    @Override
    public Object getValueAt(int row, int column) {
        PullRequest pr = getPullRequest(row);
        return Columns.values()[column].valueFunction.apply(pr);
    }

    @Override
    public void setValueAt(Object value, int row, int column) {
        throw new UnsupportedOperationException("setValueAt");
    }

    private enum Columns {
        ID("ID", Integer.class, PullRequest::getId),
        DESCRIPTION("Title", String.class, PullRequest::getTitle),
        AUTHOR("Author", String.class, pullRequest -> pullRequest.getAuthor().getName()),
        DATE("Created", OffsetDateTime.class, PullRequest::getCreatedDate);

        private final String name;
        private final Class<?> clazz;
        private final Function<PullRequest, Object> valueFunction;

        Columns(String description, Class<?> clazz, Function<PullRequest, Object> valueFunction) {
            this.name = description;
            this.clazz = clazz;
            this.valueFunction = valueFunction;
        }
    }
}
