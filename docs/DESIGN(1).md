# Design

**System:** Material 3 Expressive (shape, color roles, spring motion) combined with the information
density of IntelliJ's New UI. Chrome stays quiet so the code is the focus.

## Layout

- Home: flexible app bar, recent projects as a segmented list, FAB menu.
- Phone workbench: top bar, pill tabs, rounded editor sheet. A floating toolbar sits below the code while
  reading; the symbol bar replaces it while the keyboard is open. The tree is a drawer.
- Width of 840 dp or more: the tree is a permanent side pane.

## Rules

- Color, type and motion come from `MaterialTheme`; dynamic color is on by default.
- Lists are segmented groups (`GroupedItem`); related choices are connected button groups.
- Selection and press change shape as well as color.
- Context actions open a bottom sheet. Touch targets are at least 40 dp.
- Code font: JetBrains Mono.
