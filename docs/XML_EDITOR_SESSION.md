# XML Editor Session Integration

## Scope delivered

The XML editor module now connects the source-preserving parser, XML model builder/reconciler and atomic document history through a platform-neutral document session.

- The immutable XML document snapshot remains authoritative.
- XmlEditorSession exposes revision-scoped state through StateFlow.
- Text-field input is reduced to one minimal contiguous source edit.
- Multi-range edits are delegated to the existing atomic transaction API.
- Undo, redo and external reset schedule a fresh model projection.
- Parsing runs on a configurable coroutine dispatcher.
- Results are committed only when request sequence and document revision are current.
- The Compose workspace hosts the XML source editor beside the Designer Surface and exposes history and parser diagnostics.

## Boundaries

This milestone does not claim Layoutlib rendering is implemented. The Surface continues to display only an actual RenderFrame; no static screenshot or generated pixels are substituted.

The session is independent of Android Views and Compose. Compose is only the presentation and input layer; document, parser, model and transaction APIs remain platform-neutral.

## Deferred to the integration phase

- Real Layoutlib Bridge, loader and framework resource execution on Android ART.
- Real XML inflate, measure, layout and draw producing pixels and RenderedViewInfo.
- Full mapping of committed XML model and real render frame into Scene and Surface.
- File-level migration ledger and behavior parity for remaining source/xml and source/designer modules.
- Full unit, instrumentation and emulator validation after the planned implementation blocks are integrated.
