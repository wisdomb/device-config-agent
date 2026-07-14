package com.qunara.deviceagent.connection;

import com.qunara.deviceagent.prompt.PromptDetector;
import org.apache.sshd.client.SshClient;
import org.apache.sshd.client.channel.ChannelShell;
import org.apache.sshd.client.keyverifier.ServerKeyVerifier;
import org.apache.sshd.client.session.ClientSession;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

/**
 * Real {@link DeviceConnection} over an interactive SSH shell, using Apache
 * MINA SSHD. Network devices typically expose a restricted CLI over a shell
 * channel rather than allowing arbitrary {@code exec}, so this opens a shell
 * and scrapes it — which is exactly why {@link PromptDetector} is needed to
 * know when each command has finished.
 *
 * <p>Connection lifecycle (connect/auth/shell) is intentionally kept here,
 * separate from all parsing logic, so the parsers can be tested with no
 * transport at all.
 *
 * <p>Not concurrency-safe: one manager drives one shell session.
 */
public final class SshConnectionManager implements DeviceConnection {

    private final SshConfig config;
    private final PromptDetector promptDetector;
    private final ServerKeyVerifier serverKeyVerifier;

    private SshClient client;
    private ClientSession session;
    private ChannelShell channel;
    private OutputStream toDevice;
    private InputStream fromDevice;

    public SshConnectionManager(SshConfig config) {
        this(config, new PromptDetector(), null);
    }

    public SshConnectionManager(SshConfig config, PromptDetector promptDetector) {
        this(config, promptDetector, null);
    }

    /**
     * @param serverKeyVerifier host-key policy; {@code null} leaves the MINA
     *                          default (known_hosts) in place. Tests against a
     *                          local server pass an accept-all verifier here.
     */
    public SshConnectionManager(SshConfig config, PromptDetector promptDetector,
                                ServerKeyVerifier serverKeyVerifier) {
        this.config = config;
        this.promptDetector = promptDetector;
        this.serverKeyVerifier = serverKeyVerifier;
    }

    /** Opens the SSH session and shell channel, and consumes the initial banner/prompt. */
    public void connect() throws IOException {
        client = SshClient.setUpDefaultClient();
        if (serverKeyVerifier != null) {
            client.setServerKeyVerifier(serverKeyVerifier);
        }
        client.start();

        session = client.connect(config.username(), config.host(), config.port())
                .verify(config.connectTimeout().toMillis())
                .getSession();
        session.addPasswordIdentity(config.password());
        session.auth().verify(config.connectTimeout().toMillis());

        channel = session.createShellChannel();
        channel.open().verify(config.connectTimeout().toMillis());
        toDevice = channel.getInvertedIn();
        fromDevice = channel.getInvertedOut();

        // Drain whatever the device prints before the first prompt (login banner, MOTD).
        readUntilPrompt();
    }

    @Override
    public String execute(String command) {
        try {
            toDevice.write((command + "\n").getBytes(StandardCharsets.UTF_8));
            toDevice.flush();
            String raw = readUntilPrompt();
            return promptDetector.stripPrompt(raw);
        } catch (IOException e) {
            throw new DeviceIoException("failed executing command: " + command, e);
        }
    }

    /**
     * Reads from the shell until {@link PromptDetector#isReady} sees a prompt,
     * or the read timeout elapses. Returns everything read.
     */
    private String readUntilPrompt() throws IOException {
        StringBuilder buffer = new StringBuilder();
        byte[] chunk = new byte[4096];
        long deadline = System.nanoTime() + config.readTimeout().toNanos();

        while (System.nanoTime() < deadline) {
            int available = fromDevice.available();
            if (available > 0) {
                int read = fromDevice.read(chunk, 0, Math.min(available, chunk.length));
                if (read == -1) {
                    break;
                }
                buffer.append(new String(chunk, 0, read, StandardCharsets.UTF_8));
                if (promptDetector.isReady(buffer.toString())) {
                    return buffer.toString();
                }
            } else {
                sleepQuietly(Duration.ofMillis(20));
            }
        }
        throw new DeviceIoException(
                "timed out waiting for prompt after " + config.readTimeout()
                        + "; partial output: " + buffer);
    }

    private static void sleepQuietly(Duration d) {
        try {
            Thread.sleep(d.toMillis());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    @Override
    public void close() {
        closeQuietly(channel);
        closeQuietly(session);
        if (client != null) {
            client.stop();
        }
    }

    private static void closeQuietly(AutoCloseable c) {
        if (c != null) {
            try {
                c.close();
            } catch (Exception ignored) {
                // best-effort teardown
            }
        }
    }

    /** Wraps low-level I/O failures so callers deal with one unchecked type. */
    public static final class DeviceIoException extends RuntimeException {
        public DeviceIoException(String message) {
            super(message);
        }

        public DeviceIoException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
