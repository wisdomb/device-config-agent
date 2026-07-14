package com.qunara.deviceagent.parser;

import com.qunara.deviceagent.model.AddressMode;
import com.qunara.deviceagent.model.CliFormat;
import com.qunara.deviceagent.model.InterfaceStatus;
import com.qunara.deviceagent.model.LinkState;
import com.qunara.deviceagent.model.ParsedDeviceStatus;
import com.qunara.deviceagent.prompt.PromptDetector;
import com.qunara.deviceagent.support.SampleSessions;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CompactHaFormatParserTest {

    private final CompactHaFormatParser parser = new CompactHaFormatParser();
    private final PromptDetector detector = new PromptDetector();

    @Test
    void supportsCompactLayoutOnly() {
        assertTrue(parser.supports("iface=wan1 link=up addr=1.1.1.1/32 mode=static"));
        assertFalse(parser.supports("== [ wan1 ]\n    state: up mode: static addr: 1.1.1.1/32"));
    }

    @Test
    void parsesAllInterfaces() {
        String body = detector.stripPrompt(SampleSessions.COMPACT_HA_V2_SESSION);
        ParsedDeviceStatus status = parser.parse(body);

        assertEquals(CliFormat.COMPACT_HA_V2, status.sourceFormat());
        assertEquals(3, status.interfaces().size());
        assertEquals(
                new InterfaceStatus("lan1", LinkState.UP, AddressMode.STATIC, "10.10.0.1/24"),
                status.interfaces().get(1));
    }

    @Test
    void toleratesFieldReordering() {
        // Same interface, keys shuffled — a plausible minor-version change.
        String reordered = "mode=static addr=41.72.10.2/30 iface=wan1 link=up";
        ParsedDeviceStatus status = parser.parse(reordered);
        assertEquals(
                new InterfaceStatus("wan1", LinkState.UP, AddressMode.STATIC, "41.72.10.2/30"),
                status.interfaces().get(0));
    }
}
