package com.qunara.deviceagent.connection;

import com.qunara.deviceagent.model.CliFormat;
import com.qunara.deviceagent.model.ParsedDeviceStatus;
import com.qunara.deviceagent.parser.ParserFactory;
import com.qunara.deviceagent.prompt.PromptDetector;
import com.qunara.deviceagent.service.DeviceAgentService;
import com.qunara.deviceagent.support.SampleSessions;
import org.apache.sshd.client.keyverifier.AcceptAllServerKeyVerifier;
import org.apache.sshd.server.Environment;
import org.apache.sshd.server.ExitCallback;
import org.apache.sshd.server.SshServer;
import org.apache.sshd.server.channel.ChannelSession;
import org.apache.sshd.server.command.Command;
import org.apache.sshd.server.keyprovider.SimpleGeneratorHostKeyProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Drives the real {@link SshConnectionManager} against an in-process MINA
 * SSHD server that fakes a device CLI. This exercises the whole path over an
 * actual SSH channel — connect, auth, shell, prompt detection, strip, parse —
 * for both a plain prompt and an HA-role prompt.
 *
 * <p>NOTE: this integration test was written against the MINA SSHD 2.x API but
 * not executed in the authoring sandbox (no Maven Central access there to pull
 * MINA). It runs as part of {@code mvn verify} locally / in CI. If MINA's
 * loopback stream timing needs a nudge, adjust the read timeout in
 * {@link SshConfig}.
 */
@Timeout(value = 30, unit = TimeUnit.SECONDS)
class SshConnectionManagerIntegrationTest {

    private final DeviceAgentService service =
            new DeviceAgentService(ParserFactory.withDefaults());
    private final PromptDetector detector = new PromptDetector();

    @Test
    void readsBlockFormatOverSshWithPlainPrompt() throws Exception {
        String body = detector.stripPrompt(SampleSessions.BLOCK_V1_SESSION);
        runAgainstFakeDevice("core-fw-01 # ", body, status -> {
            assertEquals(CliFormat.BLOCK_V1, status.sourceFormat());
            assertEquals(3, status.interfaces().size());
        });
    }

    @Test
    void readsCompactFormatOverSshWithHaPrompt() throws Exception {
        String body = detector.stripPrompt(SampleSessions.COMPACT_HA_V2_SESSION);
        runAgainstFakeDevice("core-fw-01 (primary) # ", body, status -> {
            assertEquals(CliFormat.COMPACT_HA_V2, status.sourceFormat());
            assertEquals("dmz1", status.down().get(0).name());
        });
    }

    private void runAgainstFakeDevice(String prompt, String responseBody,
                                      java.util.function.Consumer<ParsedDeviceStatus> assertions)
            throws Exception {
        SshServer sshd = startFakeDevice(prompt,
                Map.of(SampleSessions.COMMAND, responseBody));
        try {
            SshConfig config = SshConfig.of("localhost", sshd.getPort(), "admin", "admin");
            SshConnectionManager manager = new SshConnectionManager(
                    config, new PromptDetector(), AcceptAllServerKeyVerifier.INSTANCE);
            try {
                manager.connect();
                ParsedDeviceStatus status = service.fetchInterfaceStatus(manager);
                assertions.accept(status);
            } finally {
                manager.close();
            }
        } finally {
            sshd.stop(true);
        }
    }

    private static SshServer startFakeDevice(String prompt, Map<String, String> responses)
            throws IOException {
        SshServer sshd = SshServer.setUpDefaultServer();
        sshd.setPort(0); // ephemeral
        sshd.setKeyPairProvider(new SimpleGeneratorHostKeyProvider());
        sshd.setPasswordAuthenticator((username, password, session) -> true);
        sshd.setShellFactory(channel -> new FakeDeviceShell(prompt, responses));
        sshd.start();
        return sshd;
    }

    /**
     * A minimal interactive shell that prints a prompt, then for each command
     * line writes the canned body followed by the prompt again. Enough to
     * exercise prompt-driven scraping without a real device.
     */
    private static final class FakeDeviceShell implements Command, Runnable {

        private final String prompt;
        private final Map<String, String> responses;
        private InputStream in;
        private OutputStream out;
        private ExitCallback callback;
        private Thread thread;
        private volatile boolean running = true;

        FakeDeviceShell(String prompt, Map<String, String> responses) {
            this.prompt = prompt;
            this.responses = responses;
        }

        @Override
        public void setInputStream(InputStream in) {
            this.in = in;
        }

        @Override
        public void setOutputStream(OutputStream out) {
            this.out = out;
        }

        @Override
        public void setErrorStream(OutputStream err) {
            // not used
        }

        @Override
        public void setExitCallback(ExitCallback callback) {
            this.callback = callback;
        }

        @Override
        public void start(ChannelSession channel, Environment env) {
            thread = new Thread(this, "fake-device-shell");
            thread.setDaemon(true);
            thread.start();
        }

        @Override
        public void destroy(ChannelSession channel) {
            running = false;
            if (thread != null) {
                thread.interrupt();
            }
        }

        @Override
        public void run() {
            try (BufferedReader reader =
                         new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
                writePrompt();
                String line;
                while (running && (line = reader.readLine()) != null) {
                    String command = line.trim();
                    if (command.equals("exit") || command.equals("quit")) {
                        break;
                    }
                    String body = responses.get(command);
                    if (body != null) {
                        out.write((body + "\n").getBytes(StandardCharsets.UTF_8));
                    }
                    writePrompt();
                }
            } catch (IOException ignored) {
                // client disconnected
            } finally {
                if (callback != null) {
                    callback.onExit(0);
                }
            }
        }

        private void writePrompt() throws IOException {
            out.write(prompt.getBytes(StandardCharsets.UTF_8));
            out.flush();
        }
    }
}
