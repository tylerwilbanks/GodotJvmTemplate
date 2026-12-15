# Coroutine ownership and dispatchers

Use Godot's `nodeScope()` inside `_ready()` for scene collectors and controllers;
it cancels on tree exit. Use MainThread for node changes and rendering. Root navigation
launches explicitly on GodotDispatchers.MainThreadDeferred so signal callbacks finish
before replacing scene roots. Do not create scene scopes in property initializers.

Repositories inject an IO dispatcher (default Dispatchers.IO). Move database operations
with withContext(ioDispatcher); database flows use flowOn(ioDispatcher). Return immutable
domain values, never Room models. Keep Room's query dispatcher configured to IO.

SettingsStore starts once in the root scope and serializes persistence. Scene-owned
controllers forward edits, so leaving Settings does not interrupt a save. Rethrow
CancellationException in error handling. App closes the database at root exit.
