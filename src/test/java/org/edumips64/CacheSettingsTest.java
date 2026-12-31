package org.edumips64;

import org.edumips64.core.CacheSimulator;
import org.edumips64.core.cache.CacheConfig;
import org.edumips64.core.cache.CacheStats;
import org.edumips64.utils.ConfigKey;
import org.edumips64.utils.ConfigStore;
import org.edumips64.utils.InMemoryConfigStore;
import org.edumips64.utils.io.StringWriter;
import org.junit.Test;

import static org.junit.Assert.*;

/** Tests for the way the settings are applied to the cache simulator. */
public class CacheSettingsTest {
  private final ConfigStore config = new InMemoryConfigStore(ConfigStore.defaults);
  private final CacheSimulator cachesim = new CacheSimulator();

  // Reads and writes 16 consecutive double words, and fetches 16 instructions.
  private void run() {
    for (int i = 0; i < 16; i++) {
      cachesim.IF(String.format("%016X", i * 4));
      cachesim.Load(String.format("%016X", i * 8), 8);
      cachesim.Store(String.format("%016X", i * 8), 8);
    }
  }

  @Test
  public void disabledByDefault() throws Exception {
    cachesim.setConfig(config);
    run();
    assertFalse(cachesim.isEnabled());
    assertEquals(CacheStats.of(0, 0, 0, 0), cachesim.getL1DataCache().getStats());
    assertEquals(CacheStats.of(0, 0, 0, 0), cachesim.getL1InstructionCache().getStats());

    // The trace must be available anyway.
    StringWriter trace = new StringWriter();
    cachesim.writeTraceData(trace);
    assertEquals(48, trace.toString().split("\n").length);
  }

  @Test
  public void settingsAreApplied() {
    config.putBoolean(ConfigKey.L1_ENABLED, true);
    cachesim.setConfig(config);
    run();
    assertEquals(CacheStats.of(16, 8, 16, 0), cachesim.getL1DataCache().getStats());
    assertEquals(CacheStats.of(16, 4, 0, 0), cachesim.getL1InstructionCache().getStats());

    config.putInt(ConfigKey.L1D_BLOCK_SIZE, 32);
    config.putInt(ConfigKey.L1I_BLOCK_SIZE, 8);
    cachesim.setConfig(config);
    run();
    assertEquals(CacheStats.of(16, 4, 16, 0), cachesim.getL1DataCache().getStats());
    assertEquals(CacheStats.of(16, 8, 0, 0), cachesim.getL1InstructionCache().getStats());
  }

  @Test
  public void dataAddressesDoNotDependOnTheCode() throws Exception {
    config.putBoolean(ConfigKey.L1_ENABLED, true);
    for (int instructions = 0; instructions < 8; instructions++) {
      cachesim.reset();
      cachesim.setConfig(config);
      cachesim.setDataOffset(instructions * 4);
      run();
      assertEquals(CacheStats.of(16, 8, 16, 0), cachesim.getL1DataCache().getStats());
    }

    // In the trace, the data is still after the code.
    StringWriter trace = new StringWriter();
    cachesim.writeTraceData(trace);
    assertEquals("r 0000000000000020 8", trace.toString().split("\n")[1]);
  }

  @Test
  public void invalidSettingsAreIgnored() {
    config.putBoolean(ConfigKey.L1_ENABLED, true);
    config.putInt(ConfigKey.L1D_BLOCK_SIZE, 0);
    cachesim.setConfig(config);
    run();
    assertEquals(CacheStats.of(16, 8, 16, 0), cachesim.getL1DataCache().getStats());
  }

  @Test
  public void validation() {
    assertTrue(new CacheConfig(1024, 16, 1).isValid());
    assertTrue(new CacheConfig(1024, 16, 64).isValid());
    assertTrue(new CacheConfig(768, 16, 3).isValid());
    assertFalse(new CacheConfig(1000, 16, 1).isValid());
    assertFalse(new CacheConfig(768, 16, 1).isValid());
    assertFalse(new CacheConfig(1024, 12, 1).isValid());
    assertFalse(new CacheConfig(16, 32, 1).isValid());
    assertFalse(new CacheConfig(0, 16, 1).isValid());
    assertFalse(new CacheConfig(1024, 0, 1).isValid());
    assertFalse(new CacheConfig(1024, 16, 0).isValid());
    assertFalse(new CacheConfig(1024, 1 << 30, 4).isValid());
  }
}
