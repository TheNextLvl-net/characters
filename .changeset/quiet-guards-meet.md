---
"api": minor
"plugin": minor
---

Support ServiceIO 3

- Plugins can create and change characters with the character API of ServiceIO, and receive clicks and damage
- Added a view distance (`setViewDistance`, `/character view-distance`)
- Characters can be disabled (`setEnabled`, `/character disable` and `/character enable`), which removes them until they are enabled again
- Changing the collision of a character applies to players who already see it
