# Layoutlib Design Surface experiment

This screen is an isolated Android-process compatibility probe for four published Layoutlib artifacts: layoutlib, layoutlib-api, layoutlib-resources and layoutlib-runtime, all pinned to 17.0.4.

The XML fixture is loaded from assets and parsed with Android XmlPullParser. The screen separately probes whether the Layoutlib Bridge and desktop AWT image classes can be loaded. Its visual canvas is explicitly a Compose fallback, not a Layoutlib render.

A positive XML parse does not prove that Layoutlib can render the file. A real render requires a compatible Layoutlib host environment, Bridge initialization, render-session configuration, resource resolution, framework stubs and native runtime assets. This probe is intended to expose the Android-runtime boundary before deeper integration is attempted.

Fixture: designer-ui/src/main/assets/layoutlib-demo/activity_designer.xml
