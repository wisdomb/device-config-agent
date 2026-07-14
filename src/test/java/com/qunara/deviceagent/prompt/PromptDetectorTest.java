package com.qunara.deviceagent.prompt;

import com.qunara.deviceagent.support.SampleSessions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PromptDetectorTest {

    private final PromptDetector detector = new PromptDetector();

    @ParameterizedTest
    @ValueSource(strings = {
            "core-fw-01 # ",
            "core-fw-01 (primary) # ",
            "core-fw-01 (secondary) $ ",
            "edge-router-7>",
            "some-host #"
    })
    void detectsPromptVariantsAsReady(String prompt) {
        assertTrue(detector.isReady("banner line\n" + prompt),
                () -> "expected ready for prompt: [" + prompt + "]");
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "iface=wan1 link=up addr=10.10.0.1/24 mode=static",
            "    state: up      mode: static   addr: 10.10.0.1/24",
            "== [ wan1 ]",
            "processing..."
    })
    void doesNotTreatDataLinesAsPrompt(String line) {
        assertFalse(detector.isReady("core-fw-01 # get interface status\n" + line));
    }

    @Test
    void stripsEchoAndTrailingPromptFromBlockSession() {
        String body = detector.stripPrompt(SampleSessions.BLOCK_V1_SESSION);
        assertTrue(body.startsWith("== [ wan1 ]"), body);
        assertFalse(body.contains("core-fw-01 #"), "prompt lines should be gone");
    }

    @Test
    void stripsHaPromptFromCompactSession() {
        String body = detector.stripPrompt(SampleSessions.COMPACT_HA_V2_SESSION);
        assertTrue(body.startsWith("iface=wan1"), body);
        assertFalse(body.contains("(primary)"), "HA prompt lines should be gone");
    }

    @Test
    void leavesBodyUntouchedWhenNoPromptPresent() {
        String raw = "iface=wan1 link=up addr=10.10.0.1/24 mode=static";
        assertEquals(raw, detector.stripPrompt(raw));
    }
}
