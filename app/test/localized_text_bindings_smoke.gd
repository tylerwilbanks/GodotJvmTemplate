extends SceneTree

var failures := 0
const PANEL := "counter/center/column/counter_panel/margin/column/"
const PREFILLED := "welcome/center/column/open_prefilled_counter"

func _initialize() -> void:
    run.call_deferred()

func settle() -> void:
    for frame in range(12):
        await process_frame
    await create_timer(0.1).timeout

func check_text(node_path: String, expected: String) -> void:
    var node = current_scene.get_node_or_null(NodePath(node_path))
    if node == null:
        failures += 1
        push_error("Missing text node: " + node_path)
    elif node.text != expected:
        failures += 1
        push_error("Expected '%s' at %s, got '%s'" % [expected, node_path, node.text])

func press(node_path: String) -> void:
    var node = current_scene.get_node_or_null(NodePath(node_path))
    if node == null:
        failures += 1
        push_error("Missing button: " + node_path)
    else:
        node.emit_signal("pressed")
    await settle()

func check_disabled(node_path: String, expected: bool) -> void:
    var node = current_scene.get_node_or_null(NodePath(node_path))
    if node == null or node.disabled != expected:
        failures += 1
        push_error("Unexpected disabled state at " + node_path)

func run() -> void:
    change_scene_to_file("res://scene/scene_main.tscn")
    await settle()
    check_text("welcome/center/column/title", "Welcome")
    check_text(PREFILLED, "Open counter with 5 items")
    # Welcome state does not emit on language changes. The root binding service must refresh it.
    await press("welcome/center/column/language")
    check_text("welcome/center/column/title", "Bienvenido")
    check_text(PREFILLED, "Abrir contador con 5 elementos")
    await press("welcome/center/column/language")
    check_text(PREFILLED, "Open counter with 5 items")

    await press("welcome/center/column/open_counter")
    check_text(PANEL + "count", "0 items")
    check_text("counter/center/column/inventory_label", "Inventory: 0/3 slots")
    check_text("counter/center/column/experience_label", "Experience: 0")
    await press(PANEL + "increment")
    check_text(PANEL + "count", "1 item")
    check_text("counter/center/column/inventory_label", "Inventory: 0/3 slots")
    check_text("counter/center/column/experience_label", "Experience: 0")
    await press("counter/center/column/add_item")
    check_text("counter/center/column/inventory_label", "Inventory: 1/3 slots")
    check_text(PANEL + "count", "1 item")
    check_text("counter/center/column/experience_label", "Experience: 0")
    await press("counter/center/column/gain_experience")
    check_text("counter/center/column/experience_label", "Experience: 10")
    check_text("counter/center/column/inventory_label", "Inventory: 1/3 slots")
    await press("counter/center/column/language")
    check_text(PANEL + "count", "1 elemento")
    check_text(PANEL + "increment", "Añadir elemento")
    check_text("counter/center/column/back", "Volver")
    check_text("counter/center/column/inventory_label", "Inventario: 1/3 espacios")
    check_text("counter/center/column/experience_label", "Experiencia: 10")
    check_text("counter/center/column/add_item", "Añadir objeto al inventario")
    await press("counter/center/column/add_item")
    await press("counter/center/column/add_item")
    check_text("counter/center/column/inventory_label", "Inventario: 3/3 espacios")
    check_disabled("counter/center/column/add_item", true)
    await press(PANEL + "increment")
    check_text(PANEL + "count", "2 elementos")
    await press("counter/center/column/back")
    check_text("welcome/center/column/title", "Bienvenido")
    check_text(PREFILLED, "Abrir contador con 5 elementos")

    await press(PREFILLED)
    check_text(PANEL + "count", "5 elementos")
    check_text("counter/center/column/inventory_label", "Inventario: 0/3 espacios")
    check_text("counter/center/column/experience_label", "Experiencia: 0")
    check_disabled("counter/center/column/add_item", false)
    await press(PANEL + "increment")
    check_text(PANEL + "count", "6 elementos")
    await press("counter/center/column/language")
    check_text(PANEL + "count", "6 items")
    await press("counter/center/column/back")
    check_text(PREFILLED, "Open counter with 5 items")

    # Repeated replacement and language changes must never call callbacks holding freed nodes.
    for cycle in range(3):
        await press("welcome/center/column/language")
        check_text(PREFILLED, "Abrir contador con 5 elementos")
        await press(PREFILLED)
        check_text(PANEL + "count", "5 elementos")
        await press("counter/center/column/language")
        check_text(PANEL + "count", "5 items")
        await press(PANEL + "increment")
        check_text(PANEL + "count", "6 items")
        await press("counter/center/column/back")
        check_text("welcome/center/column/title", "Welcome")
        check_text(PREFILLED, "Open counter with 5 items")

    await press("welcome/center/column/open_counter")
    check_text(PANEL + "count", "0 items")
    if failures == 0:
        print("LOCALIZED_TEXT_BINDINGS_SMOKE_PASS: selectors, inventory/experience, language updates, plurals, both routes, and repeated scene disposal")
    else:
        push_error("LOCALIZED_TEXT_BINDINGS_SMOKE_FAILED: %d checks" % failures)
    quit(1 if failures else 0)
