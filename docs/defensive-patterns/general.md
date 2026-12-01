# general.md

English | [中文](general.zh.md)

Each rule carries the six parts [README.md](README.md) fixes, in that order. An exception to any rule here needs a second reviewer and a record under `docs/decisions/`.

## Validate a count before you allocate it

**Defect class.** A count taken from a packet, a file, or an item is used to size an allocation or bound a loop before it is compared to a limit. First seen as ENG-03.

**Review criterion.** Every count read from outside the process is compared to a named limit before any allocation or loop over it; the limit lives with the other limits, and the rejection path names the field it rejected.

**Not a violation.** Fixed-size protocol fields; a count already bounded by its type where the bound is stated at the read site; fixture corpora under `scripts/fixtures`.

**Positive example.** `CloudProtocol` rejects a point count above `FireworkLimits.maxPointsPerShow` before it allocates, and `CloudProtocolReadLimitTest.aHostilePointCountIsRejectedBeforeAnyAllocation` pins that order.

**Negative example.** The same decoder allocates `new ArrayList<>(count)` straight from the packet varint, so the client runs out of memory before the first point arrives. Reproduction: send one cloud packet whose count is `Integer.MAX_VALUE` to a client with the channel registered.

## Keep one declaration per contract

**Defect class.** The same bound or field set is written once in the schema, once in the parser, and once in a page. First seen as ENG-05.

**Review criterion.** Every bound or field set names its single declaring file; every other location is a link, is derived from the declaration, or is pinned by a parity test that fails when either side moves.

**Not a violation.** Explanatory prose about the same fact; a test that restates a constant to prove both sides agree.

**Positive example.** `SchemaParityTest` reads `firework.schema.json` and asserts that `maxItems` equals `FireworkLimits.maxNestingNodes` and `items.maximum` equals `maxNestingNodes - 1`, so either side moving turns CI red.

**Negative example.** The schema caps `children` at 64 entries while `ProgramParser` accepts 128, so a data pack is rejected by one check and allowed by the other. Reproduction: fill `spawn.children` with 128 entries and judge it once with `python3 scripts/validate_content.py` and once with the parser test.

## Account for every discarded input

**Defect class.** A parse failure is swallowed while the documentation still promises to keep the previous version. First seen as ENG-01.

**Review criterion.** Every drop path names the value it discarded, records it with the fields that locate it, and the pages and gates describe the same behavior; returning a default that hides the failure is also a violation.

**Not a violation.** An empty catch whose parameter is `ignored` and whose comment says why nothing is required; an exception the caller handles explicitly.

**Positive example.** `DefinitionLoader` drops a bad file with a `WARN` carrying its `ResourceLocation`, and its Javadoc and `content-format.md` state the same behavior: drop the file, keep no previous version.

**Negative example.** A catch returns `DEFAULTS` without logging while the documentation still says a bad file keeps the previous version. Reproduction: load an illegal profile, read the id back and get the defaults, and find no trace of that id in the log.
