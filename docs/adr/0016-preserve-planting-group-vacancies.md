# Preserve vacancies in planting groups

## Context and Problem Statement

Removing or detaching a Planting from a row or grid raises the question of what happens to its position and the remaining members.

## Considered Options

- Leave the layout position vacant.
- Automatically reflow or regenerate the remaining members.

## Decision Outcome

Leave the position vacant to preserve the gardener's deliberate arrangement. Layout capacity and active member count are distinct; filling gaps is an explicit reset.

### Consequences

- Good, because the other members do not move or regenerate automatically.
- Bad, because the Group's saved layout retains vacant positions.

## More Information

See [US-APP-40](https://github.com/wetwicky/gardeno/issues/81).
