# leafhook (Meteor addon)

leafhook is a **Meteor Client** addon that sends **trigger tokens** to a Paper server over Minecraft's **plugin messaging** system. It is designed to pair with the **leafapi** server plugin, which receives tokens and maps them to server-side actions.

## How to use

### 1) Install

1. Build (or download) the addon jar.
2. Copy the jar into your Fabric client `mods/` folder alongside **Meteor Client**.
3. Launch the client and verify `leafhook` appears in Meteor's addon/module list.

### 2) Configure the channel

- Open Meteor ClickGUI → Modules → `leafhook`
- Set **`channel`** to match the server plugin configuration.
  - Default: `leafhook:main`

### 3) Send a token

You can send tokens two ways:

- **ClickGUI module**: set **`token`** and press **`send`**.
- **Chat command**: run `.leafhook <token>`.

Example:

- `.leafhook ender`
- `.leafhook teleport_0_100_0`

If the server has `parse-args: true` (leafapi default), then:

- `teleport_0_100_0` → `key = teleport`, `args = [0, 100, 0]`

### 4) Save/reuse tokens (optional)

The module includes simple “button” actions:

- `payload-name` → name to save under
- `save-or-update` → saves `payload-name` + current `token`
- `selected` → name to load/delete
- `load-selected` / `delete-selected`

## Technical breakdown

### What leafhook sends

leafhook sends a single payload per invocation:

- **Channel**: a namespaced identifier (default: `leafhook:main`)
- **Body**:
  1. `VarInt protocolVersion` (currently `2`)
  2. `String token` (UTF-8; encoded as VarInt length + bytes)

The format is intentionally simple so a vanilla/Paper server can decode it deterministically.

### Persistent payload storage

leafhook stores named payloads on disk so you can reuse tokens without retyping.

- Location: `config/leafhook/payloads.json`
- Schema: JSON array of objects with `name` and `token`

Behavior notes:

- If duplicate names exist, the last definition wins on load.
- Malformed JSON results in an empty in-memory store (no crash).

### Compatibility notes

- leafhook uses the modern `CustomPayload` networking pathway (Minecraft 1.20.5+ / 1.21+ era).
- The server plugin must listen on the same channel and accept protocol version `2`.

### Building

```bash
cd leafhook-meteor-addon
./gradlew build
```

Output:

- `leafhook-meteor-addon/build/libs/leafhook-<version>.jar`

### Operational checklist

- Client `channel` matches server `channel`.
- The server-side plugin permission gate is configured appropriately.
- Your trigger table maps your token scheme to the intended server commands.
