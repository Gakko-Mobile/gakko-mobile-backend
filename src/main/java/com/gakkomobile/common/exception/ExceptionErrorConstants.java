package com.gakkomobile.common.exception;

public class ExceptionErrorConstants {
    public static String VALIDATION_FAILED = "Validation failed.";
    public static String BAD_CREDENTIALS = "Invalid email or password.";
    public static String USER_NOT_FOUND = "User [%s] not found";
    public static String ACADEMIC_GROUP_NOT_FOUND = "Group not found.";
    public static String INVALID_REFRESH_TOKEN = "Invalid refresh token.";
    public static String REVOKED_REFRESH_TOKEN = "Refresh token has been revoked.";
    public static String FORBIDDEN = "Action forbidden.";
    public static String SOMETHING_WENT_WRONG_WITH_AUTH = "Something went wrong with authentication.";
    public static String SUBJECT_NOT_FOUND = "Subject [%s] not found.";
    public static String ROOM_NOT_FOUND = "Room [%s] not found.";
    public static String GROUP_CLASS_NOT_FOUND = "Group class [%s] not found.";
    public static String LECTURER_NOT_FOUND = "Lecturer [%s] not found.";
    public static String USER_IS_NOT_A_LECTURER = "User [%s] is not a lecturer.";
    public static String ONE_TIME_CLASS_MULTIPLE_SLOTS =
            "A one-time class can have only one slot, but [%d] slots were provided.";
    public static String DUPLICATE_SLOT_DATES = "Slot dates must be unique, but these dates are repeated: %s.";
    public static String SLOT_NOT_FOUND = "Slot [%s] not found.";
    public static String CLASS_SLOT_ALREADY_EXISTS = "Group class [%s] already has a slot on [%s].";
    public static String ONE_TIME_CLASS_ALREADY_HAS_SLOT =
            "Group class [%s] is a one-time class and already has a slot.";
    public static String SCHEDULE_END_DATE_BEFORE_START_DATE =
            "Schedule end date [%s] must not be before start date [%s].";
    public static String SCHEDULE_SLOT_END_TIME_NOT_AFTER_START_TIME =
            "End time [%s] must be after start time [%s].";
    public static String SCHEDULE_DATE_RANGE_TOO_LONG =
            "Schedule date range from [%s] to [%s] must not exceed %d months.";
    public static String BUILDING_NOT_FOUND = "Building [%s] not found.";
    public static String STUDIES_NOT_FOUND = "Studies [%s] not found.";
    public static String SEMESTER_NOT_FOUND = "Semester [%s] not found.";
    public static String SCHEDULE_SEARCH_END_DATE_BEFORE_START_DATE =
            "End date [%s] must not be before start date [%s].";
    public static String UPDATE_DATE_FROM_AND_SLOT_TOGETHER =
            "Fields [dateFrom] and [slot] must not be provided together.";
    public static String NO_SLOTS_FROM_DATE = "Group class [%s] has no slots on or after [%s].";
    public static String CLASS_SLOT_ID_NOT_FOUND = "Group class [%s] has no slot with id [%s].";
    public static String INVALID_SLOT_DATE = "Slot date [%s] is not a valid date.";
    public static String USER_NOT_PARTICIPANT_THREAD = "User [%s] is not a participant of this thread [%s]";
    public static String CHAT_THREAD_NOT_FOUND = "Chat thread [%s] not found";
}
