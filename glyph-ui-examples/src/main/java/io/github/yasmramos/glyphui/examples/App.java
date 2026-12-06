package io.github.yasmramos.glyphui.examples;

import io.github.yasmramos.glyphui.core.Application;
import io.github.yasmramos.glyphui.graphics.Theme;
import io.github.yasmramos.glyphui.ui.Avatar;
import io.github.yasmramos.glyphui.ui.Badge;
import io.github.yasmramos.glyphui.ui.Breadcrumb;
import io.github.yasmramos.glyphui.ui.Button;
import io.github.yasmramos.glyphui.ui.Dialog;
import io.github.yasmramos.glyphui.ui.Dropdown;
import io.github.yasmramos.glyphui.ui.Form;
import io.github.yasmramos.glyphui.ui.Label;
import io.github.yasmramos.glyphui.ui.Link;
import io.github.yasmramos.glyphui.ui.ListBox;
import io.github.yasmramos.glyphui.ui.Menu;
import io.github.yasmramos.glyphui.ui.MenuItem;
import io.github.yasmramos.glyphui.ui.Panel;
import io.github.yasmramos.glyphui.ui.SplitPane;
import io.github.yasmramos.glyphui.ui.StatusBar;
import io.github.yasmramos.glyphui.ui.Tabs;
import io.github.yasmramos.glyphui.ui.TextField;
import io.github.yasmramos.glyphui.ui.Toast;
import io.github.yasmramos.glyphui.ui.ToggleButton;
import io.github.yasmramos.glyphui.ui.Toolbar;
import io.github.yasmramos.glyphui.ui.TreeView;

/**
 * A realistic Glyph UI application: a small project workspace with a menu bar,
 * toolbar, explorer sidebar, tabbed dashboard, issue tracker and settings form.
 *
 * <p>It intentionally exercises the whole widget catalogue: containers and
 * layouts, menus and submenus, text inputs, selection controls, sliders,
 * tables, trees, overlays (tooltip, toast, dialog, context menu) and the
 * status bar. The app uses the explicit {@link Application} entry point so it
 * can register the animation-driven widgets and drive the frame loop.</p>
 */
public class App {

    private static final int GRAPHITE_BACKGROUND = 0xFF2B3038;
    private static final int GRAPHITE_SURFACE = 0xFF363D48;
    private static final int GRAPHITE_HOVER = 0xFF414A59;
    private static final int GRAPHITE_PRESSED = 0xFF4D5768;
    private static final int GRAPHITE_INPUT = 0xFF313843;
    private static final int GRAPHITE_BORDER = 0xFF4A5363;
    private static final int GRAPHITE_TITLE_BAR = 0xFF24282F;
    private static final int GRAPHITE_TEXT = 0xFFEAEDF2;

    private final Application app;
    private final Form form;
    private final StatusBar statusBar = new StatusBar();

    private Toolbar toolbar;
    private Panel sidebar;
    private Tabs tabs;
    private IssuesPanel issues;

    public static void main(String[] args) {
        Theme.setCurrent(studioTheme());
        try (Application app = new Application()) {
            Form form = app.createForm("Glyph Studio — Apollo workspace", 1280, 820)
                    .decorated(false);
            new App(app, form).start();
            form.setVisible(true);
            app.run();
        }
    }

    private App(Application app, Form form) {
        this.app = app;
        this.form = form;
    }

    private static Theme studioTheme() {
        return Theme.builder(Theme.Mode.DARK)
                .backgroundColor(GRAPHITE_BACKGROUND)
                .foregroundColor(GRAPHITE_TEXT)
                .accentColor(0xFF3B6FE0)
                .controlNormalColor(GRAPHITE_SURFACE)
                .controlHoverColor(GRAPHITE_HOVER)
                .controlPressedColor(GRAPHITE_PRESSED)
                .controlDisabledColor(GRAPHITE_SURFACE)
                .controlTextColor(GRAPHITE_TEXT)
                .controlTextDisabledColor(0xFF6F7787)
                .borderColor(GRAPHITE_BORDER)
                .inputBackgroundColor(GRAPHITE_INPUT)
                .titleBarBackgroundColor(GRAPHITE_TITLE_BAR)
                .shadowColor(0x66000000)
                .build();
    }

    private void start() {
        configureStatusBar();

        Panel content = form.getContentPane();
        content.setLayoutManager(Ui.columnLayout(0.0f, 0.0f));
        content.setBackgroundColor(Theme.current().getBackgroundColor());

        SplitPane split = buildSplit();
        toolbar = buildToolbar();
        Panel breadcrumb = buildBreadcrumb();

        content.add(toolbar);
        content.add(breadcrumb);
        content.add(split);
        content.add(statusBar);
        Ui.grow(split);

        buildMenus();
        form.getTitleBar().addContent(new Badge("v1.0"));
        form.getTitleBar().addContent(Ui.avatar("YR", 26.0f));
    }

    private void configureStatusBar() {
        statusBar.addSegment("Ready");
        statusBar.addSegment("18 issues · All issues");
        statusBar.addSegment("No selection");
        statusBar.addSegment("UTF-8");
        statusBar.setHeight(26.0f);
    }

    private SplitPane buildSplit() {
        sidebar = buildSidebar();

        tabs = new Tabs();
        tabs.addTab("Overview", Ui.scroll(new OverviewPanel(app, statusBar).view()));

        issues = new IssuesPanel(app, statusBar);
        tabs.addTab("Issues", Ui.scroll(issues.view()));

        tabs.addTab("Settings", Ui.scroll(new SettingsPanel(app, statusBar).view()));

        SplitPane split = new SplitPane(SplitPane.Orientation.HORIZONTAL, sidebar, tabs);
        split.setRatio(0.23f);
        split.setMinSize(220.0f);
        Ui.grow(split);
        return split;
    }

    private Panel buildSidebar() {
        Panel side = Ui.column(10.0f, 12.0f);
        side.setBackgroundColor(Theme.current().getControlNormalColor());

        side.add(Ui.caption("EXPLORER"));

        TreeView tree = new TreeView();
        TreeView.Node root = tree.addRoot("Apollo workspace");
        TreeView.Node board = root.addChild("Board");
        board.addChild("Sprint 24");
        board.addChild("Backlog");
        root.addChild("Releases").addChild("2.4");
        root.addChild("Docs");
        root.setExpanded(true);
        board.setExpanded(true);
        tree.refresh();
        tree.setSelectedNode(board);
        tree.setHeight(150.0f);
        tree.setOnSelect(node -> statusBar.setSegmentText(0,
                "Explorer: " + node.getLabel()));
        side.add(tree);

        side.add(Ui.separator());
        side.add(Ui.caption("QUICK FILTERS"));

        ListBox filters = new ListBox("Assigned to me", "Reported by me",
                "Recently updated", "All issues");
        filters.setSelectedIndex(3);
        filters.setOnSelect(index -> statusBar.setSegmentText(1,
                "Filter: " + filters.getItem(index)));
        side.add(filters);

        side.add(Ui.separator());
        side.add(Ui.caption("TEAM"));

        Panel member = Ui.row(8.0f);
        member.add(Ui.avatar("AC", 28.0f));
        Label name = new Label("Ana Costa");
        member.add(name);
        member.add(Ui.spacer());
        member.add(new Badge("3"));
        side.add(member);
        side.add(Ui.muted("4 members online"));

        return side;
    }

    private Toolbar buildToolbar() {
        Toolbar bar = new Toolbar();
        bar.setHeight(52.0f);

        Button newIssue = Ui.primary("New issue");
        newIssue.setOnClick(() -> {
            tabs.setSelectedIndex(1);
            issues.createIssue();
        });

        Button open = new Button("Open");
        open.setOnClick(() -> {
            tabs.setSelectedIndex(0);
            statusBar.setSegmentText(0, "Overview opened");
        });

        Button save = new Button("Save");
        save.setOnClick(() -> {
            statusBar.setSegmentText(0, "Workspace saved");
            Ui.toast(app, "Workspace saved", Toast.Level.SUCCESS);
        });

        ToggleButton compact = new ToggleButton("Compact");
        compact.setOnChange(on -> statusBar.setSegmentText(0,
                "Compact mode " + (on ? "on" : "off")));

        TextField search = new TextField();
        search.setPlaceholder("Search issues, projects, people…");
        search.setWidth(360.0f);
        Ui.grow(search);
        search.setOnSubmit(() -> {
            String query = search.getText().trim();
            statusBar.setSegmentText(0, query.isEmpty()
                    ? "Search cleared" : "Searching for: " + query);
            if (!query.isEmpty()) {
                Ui.toast(app, "Searching for \"" + query + "\"", Toast.Level.INFO);
            }
        });

        Dropdown scope = new Dropdown();
        scope.addItems("All issues", "My issues", "Unassigned");
        scope.setSelectedIndex(0);
        Ui.fixed(scope, 170.0f, 30.0f);
        scope.setOnChange(index -> statusBar.setSegmentText(1,
                "Scope: " + scope.getSelectedItem()));

        Avatar me = Ui.avatar("YR", 30.0f);
        Badge beta = new Badge("Beta");

        bar.add(newIssue);
        bar.add(open);
        bar.add(save);
        bar.add(Ui.verticalSeparator(24.0f));
        bar.add(search);
        bar.add(scope);
        bar.add(compact);
        bar.add(Ui.spacer());
        bar.add(beta);
        bar.add(me);

        Ui.tooltip(newIssue, "Create a new issue (Ctrl+N)");
        Ui.tooltip(open, "Open the project overview");
        Ui.tooltip(save, "Save the workspace");
        Ui.tooltip(compact, "Toggle a denser layout");
        Ui.tooltip(scope, "Limit the issue scope");
        Ui.tooltip(me, "Signed in as Yasmín Ramos");
        return bar;
    }

    private Panel buildBreadcrumb() {
        Panel row = Ui.row(10.0f);
        row.setHeight(40.0f);

        Breadcrumb breadcrumb = new Breadcrumb();
        breadcrumb.addSegment("Workspace");
        breadcrumb.addSegment("Apollo");
        breadcrumb.addSegment("Board");
        breadcrumb.setOnNavigate(index -> {
            String segment = breadcrumb.getSegment(index);
            statusBar.setSegmentText(0, "Navigate: " + segment);
            Ui.toast(app, "Navigate to " + segment, Toast.Level.INFO);
        });
        row.add(breadcrumb);
        row.add(new Badge("Live"));
        row.add(Ui.spacer());

        Link docs = new Link("Documentation");
        docs.setOnClick(() -> Ui.toast(app,
                "Documentation opened", Toast.Level.INFO));
        row.add(docs);
        return row;
    }

    private void buildMenus() {
        Menu file = form.addMenu("File");

        MenuItem newIssue = file.addItem("New issue", Ui.image("new"));
        newIssue.setAcceleratorText("Ctrl+N");
        newIssue.setOnClick(() -> {
            tabs.setSelectedIndex(1);
            issues.createIssue();
        });

        MenuItem open = file.addItem("Open project…", Ui.image("open"));
        open.setAcceleratorText("Ctrl+O");
        open.setOnClick(() -> {
            tabs.setSelectedIndex(0);
            Ui.toast(app, "Open project dialog would appear", Toast.Level.INFO);
        });

        MenuItem save = file.addItem("Save workspace", Ui.image("save"));
        save.setAcceleratorText("Ctrl+S");
        save.setOnClick(() -> {
            statusBar.setSegmentText(0, "Workspace saved");
            Ui.toast(app, "Workspace saved", Toast.Level.SUCCESS);
        });

        file.addSeparator();
        MenuItem export = file.addItem("Export");
        Menu exportFormats = export.addSubmenu();
        addItem(exportFormats, "PDF", "Export as PDF");
        addItem(exportFormats, "PNG", "Export as PNG");
        addItem(exportFormats, "Markdown", "Export as Markdown");

        file.addSeparator();
        MenuItem quit = file.addItem("Quit");
        quit.setAcceleratorText("Ctrl+Q");
        quit.setOnClick(form::requestClose);

        Menu edit = form.addMenu("Edit");
        addItem(edit, "Undo", "Undo the last action").setAcceleratorText("Ctrl+Z");
        addItem(edit, "Redo", "Redo the last action").setAcceleratorText("Ctrl+Shift+Z");
        edit.addSeparator();
        addItem(edit, "Cut", "Cut the selection").setAcceleratorText("Ctrl+X");
        addItem(edit, "Copy", "Copy the selection").setAcceleratorText("Ctrl+C");
        MenuItem paste = edit.addItem("Paste");
        paste.setAcceleratorText("Ctrl+V");
        paste.setEnabled(false);
        edit.addSeparator();
        MenuItem preferences = edit.addItem("Preferences…");
        preferences.setAcceleratorText("Ctrl+,");
        preferences.setOnClick(() -> tabs.setSelectedIndex(2));

        Menu view = form.addMenu("View");
        MenuItem toolbarItem = view.addItem("Toolbar");
        toolbarItem.setCheckable(true);
        toolbarItem.setChecked(true);
        toolbarItem.setOnClick(() -> toolbar.setVisible(toolbarItem.isChecked()));

        MenuItem sidebarItem = view.addItem("Explorer sidebar");
        sidebarItem.setCheckable(true);
        sidebarItem.setChecked(true);
        sidebarItem.setOnClick(() -> sidebar.setVisible(sidebarItem.isChecked()));

        MenuItem statusItem = view.addItem("Status bar");
        statusItem.setCheckable(true);
        statusItem.setChecked(true);
        statusItem.setOnClick(() -> statusBar.setVisible(statusItem.isChecked()));

        view.addSeparator();
        MenuItem overview = view.addItem("Overview");
        overview.setAcceleratorText("Ctrl+1");
        overview.setOnClick(() -> tabs.setSelectedIndex(0));
        MenuItem issuesTab = view.addItem("Issues");
        issuesTab.setAcceleratorText("Ctrl+2");
        issuesTab.setOnClick(() -> tabs.setSelectedIndex(1));
        MenuItem settingsTab = view.addItem("Settings");
        settingsTab.setAcceleratorText("Ctrl+3");
        settingsTab.setOnClick(() -> tabs.setSelectedIndex(2));

        Menu help = form.addMenu("Help");
        addItem(help, "Documentation", "Open the Glyph UI documentation");
        addItem(help, "Keyboard shortcuts", "Show the keyboard shortcuts");
        help.addSeparator();
        MenuItem about = help.addItem("About Glyph Studio");
        about.setOnClick(this::showAbout);
    }

    private MenuItem addItem(Menu menu, String text, String statusMessage) {
        MenuItem item = menu.addItem(text);
        item.setOnClick(() -> {
            statusBar.setSegmentText(0, statusMessage);
            Ui.toast(app, statusMessage, Toast.Level.INFO);
        });
        return item;
    }

    private void showAbout() {
        Dialog dialog = new Dialog("About Glyph Studio",
                "A realistic example built with Glyph UI: menus, a toolbar, "
                        + "a split explorer, tabbed pages and every widget in the "
                        + "catalogue.");
        dialog.addAction("Close", dialog::close);
        dialog.show();
    }
}
