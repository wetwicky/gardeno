--------------------------- MODULE GardenFlush ---------------------------
EXTENDS Naturals, FiniteSets

CONSTANT Serialized

VARIABLES savePhase, latest, signal, writer, flush, locks, writerValue,
          flushValue, disk

vars == <<savePhase, latest, signal, writer, flush, locks, writerValue,
          flushValue, disk>>

Init ==
    /\ savePhase = 0
    /\ latest = 0
    /\ signal = FALSE
    /\ writer = "idle"
    /\ flush = "notStarted"
    /\ locks = {}
    /\ writerValue = 0
    /\ flushValue = 0
    /\ disk = 0

\* save() performs AtomicReference.set and Channel.trySend separately.
SaveSet ==
    /\ savePhase \in {0, 2}
    /\ latest' = (savePhase \div 2) + 1
    /\ savePhase' = savePhase + 1
    /\ UNCHANGED <<signal, writer, flush, locks, writerValue, flushValue, disk>>

SaveSignal ==
    /\ savePhase \in {1, 3}
    /\ signal' = TRUE
    /\ savePhase' = savePhase + 1
    /\ UNCHANGED <<latest, writer, flush, locks, writerValue, flushValue, disk>>

WriterReceive ==
    /\ writer = "idle"
    /\ signal
    /\ signal' = FALSE
    /\ writer' = "lock"
    /\ UNCHANGED <<savePhase, latest, flush, locks, writerValue, flushValue, disk>>

FlushStart ==
    /\ flush = "notStarted"
    /\ savePhase = 4
    /\ flush' = "lock"
    /\ UNCHANGED <<savePhase, latest, signal, writer, locks, writerValue, flushValue, disk>>

Acquire(who) ==
    /\ IF who = "writer" THEN writer = "lock" ELSE flush = "lock"
    /\ ~Serialized \/ locks = {}
    /\ locks' = locks \cup {who}
    /\ IF who = "writer" THEN
           /\ writer' = "take"
           /\ UNCHANGED flush
       ELSE
           /\ flush' = "take"
           /\ UNCHANGED writer
    /\ UNCHANGED <<savePhase, latest, signal, writerValue, flushValue, disk>>

Take(who) ==
    /\ IF who = "writer" THEN writer = "take" ELSE flush = "take"
    /\ latest' = 0
    /\ IF who = "writer" THEN
           /\ writerValue' = latest
           /\ writer' = IF latest = 0 THEN "release" ELSE "write"
           /\ UNCHANGED <<flush, flushValue>>
       ELSE
           /\ flushValue' = latest
           /\ flush' = IF latest = 0 THEN "release" ELSE "write"
           /\ UNCHANGED <<writer, writerValue>>
    /\ UNCHANGED <<savePhase, signal, locks, disk>>

\* A successful updateData publishes the captured state atomically.
Write(who) ==
    /\ IF who = "writer" THEN writer = "write" ELSE flush = "write"
    /\ disk' = IF who = "writer" THEN writerValue ELSE flushValue
    /\ IF who = "writer" THEN
           /\ writer' = "release"
           /\ UNCHANGED flush
       ELSE
           /\ flush' = "release"
           /\ UNCHANGED writer
    /\ UNCHANGED <<savePhase, latest, signal, locks, writerValue, flushValue>>

Release(who) ==
    /\ IF who = "writer" THEN writer = "release" ELSE flush = "release"
    /\ locks' = locks \ {who}
    /\ IF who = "writer" THEN
           /\ writer' = "idle"
           /\ UNCHANGED flush
       ELSE
           /\ flush' = "done"
           /\ UNCHANGED writer
    /\ UNCHANGED <<savePhase, latest, signal, writerValue, flushValue, disk>>

Next ==
    \/ SaveSet
    \/ SaveSignal
    \/ WriterReceive
    \/ FlushStart
    \/ Acquire("writer")
    \/ Acquire("flush")
    \/ Take("writer")
    \/ Take("flush")
    \/ Write("writer")
    \/ Write("flush")
    \/ Release("writer")
    \/ Release("flush")

Spec == Init /\ [][Next]_vars

LatestAfterFlush == flush = "done" => disk = 2
=============================================================================
