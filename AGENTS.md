# Project rules

Follow [the architecture](docs/game-architecture.md).

- Only `:app` may depend on Godot or import its APIs.
- Feature logic is engine independent and never depends on another feature or
  `:library:nav`; emit effects and let app handle navigation.
- Libraries never depend on app or features.
- Keep string catalogs and localization in `:library:localization`.
- Keep persistent node layout in app scene files and business rules in controllers
  and domain operations.
- Put companion objects at the bottom of classes. Do not guard lateinit properties
  with `::property.isInitialized`; fix initialization order.
