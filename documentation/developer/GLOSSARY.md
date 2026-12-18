# Project Metadata Browser developer glossary

One name per concept in new code, comments and docs. The project-wide rules are in
`agents/extension-team/shared/NAMING_AND_CONCEPTS.md` (QPSC monorepo); this file adds the terms
specific to this extension and lists the names that must not change. Everything below was read
from the code; when the code changes, change this file in the same commit.

This extension is past 1.0: besides the list at the end, a public method that scripts could
call keeps a `@Deprecated` wrapper for one minor release when it changes.

## Terms

| Concept | Use | Where |
|---|---|---|
| Entry row | one project image as a row: read-only built-in fields plus editable metadata | `model/MutableEntryRow` |
| Built-in column | a column QuPath owns: `Name`, `ID`, `URI`, `Description`, `Tags` | `MutableEntryRow.COL_*` |
| Image column | a read-only column of facts about the image itself, marked with the suffix ` [image]`: image type, pixel size, size, channels, magnification | `MutableEntryRow.IMAGE_COL_TAG`, `model/ImageInfo` |
| Metadata key | a user-metadata key of the project; one column per key used anywhere | `model/MetadataKeyRow`, `model/MetadataModel` |
| Working copy | the buffered state of the window: every edit lands here and reaches the project only on Save | `model/WorkingCopy` |
| Command | one undoable change to the working copy (set a cell, add, rename or remove a column, import, regex extraction) | `core/MetadataCommand` and its implementations, `core/UndoStack` |
| Collision policy | what a rename does when an entry already has the new key | `MetadataKeyOperations.CollisionPolicy` |
| Template | a CSV or TSV with the chosen columns, exported to be filled in and imported back | `core/TemplateExporter` |
| Image type read / write | reading or setting the image type in an entry's data file without loading its objects | `core/ImageTypeReader`, `core/ImageTypeWriter` |

## Look-alikes that stay separate

| Pair | Difference |
|---|---|
| working copy / project | edits are in the working copy until Save; a project switch must never carry them to another project |
| built-in column / image column / metadata key | owned by QuPath and partly editable through QuPath / read from the image and read-only here (image type is set through its own command) / owned by the user and freely editable |
| entry ID / image name | the ID identifies an entry within one project only; names can repeat |

## Never change

Contracts with saved preferences, with files users export and import again, and with users'
projects. Add to them; do not rename or remove.

- **Preference keys** in `MetadataBrowserPreferences`: `projectMetadataBrowser.maxColumnWidth`,
  `projectMetadataBrowser.showImageMetadata`.
- **Column names** as they appear in the table and so in the files exported from it: `Name`,
  `ID`, `URI`, `Description`, `Tags`, and the image columns `Image type [image]`,
  `Pixel size [image]`, `Size [image]`, `Channels [image]`, `Magnification [image]`
  (`MutableEntryRow.COL_*`). The import finds its match column by the headers `ID` or
  `Image ID`, and `Name` or `Image Name`, ignoring case (`ui/ImportPreviewModel`).
- **Cell texts with a meaning**: `...` (image type not read yet) and `(unreadable)`
  (`MutableEntryRow.IMAGE_TYPE_PENDING`, `IMAGE_TYPE_UNREADABLE`).
- **The default template file name suffix** `-metadata-template.csv` and the `.csv` / `.tsv` /
  `.txt` extensions the import accepts.
- **Window title** `Project Metadata Browser`, followed by ` - <project name>` and ` *` when
  there are unsaved changes (`MetadataBrowserWindow.titleFor`).
- **What is written to a project**: user metadata on entries, under the keys the user sees,
  and the image type in an entry's `data.qpdata` (`ImageTypeWriter`). The extension adds no
  metadata keys of its own.

There is no `scripting/` package.
