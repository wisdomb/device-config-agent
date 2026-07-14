package com.qunara.deviceagent.connection;

/**
 * A live connection to a device over which CLI commands can be run.
 *
 * <p>This abstraction is what keeps the service and parsing layers testable
 * without a real network session: production uses {@link SshConnectionManager},
 * tests use a scripted in-memory implementation that replays captured output.
 */
public interface DeviceConnection extends AutoCloseable {

    /**
     * Runs a command and returns the prompt-stripped output body
     * (echoed command line and trailing prompt removed).
     */
    String execute(String command);

    @Override
    void close();
}
