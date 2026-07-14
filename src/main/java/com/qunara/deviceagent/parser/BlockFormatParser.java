package com.qunara.deviceagent.parser;

import com.qunara.deviceagent.model.AddressMode;
import com.qunara.deviceagent.model.CliFormat;
import com.qunara.deviceagent.model.InterfaceStatus;
import com.qunara.deviceagent.model.LinkState;
import com.qunara.deviceagent.model.ParsedDeviceStatus;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Parser for the older "block" layout (simulated firmware v1):
 *
 * <pre>
 * == [ wan1 ]
 *     state: up      mode: static   addr: 41.72.10.2/30
 * == [ lan1 ]
 *     state: up      mode: static   addr: 10.10.0.1/24
 * </pre>
 *
 * A header line names the interface; the following indented line carries
 * the fields. Field extraction is order-independent so trivial reorderings
 * between minor versions don't break it.
 */
public final class BlockFormatParser implements OutputParserStrategy {

    private static final Pattern HEADER = Pattern.compile("^==\\s*\\[\\s*(\\S+)\\s*]");
    private static final Pattern SIGNATURE = Pattern.compile("(?m)^\\s*==\\s*\\[");
    private static final Pattern STATE = Pattern.compile("state:\\s*(\\S+)");
    private static final Pattern MODE = Pattern.compile("mode:\\s*(\\S+)");
    private static final Pattern ADDR = Pattern.compile("addr:\\s*(\\S+)");

    @Override
    public CliFormat format() {
        return CliFormat.BLOCK_V1;
    }

    @Override
    public boolean supports(String rawBody) {
        return rawBody != null && SIGNATURE.matcher(rawBody).find();
    }

    @Override
    public ParsedDeviceStatus parse(String rawBody) {
        List<InterfaceStatus> interfaces = new ArrayList<>();
        String[] lines = rawBody.split("\\R");
        String currentName = null;

        for (String line : lines) {
            Matcher header = HEADER.matcher(line.strip());
            if (header.find()) {
                currentName = header.group(1);
                continue;
            }
            if (currentName == null) {
                continue;
            }
            String state = first(STATE, line);
            String addr = first(ADDR, line);
            if (state != null && addr != null) {
                interfaces.add(new InterfaceStatus(
                        currentName,
                        LinkState.from(state),
                        AddressMode.from(first(MODE, line)),
                        addr));
                currentName = null;
            }
        }
        return new ParsedDeviceStatus(CliFormat.BLOCK_V1, interfaces);
    }

    private static String first(Pattern p, String line) {
        Matcher m = p.matcher(line);
        return m.find() ? m.group(1) : null;
    }
}
