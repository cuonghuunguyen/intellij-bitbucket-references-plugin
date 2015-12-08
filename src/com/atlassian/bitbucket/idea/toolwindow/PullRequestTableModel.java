package com.atlassian.bitbucket.idea.toolwindow;

import javax.swing.table.DefaultTableModel;
import java.util.Date;

public class PullRequestTableModel extends DefaultTableModel {

    public PullRequestTableModel() {
        // TODO: Unhardcode this...
        setRowCount(0);
        addRow(new Object[]{"~BPLUMP/test-idea-pr-project #1", "Add the SuperApp!", "Brent Plump", new Date()});
        addRow(new Object[]{"STASH/stash #7667", "FAKE: Do something", "Monkey Monkey", new Date()});
    }

    @Override
    public Class<?> getColumnClass(int columnIndex) {
        if (columnIndex == 3) return Date.class;
        return String.class;
    }

    @Override
    public int getColumnCount() {
        return 4;
    }

    @Override
    public String getColumnName(int column) {
        switch (column) {
            case 0:
                return "Pull Reqeust ID";
            case 1:
                return "Description";
            case 2:
                return "Author";
            case 3:
                return "Date";
        }
        return super.getColumnName(column);
    }

    @Override
    public boolean isCellEditable(int row, int column) {
        return false;
    }
}