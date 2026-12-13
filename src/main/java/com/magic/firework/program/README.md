# com.magic.firework.program

English | [中文](README.zh.md)

## Summary

The op language and its interpreter: a firework is a flat list of ops, time is spent only by a wait, and every op mutates state or emits an effect for the host to apply. That shape is what lets the same program run on the server entity, in the headless simulator and in a unit test.

## Configuration

The program itself is the configuration: `docs/content-format.md` owns the document shape and `ProgramParser` accepts exactly the keys its op declares.

## Semantics

- No op touches the world: the interpreter produces `Effect` values and the host applies them, so a test can run a whole show with no level.
- Time is spent only by `Op.Wait`; a frame's wait is an absolute age, so saving mid-wait and loading resumes on the scheduled tick.
- Nesting is a call stack: `call` pushes a frame and `end` pops one, and a frame that runs past its end pops implicitly.
- At most `FireworkLimits.MAX_OPS_PER_TICK` ops run per tick, so a pathological program cannot stall the server.
- The attribute bag is fixed for a rocket's whole life: the profile's defaults overlaid at launch, and no op writes it.

## Extension Points

- A new op is a record in `Op`, a parse case in `ProgramParser`, a case in `Interpreter`, a row in `docs/content-format.md`, and the schema entry that bounds its numbers.
- A new host capability is a new `Effect` record plus one case in each host that applies effects.

## Limitations

- There is no jump or branch: a program is a straight line, because every firework is a one-shot sequence.
- The interpreter cannot read a position, a level or an entity; anything that must look at the world belongs to the host.

## Model Experience

#### What an agent reads

`Program`, `Op`, `Interpreter`, `ProgramState`, `Frame`, `ProgramParser` and the effect records; the parser and the interpreter are the two files an op touches.

#### What an agent must be told

Adding an op means changing four places that must agree — the record, the parser, the interpreter and the documented format — and the parser is strict so an unknown key fails the profile instead of being ignored.

#### What the code already states

The op table and its bounds are in `docs/content-format.md`; the state a program may mutate is the record `ProgramState`.
