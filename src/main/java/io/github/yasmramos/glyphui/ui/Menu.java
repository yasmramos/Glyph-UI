package io.github.yasmramos.glyphui.ui;

import io.github.humbleui.skija.Paint;
import io.github.humbleui.skija.PaintMode;
import io.github.yasmramos.glyphui.core.AppContext;
import io.github.yasmramos.glyphui.core.Application;
import io.github.yasmramos.glyphui.events.GlyphKeys;
import io.github.yasmramos.glyphui.events.KeyEvent;
import io.github.yasmramos.glyphui.events.KeyEventType;
import io.github.yasmramos.glyphui.events.MouseEvent;
import io.github.yasmramos.glyphui.events.MouseEventType;
import io.github.yasmramos.glyphui.graphics.Canvas;
import io.github.yasmramos.glyphui.graphics.Image;
import io.github.yasmramos.glyphui.graphics.Theme;

import java.util.ArrayList;
import java.util.List;

/**
 * A drop-down menu: a vertical stack of {@link MenuItem}s (optionally grouped
 * by {@link MenuSeparator}s) that opens below a trigger component and closes
 * when an item is picked, when the user presses outside it, or on ESC.
 *
 * <p>The menu is a normal {@link Panel} that lives in the application's
 * {@link PopupLayer} (see {@link Application#getPopupLayer()}): the layer
 * paints it above the page and routes the pointer to it first, which is what
 * makes "click outside to dismiss" work. {@link #open()} attaches the menu to
 * that layer automatically on first use, so typical wiring is just:</p>
 *
 * <pre>{@code
 * Menu menu = new Menu();
 * menu.addItem("Save").setOnClick(() -> save());
 * menu.setTrigger(toolbarButton);
 * toolbarButton.setOnClick(menu::toggle);
 * }</pre>
 *
 * <p>The menu sizes itself from its rows: width is the widest row plus the
 * chrome padding, height is the stack of rows. Opening near the bottom edge
 * of the layer flips the menu above its trigger instead of clipping.</p>
 *
 * <p>While open, the menu also handles the keyboard: Up/Down move a single
 * highlighted row (skipping separators and disabled rows, wrapping at the
 * ends), Home/End jump to the first/last enabled row, Enter or Space
 * activates the highlighted row and typing a letter jumps to the next row
 * starting with it. The pointer and the keyboard share that one highlight,
 * so only one row ever looks selected.</p>
 *
 * <p>A row can carry a nested menu ({@link MenuItem#setSubmenu(Menu)}): the
 * fly-out opens beside the row on hover, on click, or with Right, and Left
 * returns to the parent. Closing a parent, pressing outside the popups or
 * pressing ESC closes the submenu first. Menus created by a
 * {@link MenuBar} also know their neighbours, so Left/Right walk from one
 * top-level menu to the next while a menu is open.</p>
 */
public class Menu extends Panel {

    /** Inner padding between the popup border and its rows. */
    static final float PADDING = 4.0f;

    /** Alpha applied to the theme border colour for the popup hairline. */
    private static final int BORDER_ALPHA = 160;

    /** Margin kept between a popup and the layer edges, logical units. */
    static final float EDGE_MARGIN = 4.0f;

    private Component trigger;
    private Paint borderPaint;

    /** Layer this menu is registered with, if any (for hover switching). */
    private PopupLayer registeredLayer;

    /** Row highlighted by the keyboard, or null when no row is highlighted. */
    private MenuItem highlighted;

    /** Row that owns this menu when it is a submenu, or null for a root menu. */
    private MenuItem parentItem;

    /** Adjacent menus in the same bar, used by Left/Right navigation. */
    private Menu previousSibling;
    private Menu nextSibling;

    /**
     * Creates a closed menu with no rows and no trigger.
     */
    public Menu() {
        super(0, 0, 0, 0);
        // Popups start hidden: an invisible menu is skipped by the layer's
        // hit-testing and rendering, and isOpen() reports false.
        setVisible(false);
    }

    @Override
    public AccessibleRole getAccessibleRole() {
        return AccessibleRole.MENU;
    }

    @Override
    public String getAccessibleName() {
        String override = accessibleNameOverride();
        if (override != null && !override.isEmpty()) {
            return override;
        }
        if (parentItem != null && parentItem.getText() != null
                && !parentItem.getText().isEmpty()) {
            return parentItem.getText();
        }
        if (trigger != null) {
            String name = trigger.getAccessibleName();
            if (name != null && !name.isEmpty()) {
                return name;
            }
        }
        return super.getAccessibleName();
    }

    // ------------------------------------------------------------------
    // Submenu / sibling wiring
    // ------------------------------------------------------------------

    /**
     * Gets the row that owns this menu when it is a submenu.
     *
     * @return the parent row, or null for a root menu
     */
    public MenuItem getParentItem() {
        return parentItem;
    }

    /**
     * Whether this menu opens from a parent row rather than a trigger.
     *
     * @return true when this is a submenu
     */
    public boolean isSubmenu() {
        return parentItem != null;
    }

    /** Called by {@link MenuItem#setSubmenu(Menu)} when the link changes. */
    void setParentItem(MenuItem parentItem) {
        this.parentItem = parentItem;
    }

    /** Links adjacent menu-bar menus for Left/Right navigation. */
    void setSiblingMenus(Menu previous, Menu next) {
        this.previousSibling = previous;
        this.nextSibling = next;
    }

    // ------------------------------------------------------------------
    // Building
    // ------------------------------------------------------------------

    /**
     * Appends a plain menu item.
     *
     * @param text the row label
     * @return the new row, for further configuration
     */
    public MenuItem addItem(String text) {
        return addItem(text, null);
    }

    /**
     * Appends a menu item with a leading icon.
     *
     * @param text the row label
     * @param icon the leading icon, or null for none
     * @return the new row, for further configuration
     */
    public MenuItem addItem(String text, Image icon) {
        MenuItem item = new MenuItem(text, icon);
        add(item);
        return item;
    }

    /**
     * Appends a divider row after the last item.
     *
     * @return the new separator
     */
    public MenuSeparator addSeparator() {
        MenuSeparator separator = new MenuSeparator();
        add(separator);
        return separator;
    }

    // ------------------------------------------------------------------
    // Trigger / open state
    // ------------------------------------------------------------------

    /**
     * Sets the component (usually the title-bar button) this menu drops down
     * from. The menu aligns its left edge with the trigger and opens just
     * below it (or above it when there is no room below).
     *
     * @param trigger the trigger component (null keeps the current position)
     */
    public void setTrigger(Component trigger) {
        this.trigger = trigger;
        AppContext ctx = context() != null ? context() : AppContext.ofCurrent();
        Application app = ctx != null ? ctx.app() : null;
        if (trigger != null && app != null) {
            // Register eagerly: hover-switching must know this menu's trigger
            // before the menu has ever been opened.
            attachToLayer(app.getPopupLayer());
        } else if (trigger == null) {
            detachFromLayer();
        }
    }

    /**
     * Gets the trigger component.
     *
     * @return the trigger, or null when none is set
     */
    public Component getTrigger() {
        return trigger;
    }

    /**
     * Whether the menu is currently showing.
     *
     * @return true while open
     */
    public boolean isOpen() {
        return isVisible();
    }

    /**
     * Opens the menu below its trigger, sizing it to its rows.
     *
     * <p>On first use the menu joins the application's popup layer (when an
     * {@link Application} is running and the menu is not parented yet). With
     * no application — pure unit tests — the menu still sizes, positions and
     * shows itself; nothing renders it.</p>
     */
    public void open() {
        AppContext ctx = context() != null ? context() : AppContext.ofCurrent();
        Application app = ctx != null ? ctx.app() : null;
        if (getParent() == null && app != null) {
            app.getPopupLayer().add(this);
        }
        if (getParent() instanceof PopupLayer layer) {
            attachToLayer(layer);
        }
        prepareForShow();
        if (isSubmenu()) {
            positionAsSubmenu();
        } else {
            positionNearTrigger();
        }
        setVisible(true);
        // Lay the rows out immediately: Panel.render() would do it on the next
        // frame, but the pointer can reach the popup before that frame is
        // painted, and a row without bounds is not hit-testable (the click
        // would be swallowed by the popup chrome and the menu would ignore it).
        doLayout();
        requestRepaint();
    }

    /**
     * Resets the per-open state and sizes the popup to its rows. Shared by
     * {@link #open()} and by subclasses that position the menu themselves
     * (see {@code ContextMenu}).
     */
    protected void prepareForShow() {
        // Every open starts with no selection: the first arrow key chooses
        // the first (Down) or last (Up) enabled row. A stale submenu from a
        // previous open must not survive the reset.
        closeSubmenus();
        clearHighlight();
        setWidth(getPreferredWidth());
        setHeight(getPreferredHeight());
    }

    /**
     * Closes the menu (no-op when it is already closed). Closing a parent
     * also closes any submenu it had open, so no orphan popup is left behind.
     */
    public void close() {
        if (isVisible()) {
            closeSubmenus();
            clearHighlight();
            setVisible(false);
        }
    }

    /**
     * Opens the menu when closed, closes it when open.
     */
    public void toggle() {
        if (isOpen()) {
            close();
        } else {
            open();
        }
    }

    @Override
    public void remove(Component component) {
        if (component instanceof MenuItem row && row.getSubmenu() != null) {
            row.getSubmenu().close();
        }
        super.remove(component);
    }

    @Override
    public void clear() {
        closeSubmenus();
        super.clear();
    }

    // ------------------------------------------------------------------
    // Keyboard navigation
    // ------------------------------------------------------------------

    /**
     * Gets the row the keyboard has highlighted.
     *
     * @return the highlighted row, or null when none is selected
     */
    public MenuItem getHighlightedItem() {
        return highlighted;
    }

    /**
     * Handles menu navigation keys while the popup is open: Up/Down move the
     * highlight, Home/End jump to the edges, Enter/Space activate the
     * highlighted row. Key releases are ignored so a single press activates
     * once, and closing the menu (from the item handler) leaves nothing
     * highlighted.
     *
     * @param event the key event routed by the popup layer
     */
    @Override
    public void onKeyEvent(KeyEvent event) {
        if (!visible || !enabled || event.getType() != KeyEventType.PRESS) {
            return;
        }
        int key = event.getKeyCode();
        if (key == GlyphKeys.DOWN) {
            moveHighlight(1);
        } else if (key == GlyphKeys.UP) {
            moveHighlight(-1);
        } else if (key == GlyphKeys.HOME) {
            highlightEdge(true);
        } else if (key == GlyphKeys.END) {
            highlightEdge(false);
        } else if (key == GlyphKeys.ENTER || key == GlyphKeys.SPACE) {
            if (highlighted != null) {
                highlighted.fire();
            }
        } else if (key == GlyphKeys.RIGHT) {
            if (!enterSubmenu()) {
                switchToSibling(nextSibling);
            }
        } else if (key == GlyphKeys.LEFT) {
            if (isSubmenu()) {
                close();
            } else {
                switchToSibling(previousSibling);
            }
        }
    }

    /**
     * Opens the submenu of the highlighted row (or of the hovered row when
     * the keyboard has no selection yet) and moves the highlight into it.
     *
     * @return true when a submenu was entered
     */
    private boolean enterSubmenu() {
        MenuItem row = highlighted != null ? highlighted : hoveredRow();
        if (row == null || !row.hasSubmenu()) {
            return false;
        }
        openSubmenu(row);
        Menu submenu = row.getSubmenu();
        if (submenu != null) {
            submenu.highlightFirst();
        }
        return true;
    }

    /**
     * Moves to the previous/next menu in the same menu bar. A menu without a
     * sibling (a standalone drop-down) ignores the key.
     */
    private void switchToSibling(Menu sibling) {
        if (sibling == null || sibling == this) {
            return;
        }
        close();
        sibling.open();
        sibling.highlightFirst();
    }

    /** The row currently painted as hovered, or null. */
    private MenuItem hoveredRow() {
        for (Component child : children) {
            if (child instanceof MenuItem row && row.isVisible() && row.isEnabled()
                    && row.getState() == ComponentState.HOVER) {
                return row;
            }
        }
        return null;
    }

    /**
     * Jumps to the next enabled row whose label starts with the typed letter,
     * cycling through same-initial rows on repeated presses (native menu-bar
     * behaviour). Case is ignored.
     *
     * @param codepoint the printable character typed by the user
     * @return true when a row matched and is now highlighted
     */
    public boolean onCharTyped(int codepoint) {
        if (!visible || !enabled) {
            return false;
        }
        char target = Character.toLowerCase((char) codepoint);
        List<MenuItem> rows = enabledRows();
        if (rows.isEmpty()) {
            return false;
        }
        int start = 0;
        if (highlighted != null) {
            int index = rows.indexOf(highlighted);
            if (index >= 0) {
                start = index + 1;
            }
        }
        for (int i = 0; i < rows.size(); i++) {
            MenuItem row = rows.get((start + i) % rows.size());
            String text = row.getText();
            if (text == null) {
                continue;
            }
            String label = text.stripLeading();
            if (!label.isEmpty()
                    && Character.toLowerCase(label.charAt(0)) == target) {
                setHighlighted(row);
                return true;
            }
        }
        return false;
    }

    /**
     * Pointer moves take over the keyboard highlight: when the pointer lands
     * on a different row (or off the rows entirely) the old highlighted row
     * is cleared, so the row under the cursor is the only one highlighted.
     */
    @Override
    public boolean onMouseEvent(MouseEvent event) {
        if (event.getType() == MouseEventType.MOVE
                || event.getType() == MouseEventType.DRAG) {
            float localX = event.getX() - getX();
            float localY = event.getY() - getY();
            MenuItem underPointer = itemAt(localX, localY);
            // Clear unless the pointer is already on the keyboard-selected
            // row: that also drops a stale mouse hover after the pointer
            // leaves the rows (only the row under the pointer gets a MOVE).
            if (underPointer == null || underPointer != highlighted) {
                clearHighlight();
            }
            // Hovering a row with a submenu opens it; moving onto any other
            // row (or off the rows) closes the previous submenu.
            if (underPointer != null && underPointer.hasSubmenu()) {
                openSubmenu(underPointer);
            } else {
                closeSubmenus();
            }
        } else if (event.getType() == MouseEventType.PRESS) {
            // Pressing a plain row dismisses an open fly-out immediately, so
            // a press-and-drag-away does not leave it floating.
            MenuItem underPointer = itemAt(event.getX() - getX(), event.getY() - getY());
            if (underPointer != null && !underPointer.hasSubmenu()) {
                closeSubmenus();
            }
        }
        return super.onMouseEvent(event);
    }

    private void moveHighlight(int direction) {
        List<MenuItem> rows = enabledRows();
        if (rows.isEmpty()) {
            return;
        }
        int index = (highlighted == null) ? -1 : rows.indexOf(highlighted);
        if (index < 0) {
            setHighlighted(direction > 0 ? rows.get(0) : rows.get(rows.size() - 1));
            return;
        }
        int next = Math.floorMod(index + direction, rows.size());
        setHighlighted(rows.get(next));
    }

    private void highlightEdge(boolean first) {
        List<MenuItem> rows = enabledRows();
        if (rows.isEmpty()) {
            return;
        }
        setHighlighted(first ? rows.get(0) : rows.get(rows.size() - 1));
    }

    /**
     * The enabled rows in visual order: disabled rows and separators never
     * receive the keyboard highlight.
     */
    private List<MenuItem> enabledRows() {
        List<MenuItem> rows = new ArrayList<>();
        for (Component child : children) {
            if (child instanceof MenuItem row && row.isVisible() && row.isEnabled()) {
                rows.add(row);
            }
        }
        return rows;
    }

    /**
     * Finds the row under a point expressed in this menu's local coordinates.
     */
    private MenuItem itemAt(float localX, float localY) {
        for (Component child : children) {
            if (child instanceof MenuItem row && row.isVisible()
                    && row.isEnabled() && child.contains(localX, localY)) {
                return row;
            }
        }
        return null;
    }

    // ------------------------------------------------------------------
    // Submenus
    // ------------------------------------------------------------------

    /**
     * Opens the submenu attached to the given row, placing it beside the row
     * (right edge, flipping left when the layer has no room). The parent menu
     * stays open and the submenu joins the same popup layer, so it is painted
     * on top and receives the keyboard first.
     *
     * @param row the row whose submenu to open
     */
    void openSubmenu(MenuItem row) {
        if (row == null || !row.isEnabled() || row.getSubmenu() == null) {
            return;
        }
        Menu submenu = row.getSubmenu();
        closeSubmenusExcept(submenu);
        if (submenu.isOpen() && submenu.getParentItem() == row) {
            return;
        }
        submenu.ensureInLayer();
        submenu.prepareForShow();
        submenu.positionAsSubmenu();
        submenu.setVisible(true);
        submenu.doLayout();
        requestRepaint();
    }

    /** Closes every open submenu of this menu. */
    void closeSubmenus() {
        closeSubmenusExcept(null);
    }

    /**
     * The top-level menu of this chain: this menu itself for a root, or the
     * outermost ancestor for a submenu. Picking an action closes the whole
     * chain, the way native menu bars dismiss every fly-out at once.
     */
    Menu rootMenu() {
        Menu menu = this;
        while (menu.isSubmenu()) {
            Menu parent = menu.findParentMenu();
            if (parent == null) {
                break;
            }
            menu = parent;
        }
        return menu;
    }

    private void closeSubmenusExcept(Menu keep) {
        for (Component child : children) {
            if (child instanceof MenuItem row) {
                Menu submenu = row.getSubmenu();
                if (submenu != null && submenu != keep && submenu.isOpen()) {
                    submenu.close();
                }
            }
        }
    }

    /**
     * Makes sure a submenu has a host so its coordinates are meaningful: the
     * application's popup layer when one is running, otherwise the parent
     * menu's own host (headless tests build trees without an application).
     */
    private void ensureInLayer() {
        if (getParent() != null) {
            if (getParent() instanceof PopupLayer layer) {
                attachToLayer(layer);
            }
            return;
        }
        AppContext ctx = context() != null ? context() : AppContext.ofCurrent();
        Application app = ctx != null ? ctx.app() : null;
        if (app != null) {
            app.getPopupLayer().add(this);
            attachToLayer(app.getPopupLayer());
            return;
        }
        Menu parentMenu = findParentMenu();
        Panel host = parentMenu != null ? parentMenu.getParent() : null;
        if (host != null) {
            host.add(this);
        }
    }

    /** The menu that contains the row owning this submenu, or null. */
    private Menu findParentMenu() {
        if (parentItem == null) {
            return null;
        }
        for (Component c = parentItem.getParent(); c != null; c = c.getParent()) {
            if (c instanceof Menu menu) {
                return menu;
            }
        }
        return null;
    }

    /**
     * Places this submenu beside its parent row: flush with the parent's
     * right edge and aligned with the row. It flips to the left edge when the
     * right side would overflow the host, and shifts up at the bottom.
     */
    private void positionAsSubmenu() {
        Menu parentMenu = findParentMenu();
        if (parentMenu == null) {
            return;
        }
        float parentWidth = parentMenu.getWidth() > 0.0f
                ? parentMenu.getWidth() : parentMenu.getPreferredWidth();
        float rowY = parentMenu.getY() + parentItem.getY();
        float rightX = parentMenu.getX() + parentWidth;
        float leftX = parentMenu.getX() - getWidth();

        Panel host = getParent();
        float hostWidth = (host != null && host.getWidth() > 0.0f)
                ? host.getWidth() : Float.MAX_VALUE;
        float hostHeight = (host != null && host.getHeight() > 0.0f)
                ? host.getHeight() : Float.MAX_VALUE;

        float x = rightX;
        if (hostWidth != Float.MAX_VALUE && x + getWidth() > hostWidth) {
            x = leftX >= 0.0f ? leftX : Math.max(0.0f, hostWidth - getWidth());
        }
        setX(Math.max(0.0f, x));

        float y = rowY;
        if (hostHeight != Float.MAX_VALUE && y + getHeight() > hostHeight) {
            y = Math.max(0.0f, hostHeight - getHeight());
        }
        setY(Math.max(0.0f, y));
    }

    /** Highlights the first enabled row, used when entering a submenu. */
    void highlightFirst() {
        List<MenuItem> rows = enabledRows();
        if (!rows.isEmpty()) {
            setHighlighted(rows.get(0));
        }
    }

    /**
     * Selects one row and clears every other row's hover state, so the
     * keyboard and the pointer can never leave two rows looking selected.
     */
    private void setHighlighted(MenuItem item) {
        if (highlighted == item) {
            return;
        }
        highlighted = item;
        for (Component child : children) {
            if (!(child instanceof MenuItem row)) {
                continue;
            }
            if (row == item) {
                row.setState(ComponentState.HOVER);
            } else if (row.getState() == ComponentState.HOVER) {
                row.setState(ComponentState.IDLE);
            }
        }
    }

    /**
     * Clears a pointer hover when the pointer leaves the popup, keeping a
     * keyboard selection intact. Rows only receive a MOVE while the pointer
     * is over them, so without this the last hovered row would stay painted.
     */
    void clearPointerHover() {
        for (Component child : children) {
            if (child instanceof MenuItem row && row != highlighted
                    && row.getState() == ComponentState.HOVER) {
                row.setState(ComponentState.IDLE);
            }
        }
        // The pointer left every popup: a submenu opened by hover must not
        // stay on screen next to a parent the user has moved away from.
        closeSubmenus();
    }

    /** Drops the keyboard selection (also clears a pointer hover). */
    private void clearHighlight() {
        highlighted = null;
        for (Component child : children) {
            if (child instanceof MenuItem row
                    && row.getState() == ComponentState.HOVER) {
                row.setState(ComponentState.IDLE);
            }
        }
    }

    /**
     * Places the menu against its trigger: left-aligned, directly below it,
     * flipping above when the layer has no room below. Without a trigger the
     * current position is kept.
     */
    private void positionNearTrigger() {
        if (trigger == null) {
            return;
        }
        float triggerX = 0.0f;
        float triggerY = 0.0f;
        for (Component c = trigger; c != null; c = c.getParent()) {
            triggerX += c.getX();
            triggerY += c.getY();
        }

        float belowY = triggerY + trigger.getHeight();
        float menuHeight = getHeight();
        float menuWidth = getWidth();
        Panel layer = getParent();
        float layerWidth = (layer != null && layer.getWidth() > 0.0f)
                ? layer.getWidth() : Float.MAX_VALUE;
        float layerHeight = (layer != null && layer.getHeight() > 0.0f)
                ? layer.getHeight() : Float.MAX_VALUE;

        // A trigger near the right edge must not push the popup off-screen:
        // shift it left just enough to fit, the way native menus do.
        float x = triggerX;
        if (layerWidth != Float.MAX_VALUE && x + menuWidth > layerWidth) {
            x = Math.max(0.0f, layerWidth - menuWidth - EDGE_MARGIN);
        }
        setX(Math.max(0.0f, x));

        setY(belowY + menuHeight <= layerHeight
                ? belowY
                : Math.max(0.0f, Math.min(triggerY - menuHeight,
                        layerHeight - menuHeight)));
    }

    // ------------------------------------------------------------------
    // Sizing / layout
    // ------------------------------------------------------------------

    @Override
    public float getPreferredWidth() {
        float rows = 0.0f;
        for (Component child : children) {
            rows = Math.max(rows, child.getPreferredWidth());
        }
        return 2.0f * PADDING + rows;
    }

    @Override
    public float getPreferredHeight() {
        float rows = 0.0f;
        for (Component child : children) {
            rows += child.getPreferredHeight();
        }
        return 2.0f * PADDING + rows;
    }

    /**
     * Stacks the rows top to bottom inside the popup. Runs on every render
     * (the Panel contract), which keeps rows glued together even when the
     * item set changes while the menu is open.
     */
    @Override
    public void doLayout() {
        if (!visible) {
            return;
        }
        float innerWidth = Math.max(0.0f, width - 2.0f * PADDING);
        float rowY = PADDING;
        for (Component child : children) {
            float rowHeight = child.getPreferredHeight();
            child.setX(PADDING);
            child.setY(rowY);
            // Layout-assigned size, not an explicit one: rows keep measuring
            // themselves from their text so the menu can re-size on reopen.
            child.applyLayoutSize(innerWidth, rowHeight);
            rowY += rowHeight;
        }
    }

    // ------------------------------------------------------------------
    // Rendering
    // ------------------------------------------------------------------

    @Override
    protected void render(Canvas canvas) {
        // Popup surface reads as chrome above the page: the control colour
        // separates it from the window background beneath. Use the setter,
        // not the field: Panel only fills its bounds when the background is
        // explicit (CSS or setBackgroundColor), otherwise the page shows
        // through the popup and the rows look translucent.
        Theme theme = getTheme();
        setBackgroundColor(theme.getControlNormalColor());
        // The popup owns its elevation: draw the shared drop shadow before the
        // surface so the panel fill covers the blur that falls inside it.
        canvas.drawShadow(0, 0, width, height, 0.0f, Canvas.Elevation.MEDIUM);
        super.render(canvas);

        // Hairline border on top of everything: rows are inset by PADDING,
        // so the outline never crosses their highlight.
        if (borderPaint == null) {
            borderPaint = new Paint();
            borderPaint.setAntiAlias(true);
            borderPaint.setMode(PaintMode.STROKE);
            borderPaint.setStrokeWidth(1.0f);
        }
        int color = theme.getBorderColor();
        borderPaint.setColor((BORDER_ALPHA << 24) | (color & 0x00FFFFFF));
        canvas.drawRect(0.5f, 0.5f, width - 1.0f, height - 1.0f, borderPaint);
    }

    /**
     * Tracks this menu in a popup layer so hover-switching can find it while
     * it is closed. Idempotent.
     */
    private void attachToLayer(PopupLayer layer) {
        if (layer == null || layer == registeredLayer) {
            return;
        }
        detachFromLayer();
        registeredLayer = layer;
        layer.registerMenu(this);
    }

    private void detachFromLayer() {
        if (registeredLayer != null) {
            registeredLayer.unregisterMenu(this);
            registeredLayer = null;
        }
    }

    @Override
    protected void onDispose() {
        if (parentItem != null) {
            MenuItem owner = parentItem;
            parentItem = null;
            if (owner.getSubmenu() == this) {
                owner.setSubmenu(null);
            }
        }
        detachFromLayer();
        if (borderPaint != null) {
            borderPaint.close();
            borderPaint = null;
        }
        super.onDispose();
    }
}
