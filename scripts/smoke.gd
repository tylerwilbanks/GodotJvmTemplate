extends SceneTree

# Run with Godot's --headless --path app --script ../scripts/smoke.gd.
func _initialize():
    call_deferred("run")

func expect(condition: bool, message: String):
    if not condition:
        push_error(message)
        quit(1)
        return false
    return true

func settle():
    await create_timer(0.3).timeout

func run():
    var main = load("res://scene/scene_main.tscn").instantiate()
    root.add_child(main)
    await settle()
    var welcome = main.get_node_or_null("welcome")
    if not expect(welcome != null, "Welcome screen did not load"): return
    if not expect(welcome.get_node("center/column/title").text == "Welcome", "English title"): return
    welcome.get_node("center/column/open_counter").emit_signal("pressed")
    await settle()
    var counter = main.get_node_or_null("counter")
    if not expect(counter != null, "Counter screen did not load"): return
    var panel = counter.get_node("center/column/counter_panel")
    var panel_id = panel.get_instance_id()
    if not expect(panel.scene_file_path == "res://scene/component/scene_component_counter_panel.tscn", "Reusable component instance"): return
    if not expect(counter.get_node("center/column/counter_panel/margin/column/count").text == "0 items", "Initial count"): return
    counter.get_node("center/column/counter_panel/margin/column/increment").emit_signal("pressed")
    await settle()
    if not expect(counter.get_node("center/column/counter_panel/margin/column/count").text == "1 item", "Increment/plural"): return
    counter.get_node("center/column/language").emit_signal("pressed")
    await settle()
    if not expect(counter.get_node("center/column/counter_panel/margin/column/count").text == "1 elemento", "Live localization"): return
    if not expect(counter.get_node("center/column/counter_panel").get_instance_id() == panel_id, "Component reused after rendering and language change"): return
    counter.get_node("center/column/counter_panel/margin/column/increment").emit_signal("pressed")
    await settle()
    if not expect(counter.get_node("center/column/counter_panel/margin/column/count").text == "2 elementos", "One input callback after repeated renders"): return
    counter.get_node("center/column/back").emit_signal("pressed")
    await settle()
    welcome = main.get_node_or_null("welcome")
    if not expect(welcome != null, "Back navigation"): return
    if not expect(welcome.get_node("center/column/title").text == "Bienvenido", "Language persisted"): return
    welcome.get_node("center/column/open_counter").emit_signal("pressed")
    await settle()
    counter = main.get_node_or_null("counter")
    if not expect(counter != null, "Counter re-entry"): return
    if not expect(counter.get_node("center/column/counter_panel/margin/column/count").text == "0 elementos", "Fresh scene controller"): return
    counter.get_node("center/column/language").emit_signal("pressed")
    await settle()
    if not expect(counter.get_node("center/column/counter_panel/margin/column/count").text == "0 items", "English restored"): return
    counter.get_node("center/column/back").emit_signal("pressed")
    await settle()
    welcome = main.get_node("welcome")
    welcome.get_node("center/column/open_prefilled_counter").emit_signal("pressed")
    await settle()
    counter = main.get_node("counter")
    if not expect(counter.get_node("center/column/counter_panel/margin/column/count").text == "5 items", "Typed navigation arguments initialize controller"): return
    counter.get_node("center/column/counter_panel/margin/column/increment").emit_signal("pressed")
    await settle()
    if not expect(counter.get_node("center/column/counter_panel/margin/column/count").text == "6 items", "Prefilled counter increments"): return
    counter.get_node("center/column/back").emit_signal("pressed")
    await settle()
    if not expect(main.get_node_or_null("welcome") != null, "Injected feature navigator handles Back"): return
    main.queue_free()
    await settle()
    print("SMOKE PASSED: feature navigation, typed args, component rendering/input/reuse, localization, scene teardown")
    quit(0)
