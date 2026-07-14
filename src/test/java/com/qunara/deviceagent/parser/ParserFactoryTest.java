package com.qunara.deviceagent.parser;

import com.qunara.deviceagent.model.CliFormat;
import com.qunara.deviceagent.prompt.PromptDetector;
import com.qunara.deviceagent.support.SampleSessions;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ParserFactoryTest {

    private final ParserFactory factory = ParserFactory.withDefaults();
    private final PromptDetector detector = new PromptDetector();

    @Test
    void routesBlockFormatToBlockParser() {
        String body = detector.stripPrompt(SampleSessions.BLOCK_V1_SESSION);
        assertEquals(CliFormat.BLOCK_V1, factory.select(body).format());
    }

    @Test
    void routesCompactFormatToCompactParser() {
        String body = detector.stripPrompt(SampleSessions.COMPACT_HA_V2_SESSION);
        assertEquals(CliFormat.COMPACT_HA_V2, factory.select(body).format());
    }

    @Test
    void throwsLoudlyOnUnknownFormatAndKeepsRawOutput() {
        String body = detector.stripPrompt(SampleSessions.UNKNOWN_SESSION);
        UnknownFormatException ex =
                assertThrows(UnknownFormatException.class, () -> factory.select(body));
        assertFalse(ex.getRawOutput().isBlank(), "raw output must be preserved for review");
    }

    @Test
    void rejectsEmptyStrategyList() {
        assertThrows(IllegalArgumentException.class,
                () -> new ParserFactory(java.util.List.of()));
    }
}
