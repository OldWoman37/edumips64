/* GUICycles.java
 *
 * This class draws the cycles component. It gives a representation of the timing
 * behaviour of the pipeline.
 * (c) 2006 Filippo Mondello, Trubia Massimo (FPU modifications)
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

import org.edumips64.core.CPU;
import org.edumips64.core.Memory;
import org.edumips64.utils.CycleBuilder;
import org.edumips64.utils.CycleElement;
import org.edumips64.utils.ConfigKey;
import org.edumips64.utils.ConfigStore;
import org.edumips64.utils.CurrentLocale;

import java.awt.*;
import java.awt.event.MouseWheelEvent;
import javax.swing.*;

/**
 * This class draws the cycles component. It gives a representation of the
 * timing
 * behaviour of the pipeline.
 * 
 * @author Filippo Mondello, Massimo Trubia (FPU modifications)
 */
public class GUICycles extends GUIComponent {
  private static final int DY = 15;
  private static final int DX = 35;
  private CyclePanel cyclePanel;
  private JScrollPane cyclePanelSp;
  private Dimension instructionPanelDim;

  private InstructionPanel instructionPanel;
  private JScrollPane instructionPanelSp;
  private Dimension cyclePanelDim;

  // Header rows, always visible: the label is above the list of instructions, and
  // the cycle numbers are above the diagram.
  private HeaderPanel labelHeader, cycleHeader;

  private JSplitPane splitPane;
  private CycleBuilder builder;

  private GUITheme theme;

  // Last known position of the diagram, used to detect which scroll bar moved.
  private int lastX, lastY;
  // True while the scroll bars are being moved by this class, and not by the user.
  private boolean scrolling = false;

  GUICycles(CPU cpu, Memory memory, ConfigStore config, CycleBuilder builder, GUITheme guiTheme) {
    super(cpu, memory, config);
    this.builder = builder;
    this.theme = guiTheme;

    // Initialize the left panel (list of instructions).
    instructionPanel = new InstructionPanel();
    instructionPanelSp = new JScrollPane(instructionPanel);
    instructionPanelDim = new Dimension(10, DX);
    instructionPanel.setPreferredSize(instructionPanelDim);
    instructionPanelSp.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
    instructionPanelSp.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_NEVER);

    // Initialize the right panel (list of instructions).
    cyclePanel = new CyclePanel();
    cyclePanelSp = new JScrollPane(cyclePanel);
    cyclePanelDim = new Dimension(20, DX);
    cyclePanel.setPreferredSize(cyclePanelDim);
    cyclePanelSp.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_ALWAYS);
    cyclePanelSp.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_ALWAYS);

    labelHeader = new HeaderPanel(false);
    instructionPanelSp.setColumnHeaderView(labelHeader);
    cycleHeader = new HeaderPanel(true);
    cyclePanelSp.setColumnHeaderView(cycleHeader);

    // Moving one scroll bar also moves the other one, to follow the diagram.
    cyclePanelSp.getVerticalScrollBar().addAdjustmentListener(e -> followDiagram());
    cyclePanelSp.getHorizontalScrollBar().addAdjustmentListener(e -> followDiagram());

    // The list of instructions has no scroll bars: it always follows the diagram.
    cyclePanelSp.getViewport().addChangeListener(e -> alignInstructions());

    // The mouse wheel works in the same way on both panels.
    for (JScrollPane panel : new JScrollPane[] {instructionPanelSp, cyclePanelSp}) {
      panel.setWheelScrollingEnabled(false);
      panel.addMouseWheelListener(this::scrollWithWheel);
    }

    // SplitPane containing both panels.
    splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, instructionPanelSp, cyclePanelSp);
    splitPane.setOneTouchExpandable(true);
    splitPane.setDividerLocation(150);

    // Reset the component's font. This window has a different font type and is
    // slightly smaller than the rest of the UI.
    this.font = new Font("SansSerif", Font.PLAIN, font.getSize() - 1);

    // This component has a scaling factor of 11, since the original numbers were
    // derived with a font size of 11.
    this.scalingDenominator = 11.0f;
  }

  @Override
  public void setContainer(Container co) {
    super.setContainer(co);
    cont.add(splitPane);
    draw();
  }

  @Override
  public void update() {
  }

  /** Moves the scroll bar that was not moved by the user, to keep showing the instructions in the pipeline. */
  private synchronized void followDiagram() {
    JScrollBar horizontal = cyclePanelSp.getHorizontalScrollBar();
    JScrollBar vertical = cyclePanelSp.getVerticalScrollBar();
    int x = horizontal.getValue();
    int y = vertical.getValue();
    if (scrolling || (x == lastX && y == lastY)) {
      return;
    }

    scrolling = true;
    try {
      DiagonalScroll scroll = getDiagonalScroll(horizontal, vertical);
      if (y != lastY) {
        x = scroll.getX(y, x);
      } else {
        y = scroll.getY(x, y);
      }
      // Set both the coordinates at once: moving the scroll bars one at a time
      // would restore the previous position of the other one.
      cyclePanelSp.getViewport().setViewPosition(new Point(x, y));
    } finally {
      savePosition();
      scrolling = false;
    }
  }

  private void alignInstructions() {
    int y = cyclePanelSp.getViewport().getViewPosition().y;
    if (instructionPanelSp.getViewport().getViewPosition().y != y) {
      instructionPanelSp.getViewport().setViewPosition(new Point(0, y));
    }
  }

  private void scrollWithWheel(MouseWheelEvent e) {
    JScrollBar horizontal = cyclePanelSp.getHorizontalScrollBar();
    JScrollBar vertical = cyclePanelSp.getVerticalScrollBar();
    // If (almost) all the instructions are visible, moving vertically would not
    // be possible or would be too fast, so move horizontally.
    boolean isShort = vertical.getMaximum() - vertical.getVisibleAmount() < vertical.getVisibleAmount();
    JScrollBar bar = isShort || e.isShiftDown() ? horizontal : vertical;
    double amount = e.getScrollType() == MouseWheelEvent.WHEEL_BLOCK_SCROLL
        ? bar.getBlockIncrement(1) : e.getScrollAmount() * bar.getUnitIncrement(1);
    bar.setValue(bar.getValue() + (int) Math.round(e.getPreciseWheelRotation() * amount));
  }

  private void savePosition() {
    lastX = cyclePanelSp.getHorizontalScrollBar().getValue();
    lastY = cyclePanelSp.getVerticalScrollBar().getValue();
  }

  private DiagonalScroll getDiagonalScroll(JScrollBar horizontal, JScrollBar vertical) {
    java.util.List<CycleElement> elements = builder.getElementsList();
    synchronized (elements) {
      int[] start = new int[elements.size()];
      int[] end = new int[elements.size()];
      int row = 0;
      for (CycleElement el : elements) {
        start[row] = scale(10 + (el.getTime() - 1) * DX);
        end[row] = scale(10 + (el.getTime() - 1 + el.getStates().size()) * DX);
        row++;
      }
      return new DiagonalScroll(start, end, scale(DY), horizontal.getMaximum(), vertical.getMaximum(),
          horizontal.getVisibleAmount(), vertical.getVisibleAmount());
    }
  }

  public synchronized void draw() {
    scrolling = true;
    try {
      drawLastCycle();
    } finally {
      savePosition();
      scrolling = false;
    }
  }

  private void drawLastCycle() {
    // Scroll by one instruction, or by one cycle.
    cyclePanelSp.getVerticalScrollBar().setUnitIncrement(scale(DY));
    cyclePanelSp.getHorizontalScrollBar().setUnitIncrement(scale(DX));

    int instrCount = builder.getInstructionsCount();
    int time = builder.getTime();

    // Set CyclePanel size.
    int cyclePanelWidth = scale(20 + time * DX);
    int cyclePanelHeight = scale(30 + instrCount * DY);
    cyclePanelDim.setSize(cyclePanelWidth, cyclePanelHeight);
    cyclePanelSp.getViewport().setViewSize(cyclePanelDim);

    // Set the size of the headers.
    labelHeader.setPreferredSize(new Dimension(10, scale(DY + 3)));
    labelHeader.revalidate();
    cycleHeader.setPreferredSize(new Dimension(cyclePanelWidth, scale(DY + 3)));
    cycleHeader.revalidate();

    // Set InstrPanel size. Its visible part is taller than the one of the diagram,
    // which has a horizontal scroll bar.
    int instrHeight = cyclePanelHeight + cyclePanelSp.getHorizontalScrollBar().getPreferredSize().height;
    instructionPanelDim.setSize(splitPane.getDividerLocation(), instrHeight);
    instructionPanelSp.getViewport().setViewSize(instructionPanelDim);

    // Set viewpoints.
    Dimension visible = cyclePanelSp.getViewport().getExtentSize();
    int cyclePanelX = Math.max(0, cyclePanelWidth - visible.width);
    int yPoint = Math.max(0, cyclePanelHeight - visible.height);
    cyclePanelSp.getViewport().setViewPosition(new Point(cyclePanelX, yPoint));
    alignInstructions();

    // App-triggered painting.
    cont.repaint();
  }

  class CyclePanel extends JPanel {
    private static final long serialVersionUID = 8910686437037524082L;

    @Override
    public synchronized void paint(Graphics g) {
      Graphics2D g2d = (Graphics2D) g;
      g2d.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_GASP);
      super.paint(g2d);
      setBackground(theme.getBackgroundColor());
      g2d.setColor(theme.getTextColor());

      g2d.setFont(font);

      fill(g2d);
    }

    private boolean shouldDraw(CycleElement el, int row, Rectangle clipBounds) {
      int elementTime = el.getTime();
      int x = scale(10 + (elementTime - 1) * DX);
      int y = scale(9 + row * DY);
      int width = el.getStates().size() * 9 * DX;
      int height = scale(DY - 2);
      Rectangle elRectangle = new Rectangle(x, y, width, height);
      return clipBounds.intersects(elRectangle);
    }

    synchronized void fill(Graphics2D g) {
      int row = 0;

      Rectangle clipBounds = g.getClipBounds();

      java.util.List<CycleElement> elements = builder.getElementsList();
      synchronized (elements) {
        for (CycleElement el : elements) {
          if (!el.shouldRender()) {
            continue;
          }

          // Do not draw the row if it's outside the clipping rectangle.
          if (!shouldDraw(el, row, clipBounds)) {
            row++;
            continue;
          }
          int column = 0;
          String pre = "IF";
          int elementTime = el.getTime();

          java.util.List<String> states;
          synchronized (el.getStates()) {
            states = new java.util.ArrayList<>(el.getStates());
          }
          for (String st : states) {
            Color color = getColorByState(st, pre);
            if (color != null) {
              g.setColor(color);
            }
            int x = scale(10 + (elementTime + column - 1) * DX);
            int y = scale(9 + row * DY);
            int width = scale(DX);
            int height = scale(DY - 2);

            // Draw the colored rectangle and a outline.
            g.fillRect(x, y, width, height);
            g.setColor(theme.getTextColor());
            g.drawRect(x, y, width, height);

            // Write the stage name.
            int fontXOffset = scale(1);
            int fontYOffset = scale(11);
            g.drawString(st, x + fontXOffset, y + fontYOffset);
            column++;

            if ((!st.equals(" ")) && (!st.equals("RAW"))) {
              pre = st;
            }
          }
          row++;
        }
      }
    }

    private Color getColorByState(String st, String pre) {
      if (st.equals("IF")) {
        return theme.getColor(ConfigKey.IF_COLOR);
      } else if (st.equals("ID")) {
        return theme.getColor(ConfigKey.ID_COLOR);
      } else if (st.equals("EX")) {
        return theme.getColor(ConfigKey.EX_COLOR);
      } else if (st.equals("MEM")) {
        return theme.getColor(ConfigKey.MEM_COLOR);
      } else if (st.equals("WB")) {
        return theme.getColor(ConfigKey.WB_COLOR);
      } else if (st.equals("Str")) {
        return theme.getColor(ConfigKey.EX_COLOR);
      } else if (st.equals("A1") || st.equals("A2") || st.equals("A3") || st.equals("A4") || st.equals("StAdd")) {
        return theme.getColor(ConfigKey.FP_ADDER_COLOR);
      } else if (st.equals("M1") || st.equals("M2") || st.equals("M3") || st.equals("M4") || st.equals("M5")
          || st.equals("M6") || st.equals("M7") || st.equals("StMul")) {
        return theme.getColor(ConfigKey.FP_MULTIPLIER_COLOR);
      } else if (st.matches("D[0-2][0-9]") || st.matches("DIV")) {
        return theme.getColor(ConfigKey.FP_DIVIDER_COLOR);
      } else if (st.equals("RAW")) {
        return theme.getColor(ConfigKey.ID_COLOR);
      } else if (st.equals("WAW") || st.equals("StDiv") || st.equals("StEx") || st.equals("StFun")) {
        return theme.getColor(ConfigKey.ID_COLOR);
      } else if (st.equals(" ")) {
        if (pre.equals("IF")) {
          return theme.getColor(ConfigKey.IF_COLOR);
        }
      }
        return null;

    }
  }

  /** Header row, with either the "Cycle" label or the numbers of the cycles. */
  class HeaderPanel extends JPanel {
    private static final long serialVersionUID = 4127760917364129853L;
    private final boolean showNumbers;

    HeaderPanel(boolean showNumbers) {
      this.showNumbers = showNumbers;
    }

    @Override
    protected void paintComponent(Graphics g) {
      setBackground(theme.getBackgroundColor());
      super.paintComponent(g);
      Graphics2D g2d = (Graphics2D) g;
      g2d.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_GASP);
      g2d.setColor(theme.getTextColor());
      g2d.setFont(font);
      int y = scale(12);
      g2d.drawLine(0, getHeight() - 1, getWidth(), getHeight() - 1);

      if (!showNumbers) {
        g2d.drawString(CurrentLocale.getString("CYCLE"), scale(5), y);
        return;
      }

      // Only draw the visible numbers, each one centered on its column.
      Rectangle clip = g2d.getClipBounds();
      int width = scale(DX);
      int first = Math.max(1, clip.x / width - 1);
      for (int cycle = first; cycle <= builder.getTime(); cycle++) {
        int x = scale(10 + (cycle - 1) * DX);
        if (x > clip.x + clip.width) {
          break;
        }
        String number = String.valueOf(cycle);
        g2d.drawString(number, x + (width - g2d.getFontMetrics().stringWidth(number)) / 2, y);
      }
    }
  }

  class InstructionPanel extends JPanel {
    private static final long serialVersionUID = 1390774892068028190L;

    @Override
    public synchronized void paint(Graphics g) {
      Graphics2D g2d = (Graphics2D) g;
      super.paint(g2d);
      setBackground(theme.getBackgroundColor());
      g2d.setColor(theme.getTextColor());
      g2d.setFont(font);
      g2d.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_GASP);
      Rectangle clip = g2d.getClipBounds();

      java.util.List<CycleElement> elements = builder.getElementsList();
      synchronized (elements) {
        int row = 0;
        for (CycleElement el : elements) {
          int x = scale(5);
          int y = scale(20 + row * DY);

          // Do not draw the row if it's outside the clipping rectangle. The text is
          // mostly above y, and must be drawn even if only a part of it is inside.
          if (y + scale(DY) < clip.y || y - scale(DY) > clip.y + clip.height) {
            row++;
            continue;
          }

          g2d.drawString(el.getName(), x, y);
          row++;
        }
      }
    }
  }
}
