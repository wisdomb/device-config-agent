import com.qunara.deviceagent.model.CliFormat;
import com.qunara.deviceagent.model.ParsedDeviceStatus;
import com.qunara.deviceagent.parser.ParserFactory;
import com.qunara.deviceagent.parser.UnknownFormatException;
import com.qunara.deviceagent.prompt.PromptDetector;
import com.qunara.deviceagent.service.DeviceAgentService;
import com.qunara.deviceagent.support.SampleSessions;
import com.qunara.deviceagent.support.ScriptedConnection;

/**
 * A no-dependency, no-JUnit sanity check you can run with plain {@code javac}
 * + {@code java} to see the whole pipeline work end to end. The Maven build
 * has proper JUnit tests; this is a quick manual proof.
 *
 * <p>It asserts three things:
 * <ol>
 *   <li>prompt detection copes with both prompt styles (plain and HA);</li>
 *   <li>both firmware formats flow through one pipeline and yield the same
 *       structured result;</li>
 *   <li>an unknown format fails loudly rather than returning empty data.</li>
 * </ol>
 */
public final class PipelineCheck {

    private static int checks = 0;

    public static void main(String[] args) {
        PromptDetector detector = new PromptDetector();
        require(detector.isReady("core-fw-01 # "), "plain prompt detected as ready");
        require(detector.isReady("core-fw-01 (primary) # "), "HA-role prompt detected as ready");
        require(!detector.isReady("iface=wan1 link=up addr=10.10.0.1/24 mode=static"),
                "data line not mistaken for a prompt");

        DeviceAgentService service = new DeviceAgentService(ParserFactory.withDefaults());

        ParsedDeviceStatus v1;
        ParsedDeviceStatus v2;
        try (ScriptedConnection c1 = ScriptedConnection.of(
                SampleSessions.COMMAND, SampleSessions.BLOCK_V1_SESSION)) {
            v1 = service.fetchInterfaceStatus(c1);
        }
        try (ScriptedConnection c2 = ScriptedConnection.of(
                SampleSessions.COMMAND, SampleSessions.COMPACT_HA_V2_SESSION)) {
            v2 = service.fetchInterfaceStatus(c2);
        }

        require(v1.sourceFormat() == CliFormat.BLOCK_V1, "v1 routed to block parser");
        require(v2.sourceFormat() == CliFormat.COMPACT_HA_V2, "v2 routed to compact parser");
        require(v1.interfaces().size() == 3, "v1 parsed 3 interfaces");
        require(v2.interfaces().size() == 3, "v2 parsed 3 interfaces");
        require(v1.interfaces().equals(v2.interfaces()),
                "both formats yield identical structured interfaces");
        require(v1.down().size() == 1 && v1.down().get(0).name().equals("dmz1"),
                "dmz1 correctly reported as the down interface");

        boolean threw = false;
        try (ScriptedConnection c3 = ScriptedConnection.of(
                SampleSessions.COMMAND, SampleSessions.UNKNOWN_SESSION)) {
            service.fetchInterfaceStatus(c3);
        } catch (UnknownFormatException e) {
            threw = true;
            require(!e.getRawOutput().isBlank(), "unknown-format failure carries raw output");
        }
        require(threw, "unknown format fails loudly");

        System.out.println();
        System.out.println("All " + checks + " checks passed.");
        System.out.println("v1 interfaces: " + v1.interfaces());
    }

    private static void require(boolean condition, String description) {
        checks++;
        if (!condition) {
            System.out.println("FAIL: " + description);
            throw new AssertionError(description);
        }
        System.out.println("ok  : " + description);
    }
}
