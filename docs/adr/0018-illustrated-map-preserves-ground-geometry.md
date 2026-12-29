---
status: accepted
---

# Illustrate the map without replacing ground geometry

## Context and Problem Statement

The approved illustrated Garden Map should feel like a garden without sacrificing the accuracy of its existing real-world geometry or editing.

## Considered Options

- Use a fixed, gently tilted view of the existing ground geometry.
- Use a freely rotatable camera or a true 3D scene.

## Decision Outcome

Use the fixed, gently tilted view to keep the editor consistent and accurate. Plant artwork and ground textures are decorative: they must not change saved footprints, measurements or validation, and projected editing must agree with the ground geometry.

### Consequences

- Good, because the editor retains consistent, accurate ground geometry.
- Bad, because the camera cannot be freely rotated.

## More Information

The design is specified in [US-APP-62](https://github.com/wetwicky/gardeno/issues/107); implementation is pending.
