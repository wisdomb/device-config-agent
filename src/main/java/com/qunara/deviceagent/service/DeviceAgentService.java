package com.qunara.deviceagent.service;

import com.qunara.deviceagent.connection.DeviceConnection;
import com.qunara.deviceagent.model.ParsedDeviceStatus;
import com.qunara.deviceagent.parser.ParserFactory;

import java.util.Objects;

/**
 * Top-level entry point: run a command over a {@link DeviceConnection},
 * pick the matching parser, return structured status.
 *
 * <p>The connection is passed in per call rather than held, so the same
 * service instance works across a fleet and stays trivially testable with a
 * scripted connection.
 */
public final class DeviceAgentService {

    private static final String INTERFACE_STATUS_COMMAND = "get interface status";

    private final ParserFactory parserFactory;

    public DeviceAgentService(ParserFactory parserFactory) {
        this.parserFactory = Objects.requireNonNull(parserFactory, "parserFactory");
    }

    public ParsedDeviceStatus fetchInterfaceStatus(DeviceConnection connection) {
        String body = connection.execute(INTERFACE_STATUS_COMMAND);
        return parserFactory.select(body).parse(body);
    }
}
