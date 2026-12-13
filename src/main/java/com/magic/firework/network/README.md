# com.magic.firework.network

English | [中文](README.zh.md)

## Summary

Profile and cloud sync on named channels, plus the editor's two client-to-server adjustments. Only the seed, the age and the resolved attribute bag travel, so the program itself never leaves the server and a content mismatch can only change particles.

## Configuration

No configuration fields. Every packet starts with a version byte, and the read side refuses anything past `ContentLimits` and `FireworkLimits` before it allocates.

## Semantics

- A rocket's program is never sent: the client replays the baked stream and reads the trail from the synced attributes, so a data pack mismatch cannot change behaviour, only particles.
- The read side treats the buffer as hostile: counts are checked against the limit before a list is allocated, so a forged packet cannot allocate a gigabyte.
- Each channel is registered once per side: the two server receivers in `FireworkNetworking.init`, the profile and cloud receivers in the client entrypoint.

## Extension Points

- A new packet is a write and a read method in this class plus the client handler in the client entrypoint, and a version bump when the layout changes.
- A new field on an existing packet changes the wire layout, so it bumps the version byte in the same change.

## Limitations

- 1.20.1 has no custom payload type, so this is a named channel carrying a `FriendlyByteBuf`; a version mismatch drops the packet instead of negotiating.
- Nothing is persisted: a reconnecting client receives the next burst, not the one it missed.

## Model Experience

#### What an agent reads

One class: the channel registration, the encoders and decoders, and the client handlers they name.

#### What an agent must be told

Both ends must change together, and the version byte is the only thing that keeps an old client from misreading a new buffer — bump it whenever a field moves.

#### What the code already states

The field order and the quantisation are in the write and read methods; `CloudProtocol` owns the cloud layout itself.
