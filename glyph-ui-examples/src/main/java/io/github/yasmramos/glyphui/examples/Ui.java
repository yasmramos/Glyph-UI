package io.github.yasmramos.glyphui.examples;

import io.github.yasmramos.glyphui.core.Application;
import io.github.yasmramos.glyphui.graphics.Image;
import io.github.yasmramos.glyphui.graphics.Theme;
import io.github.yasmramos.glyphui.layout.FlexLayout;
import io.github.yasmramos.glyphui.layout.FlowLayout;
import io.github.yasmramos.glyphui.style.Style;
import io.github.yasmramos.glyphui.style.StyleProperty;
import io.github.yasmramos.glyphui.ui.Avatar;
import io.github.yasmramos.glyphui.ui.Button;
import io.github.yasmramos.glyphui.ui.Card;
import io.github.yasmramos.glyphui.ui.Component;
import io.github.yasmramos.glyphui.ui.GroupBox;
import io.github.yasmramos.glyphui.ui.Label;
import io.github.yasmramos.glyphui.ui.Panel;
import io.github.yasmramos.glyphui.ui.ScrollPane;
import io.github.yasmramos.glyphui.ui.Separator;
import io.github.yasmramos.glyphui.ui.Toast;
import io.github.yasmramos.glyphui.ui.Tooltip;

import java.io.IOException;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Small factory helpers shared by the example screens. Keeping the layout and
 * colour conventions here makes the screen classes read as UI structure instead
 * of repeated boilerplate.
 */
final class Ui {

    static final int MUTED = 0xFF9CA3AF;
    static final int SUBTLE = 0xFF6B7280;
    static final int WHITE = 0xFFFFFFFF;

    private static final ScheduledExecutorService TOAST_TIMER =
            Executors.newSingleThreadScheduledExecutor(runnable -> {
                Thread thread = new Thread(runnable, "glyph-ui-toast-timer");
                thread.setDaemon(true);
                return thread;
            });

    private Ui() {
    }

    static FlexLayout columnLayout(float gap, float padding) {
        FlexLayout layout = new FlexLayout(FlexLayout.Direction.COLUMN,
                FlexLayout.Justify.FLEX_START, FlexLayout.Align.STRETCH);
        layout.setGap(gap);
        layout.setPadding(padding);
        return layout;
    }

    static Panel column(float gap, float padding) {
        Panel panel = new Panel();
        panel.setLayoutManager(columnLayout(gap, padding));
        return panel;
    }

    static Panel row(float gap) {
        Panel panel = new Panel();
        FlexLayout layout = new FlexLayout(FlexLayout.Direction.ROW,
                FlexLayout.Justify.FLEX_START, FlexLayout.Align.CENTER);
        layout.setGap(gap);
        layout.setPadding(0.0f);
        panel.setLayoutManager(layout);
        return panel;
    }

    static Panel rowTop(float gap) {
        Panel panel = row(gap);
        panel.setLayoutManager(new FlexLayout(FlexLayout.Direction.ROW,
                FlexLayout.Justify.FLEX_START, FlexLayout.Align.FLEX_START));
        ((FlexLayout) panel.getLayoutManager()).setGap(gap);
        return panel;
    }

    static Panel cards(float gap) {
        Panel panel = new Panel();
        FlexLayout layout = new FlexLayout(FlexLayout.Direction.ROW,
                FlexLayout.Justify.FLEX_START, FlexLayout.Align.STRETCH);
        layout.setGap(gap);
        layout.setPadding(0.0f);
        panel.setLayoutManager(layout);
        return panel;
    }

    static Panel chipRow(Component... chips) {
        Panel panel = new Panel();
        FlowLayout layout = new FlowLayout(8.0f, 0.0f);
        panel.setLayoutManager(layout);
        for (Component chip : chips) {
            panel.add(chip);
        }
        return panel;
    }

    static Label title(String text) {
        return label(text, 26.0f, Theme.current().getForegroundColor());
    }

    static Label heading(String text) {
        return label(text, 18.0f, Theme.current().getForegroundColor());
    }

    static Label caption(String text) {
        return label(text, 12.0f, MUTED);
    }

    static Label muted(String text) {
        return label(text, 13.0f, MUTED);
    }

    static Label label(String text, float size, int color) {
        Label label = new Label(text);
        label.setFontSize(size);
        label.setTextColor(color);
        return label;
    }

    static Separator separator() {
        return new Separator();
    }

    static Separator verticalSeparator(float height) {
        Separator separator = new Separator(Separator.Orientation.VERTICAL);
        separator.setHeight(height);
        return separator;
    }

    static void grow(Component component) {
        Style.Builder builder = Style.builder().putAll(component.getInlineStyle());
        builder.setFloat(StyleProperty.FLEX_GROW, 1.0f);
        component.setInlineStyle(builder.build());
    }

    static Component spacer() {
        Panel panel = new Panel();
        grow(panel);
        return panel;
    }

    static ScrollPane scroll(Component content) {
        ScrollPane pane = new ScrollPane();
        Style.Builder builder = Style.builder().putAll(content.getInlineStyle());
        builder.setFloat(StyleProperty.FLEX_SHRINK, 0.0f);
        content.setInlineStyle(builder.build());
        pane.add(content);
        grow(pane);
        return pane;
    }

    static void fixed(Component component, float width, float height) {
        component.setWidth(width);
        component.setHeight(height);
    }

    static Card card(String title, float width) {
        Card card = new Card(title);
        card.setWidth(width);
        return card;
    }

    static GroupBox group(String title) {
        return new GroupBox(title);
    }

    static Button primary(String text) {
        Button button = new Button(text);
        int accent = Theme.current().getAccentColor();
        button.setNormalColor(accent);
        button.setHoverColor(accent);
        button.setPressedColor(accent);
        button.setBorderColor(accent);
        button.setTextColor(WHITE);
        return button;
    }

    static Avatar avatar(String initials, float size) {
        Avatar avatar = new Avatar(initials);
        avatar.setWidth(size);
        avatar.setHeight(size);
        return avatar;
    }

    static Panel field(String label, Component control) {
        return field(label, 130.0f, control);
    }

    static Panel field(String label, float labelWidth, Component control) {
        Panel row = row(12.0f);
        Label name = new Label(label);
        name.setTextColor(MUTED);
        name.setWidth(labelWidth);
        row.add(name);
        row.add(control);
        return row;
    }

    static void tooltip(Component anchor, String text) {
        Tooltip tooltip = Tooltip.attach(anchor, text);
        // The example has no animation loop for tooltips; show immediately.
        tooltip.setDelaySeconds(0.0f);
    }

    static void toast(Application app, String text, Toast.Level level) {
        Toast toast = Toast.show(text, level);
        long delay = Math.max(1L, (long) (toast.getDurationSeconds() * 1000.0f));
        TOAST_TIMER.schedule(() -> {
            if (app == null) {
                toast.dismiss();
                return;
            }
            try {
                app.runOnUiThread(toast::dismiss);
            } catch (RuntimeException ignored) {
                // The window closed while the notification was pending.
            }
        }, delay, TimeUnit.MILLISECONDS);
    }

    static Image image(String name) {
        try {
            return Image.loadResource("/icons/" + name + ".png");
        } catch (IOException e) {
            return null;
        }
    }
}
