# Quest journal and teams

Press **E** and choose **Team** or **Quests** above the inventory. Closing either returns to the inventory.
Press **J** for direct journal access, or choose the journal under **More** in the
pause menu. The key can be rebound under Inventory.
The server also accepts `/cfhcore quests` and `/cfhcore team`. Install matching CFHCore builds on both sides.
The quest book, team service and editor are native to CFHCore.

## Playing

- Hover at the left edge to show the chapter list. Pin it open from its header. Page Up and Page Down switch chapters.
- Drag the map or scroll vertically. Hold Shift to scroll sideways or Ctrl to zoom at the pointer. The plus and minus
  keys also zoom. Home fits the chapter. The right toolbar has a name toggle, search, filter and keyboard reference.
- Shift-hover a quest for requirements. Click to open it. Use the arrows beside Tasks and Rewards for prerequisites
  and successors across chapters. Backspace goes back through visited quests. Escape or a click outside closes the page.
- Right-click a node to toggle its HUD tracker. The pin on the right finds the tracked quest or lets you select one.
- With EMI installed, eligible item and inspection icons open recipes for the displayed item. Confirmations and
  item submissions take precedence. Hover an icon for the objective name, counters and available action.
- Ctrl+F searches titles, descriptions, chapters, IDs, objective targets and localized states. The state filter dims
  unrelated nodes but leaves their connections visible.
- Confirm manual tasks and deliveries in the details. A delivery removes matching items from main inventory in slot
  order, including renamed items or items with custom components. Check the requested ID or tag before confirming.
- Completed tasks unlock their successors immediately. A red exclamation mark identifies unclaimed rewards.
  Click a reward to claim that quest or use the toolbar to claim every available reward. Overflow drops at the player.

## Teams

Create a named team or respond to an invitation under **Team**. The leader can rename it, invite online players,
transfer ownership, remove a member or disband. Each team supports 16 players. Invitations expire after 30 minutes.
Transfer leadership before leaving, or disband to return everyone to solo play.

Each world has an independent ledger in `data/cfhcore_quests.dat`. The server tracks player UUIDs. Joining takes
the higher value for each objective, so rejoining cannot add the same contributions twice. From then on all members
share one progress record, including while offline. Leaving, removal and disbanding copy the current progress back
to personal records. Reward claims and the pinned quest always remain personal.

## Editing

The integrated world owner and players with permission level 2 can use **Edit** or **Ctrl+E**.
Edits change the book for this server or instance, including other saves using that instance.

| Gesture | Result |
| --- | --- |
| Right-click empty space | Choose a task type at that grid position, then select its target |
| Right-click a node | Choose Edit, Duplicate or Delete |
| Drag a node | Move it to another free cell |
| Shift-drag from A to B | Toggle A as a prerequisite of B |
| Shift-drag from A to empty space | Start a new quest requiring A |
| Ctrl+D | Duplicate the selection with a new ID |
| Delete with an open selection | Confirm deletion after removing incoming references |
| Ctrl+Z, Ctrl+Y | Undo or redo acknowledged edits in the current session |

Use **Add chapter** in the left drawer. Right-click a chapter to edit its title, subtitle and item icon,
move it up or down, or delete it with confirmation. Hover a chapter to see its subtitle.
Empty chapters persist. Move a quest with the chapter picker in its properties.
Confirm tasks are created immediately. For advancements and signals, type the target ID and press Enter.
The optional ordered chapters array stores id, title, subtitle and icon. A quest references a stable chapter ID.
Legacy names become IDs on import. The editor holds
up to 48 changes. A competing book revision invalidates local history and stale drafts cannot overwrite it.
Undo changes definitions only. It cannot refund submitted items or revoke rewards.

## Book format

The bundled [book.json](src/main/resources/data/cfhcore/quests/book.json) contains two chapters, A Foreign World (20 nodes) and Steam (35 nodes).
The first Steam commissioning check uses the Create steam engine advancement. The shift report also
requires eight iron sheets. Manual checks cover engineering decisions the server cannot observe.
Only journal progress depends on the graph. Players can build and rearrange their factory at any time.
In edit mode, right-click an open part of the map to add a quest.
The first saved edit creates the full override at `config/cfhcore/quests.json`. A successful save replaces it
atomically and sends the revised book to connected players. If the file changed on disk, reload it before editing.
An operator can run `/cfhcore quests reload`. An invalid reload leaves the previous book active.
To restore the bundled version, move the override out of the config folder and reload.

### Schema

The root has `version` equal to 1 and an ordered `quests` array. A minimal example follows.

```json
{
	"version": 1,
	"quests": [
		{
			"id": "first_batch",
			"chapter": "Production",
			"title": "First batch",
			"description": "Finish four cycles at the workshop.",
			"icon": "create:cogwheel",
			"x": 0,
			"y": 0,
			"frame": "HEXAGON",
			"requires": [],
			"goals": [
				{ "type": "SIGNAL", "target": "pack:batch", "count": 4 }
			],
			"rewards": [
				{ "item": "minecraft:bread", "count": 2 }
			],
			"xp": 5
		}
	]
}
```

| Goal | Target and counting rule |
| --- | --- |
| CHECK | Empty string. A player confirms once. |
| HAVE | Item ID or item tag prefixed with `#`. Highest simultaneous count in one main inventory. |
| SUBMIT | Item ID or item tag. Team members can contribute in batches. |
| CRAFT | Item ID or item tag. Counts outputs from player crafting events after unlock. |
| BREAK | Block ID. Counts blocks broken by players after unlock. |
| KILL | Entity type ID. Counts kills credited to players after unlock. |
| ADVANCEMENT | Advancement ID. Counts an existing or new advancement once. |
| VISIT | Dimension ID. Matches a player's current dimension once. |
| SIGNAL | Namespaced event key. Accepts verified server events after unlock. |

All prerequisites and goals are required. A single event cannot also advance its newly unlocked successor.
Use `/cfhcore quests signal <player> pack:batch 1` with permission level 2, or call
`QuestEvents.signal(player, key, amount)` on the logical server thread after verifying the event.
Possession, dimension and advancement checks run once per second. Shared updates are batched over five ticks.

Keep quest IDs stable across edits. Progress is keyed by quest ID, goal type and target. Changing presentation,
ordering or prerequisites preserves recorded counts. Changing the type or target creates a separate counter.
Claims follow quest IDs. Reusing a deleted ID can revive its claims and progress.

- Up to 512 quests within the encoded book and progress limits. Up to 12 prerequisites, 8 goals, 6 item rewards
  and 10,000 experience points per quest. Reward counts range from 1 to 64. Objective counts range from 1
  to 1,000,000. CHECK, ADVANCEMENT and VISIT require 1.
- Grid coordinates range from -1000 to 1000. Positions are unique per chapter. Supported frames are
  AUTO, CIRCLE, HEXAGON, DIAMOND and SQUARE.
- Chapter, title and description accept plain text or a key beginning with `@`. For example,
  `@chapter` resolves to `cfhcore.quests.chapter` in the active client language.
  Provide translations in both supported languages when adding packaged content.

The `questRegression` Gradle task exercises the bundled graph, edit conflicts, membership, persistence and reward
ownership without launching a client. It also runs during the normal build.
