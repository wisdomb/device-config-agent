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

class BlockFormatParserTest {

    private final BlockFormatParser parser = new BlockFormatParser();
    private final PromptDetector detector = new PromptDetector();

    @Test
    void supportsBlockLayoutOnly() {
        assertTrue(parser.supports("== [ wan1 ]\n    state: up mode: static addr: 1.1.1.1/32"));
        assertFalse(parser.supports("iface=wan1 link=up addr=1.1.1.1/32 mode=static"));
    }

    @Test
    void parsesAllInterfacesWithNormalisedFields() {
        String body = detector.stripPrompt(SampleSessions.BLOCK_V1_SESSION);
        ParsedDeviceStatus status = parser.parse(body);

        assertEquals(CliFormat.BLOCK_V1, status.sourceFormat());
        assertEquals(3, status.interfaces().size());
        assertEquals(
                new InterfaceStatus("wan1", LinkState.UP, AddressMode.STATIC, "41.72.10.2/30"),
                status.interfaces().get(0));
        assertEquals(
                new InterfaceStatus("dmz1", LinkState.DOWN, AddressMode.DHCP, "0.0.0.0/0"),
                status.interfaces().get(2));
    }
}
