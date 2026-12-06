package io.github.yasmramos.glyphui.ui;

import io.github.yasmramos.glyphui.TestBase;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Regression tests for the popup layer's absolute positioning contract: a
 * window-sized layer must never stretch a popup to its own bounds.
 */
public class PopupLayerLayoutTest extends TestBase {

    @Test
    public void aMenuKeepsItsPreferredWidthInsideThePopupLayer() {
        PopupLayer layer = new PopupLayer();
        layer.setWidth(800.0f);
        layer.setHeight(600.0f);

        Menu menu = new Menu();
        menu.addItem("A");
        menu.prepareForShow();
        menu.setVisible(true);
        layer.add(menu);

        layer.doLayout();

        assertEquals(menu.getPreferredWidth(), menu.getWidth(), 0.5f,
                "the layer must keep the menu at its measured width");
    }

    @Test
    public void menuRowsFillTheMenuButNotTheWindow() {
        PopupLayer layer = new PopupLayer();
        layer.setWidth(800.0f);
        layer.setHeight(600.0f);

        Menu menu = new Menu();
        MenuItem row = menu.addItem("A");
        menu.prepareForShow();
        menu.setVisible(true);
        layer.add(menu);

        layer.doLayout();
        menu.doLayout();

        assertEquals(menu.getWidth() - 2.0f * Menu.PADDING, row.getWidth(), 0.5f,
                "a row spans the menu's inner width, not the window's");
    }
}
