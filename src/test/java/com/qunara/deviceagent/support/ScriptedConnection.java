package com.qunara.deviceagent.support;

import com.qunara.deviceagent.connection.DeviceConnection;
import com.qunara.deviceagent.prompt.PromptDetector;

import java.util.Map;

/**
 * A {@link DeviceConnection} test double that replays raw captured shell
 * sessions (prompt + echoed command + body + trailing prompt) exactly as a
 * real device would emit them. It runs the captured text through the real
 * {@link PromptDetector#stripPrompt}, so tests exercise the same
 * prompt-stripping path as production — only the socket is absent.
 */
public final class ScriptedConnection implements DeviceConnection {

    private final Map<String, String> rawByCommand;
    private final PromptDetector promptDetector = new PromptDetector();
    private boolean closed;

    public ScriptedConnection(Map<String, String> rawByCommand) {
        this.rawByCommand = Map.copyOf(rawByCommand);
    }

    /** Convenience for a single-command session. */
    public static ScriptedConnection of(String command, String rawSession) {
        return new ScriptedConnection(Map.of(command, rawSession));
    }

    @Override
    public String execute(String command) {
        if (closed) {
            throw new IllegalStateException("connection already closed");
        }
        String raw = rawByCommand.get(command);
        if (raw == null) {
            throw new IllegalArgumentException("no scripted response for command: " + command);
        }
        return promptDetector.stripPrompt(raw);
    }

    @Override
    public void close() {
        closed = true;
    }

    public boolean isClosed() {
        return closed;
    }
}
