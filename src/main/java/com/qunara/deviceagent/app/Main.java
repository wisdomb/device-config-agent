package com.qunara.deviceagent.app;

import com.qunara.deviceagent.connection.SshConfig;
import com.qunara.deviceagent.connection.SshConnectionManager;
import com.qunara.deviceagent.model.InterfaceStatus;
import com.qunara.deviceagent.model.ParsedDeviceStatus;
import com.qunara.deviceagent.parser.ParserFactory;
import com.qunara.deviceagent.service.DeviceAgentService;

/**
 * Thin entrypoint: connect to one device (from environment variables),
 * fetch interface status, print it. Real deployments would wrap
 * {@link DeviceAgentService} in a scheduler or REST layer; this is just a
 * runnable smoke entrypoint for the container image.
 *
 * <p>Env: {@code DEVICE_HOST}, {@code DEVICE_PORT} (default 22),
 * {@code DEVICE_USER}, {@code DEVICE_PASS}.
 */
public final class Main {

    public static void main(String[] args) {
        String host = System.getenv("DEVICE_HOST");
        String user = System.getenv("DEVICE_USER");
        String pass = System.getenv("DEVICE_PASS");
        int port = parsePort(System.getenv("DEVICE_PORT"));

        if (host == null || user == null || pass == null) {
            System.err.println("Set DEVICE_HOST, DEVICE_USER and DEVICE_PASS "
                    + "(optional DEVICE_PORT, default 22).");
            System.exit(2);
            return;
        }

        DeviceAgentService service = new DeviceAgentService(ParserFactory.withDefaults());
        SshConnectionManager manager =
                new SshConnectionManager(SshConfig.of(host, port, user, pass));
        try {
            manager.connect();
            ParsedDeviceStatus status = service.fetchInterfaceStatus(manager);
            System.out.println("format=" + status.sourceFormat());
            for (InterfaceStatus iface : status.interfaces()) {
                System.out.printf("%-8s %-5s %-7s %s%n",
                        iface.name(), iface.link(), iface.mode(), iface.address());
            }
        } catch (Exception e) {
            System.err.println("failed: " + e.getMessage());
            System.exit(1);
        } finally {
            manager.close();
        }
    }

    private static int parsePort(String raw) {
        if (raw == null || raw.isBlank()) {
            return 22;
        }
        return Integer.parseInt(raw.trim());
    }

    private Main() {
    }
}
