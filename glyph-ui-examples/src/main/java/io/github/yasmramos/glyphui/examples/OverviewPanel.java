package io.github.yasmramos.glyphui.examples;

import io.github.yasmramos.glyphui.core.Application;
import io.github.yasmramos.glyphui.graphics.Theme;
import io.github.yasmramos.glyphui.ui.Accordion;
import io.github.yasmramos.glyphui.ui.Alert;
import io.github.yasmramos.glyphui.ui.Badge;
import io.github.yasmramos.glyphui.ui.Card;
import io.github.yasmramos.glyphui.ui.CheckBox;
import io.github.yasmramos.glyphui.ui.Chip;
import io.github.yasmramos.glyphui.ui.Component;
import io.github.yasmramos.glyphui.ui.ImageView;
import io.github.yasmramos.glyphui.ui.Label;
import io.github.yasmramos.glyphui.ui.Link;
import io.github.yasmramos.glyphui.ui.ObjectFit;
import io.github.yasmramos.glyphui.ui.Panel;
import io.github.yasmramos.glyphui.ui.ProgressBar;
import io.github.yasmramos.glyphui.ui.ProgressRing;
import io.github.yasmramos.glyphui.ui.Rating;
import io.github.yasmramos.glyphui.ui.SegmentedControl;
import io.github.yasmramos.glyphui.ui.Skeleton;
import io.github.yasmramos.glyphui.ui.StatusBar;
import io.github.yasmramos.glyphui.ui.Stepper;
import io.github.yasmramos.glyphui.ui.Toast;

/**
 * The dashboard tab: a project hero, KPI cards, release progress, the team and
 * a loading-state preview.
 */
final class OverviewPanel {

    private final Application app;
    private final StatusBar status;

    OverviewPanel(Application app, StatusBar status) {
        this.app = app;
        this.status = status;
    }

    Component view() {
        Panel page = Ui.column(16.0f, 24.0f);
        page.add(header());
        page.add(hero());
        page.add(stats());
        page.add(release());
        page.add(team());
        page.add(loadingPreview());
        return page;
    }

    private Component header() {
        Panel row = Ui.row(12.0f);
        row.add(Ui.title("Overview"));
        row.add(new Badge("Live"));
        row.add(new Chip("Apollo"));
        row.add(Ui.spacer());

        Link docs = new Link("Open documentation");
        docs.setOnClick(() -> {
            status.setSegmentText(0, "Documentation opened");
            Ui.toast(app, "Documentation opened in a new view", Toast.Level.INFO);
        });
        row.add(docs);
        return row;
    }

    private Component hero() {
        Card hero = new Card("");
        Panel row = Ui.row(18.0f);

        ImageView cover = new ImageView(Ui.image("open"));
        cover.setObjectFit(ObjectFit.CONTAIN);
        Ui.fixed(cover, 64.0f, 64.0f);
        row.add(cover);

        Panel info = Ui.column(6.0f, 0.0f);
        info.add(Ui.heading("Apollo workspace"));
        info.add(Ui.muted("A sample product workspace for planning, shipping and "
                + "reviewing a release."));
        info.add(Ui.chipRow(new Chip("Design system"), new Chip("Platform"), new Chip("Q4")));

        Panel links = Ui.row(16.0f);
        Link board = new Link("Open board");
        board.setOnClick(() -> Ui.toast(app, "Board opened", Toast.Level.INFO));
        Link changelog = new Link("Changelog");
        changelog.setOnClick(() -> Ui.toast(app, "Changelog opened", Toast.Level.INFO));
        links.add(board);
        links.add(changelog);
        info.add(links);

        Ui.grow(info);
        row.add(info);
        hero.add(row);
        return hero;
    }

    private Component stats() {
        Panel row = Ui.cards(16.0f);
        row.add(velocityCard());
        row.add(qualityCard());
        row.add(workloadCard());
        return row;
    }

    private Component velocityCard() {
        Card card = Ui.card("Velocity", 300.0f);

        Panel top = Ui.row(14.0f);
        ProgressRing ring = new ProgressRing();
        ring.setValue(0.72f);
        ring.setShowText(false);
        Ui.fixed(ring, 64.0f, 64.0f);

        Panel copy = Ui.column(2.0f, 0.0f);
        copy.add(Ui.label("72%", 24.0f, Theme.current().getForegroundColor()));
        copy.add(Ui.muted("of the sprint goal"));
        top.add(ring);
        top.add(copy);
        card.add(top);

        ProgressBar bar = new ProgressBar();
        bar.setValue(0.72f);
        bar.setHeight(10.0f);
        card.add(bar);
        card.add(Ui.muted("14 of 19 story points"));
        return card;
    }

    private Component qualityCard() {
        Card card = Ui.card("Quality", 300.0f);

        Panel top = Ui.row(12.0f);
        Rating rating = new Rating(5);
        rating.setAllowHalf(true);
        rating.setValue(4.0f);
        top.add(rating);
        top.add(new Badge("4.2"));
        card.add(top);

        card.add(Ui.muted("12 tests added this week"));
        card.add(new Alert(Alert.Level.SUCCESS, "All checks are passing"));
        return card;
    }

    private Component workloadCard() {
        Card card = Ui.card("Workload", 300.0f);

        Panel person = Ui.row(10.0f);
        person.add(Ui.avatar("AC", 36.0f));
        Panel name = Ui.column(2.0f, 0.0f);
        name.add(new Label("Ana Costa"));
        name.add(Ui.muted("Frontend"));
        Ui.grow(name);
        person.add(name);
        person.add(new Badge("8h"));
        card.add(person);

        ProgressBar bar = new ProgressBar();
        bar.setValue(0.48f);
        bar.setHeight(10.0f);
        card.add(bar);
        card.add(Ui.muted("48% of weekly capacity"));
        return card;
    }

    private Component release() {
        Card card = new Card("Release 2.4");

        card.add(Ui.heading("Ship the Apollo board"));
        card.add(Ui.muted("A compact checklist for the next public release."));

        Stepper stepper = new Stepper("Plan", "Build", "Test", "Ship");
        stepper.setCurrentStep(2);
        stepper.setOnStepChange(step -> status.setSegmentText(0,
                "Release step: " + stepper.getStepLabel(step)));
        card.add(stepper);

        SegmentedControl range = new SegmentedControl("7d", "30d", "90d");
        range.setSelectedIndex(1);
        range.setOnChange(index -> Ui.toast(app,
                "Showing " + range.getSegmentLabel(index) + " of activity",
                Toast.Level.INFO));
        card.add(range);

        Panel metrics = Ui.row(16.0f);
        ProgressRing ring = new ProgressRing();
        ring.setValue(0.68f);
        ring.setShowText(false);
        Ui.fixed(ring, 56.0f, 56.0f);
        metrics.add(ring);

        Panel copy = Ui.column(2.0f, 0.0f);
        copy.add(Ui.heading("68% ready"));
        copy.add(Ui.muted("quality gate progress"));
        metrics.add(copy);

        ProgressBar bar = new ProgressBar();
        bar.setValue(0.68f);
        bar.setHeight(10.0f);
        Ui.grow(bar);
        metrics.add(bar);
        card.add(metrics);

        card.add(new Alert(Alert.Level.WARNING,
                "2 blockers still open · owner: platform team"));

        Accordion checklist = new Accordion();
        checklist.addSection("Quality gates", checklistBody(
                "Unit tests green", true,
                "End-to-end smoke tests", true,
                "Accessibility audit", false));
        checklist.addSection("Documentation", checklistBody(
                "API reference", true,
                "Migration guide", false,
                "Release notes", true));
        checklist.addSection("Rollout", checklistBody(
                "Feature flag prepared", true,
                "Stakeholders notified", false,
                "Support briefed", false));
        card.add(checklist);
        return card;
    }

    private Component checklistBody(String first, boolean firstChecked,
                                    String second, boolean secondChecked,
                                    String third, boolean thirdChecked) {
        Panel body = Ui.column(6.0f, 0.0f);
        body.add(checkBox(first, firstChecked));
        body.add(checkBox(second, secondChecked));
        body.add(checkBox(third, thirdChecked));
        return body;
    }

    private CheckBox checkBox(String text, boolean checked) {
        CheckBox checkBox = new CheckBox(text);
        checkBox.setChecked(checked);
        checkBox.setOnChange(value -> status.setSegmentText(0,
                text + ": " + (value ? "done" : "pending")));
        return checkBox;
    }

    private Component team() {
        Card card = new Card("Team");

        Panel people = Ui.cards(12.0f);
        people.add(member("AC", "Ana Costa", "Frontend", "Online"));
        people.add(member("LM", "Luis Mora", "Platform", "In a call"));
        people.add(member("SP", "Sara Pinto", "Design", "Away"));
        card.add(people);

        card.add(Ui.chipRow(new Chip("Frontend"), new Chip("Platform"), new Chip("Design")));
        return card;
    }

    private Component member(String initials, String name, String role, String presence) {
        Card card = new Card("");
        card.setWidth(280.0f);

        Panel row = Ui.row(10.0f);
        row.add(Ui.avatar(initials, 38.0f));
        Panel copy = Ui.column(2.0f, 0.0f);
        copy.add(new Label(name));
        copy.add(Ui.muted(role));
        Ui.grow(copy);
        row.add(copy);
        row.add(new Badge(presence));
        card.add(row);
        return card;
    }

    private Component loadingPreview() {
        Card card = new Card("Loading state");

        Panel row = Ui.row(12.0f);
        Skeleton circle = new Skeleton(Skeleton.Shape.CIRCLE);
        Ui.fixed(circle, 40.0f, 40.0f);
        circle.setAnimated(false);
        row.add(circle);

        Panel lines = Ui.column(6.0f, 0.0f);
        Skeleton line = new Skeleton(Skeleton.Shape.TEXT);
        line.setAnimated(false);
        line.setHeight(12.0f);
        Skeleton shortLine = new Skeleton(Skeleton.Shape.TEXT);
        shortLine.setAnimated(false);
        shortLine.setWidth(220.0f);
        shortLine.setHeight(12.0f);
        lines.add(line);
        lines.add(shortLine);
        row.add(lines);
        card.add(row);

        Skeleton block = new Skeleton(Skeleton.Shape.RECT);
        block.setAnimated(false);
        block.setHeight(72.0f);
        card.add(block);
        card.add(Ui.muted("Placeholders keep the layout stable while data loads."));
        return card;
    }
}
