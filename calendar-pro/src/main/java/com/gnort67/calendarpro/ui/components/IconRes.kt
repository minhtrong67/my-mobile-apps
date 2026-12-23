// TỰ SINH từ thư mục res/drawable — tra icon theo tên bằng bảng tĩnh (không dùng reflection) để R8 có thể loại bỏ icon thừa.
package com.gnort67.calendarpro.ui.components

import com.gnort67.calendarpro.R

internal fun iconRes(name: String, filled: Boolean): Int =
    when (name) {
        "account_balance" -> if (filled) R.drawable.ic_account_balance_fill else R.drawable.ic_account_balance
        "add" -> if (filled) R.drawable.ic_add_fill else R.drawable.ic_add
        "arrow_forward" -> if (filled) R.drawable.ic_arrow_forward_fill else R.drawable.ic_arrow_forward
        "arrow_upward" -> if (filled) R.drawable.ic_arrow_upward_fill else R.drawable.ic_arrow_upward
        "auto_awesome" -> if (filled) R.drawable.ic_auto_awesome_fill else R.drawable.ic_auto_awesome
        "auto_stories" -> if (filled) R.drawable.ic_auto_stories_fill else R.drawable.ic_auto_stories
        "bedtime" -> if (filled) R.drawable.ic_bedtime_fill else R.drawable.ic_bedtime
        "brightness_auto" -> if (filled) R.drawable.ic_brightness_auto_fill else R.drawable.ic_brightness_auto
        "cake" -> if (filled) R.drawable.ic_cake_fill else R.drawable.ic_cake
        "calendar_month" -> if (filled) R.drawable.ic_calendar_month_fill else R.drawable.ic_calendar_month
        "calendar_today" -> if (filled) R.drawable.ic_calendar_today_fill else R.drawable.ic_calendar_today
        "celebration" -> if (filled) R.drawable.ic_celebration_fill else R.drawable.ic_celebration
        "check" -> if (filled) R.drawable.ic_check_fill else R.drawable.ic_check
        "chevron_left" -> if (filled) R.drawable.ic_chevron_left_fill else R.drawable.ic_chevron_left
        "chevron_right" -> if (filled) R.drawable.ic_chevron_right_fill else R.drawable.ic_chevron_right
        "child_care" -> if (filled) R.drawable.ic_child_care_fill else R.drawable.ic_child_care
        "cruelty_free" -> if (filled) R.drawable.ic_cruelty_free_fill else R.drawable.ic_cruelty_free
        "dark_mode" -> if (filled) R.drawable.ic_dark_mode_fill else R.drawable.ic_dark_mode
        "delete" -> if (filled) R.drawable.ic_delete_fill else R.drawable.ic_delete
        "devices" -> if (filled) R.drawable.ic_devices_fill else R.drawable.ic_devices
        "dinner_dining" -> if (filled) R.drawable.ic_dinner_dining_fill else R.drawable.ic_dinner_dining
        "donut_large" -> if (filled) R.drawable.ic_donut_large_fill else R.drawable.ic_donut_large
        "eco" -> if (filled) R.drawable.ic_eco_fill else R.drawable.ic_eco
        "edit" -> if (filled) R.drawable.ic_edit_fill else R.drawable.ic_edit
        "egg" -> if (filled) R.drawable.ic_egg_fill else R.drawable.ic_egg
        "engineering" -> if (filled) R.drawable.ic_engineering_fill else R.drawable.ic_engineering
        "event" -> if (filled) R.drawable.ic_event_fill else R.drawable.ic_event
        "expand_more" -> if (filled) R.drawable.ic_expand_more_fill else R.drawable.ic_expand_more
        "explore" -> if (filled) R.drawable.ic_explore_fill else R.drawable.ic_explore
        "favorite" -> if (filled) R.drawable.ic_favorite_fill else R.drawable.ic_favorite
        "flag" -> if (filled) R.drawable.ic_flag_fill else R.drawable.ic_flag
        "home" -> if (filled) R.drawable.ic_home_fill else R.drawable.ic_home
        "hourglass_top" -> if (filled) R.drawable.ic_hourglass_top_fill else R.drawable.ic_hourglass_top
        "light_mode" -> if (filled) R.drawable.ic_light_mode_fill else R.drawable.ic_light_mode
        "local_fire_department" -> if (filled) R.drawable.ic_local_fire_department_fill else R.drawable.ic_local_fire_department
        "local_florist" -> if (filled) R.drawable.ic_local_florist_fill else R.drawable.ic_local_florist
        "menu" -> if (filled) R.drawable.ic_menu_fill else R.drawable.ic_menu
        "military_tech" -> if (filled) R.drawable.ic_military_tech_fill else R.drawable.ic_military_tech
        "notifications" -> if (filled) R.drawable.ic_notifications_fill else R.drawable.ic_notifications
        "park" -> if (filled) R.drawable.ic_park_fill else R.drawable.ic_park
        "radio_button_unchecked" -> if (filled) R.drawable.ic_radio_button_unchecked_fill else R.drawable.ic_radio_button_unchecked
        "restart_alt" -> if (filled) R.drawable.ic_restart_alt_fill else R.drawable.ic_restart_alt
        "schedule" -> if (filled) R.drawable.ic_schedule_fill else R.drawable.ic_schedule
        "school" -> if (filled) R.drawable.ic_school_fill else R.drawable.ic_school
        "search" -> if (filled) R.drawable.ic_search_fill else R.drawable.ic_search
        "settings" -> if (filled) R.drawable.ic_settings_fill else R.drawable.ic_settings
        "share" -> if (filled) R.drawable.ic_share_fill else R.drawable.ic_share
        "shield" -> if (filled) R.drawable.ic_shield_fill else R.drawable.ic_shield
        "shuffle" -> if (filled) R.drawable.ic_shuffle_fill else R.drawable.ic_shuffle
        "skull" -> if (filled) R.drawable.ic_skull_fill else R.drawable.ic_skull
        "volunteer_activism" -> if (filled) R.drawable.ic_volunteer_activism_fill else R.drawable.ic_volunteer_activism
        "wb_sunny" -> if (filled) R.drawable.ic_wb_sunny_fill else R.drawable.ic_wb_sunny
        "close" -> if (filled) R.drawable.ic_close_fill else R.drawable.ic_close
        else -> if (filled) R.drawable.ic_celebration_fill else R.drawable.ic_celebration
    }
