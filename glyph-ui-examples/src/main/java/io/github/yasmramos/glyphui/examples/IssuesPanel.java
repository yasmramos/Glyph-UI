package io.github.yasmramos.glyphui.examples;

import io.github.yasmramos.glyphui.core.Application;
import io.github.yasmramos.glyphui.ui.Badge;
import io.github.yasmramos.glyphui.ui.Button;
import io.github.yasmramos.glyphui.ui.Card;
import io.github.yasmramos.glyphui.ui.Chip;
import io.github.yasmramos.glyphui.ui.Component;
import io.github.yasmramos.glyphui.ui.ContextMenu;
import io.github.yasmramos.glyphui.ui.Dialog;
import io.github.yasmramos.glyphui.ui.Dropdown;
import io.github.yasmramos.glyphui.ui.Label;
import io.github.yasmramos.glyphui.ui.Link;
import io.github.yasmramos.glyphui.ui.MenuItem;
import io.github.yasmramos.glyphui.ui.Pagination;
import io.github.yasmramos.glyphui.ui.Panel;
import io.github.yasmramos.glyphui.ui.StatusBar;
import io.github.yasmramos.glyphui.ui.Table;
import io.github.yasmramos.glyphui.ui.Toast;

import java.util.ArrayList;
import java.util.List;

/**
 * The issue tracker tab: a filterable, paginated table with a context menu,
 * a destructive confirmation dialog and a "new issue" action.
 */
final class IssuesPanel {

    private static final int PAGE_SIZE = 6;

    private final Application app;
    private final StatusBar status;

    private final Table table = new Table("Key", "Summary", "Status", "Owner");
    private final Pagination pagination = new Pagination();
    private final Label selection = Ui.muted("Select an issue to see details.");
    private final List<String[]> issues = new ArrayList<>();

    private final Dialog deleteDialog;
    private String filterValue = "All issues";
    private int page;
    private int nextIssue = 160;
    private boolean updatingPager;

    IssuesPanel(Application app, StatusBar status) {
        this.app = app;
        this.status = status;
        seedIssues();
        configureTable();
        deleteDialog = buildDeleteDialog();
        configureContextMenu();
        rebuild();
    }

    Component view() {
        Panel page = Ui.column(12.0f, 24.0f);
        page.add(header());
        page.add(filters());
        page.add(tags());
        page.add(tableCard());
        return page;
    }

    private Component header() {
        Panel row = Ui.row(12.0f);
        row.add(Ui.title("Issues"));
        row.add(new Badge(issues.size() + " total"));
        row.add(Ui.spacer());

        Link docs = new Link("Keyboard shortcuts");
        docs.setOnClick(() -> Ui.toast(app,
                "Enter opens · Delete confirms · right-click for actions",
                Toast.Level.INFO));
        row.add(docs);

        Button create = Ui.primary("New issue");
        create.setOnClick(this::createIssue);
        row.add(create);
        return row;
    }

    private Component filters() {
        Panel row = Ui.row(12.0f);
        row.add(Ui.caption("FILTER"));

        Dropdown filter = new Dropdown();
        filter.addItems("All issues", "Open", "In progress", "Done");
        filter.setSelectedIndex(0);
        Ui.fixed(filter, 180.0f, 30.0f);
        filter.setOnChange(index -> {
            filterValue = filter.getSelectedItem();
            page = 0;
            status.setSegmentText(1, "Filter: " + filterValue);
            rebuild();
        });
        row.add(filter);

        row.add(Ui.spacer());
        row.add(Ui.muted("6 rows per page"));
        return row;
    }

    private Component tags() {
        Chip frontend = new Chip("Frontend");
        frontend.setSelected(true);
        frontend.setOnClick(() -> {
            frontend.setSelected(!frontend.isSelected());
            status.setSegmentText(2, "Frontend " + (frontend.isSelected() ? "on" : "off"));
        });

        Chip platform = new Chip("Platform");
        platform.setOnClick(() -> {
            platform.setSelected(!platform.isSelected());
            status.setSegmentText(2, "Platform " + (platform.isSelected() ? "on" : "off"));
        });

        Chip triage = new Chip("Needs triage");
        triage.setRemovable(true);
        triage.setOnRemove(() -> {
            status.setSegmentText(2, "Triage tag removed");
            Ui.toast(app, "Removed the triage tag", Toast.Level.INFO);
        });

        return Ui.chipRow(frontend, platform, triage);
    }

    private Component tableCard() {
        Card card = new Card("Issue queue");
        card.add(table);

        Panel pager = Ui.row(12.0f);
        Ui.grow(selection);
        pager.add(selection);
        pager.add(pagination);
        card.add(pager);
        return card;
    }

    private void configureTable() {
        table.setColumnWidth(0, 90.0f);
        table.setColumnWidth(1, 360.0f);
        table.setColumnWidth(2, 120.0f);
        table.setColumnWidth(3, 110.0f);
        table.setOnSelect(index -> {
            List<String> row = table.getSelectedRow();
            if (row == null) {
                return;
            }
            selection.setText(row.get(0) + " · " + row.get(1));
            status.setSegmentText(0, "Selected " + row.get(0));
            status.setSegmentText(2, row.get(2));
        });

        pagination.setPageCount(1);
        pagination.setOnPageChange(next -> {
            if (updatingPager) {
                return;
            }
            page = next;
            rebuild();
        });
    }

    private Dialog buildDeleteDialog() {
        Dialog dialog = new Dialog("Delete issue",
                "This removes the issue from the board. This action cannot be undone.");
        dialog.addAction("Cancel", dialog::close);
        dialog.addAction("Delete", this::deleteSelected).setDefaultAction(true);
        return dialog;
    }

    private void configureContextMenu() {
        ContextMenu menu = new ContextMenu();

        MenuItem open = menu.addItem("Open issue");
        open.setOnClick(this::openSelected);

        MenuItem assign = menu.addItem("Assign to me");
        assign.setOnClick(() -> {
            List<String> row = table.getSelectedRow();
            if (row == null) {
                Ui.toast(app, "Select an issue first", Toast.Level.WARNING);
                return;
            }
            for (String[] issue : issues) {
                if (issue[0].equals(row.get(0))) {
                    issue[3] = "You";
                    break;
                }
            }
            rebuild();
            status.setSegmentText(0, "Assigned " + row.get(0) + " to you");
            Ui.toast(app, "Assigned " + row.get(0) + " to you", Toast.Level.SUCCESS);
        });

        menu.addSeparator();
        MenuItem delete = menu.addItem("Delete issue");
        delete.setOnClick(this::confirmDelete);
        menu.attachTo(table);
    }

    private void openSelected() {
        List<String> row = table.getSelectedRow();
        if (row == null) {
            Ui.toast(app, "Select an issue first", Toast.Level.WARNING);
            return;
        }
        selection.setText(row.get(0) + " · " + row.get(1));
        status.setSegmentText(0, "Opened " + row.get(0));
        Ui.toast(app, "Opened " + row.get(0) + ": " + row.get(1), Toast.Level.INFO);
    }

    private void confirmDelete() {
        if (table.getSelectedRow() == null) {
            Ui.toast(app, "Select an issue first", Toast.Level.WARNING);
            return;
        }
        deleteDialog.show();
    }

    private void deleteSelected() {
        List<String> row = table.getSelectedRow();
        if (row == null) {
            deleteDialog.close();
            Ui.toast(app, "Select an issue first", Toast.Level.WARNING);
            return;
        }
        String key = row.get(0);
        issues.removeIf(issue -> issue[0].equals(key));
        deleteDialog.close();
        rebuild();
        status.setSegmentText(0, "Deleted " + key);
        Ui.toast(app, "Deleted " + key, Toast.Level.SUCCESS);
    }

    void createIssue() {
        String key = "APL-" + nextIssue++;
        issues.add(0, new String[]{key, "New issue from the demo", "Open", "You"});
        filterValue = "All issues";
        page = 0;
        rebuild();
        status.setSegmentText(0, "Created " + key);
        Ui.toast(app, "Created " + key, Toast.Level.SUCCESS);
    }

    private void rebuild() {
        List<String[]> filtered = new ArrayList<>();
        for (String[] issue : issues) {
            if ("All issues".equals(filterValue) || issue[2].equals(filterValue)) {
                filtered.add(issue);
            }
        }

        int pages = Math.max(1, (filtered.size() + PAGE_SIZE - 1) / PAGE_SIZE);
        page = Math.max(0, Math.min(page, pages - 1));

        updatingPager = true;
        pagination.setPageCount(pages);
        pagination.setCurrentPage(page);
        updatingPager = false;

        int from = Math.min(filtered.size(), page * PAGE_SIZE);
        int to = Math.min(filtered.size(), from + PAGE_SIZE);
        table.setRows(new ArrayList<>(filtered.subList(from, to)));
        table.setSelectedIndex(-1);

        if (filtered.isEmpty()) {
            selection.setText("No issues match this filter.");
        } else {
            selection.setText(filtered.size() + " issues · page " + (page + 1)
                    + " of " + pages);
        }
        status.setSegmentText(1, filtered.size() + " issues · " + filterValue);
    }

    private void seedIssues() {
        issues.add(new String[]{"APL-142", "Board drag preview is off by one column", "In progress", "Ana"});
        issues.add(new String[]{"APL-141", "Add keyboard shortcut for quick create", "Open", "Luis"});
        issues.add(new String[]{"APL-138", "Persist the selected board filter", "Done", "Sara"});
        issues.add(new String[]{"APL-137", "Submenu closes when moving to the second level", "Done", "Ana"});
        issues.add(new String[]{"APL-134", "Table header should stick while scrolling", "In progress", "Luis"});
        issues.add(new String[]{"APL-131", "Show a loading skeleton on first paint", "Open", "Sara"});
        issues.add(new String[]{"APL-129", "Colour picker swatches need focus rings", "Open", "Ana"});
        issues.add(new String[]{"APL-126", "Reduce motion preference is ignored", "In progress", "Luis"});
        issues.add(new String[]{"APL-124", "Export the board as PNG", "Done", "Sara"});
        issues.add(new String[]{"APL-121", "Toast stack overlaps the status bar", "Done", "Ana"});
        issues.add(new String[]{"APL-118", "Range slider labels are clipped", "Open", "Luis"});
        issues.add(new String[]{"APL-115", "Empty state for the issue table", "Open", "Sara"});
        issues.add(new String[]{"APL-112", "Breadcrumb should truncate long names", "In progress", "Ana"});
        issues.add(new String[]{"APL-109", "Remember the last selected tab", "Done", "Luis"});
        issues.add(new String[]{"APL-106", "Password field should support paste", "Done", "Sara"});
        issues.add(new String[]{"APL-103", "Context menu position near the edge", "Open", "Ana"});
        issues.add(new String[]{"APL-101", "Status bar segments need an icon slot", "Open", "Luis"});
        issues.add(new String[]{"APL-098", "Stepper should animate the active step", "Done", "Sara"});
    }
}
