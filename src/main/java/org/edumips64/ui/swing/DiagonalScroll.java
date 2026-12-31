/* DiagonalScroll.java
 *
 * Computes how to scroll the pipeline diagram along its diagonal.
 *
 * This file is part of the EduMIPS64 project, and is released under the GNU
 * General Public License.
 *
 * This program is free software; you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation; either version 2 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program; if not, write to the Free Software
 * Foundation, Inc., 59 Temple Place, Suite 330, Boston, MA  02111-1307  USA
 */
package org.edumips64.ui.swing;

/**
 * Links the horizontal and vertical positions of a diagram whose content is
 * along the diagonal, so that scrolling in one direction also scrolls in the
 * other one.
 *
 * When the diagram is scrolled by a fraction f of the total, the point of the
 * diagonal that is at the same fraction f of the content is shown at the
 * fraction f of the visible area. In this way there is always something to see,
 * and both the beginning and the end can be reached with any of the scroll bars.
 */
class DiagonalScroll {
  private final int[] rowStart, rowEnd;
  private final int rowHeight, contentWidth, contentHeight, viewWidth, viewHeight;

  /**
   * @param rowStart horizontal position of the beginning of each row, in pixels
   * @param rowEnd horizontal position of the end of each row, in pixels
   */
  DiagonalScroll(int[] rowStart, int[] rowEnd, int rowHeight, int contentWidth, int contentHeight, int viewWidth, int viewHeight) {
    this.rowStart = rowStart;
    this.rowEnd = rowEnd;
    this.rowHeight = rowHeight;
    this.contentWidth = contentWidth;
    this.contentHeight = contentHeight;
    this.viewWidth = viewWidth;
    this.viewHeight = viewHeight;
  }

  /** Returns the horizontal position for the given vertical one, or the current one if there is nothing to follow. */
  int getX(int y, int currentX) {
    int maxX = contentWidth - viewWidth;
    int maxY = contentHeight - viewHeight;
    if (rowStart.length == 0 || maxX <= 0 || maxY <= 0) {
      return currentX;
    }
    double f = clamp((double) y / maxY, 1);
    if (f == 0 || f == 1) {
      return f == 0 ? 0 : maxX;
    }
    // Interpolate between the two closest rows, to move smoothly.
    double position = clamp(f * contentHeight / rowHeight - 0.5, rowStart.length - 1);
    int row = (int) position;
    int end = 0;
    for (int i = 0; i <= row; i++) {
      end = Math.max(end, rowEnd[i]);
    }
    double diagonal = getDiagonal(row, end, f);
    if (row < rowStart.length - 1) {
      double next = getDiagonal(row + 1, Math.max(end, rowEnd[row + 1]), f);
      diagonal += (next - diagonal) * (position - row);
    }
    return (int) Math.round(clamp(diagonal - f * viewWidth, maxX));
  }

  /** Returns the vertical position for the given horizontal one, or the current one if there is nothing to follow. */
  int getY(int x, int currentY) {
    int maxX = contentWidth - viewWidth;
    int maxY = contentHeight - viewHeight;
    if (rowStart.length == 0 || maxX <= 0 || maxY <= 0) {
      return currentY;
    }
    if (x >= maxX) {
      return maxY;
    }
    // Look for the first vertical position that corresponds to x: getX() never
    // decreases, and using it here ensures that the two directions always agree.
    int low = 0;
    int high = maxY;
    while (low < high) {
      int middle = (low + high) / 2;
      if (getX(middle, 0) < x) {
        low = middle + 1;
      } else {
        high = middle;
      }
    }
    return low;
  }

  /**
   * Returns the horizontal position of the diagonal in a row: it goes from the
   * beginning of the first row to the end of the last one.
   * @param end the maximum horizontal position reached up to this row
   */
  private double getDiagonal(int row, int end, double f) {
    return rowStart[row] * (1 - f) + end * f;
  }

  private static double clamp(double value, double max) {
    return Math.max(0, Math.min(value, max));
  }
}
