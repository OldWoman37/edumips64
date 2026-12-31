package org.edumips64.ui.swing;

import org.edumips64.BaseWithInstructionBuilderTest;
import org.edumips64.core.CPU;
import org.edumips64.core.is.HaltException;
import org.edumips64.core.parser.Parser;
import org.edumips64.utils.CycleBuilder;
import org.junit.Test;

import java.awt.*;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import javax.swing.*;

import static org.junit.Assert.*;

/** Tests the scroll bars of the Cycles frame with a real component. */
public class GUICyclesTest extends BaseWithInstructionBuilderTest {
  private JPanel frame;
  private JScrollPane list, diagram;

  private void run(int iterations) throws Exception {
    StringBuilder code = new StringBuilder(".code\ndaddi r10,r0," + iterations + "\nloop: daddi r10,r10,-1\n");
    for (int i = 0; i < 15; i++) {
      code.append("daddi r1,r0,1\n");
    }
    code.append("bne r10,r0,loop\nsyscall 0\n");
    java.io.File file = java.io.File.createTempFile("cycles", ".s");
    file.deleteOnExit();
    java.nio.file.Files.write(file.toPath(), code.toString().getBytes("UTF-8"));
    new Parser(lfu, symTab, memory, instructionBuilder).parse(file.getAbsolutePath());

    CycleBuilder builder = new CycleBuilder(cpu);
    SwingUtilities.invokeAndWait(() -> {
      GUICycles cycles = new GUICycles(cpu, memory, config, builder, new GUITheme(config));
      frame = new JPanel(new BorderLayout());
      cycles.setContainer(frame);
      JSplitPane split = (JSplitPane) frame.getComponent(0);
      list = (JScrollPane) split.getLeftComponent();
      diagram = (JScrollPane) split.getRightComponent();
      resize(632, 440);
      cpu.setStatus(CPU.CPUStatus.RUNNING);
      try {
        while (true) {
          cpu.step();
          builder.step();
          cycles.draw();
        }
      } catch (HaltException e) {
        cycles.draw();
      } catch (Exception e) {
        throw new RuntimeException(e);
      }
    });
    settle();
  }

  private static void layout(Container container) {
    container.doLayout();
    for (Component child : container.getComponents()) {
      if (child instanceof Container) {
        layout((Container) child);
      }
    }
  }

  private void resize(int width, int height) {
    frame.setSize(width, height);
    layout(frame);
  }

  // Lets Swing process the pending events.
  private void settle() throws Exception {
    for (int i = 0; i < 3; i++) {
      SwingUtilities.invokeAndWait(() -> layout(frame));
    }
  }

  private void wheel(JScrollPane target, int notches) throws Exception {
    SwingUtilities.invokeAndWait(() -> {
      for (int i = 0; i < Math.abs(notches); i++) {
        target.dispatchEvent(new MouseWheelEvent(target, MouseEvent.MOUSE_WHEEL, 0, 0, 5, 5, 0, false,
            MouseWheelEvent.WHEEL_UNIT_SCROLL, 3, notches > 0 ? 1 : -1));
      }
    });
    settle();
    assertEquals("The instructions are not aligned", y(), list.getViewport().getViewPosition().y);
    // The header follows the diagram horizontally, and is always visible.
    assertEquals(new Point(x(), 0), diagram.getColumnHeader().getViewPosition());
    assertEquals(diagram.getViewport().getY(), list.getViewport().getY());
    assertEquals(x(), diagram.getHorizontalScrollBar().getValue());
    assertEquals(y(), diagram.getVerticalScrollBar().getValue());
  }

  private int x() {
    return diagram.getViewport().getViewPosition().x;
  }

  private int y() {
    return diagram.getViewport().getViewPosition().y;
  }

  private static int max(JScrollBar bar) {
    return bar.getMaximum() - bar.getVisibleAmount();
  }

  private void checkEnd() {
    assertEquals(max(diagram.getHorizontalScrollBar()), x());
    assertEquals(max(diagram.getVerticalScrollBar()), y());
  }

  private void checkWheel(JScrollPane target) throws Exception {
    // Repeat, since the frame must not get stuck at either end.
    for (int i = 0; i < 2; i++) {
      checkEnd();
      int x = x(), y = y();
      for (int j = 0; j < 5; j++) {
        wheel(target, -1);
        assertTrue("Stuck at " + x + "," + y, x() < x && y() < y);
        x = x();
        y = y();
      }
      wheel(target, -500);
      assertEquals(0, x());
      assertEquals(0, y());
      wheel(target, 1);
      assertTrue(x() > 0 && y() > 0);
      wheel(target, 500);
    }
    checkEnd();
  }

  @Test
  public void wheelWorksAfterReachingTheEnd() throws Exception {
    run(10);
    checkWheel(diagram);
    checkWheel(list);
    for (int[] size : new int[][] {{632, 700}, {900, 440}, {632, 300}, {1200, 900}}) {
      SwingUtilities.invokeAndWait(() -> resize(size[0], size[1]));
      settle();
      wheel(diagram, 500);
      checkWheel(diagram);
    }
  }

  @Test
  public void scrollBarsWorkInBothDirections() throws Exception {
    run(10);
    for (JScrollBar bar : new JScrollBar[] {diagram.getVerticalScrollBar(), diagram.getHorizontalScrollBar()}) {
      for (int value : new int[] {max(bar) / 2, 0, max(bar) / 3, max(bar), max(bar) - 40}) {
        SwingUtilities.invokeAndWait(() -> bar.setValue(value));
        settle();
        assertEquals(value, bar.getValue());
        assertEquals(value == 0, x() == 0);
        assertEquals(value == 0, y() == 0);
        assertEquals(y(), list.getViewport().getViewPosition().y);
      }
    }
  }

  @Test
  public void wheelMovesHorizontallyInShortPrograms() throws Exception {
    run(1);
    checkEnd();
    int x = x();
    assertTrue(x > 0);
    wheel(diagram, -1);
    assertTrue(x() < x);
    wheel(list, -100);
    assertEquals(0, x());
    wheel(list, 100);
    checkEnd();
  }
}
