# Design

**System:** Material 3 Expressive (shape, color roles, spring motion) combined with the information
density of IntelliJ's New UI. Chrome stays quiet so the code is the focus.

## Layout

- Phone: toolbar, tabs, editor, symbol bar, status bar. The project tree is a drawer opened by button,
  not by edge swipe, to avoid clashing with horizontal code scrolling.
- Width of 840 dp or more: the tree is a permanent side pane.

## Rules

- Frequent actions (undo, redo, save) are one tap; the rest live in the overflow menu.
- Tree rows are 40 dp high and keys 44 dp: compact but tappable.
- The editor background matches the app surface.
- Selected tabs change shape as well as color.
- Code font: JetBrains Mono.
