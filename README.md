# device-config-agent

A backend Java service that connects to network devices over SSH, runs CLI
commands, and parses the output into structured data — built to **survive
vendor firmware updates that silently change CLI output format** (prompt
strings, HA-role suffixes, layout changes), rather than being patched
reactively each time a naive parser breaks in production.

This is a clean-room implementation of the *general problem*. All device
formats here are fabricated and vendor-neutral; nothing is copied from any
real device or script.

## The problem it addresses

CLI scraping is fragile: it depends on exact strings in terminal output. When
firmware ships a new version that renders the prompt differently — say a
cluster node starts showing `fw-01 (primary) #` instead of `fw-01 #` — a
parser keyed on the old literal breaks silently, often only noticed after it
has already recorded empty or wrong data. The design here treats that drift as
a *known unknown* and handles it by construction.

## How it handles drift

- **Tolerant prompt detection, not string matching.** `PromptDetector` uses a
  pattern that allows a variable hostname, an optional parenthesised HA/role
  state, and a `# $ >` terminator — so prompt changes across versions don't
  break "the command is done" detection.
- **Pluggable format adapters (strategy pattern).** Each known output layout is
  an `OutputParserStrategy`. `ParserFactory` picks the first whose signature
  matches. Adding a new firmware format = add one strategy to the registry;
  nothing existing is rewritten.
- **Loud failure.** If no adapter matches, `UnknownFormatException` is thrown
  carrying the raw output for review — never a silent empty result.
- **Connection/parsing separation.** All parsing is decoupled from SSH behind
  the `DeviceConnection` interface, so it's unit-tested with zero transport.

## Architecture

```
DeviceAgentService
  └─ DeviceConnection            (interface)
       ├─ SshConnectionManager   (real, Apache MINA SSHD interactive shell)
       │    └─ PromptDetector    (knows when a command finished; strips prompt/echo)
       └─ ScriptedConnection     (test double, replays captured sessions)
  └─ ParserFactory               (registry of strategies)
       ├─ BlockFormatParser      (firmware v1: "== [ name ]" blocks)
       └─ CompactHaFormatParser  (firmware v2: "key=value" lines, HA prompt)
            → ParsedDeviceStatus  (structured result)
```

## Build and test

Requires JDK 21+ and Maven (with access to Maven Central).

```bash
mvn verify
```

The headline test, `DeviceAgentServicePipelineTest`, feeds two different
firmware formats through the same pipeline and asserts they produce **identical**
structured results — drift-resilience made executable.
`SshConnectionManagerIntegrationTest` runs the whole path over a real SSH
channel against an embedded MINA server.

### Quick check without Maven

The core logic (everything except the SSH transport) has no dependencies and
can be run directly:

```bash
javac -d build $(find src/main/java -name '*.java' \
    ! -name 'Ssh*.java' ! -name 'Main.java') \
    src/test/java/com/qunara/deviceagent/support/*.java \
    examples/PipelineCheck.java
java -cp build PipelineCheck
```

## Run against a device

```bash
DEVICE_HOST=10.0.0.1 DEVICE_USER=admin DEVICE_PASS=secret \
  java -jar target/device-config-agent-0.1.0.jar
```

or via Docker:

```bash
docker build -t device-config-agent .
docker run --rm -e DEVICE_HOST=10.0.0.1 -e DEVICE_USER=admin -e DEVICE_PASS=secret \
  device-config-agent
```

## Adding a new firmware format

1. Implement `OutputParserStrategy`: a `supports(...)` signature check and a
   `parse(...)` that returns `ParsedDeviceStatus`.
2. Register it in `ParserFactory.withDefaults()` (or inject a custom list).
3. Add a sample capture and a parser test.

No change to the connection layer, the prompt detector, or the other parsers.

## Scope boundaries (v1)

- Tests use an embedded/scripted SSH layer — no real production devices.
- Two fabricated formats plus one deliberately-unknown format.
- One device style; password auth (a real deployment would prefer keys).
