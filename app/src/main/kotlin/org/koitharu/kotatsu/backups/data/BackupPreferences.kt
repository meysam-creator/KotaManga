package org.koitharu.kotatsu.backups.data

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.floatOrNull
import kotlinx.serialization.json.intOrNull

/** Only portable UI preferences. New keys are local until explicitly reviewed here. */
internal object BackupPreferences {
	private val booleans = setOf(
		"amoled_theme", "nav_labels", "nav_pinned", "main_fab", "quick_filter", "description_collapse",
		"reader_double_pages", "reader_double_foldable", "reader_zoom_buttons", "reader_taps_ltr",
		"reader_navigation_inverted", "reader_fullscreen", "reader_volume_buttons", "reader_optimize",
		"reader_mode_detect", "history_grouping", "updated_grouping", "feed_header", "reverse_chapters",
		"grid_view_chapters", "exit_confirm", "pages_tab", "sources_grid", "pages_numbers", "reader_bar",
		"reader_bar_transparent", "reader_chapter_toast", "reader_screen_on", "cf_inverted", "cf_grayscale",
		"cf_book", "webtoon_zoom", "webtoon_gaps", "webtoon_pull_gesture", "as_fab", "enhanced_colors",
		"reading_time", "all_favourites_visible",
	)
	private val strings = setOf(
		"list_mode_2", "list_mode_history", "list_mode_favorites", "list_mode_suggestions", "theme",
		"color_theme", "reader_orientation", "reader_animation2", "reader_background", "reader_mode",
		"progress_indicators", "zoom_mode", "sources_sort_order", "local_order", "history_order",
		"fav_order", "downloads_format", "details_tab", "nav_main", "app_locale",
	)
	private val sets = setOf("reader_controls", "reader_crop", "manga_list_badges", "search_suggest_types")
	private val integers = setOf("grid_size", "grid_size_pages", "webtoon_zoom_out")
	private val floats = setOf("reader_double_pages_sensitivity_2", "cf_brightness", "cf_contrast", "as_speed")
	private val portable = booleans + strings + sets + integers + floats

	fun export(values: Map<String, *>) = values.filterKeys { it in portable }

	fun decode(values: JsonObject): Map<String, Any> = values.filterKeys { it in portable }.mapValues { (key, value) ->
		val primitive = value as? JsonPrimitive
		val number = primitive?.takeUnless { it.isString }
		when (key) {
			in booleans -> requireNotNull(number?.booleanOrNull)
			in strings -> requireNotNull(primitive?.takeIf { it.isString && it.content.length <= 2048 }).content.also {
				if (key == "theme") require(it in setOf("-1", "0", "1", "2", "3"))
				if (key == "reader_orientation") require(requireNotNull(it.toIntOrNull()) in -1..14)
			}
			in integers -> requireNotNull(number?.intOrNull).also {
				require(if (key == "webtoon_zoom_out") it in 0..50 else it in 1..1000)
			}
			in floats -> requireNotNull(number?.floatOrNull).also {
				require(it.isFinite())
				if (key == "as_speed" || key == "reader_double_pages_sensitivity_2") require(it in 0f..1f)
			}
			else -> {
				require(value is JsonArray)
				value.map {
					require(it is JsonPrimitive && it.isString)
					it.content
				}.toSet()
			}
		}
	}
}
