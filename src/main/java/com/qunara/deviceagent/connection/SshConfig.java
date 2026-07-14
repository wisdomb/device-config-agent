package com.qunara.deviceagent.connection;

import java.time.Duration;
import java.util.Objects;

/**
 * Connection settings for {@link SshConnectionManager}.
 *
 * @param host         device hostname or IP
 * @param port         SSH port (usually 22)
 * @param username     login user
 * @param password     login password (a real deployment would prefer key auth)
 * @param connectTimeout how long to wait for connect/auth
 * @param readTimeout  how long to wait for a command to return to the prompt
 */
public record SshConfig(
        String host,
        int port,
        String username,
        String password,
        Duration connectTimeout,
        Duration readTimeout) {

    public SshConfig {
        Objects.requireNonNull(host, "host");
        Objects.requireNonNull(username, "username");
        Objects.requireNonNull(password, "password");
        Objects.requireNonNull(connectTimeout, "connectTimeout");
        Objects.requireNonNull(readTimeout, "readTimeout");
        if (port <= 0 || port > 65535) {
            throw new IllegalArgumentException("port out of range: " + port);
        }
    }

    public static SshConfig of(String host, int port, String username, String password) {
        return new SshConfig(host, port, username, password,
                Duration.ofSeconds(10), Duration.ofSeconds(15));
    }
}
