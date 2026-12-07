package hu.toliver.matutine.edition

internal object EditionCopy {
    const val WELCOME_HEADING = EditionTranscript.WELCOME
    const val WELCOME_OPENING = EditionTranscript.WELCOME_OPENING
    const val WELCOME_EXAMPLES = EditionTranscript.WELCOME_EXAMPLES
    const val WELCOME_WHAT_TO_DO = EditionTranscript.WELCOME_WHAT_TO_DO
    const val WELCOME_ADD_FEED_STEP = EditionTranscript.WELCOME_ADD_FEED_STEP
    const val WELCOME_GENERATE_STEP = EditionTranscript.WELCOME_GENERATE_STEP
    const val WELCOME_ERROR_STEP = EditionTranscript.WELCOME_ERROR_STEP
    const val WELCOME_WORTH_KNOWING = EditionTranscript.WELCOME_WORTH_KNOWING
    const val WELCOME_WORTH_KNOWING_BODY = EditionTranscript.WELCOME_WORTH_KNOWING_BODY
    const val WELCOME_ADD_FEED = "Add a feed"
    const val NO_STORIES = "No stories yet."
    const val NO_EVENTS = "No events today."
    const val CALENDAR_PERMISSION_OFF = "Calendar permission is off."
    const val NO_TASKS = "No tasks yet."
    const val SETTING_TODAYS_EDITION = "Setting today's edition."
    const val WHAT_DO_YOU_WANT_TO_READ_ABOUT = "What do you want to read about?"
    const val WHAT_SHOULD_THE_PAGE_NOTICE = "What should the page notice about your day?"
}

internal fun showsWelcomeBlock(isSample: Boolean): Boolean = isSample

internal fun showsNoTopicLine(isSample: Boolean, topics: List<String>): Boolean =
    !isSample && topics.none { it.isNotBlank() }

internal fun showsCalendarPermissionOff(isSample: Boolean, permissionOff: Boolean): Boolean =
    !isSample && permissionOff

internal fun sameDayExtraLabel(edition: Edition): String =
    edition.stories.firstOrNull()?.headline?.takeIf { it.isNotBlank() } ?: "Extra"
