# Internal World Emergence — First Lab Experiment

## Research question

Can an Internal World emerge inside a natural Open System when information from the external world enters it?

This experiment does not assume that an Internal World will form. It also does not prescribe a shape, a network, a memory layout, semantic labels, or a minimum organization threshold that would force a positive result.

## Existing Open System

Keep the current Natural Open System engine and its existing Dynamic Stability / Refresh behavior unchanged during this first investigation. Do not add global tethers, fixed geometry, or artificial forces to preserve a desired pattern.

## External input

Use the opt-in camera and microphone as external sensors. Process measurements on-device. Do not save or upload raw recordings.

At this stage, sensor measurements are observations, not an Internal World:
- camera: neutral visual measurements (initially brightness and frame-to-frame change);
- microphone: neutral sound-level measurement (RMS);
- Open System: time-matched measurements from its existing state.

Do not label objects, identify speech, or assign meanings in this experiment.

## Experimental phases

1. **Open-System baseline:** run the Open System with external sensors off. Record its natural state and variation.
2. **External input on:** enable camera and microphone and expose the system to a changing external scene/sound. Record time-aligned sensor and Open System observations.
3. **Input variation:** change the scene/sound in a controlled, repeatable way. Observe whether relationships or persistent organization arise without inserting a predefined organization.
4. **Input off / observation gap:** stop sensor input while allowing the Open System to continue. Observe whether any candidate organization persists, changes, or disappears.
5. **Repeat:** present the same and different external conditions again. Compare the resulting behavior across runs.

## What to measure

Keep these questions separate:
- Did the system merely receive changing sensor values?
- Did persistent relationships or organization emerge from the evolving information?
- Did any candidate organization remain coherent while its elements changed?
- Did it persist during a brief input gap?
- Did similar external conditions lead to comparable internal organization on repeated trials?

A repeated sensor value, a stored sample, a similarity score, or a manually created link is not by itself evidence of an Internal World.

## Controls and interpretation

- Compare sensor-on trials with sensor-off baseline trials.
- Repeat the same input and use shuffled / differently ordered input as a comparison where practical.
- Keep the Open System settings unchanged between comparison runs.
- Separate observations from interpretations. Report negative and inconclusive results as valid outcomes.
- Do not infer that external input caused an organization merely because both changed at the same time.

## Current implementation warning

The existing InternalWorldEngine stores observation traces, decays their strength, and creates links using a fixed similarity threshold. Those are imposed algorithmic rules. Its trace/link counts and similarity metrics must not be described as a naturally emerged Internal World or as proof that one exists.

For this first research question, those outputs are exploratory bookkeeping only. A later implementation should not treat the current trace-link network as the phenomenon being tested.

## Decision gate

Only after repeatable evidence of persistent, changing organization appears should the lab move to a second question: whether that organization qualifies as an Internal World and how it relates to the Open System's organization.

Until then, the result remains: not observed, observed provisionally, or inconclusive.
