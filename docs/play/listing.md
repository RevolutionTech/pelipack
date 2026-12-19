# Google Play store listing

Text for the Play Console "Main store listing" (English, en-US). Each field shows its character count and Play's limit.
Play counts characters as the console does. Check the counts again after any edit:

```
python3 -I docs/play/check_listing.py
```

Facts in this text come from [`product-spec.md`](../product-spec.md). Do not add claims that the spec does not make.

## App name

Limit 30. Count: 23.

```
Pelipack: Packing Lists
```

## Short description

Limit 80. Count: 79.

```
Offline packing lists from reusable templates. No account, no ads, no tracking.
```

## Full description

Limit 4000. Count: 1838. Play allows only basic formatting in this field, so the text uses plain lines and "•" bullets.

```
Pelipack is a packing list app that works offline. Write a list, check items off as you pack, and reuse what you wrote for the next trip.

START A TRIP IN A FEW TAPS
Keep reusable templates, such as Essentials, Toiletries, Beach or Ski trip. Pick one or more templates when you start a new list, and Pelipack combines them. Items that appear in several templates are added only once.

A CHECKLIST THAT FEELS FAMILIAR
The editor works like a Google Keep checklist. Tap to type, press Enter for a new item, drag to reorder, and check items off. Checked items move to their own section below, and go back to their place when you uncheck them.

QUANTITIES THAT FOLLOW YOUR TRIP
Add trip dates when you create a list. In a template, an item can have "1 per day, up to 7". Pelipack works out how many socks you need for a three-day trip. You can set a quantity on any item yourself, and change the trip dates later.

TO-DOS AND PACKING ITEMS
Some things are not for the suitcase: renew the passport, water the plants. Mark them as to-dos. They show first, in their own section.

MADE FOR PACKING
• Undo and redo for every change you make in the editor
• Autosave: no save button, and nothing is lost when you leave the app
• Archive finished lists, and reuse a past trip as a new list
• Light and dark themes
• Works with TalkBack, with actions to reorder items without dragging, and with large text

YOUR DATA STAYS ON YOUR PHONE
• No account and no sign-in
• No ads, no analytics and no crash reporting
• No internet permission: the app cannot send your data anywhere
• No permissions at all
• Export all your lists and templates to a file, and import them again, to move to a new phone or keep your own backup. You choose where the file goes.

Pelipack is free.

Questions or ideas? Open an issue at github.com/RevolutionTech/pelipack/issues
```

## Release notes (0.8.0)

Limit 500 per language. Count: 359.

```
First Google Play test build of Pelipack.
• Packing lists with a Keep-style checklist
• Reusable templates that combine into a new list
• Quantities that follow your trip dates
• To-dos, undo and redo, and archive
• Export and import as a file
• Fully offline: no account, no ads, no network
Please report problems at github.com/RevolutionTech/pelipack/issues
```

## Category and tags

**Category: Travel & Local.** Pelipack exists for trips. Users who look for trip tools browse that category, and the app's own wording ("trip dates", "packing") matches it. Productivity is the second choice. It is a crowded category of general to-do apps, and the app's value is tied to travel. Category can be changed later in the Play Console.

**Tags** (Play Console, "Store settings", choose up to 5 from the list it offers; pick the closest of these):

- Travel
- Lists or Checklist, if offered
- Planner or Organizer, if offered
- Productivity

## Graphics and screenshots

| Play field | File |
|---|---|
| App icon (512 × 512) | [`design/play/icon-512.png`](../../design/play/icon-512.png) |
| Feature graphic (1024 × 500) | [`design/play/feature-graphic.png`](../../design/play/feature-graphic.png) |
| Phone screenshots (4) | [`design/play/screenshots/`](../../design/play/screenshots/), in file name order |

See [`design/play/README.md`](../../design/play/README.md) for how to regenerate them.
