# Auto-feed for crafting tables

[简体中文](auto-feed_CN.md)

To spread identical ingredients across several slots, show the table where each item goes. This works on the Sculk, Nether, End and Extreme Crafting Tables.

## Set up a recipe

1. Hold an Infinity Upgrade and sneak-use it on the table. Each table costs one point of durability. Open the table and look for the down arrow over a tray on the left.
2. Lay out one recipe. Open the tab to preview the ingredients in pale colors. Click **Apply pattern ×1** once. The switch turns on. Each occupied slot accepts only that item type and holds up to one item from automation. A gray corner marks a blocked slot.
3. Use the back arrow to return to the table and take your samples back. Connect a hopper or supplier. If you leave samples in place, the supplier skips slots that are already full.
4. Once the ingredients arrive, send a redstone pulse. The table tries to craft once when power rises. Turn power off and back on for the next craft.

For Star Fuel, place one Eternal Singularity in the center of an Extreme Crafting Table and surround it with eight Refined Coal Blocks. Apply the pattern and take the samples back. Supply eight blocks and one singularity from the side. Each of the nine slots gets one item. To collect the result in a barrel below, leave the top clear because the table tries to export upward first.

## Adjust a pattern

| Goal | Control |
| --- | --- |
| Change the limit for one slot | Click the slot, then **−** or **+**. Hold Shift for steps of eight. **×1** sets a limit of one. |
| Open or block a slot | **Free** removes both the item filter and the limit. **Block** stops incoming items for that slot. |
| Stock several crafts | Choose **… → No limit** to copy the current ingredients and block empty slots. Normal stack limits still apply. |
| Limit all open slots to one | Choose **… → Each ×1**. Blocked slots stay blocked. |
| Pause or reset | Turn the switch off to keep your rules. Choose **… → Clear…** and confirm to reset the rules. The upgrade and ingredients stay in place. |

Changes take effect immediately. To overwrite a pattern, click the check mark on the right to confirm. You cannot apply an empty grid. Esc cancels a confirmation, closes the tools or returns to the table, one step at a time. Players select slots independently and share the same rules.

All six faces use the same rules for incoming items. You can still place items by hand, and lowering a limit leaves existing stacks intact. On NeoForge, switching the rules off stops incoming items. On Forge and Fabric, it restores the original automation behavior. Stop the supplier if you need to cut off all input.
