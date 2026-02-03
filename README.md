# leafhook (Meteor addon)

leafhook is a Meteor Client addon that emits **trigger tokens** to a Paper server over Minecraft's **plugin messaging** system. It is designed to pair with the **leafapi** plugin, which receives these tokens and maps them to server-side actions.

---

## What leafhook sends

leafhook sends a single payload per invocation:

- Channel: a namespaced identifier (default: `leafhook:main`)
- Body:
  1. `VarInt protocolVersion` (currently `2`)
  2. `String token` (UTF-8; encoded as VarInt length + bytes)

This format is intentionally simple so the server plugin can decode it deterministically and safely.

---

## How leafhook is used

leafhook provides two user-facing entry points:

### 1) ClickGUI module

Module: `leafhook`

Settings:

- `channel` — plugin messaging channel (must match leafapi server config)
- `selected` — name of a persisted payload to load/delete
- `payload-name` — name to use when saving the current token
- `token` — the token string to send
- `load-selected` — loads the selected payload into `token`
- `save-or-update` — persists the current `token` under `payload-name`
- `delete-selected` — removes the selected payload
- `send` — sends the current `token`

### 2) Chat command

Command:

- `.leafhook <token>`

The command sends the provided `<token>` immediately using the currently configured `channel`.

---

## Token structure and server-side parsing

leafhook treats `token` as an opaque string. Any semantics are applied server-side by leafapi.

If leafapi has `parse-args: true`, the server will split the token on its configured `arg-delimiter`:

- `key` = first segment
- `args[]` = remaining segments

The parsed `key` is what leafapi uses for trigger matching.

---

## Persistent payload storage

leafhook stores named payloads on disk so you can select and reuse them without retyping.

Location:

- Fabric config directory: `config/leafhook/payloads.json`

Schema:

- JSON array of objects:
  - `name` (string)
  - `token` (string)

Behavior notes:

- If duplicate names exist, the last definition wins on load.
- Malformed JSON results in an empty in-memory store (no crash).

---

## Compatibility notes

- leafhook uses the modern `CustomPayload` networking pathway (Minecraft 1.20.5+ / 1.21+ era).
- leafapi must be configured to listen on the same channel and to accept protocol version `2`.

---

## Installation

### Requirements

- Fabric client with Meteor Client installed
- Java runtime compatible with your Minecraft version
- leafapi installed on the server (or another plugin that implements the same protocol)

### Install steps

1. Build the addon jar (or use your own CI artifact).
2. Copy it into your Fabric mods folder alongside Meteor Client.
3. Launch the client and verify `leafhook` appears in Meteor's addon/module list.

---

## Building

From the repository root:

```bash
cd leafhook-meteor-addon
./gradlew build
```

Output:

- `leafhook-meteor-addon/build/libs/leafhook-<version>.jar`

---

## Operational checklist

- Client `channel` matches server `channel`.
- leafapi `require-permission` is configured appropriately for your server.
- leafapi `triggers` map your token scheme to the intended server commands.
