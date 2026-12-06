package io.github.yasmramos.glyphui.examples;

import io.github.yasmramos.glyphui.core.Application;
import io.github.yasmramos.glyphui.graphics.Theme;
import io.github.yasmramos.glyphui.ui.Alert;
import io.github.yasmramos.glyphui.ui.Badge;
import io.github.yasmramos.glyphui.ui.Button;
import io.github.yasmramos.glyphui.ui.CheckBox;
import io.github.yasmramos.glyphui.ui.ColorPicker;
import io.github.yasmramos.glyphui.ui.Component;
import io.github.yasmramos.glyphui.ui.Dropdown;
import io.github.yasmramos.glyphui.ui.GroupBox;
import io.github.yasmramos.glyphui.ui.Label;
import io.github.yasmramos.glyphui.ui.Link;
import io.github.yasmramos.glyphui.ui.Panel;
import io.github.yasmramos.glyphui.ui.PasswordField;
import io.github.yasmramos.glyphui.ui.RadioButton;
import io.github.yasmramos.glyphui.ui.RadioGroup;
import io.github.yasmramos.glyphui.ui.RangeSlider;
import io.github.yasmramos.glyphui.ui.Rating;
import io.github.yasmramos.glyphui.ui.SegmentedControl;
import io.github.yasmramos.glyphui.ui.Slider;
import io.github.yasmramos.glyphui.ui.Spinner;
import io.github.yasmramos.glyphui.ui.StatusBar;
import io.github.yasmramos.glyphui.ui.Stepper;
import io.github.yasmramos.glyphui.ui.TextArea;
import io.github.yasmramos.glyphui.ui.TextField;
import io.github.yasmramos.glyphui.ui.Toast;
import io.github.yasmramos.glyphui.ui.ToggleButton;
import io.github.yasmramos.glyphui.ui.ToggleSwitch;

/**
 * The settings tab: every form control the toolkit ships, grouped into a
 * profile, appearance, defaults and notification section.
 */
final class SettingsPanel {

    private final Application app;
    private final StatusBar status;
    private final Label valueLabel;
    private final Panel preview;

    SettingsPanel(Application app, StatusBar status) {
        this.app = app;
        this.status = status;

        int accent = Theme.current().getAccentColor();
        this.preview = new Panel();
        this.preview.setBackgroundColor(accent);
        Ui.fixed(preview, 64.0f, 24.0f);
        this.valueLabel = Ui.muted(String.format("#%08X", accent));
    }

    Component view() {
        Panel page = Ui.column(16.0f, 24.0f);
        page.add(header());
        page.add(profile());
        page.add(Ui.separator());
        page.add(appearance());
        page.add(defaults());
        page.add(notifications());
        page.add(actions());
        return page;
    }

    private Component header() {
        Panel row = Ui.row(12.0f);
        row.add(Ui.title("Settings"));
        row.add(new Badge("Local"));
        row.add(Ui.spacer());
        row.add(Ui.muted("Changes apply to this workspace only"));
        return row;
    }

    private Component profile() {
        GroupBox group = Ui.group("Profile");

        TextField name = new TextField();
        name.setPlaceholder("Your name");
        name.setText("Yasmín Ramos");
        name.setWidth(280.0f);
        group.add(Ui.field("Display name", name));

        TextField email = new TextField();
        email.setPlaceholder("you@example.com");
        email.setText("hello@example.com");
        email.setWidth(320.0f);
        group.add(Ui.field("Email", email));

        PasswordField password = new PasswordField();
        password.setPlaceholder("Password");
        password.setWidth(280.0f);
        group.add(Ui.field("Password", password));

        TextArea bio = new TextArea();
        bio.setPlaceholder("A short bio…");
        bio.setText("Building the Glyph UI examples.");
        Ui.fixed(bio, 440.0f, 84.0f);
        group.add(Ui.field("Bio", bio));

        CheckBox mentions = new CheckBox("Email me about mentions");
        mentions.setChecked(true);
        mentions.setOnChange(on -> status.setSegmentText(0,
                "Mention emails " + (on ? "on" : "off")));
        group.add(mentions);

        ToggleSwitch publicProfile = new ToggleSwitch("Public profile");
        publicProfile.setOn(true);
        publicProfile.setOnChange(on -> status.setSegmentText(0,
                "Public profile " + (on ? "on" : "off")));
        group.add(publicProfile);
        return group;
    }

    private Component appearance() {
        GroupBox group = Ui.group("Appearance");

        ColorPicker colors = new ColorPicker(
                0xFF4F8CFF, 0xFF2E7D32, 0xFFED6C02, 0xFFD32F2F,
                0xFF7B1FA2, 0xFF00838F, 0xFF455A64, 0xFFE91E63);
        colors.setColumns(8);
        colors.setValue(Theme.current().getAccentColor());
        colors.setWidth(300.0f);
        colors.setOnChange(value -> {
            preview.setBackgroundColor(value);
            valueLabel.setText(String.format("#%08X", value));
            status.setSegmentText(0, "Accent colour updated");
        });

        Panel accent = Ui.row(12.0f);
        Label accentLabel = new Label("Accent");
        accentLabel.setTextColor(Ui.MUTED);
        accentLabel.setWidth(130.0f);
        accent.add(accentLabel);
        accent.add(colors);
        accent.add(preview);
        accent.add(valueLabel);
        group.add(accent);

        SegmentedControl density = new SegmentedControl("Comfortable", "Compact");
        density.setSelectedIndex(0);
        density.setOnChange(index -> status.setSegmentText(0,
                "Density: " + density.getSegmentLabel(index)));
        group.add(Ui.field("Density", density));

        ToggleButton motion = new ToggleButton("Reduce motion");
        motion.setOnChange(on -> status.setSegmentText(0,
                "Reduce motion " + (on ? "on" : "off")));
        group.add(Ui.field("Motion", motion));

        Rating experience = new Rating(5);
        experience.setAllowHalf(true);
        experience.setValue(4.5f);
        experience.setOnChange(value -> status.setSegmentText(0,
                "Rated the example " + value + "/5"));
        group.add(Ui.field("Experience", experience));
        return group;
    }

    private Component defaults() {
        GroupBox group = Ui.group("Defaults");

        Dropdown view = new Dropdown();
        view.addItems("Board", "List", "Timeline");
        view.setSelectedIndex(0);
        Ui.fixed(view, 180.0f, 30.0f);
        view.setOnChange(index -> status.setSegmentText(0,
                "Default view: " + view.getSelectedItem()));
        group.add(Ui.field("Default view", view));

        Spinner rows = new Spinner(120.0f, 28.0f);
        rows.setRange(5.0f, 50.0f);
        rows.setStep(5.0f);
        rows.setValue(20.0f);
        rows.setOnChange(value -> status.setSegmentText(0,
                "Rows per page: " + value.intValue()));
        group.add(Ui.field("Rows per page", rows));

        Slider zoom = new Slider(280.0f, 28.0f);
        zoom.setRange(50.0f, 200.0f);
        zoom.setStep(10.0f);
        zoom.setValue(100.0f);
        zoom.setOnChange(value -> status.setSegmentText(0,
                "Zoom: " + value.intValue() + "%"));
        group.add(Ui.field("Zoom", zoom));

        RangeSlider hours = new RangeSlider(0.0f, 24.0f);
        hours.setStep(1.0f);
        hours.setValues(9.0f, 18.0f);
        hours.setWidth(280.0f);
        hours.setOnChange((lower, upper) -> status.setSegmentText(0,
                "Working hours: " + lower.intValue() + ":00–" + upper.intValue() + ":00"));
        group.add(Ui.field("Working hours", hours));

        Stepper sprint = new Stepper("1 week", "2 weeks", "3 weeks", "4 weeks");
        sprint.setCurrentStep(1);
        sprint.setOnStepChange(step -> status.setSegmentText(0,
                "Sprint length: " + sprint.getStepLabel(step)));
        group.add(Ui.field("Sprint length", sprint));

        Link advanced = new Link("Open advanced settings");
        advanced.setOnClick(() -> Ui.toast(app,
                "Advanced settings would open here", Toast.Level.INFO));
        group.add(advanced);
        return group;
    }

    private Component notifications() {
        GroupBox group = Ui.group("Notifications");

        RadioGroup groupButtons = new RadioGroup();
        RadioButton all = new RadioButton("All activity");
        RadioButton mentions = new RadioButton("Mentions only");
        RadioButton nothing = new RadioButton("Nothing");
        groupButtons.add(all);
        groupButtons.add(mentions);
        groupButtons.add(nothing);
        groupButtons.select(mentions);
        groupButtons.setOnChange(button -> status.setSegmentText(0,
                "Notifications: " + button.getText()));

        Panel radios = Ui.row(18.0f);
        radios.add(all);
        radios.add(mentions);
        radios.add(nothing);
        group.add(radios);

        CheckBox desktop = new CheckBox("Desktop notifications");
        desktop.setChecked(true);
        desktop.setOnChange(on -> status.setSegmentText(0,
                "Desktop notifications " + (on ? "on" : "off")));
        group.add(desktop);

        ToggleSwitch digest = new ToggleSwitch("Weekly digest");
        digest.setOn(true);
        digest.setOnChange(on -> status.setSegmentText(0,
                "Weekly digest " + (on ? "on" : "off")));
        group.add(digest);

        group.add(new Alert(Alert.Level.INFO,
                "Notification delivery is simulated in this example."));
        return group;
    }

    private Component actions() {
        Panel row = Ui.row(12.0f);

        Button save = Ui.primary("Save settings");
        save.setOnClick(() -> {
            status.setSegmentText(0, "Settings saved");
            Ui.toast(app, "Settings saved", Toast.Level.SUCCESS);
        });

        Button reset = new Button("Reset");
        reset.setOnClick(() -> {
            status.setSegmentText(0, "Settings reset");
            Ui.toast(app, "Settings reset to defaults", Toast.Level.WARNING);
        });

        row.add(save);
        row.add(reset);
        row.add(Ui.spacer());

        Link guide = new Link("Settings guide");
        guide.setOnClick(() -> Ui.toast(app,
                "Settings guide opened", Toast.Level.INFO));
        row.add(guide);
        return row;
    }
}
