package com.qunara.deviceagent.service;

import com.qunara.deviceagent.model.CliFormat;
import com.qunara.deviceagent.model.ParsedDeviceStatus;
import com.qunara.deviceagent.parser.ParserFactory;
import com.qunara.deviceagent.parser.UnknownFormatException;
import com.qunara.deviceagent.support.SampleSessions;
import com.qunara.deviceagent.support.ScriptedConnection;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The headline guarantee: two different firmware output formats, run through
 * the exact same service pipeline, produce identical structured results.
 * This is the drift-resilience claim, made executable.
 */
class DeviceAgentServicePipelineTest {

    private final DeviceAgentService service =
            new DeviceAgentService(ParserFactory.withDefaults());

    @Test
    void bothFormatsProduceIdenticalStructuredResult() {
        ParsedDeviceStatus v1;
        ParsedDeviceStatus v2;
        try (ScriptedConnection c = ScriptedConnection.of(
                SampleSessions.COMMAND, SampleSessions.BLOCK_V1_SESSION)) {
            v1 = service.fetchInterfaceStatus(c);
        }
        try (ScriptedConnection c = ScriptedConnection.of(
                SampleSessions.COMMAND, SampleSessions.COMPACT_HA_V2_SESSION)) {
            v2 = service.fetchInterfaceStatus(c);
        }

        assertEquals(CliFormat.BLOCK_V1, v1.sourceFormat());
        assertEquals(CliFormat.COMPACT_HA_V2, v2.sourceFormat());
        // Different formats, same device state -> equal interface lists.
        assertEquals(v1.interfaces(), v2.interfaces());
        assertEquals(1, v1.down().size());
        assertEquals("dmz1", v1.down().get(0).name());
    }

    @Test
    void unknownFormatSurfacesAsLoudFailure() {
        try (ScriptedConnection c = ScriptedConnection.of(
                SampleSessions.COMMAND, SampleSessions.UNKNOWN_SESSION)) {
            UnknownFormatException ex = assertThrows(UnknownFormatException.class,
                    () -> service.fetchInterfaceStatus(c));
            assertTrue(ex.getRawOutput().contains("xml"));
        }
    }
}
