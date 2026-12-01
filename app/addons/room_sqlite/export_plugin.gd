@tool
extends EditorPlugin

var export_plugin: EditorExportPlugin


func _enter_tree() -> void:
	export_plugin = SQLiteExportPlugin.new()
	add_export_plugin(export_plugin)


func _exit_tree() -> void:
	remove_export_plugin(export_plugin)
	export_plugin = null


class SQLiteExportPlugin extends EditorExportPlugin:
	func _get_name() -> String:
		return "RoomSQLite"

	func _supports_platform(platform: EditorExportPlatform) -> bool:
		return platform is EditorExportPlatformAndroid

	func _get_android_dependencies(_platform: EditorExportPlatform, _debug: bool) -> PackedStringArray:
		var dependency_file := "res://addons/room_sqlite/android_dependency.txt"
		if not FileAccess.file_exists(dependency_file):
			push_error("Run the stageRoomBridge Gradle task before Android export.")
			return PackedStringArray()
		return PackedStringArray([FileAccess.get_file_as_string(dependency_file).strip_edges()])

	func _get_android_libraries(_platform: EditorExportPlatform, _debug: bool) -> PackedStringArray:
		return PackedStringArray(["res://addons/room_sqlite/room-bridge-debug.aar"])
