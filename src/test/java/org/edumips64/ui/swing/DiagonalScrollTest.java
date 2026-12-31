package org.edumips64.ui.swing;

import org.junit.Test;

import static org.junit.Assert.*;

public class DiagonalScrollTest {
  private static final int ROW = 15, COLUMN = 35, WIDTH = 460, HEIGHT = 210;
  private int[] start, end;
  private int contentWidth, contentHeight;

  // One instruction out of 20 takes much longer, like a division.
  private DiagonalScroll create(int rows) {
    start = new int[rows];
    end = new int[rows];
    int time = 0;
    contentWidth = 0;
    for (int i = 0; i < rows; i++) {
      start[i] = time * COLUMN;
      end[i] = (time + (i % 20 == 10 ? 28 : 5)) * COLUMN;
      contentWidth = Math.max(contentWidth, end[i]);
      time += i % 3 == 0 ? 3 : 1;
    }
    contentHeight = rows * ROW;
    return new DiagonalScroll(start, end, ROW, contentWidth, contentHeight, WIDTH, HEIGHT);
  }

  // Checks if any instruction is visible.
  private boolean isDiagramVisible(int x, int y) {
    for (int i = 0; i < start.length; i++) {
      if (i * ROW < y + HEIGHT && (i + 1) * ROW > y && start[i] < x + WIDTH && end[i] > x) {
        return true;
      }
    }
    return false;
  }

  @Test
  public void scrollingFollowsTheDiagram() {
    for (int rows : new int[] {20, 50, 300}) {
      checkScrolling(rows);
    }
  }

  private void checkScrolling(int rows) {
    DiagonalScroll scroll = create(rows);
    int maxX = contentWidth - WIDTH, maxY = contentHeight - HEIGHT;

    int previous = 0;
    for (int y = 0; y <= maxY; y++) {
      int x = scroll.getX(y, 0);
      assertTrue("Moved backwards at y " + y, x >= previous && x <= maxX);
      assertTrue("Nothing visible at y " + y, isDiagramVisible(x, y));
      previous = x;
    }
    assertEquals(maxX, previous);

    previous = 0;
    for (int x = 0; x <= maxX; x++) {
      int y = scroll.getY(x, 0);
      assertTrue("Moved backwards at x " + x, y >= previous && y <= maxY);
      assertTrue("Nothing visible at x " + x, isDiagramVisible(x, y));
      previous = y;
    }
    assertEquals(maxY, previous);
    assertEquals(0, scroll.getX(0, 99));
    assertEquals(0, scroll.getY(0, 99));
  }

  @Test
  public void nothingToFollow() {
    // All the rows are visible, so the horizontal bar must be free to move.
    DiagonalScroll scroll = create(12);
    assertEquals(42, scroll.getX(0, 42));
    assertEquals(0, scroll.getY(42, 0));
    // Empty diagram.
    assertEquals(42, new DiagonalScroll(new int[0], new int[0], ROW, 1000, 1000, WIDTH, HEIGHT).getX(5, 42));
  }
}
