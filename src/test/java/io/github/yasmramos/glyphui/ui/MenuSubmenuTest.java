package io.github.yasmramos.glyphui.ui;

import io.github.yasmramos.glyphui.TestBase;
import io.github.yasmramos.glyphui.events.GlyphKeys;
import io.github.yasmramos.glyphui.events.KeyEvent;
import io.github.yasmramos.glyphui.events.KeyEventType;
import io.github.yasmramos.glyphui.events.KeyModifier;
import io.github.yasmramos.glyphui.events.MouseButton;
import io.github.yasmramos.glyphui.events.MouseEvent;
import io.github.yasmramos.glyphui.events.MouseEventType;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for submenus and menu-bar keyboard navigation: the row/submenu
 * link, the chevron sizing, pointer and keyboard entry, fly-out placement,
 * dismissal order and the Left/Right walk across a menu bar. Everything runs
 * headless.
 */
public class MenuSubmenuTest extends TestBase {

    private static KeyEvent key(int keyCode) {
        return new KeyEvent(KeyEventType.PRESS, keyCode, '\0',
                EnumSet.noneOf(KeyModifier.class));
    }

    private static MouseEvent move(float x, float y) {
        return new MouseEvent(MouseEventType.MOVE, (int) x, (int) y,
                MouseButton.LEFT, 0);
    }

    private static MouseEvent press(float x, float y) {
        return new MouseEvent(MouseEventType.PRESS, (int) x, (int) y,
                MouseButton.LEFT, 1);
    }

    private static void click(MenuItem item) {
        int x = (int) item.getX() + 3;
        int y = (int) item.getY() + 3;
        item.onMouseEvent(new MouseEvent(MouseEventType.PRESS, x, y,
                MouseButton.LEFT, 1));
        item.onMouseEvent(new MouseEvent(MouseEventType.RELEASE, x, y,
                MouseButton.LEFT, 1));
    }

    // ------------------------------------------------------------------
    // Model
    // ------------------------------------------------------------------

    @Test
    public void setSubmenuLinksBothEndsAndDetachingClearsThem() {
        Menu menu = new Menu();
        MenuItem row = menu.addItem("Exportar");
        Menu submenu = new Menu();

        row.setSubmenu(submenu);

        assertTrue(row.hasSubmenu());
        assertSame(submenu, row.getSubmenu());
        assertSame(row, submenu.getParentItem());
        assertTrue(submenu.isSubmenu());
        assertEquals("Exportar", submenu.getAccessibleName());

        row.setSubmenu(null);

        assertFalse(row.hasSubmenu());
        assertNull(submenu.getParentItem());
        assertFalse(submenu.isSubmenu());
    }

    @Test
    public void addSubmenuCreatesAnEmptyLinkedMenu() {
        MenuItem row = new MenuItem("Exportar");

        Menu submenu = row.addSubmenu();

        assertSame(submenu, row.getSubmenu());
        assertSame(row, submenu.getParentItem());
        assertTrue(submenu.getChildren().isEmpty());
    }

    @Test
    public void menusAndMenuBarsExposeAccessibleRolesAndNames() {
        Menu menu = new Menu();
        assertEquals(AccessibleRole.MENU, menu.getAccessibleRole());

        Button trigger = new Button("Archivo");
        menu.setTrigger(trigger);
        assertEquals("Archivo", menu.getAccessibleName(),
                "a drop-down inherits its trigger's accessible name");

        menu.setAccessibleName("Menú Archivo");
        assertEquals("Menú Archivo", menu.getAccessibleName());

        MenuBar bar = new MenuBar();
        bar.addMenu("Archivo");
        bar.addMenu("Editar");
        assertEquals(AccessibleRole.MENU_BAR, bar.getAccessibleRole());
        assertEquals("Archivo, Editar", bar.getAccessibleName());

        bar.setAccessibleName("Barra de menús");
        assertEquals("Barra de menús", bar.getAccessibleName());
    }

    @Test
    public void aSubmenuRowReservesRoomForItsChevron() {
        MenuItem plain = new MenuItem("Exportar");
        MenuItem withSubmenu = new MenuItem("Exportar");
        withSubmenu.addSubmenu();

        assertTrue(withSubmenu.getPreferredWidth() > plain.getPreferredWidth(),
                "the trailing chevron must widen the row");
        assertEquals(plain.getPreferredHeight(), withSubmenu.getPreferredHeight(), 0.01f,
                "the chevron is vertical-centre only and must not change the row height");
    }

    // ------------------------------------------------------------------
    // Pointer
    // ------------------------------------------------------------------

    @Test
    public void clickingASubmenuRowOpensItWithoutFiringOrClosingTheParent() {
        Menu menu = new Menu();
        MenuItem row = menu.addItem("Exportar");
        Menu submenu = row.addSubmenu();
        submenu.addItem("PDF");
        boolean[] fired = {false};
        row.setOnClick(() -> fired[0] = true);
        menu.open();
        menu.doLayout();

        click(row);

        assertFalse(fired[0], "a submenu row is a group heading, not an action");
        assertTrue(submenu.isOpen(), "the submenu opens");
        assertTrue(menu.isOpen(), "the parent menu stays up");
    }

    @Test
    public void hoveringASubmenuRowOpensItAndAnotherRowClosesIt() {
        Menu menu = new Menu();
        MenuItem export = menu.addItem("Exportar");
        MenuItem print = menu.addItem("Imprimir");
        Menu submenu = export.addSubmenu();
        submenu.addItem("PDF");
        menu.open();
        menu.doLayout();

        menu.onMouseEvent(move(export.getX() + 3, export.getY() + 3));
        assertTrue(submenu.isOpen(), "hover opens the fly-out");

        menu.onMouseEvent(move(print.getX() + 3, print.getY() + 3));
        assertFalse(submenu.isOpen(), "moving to another row closes it");
    }

    @Test
    public void aDisabledSubmenuRowNeverOpens() {
        Menu menu = new Menu();
        MenuItem row = menu.addItem("Exportar");
        Menu submenu = row.addSubmenu();
        submenu.addItem("PDF");
        row.setEnabled(false);
        menu.open();
        menu.doLayout();

        menu.onMouseEvent(move(row.getX() + 3, row.getY() + 3));
        assertFalse(submenu.isOpen(), "hovering a disabled row must not open it");

        menu.onKeyEvent(key(GlyphKeys.DOWN));
        menu.onKeyEvent(key(GlyphKeys.RIGHT));
        assertFalse(submenu.isOpen(), "keyboard must skip the disabled row");
        assertNull(menu.getHighlightedItem());
    }

    @Test
    public void pressingAPlainRowClosesAnOpenSubmenu() {
        Menu menu = new Menu();
        MenuItem export = menu.addItem("Exportar");
        MenuItem print = menu.addItem("Imprimir");
        Menu submenu = export.addSubmenu();
        submenu.addItem("PDF");
        menu.open();
        menu.doLayout();

        menu.onMouseEvent(move(export.getX() + 3, export.getY() + 3));
        assertTrue(submenu.isOpen());

        menu.onMouseEvent(press(print.getX() + 3, print.getY() + 3));

        assertFalse(submenu.isOpen());
    }

    @Test
    public void movingOffTheRowsClosesTheOpenSubmenu() {
        Menu menu = new Menu();
        MenuItem export = menu.addItem("Exportar");
        Menu submenu = export.addSubmenu();
        submenu.addItem("PDF");
        menu.open();
        menu.doLayout();

        menu.onMouseEvent(move(export.getX() + 3, export.getY() + 3));
        assertTrue(submenu.isOpen());

        // The popup padding is inside the menu but not on a row.
        menu.onMouseEvent(move(1, 1));
        assertFalse(submenu.isOpen());
    }

    // ------------------------------------------------------------------
    // Keyboard
    // ------------------------------------------------------------------

    @Test
    public void rightEntersTheHighlightedSubmenuAndLeftReturnsToTheParent() {
        Menu menu = new Menu();
        MenuItem export = menu.addItem("Exportar");
        Menu submenu = export.addSubmenu();
        MenuItem pdf = submenu.addItem("PDF");
        menu.open();
        menu.doLayout();

        menu.onKeyEvent(key(GlyphKeys.DOWN));
        assertSame(export, menu.getHighlightedItem());

        menu.onKeyEvent(key(GlyphKeys.RIGHT));

        assertTrue(submenu.isOpen(), "Right opens the fly-out");
        assertSame(pdf, submenu.getHighlightedItem(),
                "the highlight moves into the submenu");

        submenu.onKeyEvent(key(GlyphKeys.LEFT));

        assertFalse(submenu.isOpen(), "Left leaves the submenu");
        assertSame(export, menu.getHighlightedItem(),
                "the parent row keeps the highlight");
    }

    @Test
    public void enterOnASubmenuRowOpensItInsteadOfClosingTheMenu() {
        Menu menu = new Menu();
        MenuItem export = menu.addItem("Exportar");
        Menu submenu = export.addSubmenu();
        submenu.addItem("PDF");
        menu.open();
        menu.doLayout();

        menu.onKeyEvent(key(GlyphKeys.DOWN));
        menu.onKeyEvent(key(GlyphKeys.ENTER));

        assertTrue(submenu.isOpen());
        assertTrue(menu.isOpen(), "Enter on a submenu row must not close the parent");
    }

    @Test
    public void rightWithoutASubmenuWalksToTheNextMenuInTheBar() {
        MenuBar bar = new MenuBar();
        Menu file = bar.addMenu("Archivo");
        MenuItem fileItem = file.addItem("Nuevo");
        Menu edit = bar.addMenu("Editar");
        MenuItem editItem = edit.addItem("Copiar");
        file.open();

        file.onKeyEvent(key(GlyphKeys.RIGHT));

        assertFalse(file.isOpen(), "the current menu closes");
        assertTrue(edit.isOpen(), "the next menu opens");
        assertSame(editItem, edit.getHighlightedItem(),
                "the first row of the next menu is highlighted");

        edit.onKeyEvent(key(GlyphKeys.LEFT));

        assertTrue(file.isOpen(), "Left walks back");
        assertSame(fileItem, file.getHighlightedItem());
    }

    // ------------------------------------------------------------------
    // Placement and dismissal
    // ------------------------------------------------------------------

    @Test
    public void aSubmenuOpensFlushWithTheParentsRightEdge() {
        Panel host = new Panel(0, 0, 400, 300);
        Menu menu = new Menu();
        host.add(menu);
        MenuItem export = menu.addItem("Exportar");
        Menu submenu = export.addSubmenu();
        submenu.addItem("PDF");
        menu.setX(10);
        menu.setY(10);
        menu.open();
        menu.doLayout();

        click(export);

        assertSame(host, submenu.getParent(), "the fly-out joins the parent's host");
        assertEquals(menu.getX() + menu.getWidth(), submenu.getX(), 0.01f,
                "the fly-out starts where the parent ends");
        assertEquals(menu.getY() + export.getY(), submenu.getY(), 0.01f,
                "the fly-out aligns with its row");
    }

    @Test
    public void aSubmenuFlipsLeftWhenTheRightEdgeWouldOverflow() {
        Panel host = new Panel(0, 0, 400, 300);
        Menu menu = new Menu();
        host.add(menu);
        MenuItem export = menu.addItem("Exportar");
        Menu submenu = export.addSubmenu();
        submenu.addItem("PDF");
        menu.setX(330);
        menu.setY(10);
        menu.open();
        menu.doLayout();

        click(export);

        assertEquals(menu.getX() - submenu.getWidth(), submenu.getX(), 0.01f,
                "the fly-out flips to the parent's left edge");
        assertTrue(submenu.getX() >= 0.0f);
    }

    @Test
    public void aSubmenuShiftsUpWhenTheBottomWouldOverflow() {
        Panel host = new Panel(0, 0, 400, 300);
        Menu menu = new Menu();
        host.add(menu);
        MenuItem export = menu.addItem("Exportar");
        Menu submenu = export.addSubmenu();
        submenu.addItem("PDF");
        menu.setX(10);
        menu.setY(280);
        menu.open();
        menu.doLayout();

        click(export);

        assertEquals(300.0f - submenu.getHeight(), submenu.getY(), 0.01f,
                "the fly-out shifts up so it stays inside the window");
        assertTrue(submenu.getY() >= 0.0f);
    }

    @Test
    public void escapeClosesTheSubmenuBeforeTheParent() {
        PopupLayer layer = new PopupLayer();
        layer.setWidth(400.0f);
        layer.setHeight(300.0f);
        Menu menu = new Menu();
        layer.add(menu);
        MenuItem export = menu.addItem("Exportar");
        Menu submenu = export.addSubmenu();
        submenu.addItem("PDF");
        menu.open();
        menu.doLayout();
        click(export);

        assertTrue(layer.closeOnEscape());
        assertFalse(submenu.isOpen(), "the fly-out goes first");
        assertTrue(menu.isOpen());

        assertTrue(layer.closeOnEscape());
        assertFalse(menu.isOpen());
    }

    @Test
    public void submenusNestToAnyDepthAndDismissTogether() {
        Menu root = new Menu();
        MenuItem export = root.addItem("Exportar");
        Menu images = export.addSubmenu();
        MenuItem image = images.addItem("Imagen");
        Menu formats = image.addSubmenu();
        MenuItem png = formats.addItem("PNG");
        boolean[] fired = {false};
        png.setOnClick(() -> fired[0] = true);
        root.open();
        root.doLayout();

        click(export);
        assertTrue(images.isOpen());
        click(image);
        assertTrue(formats.isOpen(), "a submenu can open its own submenu");

        // Keyboard walks the same chain: Right twice from the root.
        root.onKeyEvent(key(GlyphKeys.DOWN));
        root.onKeyEvent(key(GlyphKeys.RIGHT));
        images.onKeyEvent(key(GlyphKeys.RIGHT));
        assertTrue(formats.isOpen());
        assertSame(png, formats.getHighlightedItem());

        click(png);

        assertTrue(fired[0]);
        assertFalse(formats.isOpen());
        assertFalse(images.isOpen());
        assertFalse(root.isOpen(), "picking an action closes every level");
    }

    @Test
    public void pickingAnActionInsideASubmenuClosesTheWholeChain() {
        Menu menu = new Menu();
        MenuItem export = menu.addItem("Exportar");
        Menu submenu = export.addSubmenu();
        MenuItem pdf = submenu.addItem("PDF");
        boolean[] fired = {false};
        pdf.setOnClick(() -> fired[0] = true);
        menu.open();
        menu.doLayout();
        click(export);
        assertTrue(submenu.isOpen());

        click(pdf);

        assertTrue(fired[0], "the action runs");
        assertFalse(submenu.isOpen(), "the submenu closes");
        assertFalse(menu.isOpen(), "the parent menu closes too, like a native menu");
    }

    @Test
    public void closingTheParentClosesItsSubmenu() {
        Menu menu = new Menu();
        MenuItem export = menu.addItem("Exportar");
        Menu submenu = export.addSubmenu();
        submenu.addItem("PDF");
        menu.open();
        menu.doLayout();
        click(export);
        assertTrue(submenu.isOpen());

        menu.close();

        assertFalse(submenu.isOpen());
    }

    @Test
    public void anOutsidePressClosesBothTheSubmenuAndItsParent() {
        PopupLayer layer = new PopupLayer();
        layer.setWidth(400.0f);
        layer.setHeight(300.0f);
        Menu menu = new Menu();
        layer.add(menu);
        MenuItem export = menu.addItem("Exportar");
        Menu submenu = export.addSubmenu();
        submenu.addItem("PDF");
        menu.open();
        menu.doLayout();
        click(export);
        assertTrue(submenu.isOpen());

        layer.onMouseEvent(new MouseEvent(MouseEventType.PRESS, 380, 280,
                MouseButton.LEFT, 1));

        assertFalse(menu.isOpen());
        assertFalse(submenu.isOpen());
    }

    @Test
    public void disposingASubmenuDetachesItFromItsRow() {
        Menu menu = new Menu();
        MenuItem row = menu.addItem("Exportar");
        Menu submenu = row.addSubmenu();

        submenu.dispose();

        assertFalse(row.hasSubmenu());
        assertNull(row.getSubmenu());
    }

    @Test
    public void disposingAMenuBarDisposesItsMenus() {
        MenuBar bar = new MenuBar();
        Menu file = bar.addMenu("Archivo");
        MenuItem export = file.addItem("Exportar");
        Menu submenu = export.addSubmenu();
        submenu.addItem("PDF");

        bar.dispose();

        assertTrue(file.isDisposed());
        assertTrue(submenu.isDisposed());
    }

    @Test
    public void removingARowClosesItsSubmenu() {
        Menu menu = new Menu();
        MenuItem export = menu.addItem("Exportar");
        Menu submenu = export.addSubmenu();
        submenu.addItem("PDF");
        menu.open();
        menu.doLayout();
        click(export);
        assertTrue(submenu.isOpen());

        menu.remove(export);

        assertFalse(submenu.isOpen());
        assertFalse(menu.getChildren().contains(export));
    }

    @Test
    public void clearingTheMenuClosesOpenSubmenus() {
        Menu menu = new Menu();
        MenuItem export = menu.addItem("Exportar");
        Menu submenu = export.addSubmenu();
        submenu.addItem("PDF");
        menu.open();
        menu.doLayout();
        click(export);
        assertTrue(submenu.isOpen());

        menu.clear();

        assertFalse(submenu.isOpen());
        assertTrue(menu.getChildren().isEmpty());
    }

    @Test
    public void aDisposedRowDisposesItsSubmenuAndDetachesIt() {
        Menu menu = new Menu();
        MenuItem row = menu.addItem("Exportar");
        Menu submenu = row.addSubmenu();
        submenu.addItem("PDF");

        row.dispose();

        assertTrue(submenu.isDisposed());
        assertNull(row.getSubmenu());
        assertNull(submenu.getParentItem());
    }
}
