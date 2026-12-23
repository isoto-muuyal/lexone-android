package com.app.lexone.utils

class Constants {
    companion object {
        val TAG = Constants::class.java.simpleName

//      private const val LIVE_URL = "https://lex-one.online"
      private const val LIVE_URL = "https://api.lex-one.online"
        private const val LIVE_URL_IMAGE = "/api/v1/"
        private const val LIVE_URL_STRIPE = "https://api.lex-one.online"
    private const val API_PORT = "" //Add ':' before the port number
    private const val END_POINT = "/api/v1/"
    private const val SOCKET_PORT = "" //Add ':' before the port number
    const val API_URL = LIVE_URL + API_PORT + END_POINT
    const val API_URL_STRIPE = LIVE_URL_STRIPE + API_PORT + END_POINT
    const val SOCKET_IO_URL: String = "https://ws.lex-one.online"
    const val FILE_UPLOAD_URL = "$LIVE_URL$LIVE_URL_IMAGE"

    // LexOne New Node API (Web API)
    const val WEB_API_URL = "https://api.lex-one.online/web/api/v1/"

    const val PATH_DESPACHO_SIGNUP = "despacho/signup"
    const val PATH_DESPACHO_SIGNIN = "despacho/signin"
    const val PATH_DESPACHO_ROSTER = "despacho/roster"
    const val PATH_DESPACHO_LAWYER_SIGNIN = "despacho/lawyersignin"
    const val PATH_DESPACHO_ADD_LAWYER = "despacho/addlawyer"

    const val PATH_CLIENTS = "tasker/clients"
    const val PATH_CASES = "tasker/cases"
    const val PATH_CALENDAR_REVENUE = "tasker/%s/revenue"
    const val PATH_AVAILABILITY = "tasker/%s/availability"
    const val PATH_CALENDAR_BLOCKS = "tasker/%s/calendar-blocks"
    const val PATH_APPOINTMENTS = "tasker/appointments"
    const val PATH_AVAILABLE_SLOTS = "lawyers/%s/available-slots"
    const val PATH_CREATE_APPOINTMENT = "lawyers/%s/appointments"


        const val DEFAULT_LANGUAGE_CODE = "es"
        const val TAG_LANGUAGE_CODE = "LANGUAGE_CODE"
        const val TAG_LANGUAGE_TYPE = "language_type"
        const val GOOGLE_AD_ENABLED = true
        const val TRANSLATION_ENABLED = false
        const val GIF_ENABLED = false
        const val VOICE_RECORD_ENABLED = false
        const val DARK_THEME_ENABLED = true
        const val CRASHREPORT_EMAIL = "hitasoft@gmail.com"
        const val GIPHY_API_KEY = "or4yESJhLlDX0DHe65nAZxtYps4Ve5EM"
        const val TAG_STATUS = "status"
        const val HOME_BANNER_WIDTH = 1024
        const val HOME_BANNER_HEIGHT = 500
        const val MINIMUM_PASSWORD_LENGTH = 6
        const val MAX_RATING = 5.0
        const val TYPING_DELAY = 300L
        const val SPLASH_TIME_OUT = 1000L

        const val TAG_USER_ID = "user_id"
        const val TAG_USER_TYPE = "user_type"
        const val TAG_MUST_CHANGE_PASSWORD = "must_change_password"
        const val TAG_USER = "user"
        const val TAG_TASKER = "tasker"
        const val TAG_DESPACHO = "despacho"
        const val TAG_TASKER_ID = "tasker_id"
        const val TAG_PROFILE = "profile"
        const val TAG_PROFILE_VERIFIED = "profile_verified"
        const val TAG_PAYMENT_VERIFIED = "payment_verified"
        const val TAG_PLAN = "plan"
        const val TAG_STRIPE_URL = "stripe_url"
        const val TAG_PASSWORDLESS_LOGIN = "passwordless_login"
        const val TAG_WORK_MODE = "work_mode"
        const val TAG_NOTIFICATION: String = "notification"
        const val TAG_CHAT_NOTIFICATION = "chat_notification"
        const val TAG_BOOKING_NOTIFICATION = "booking_notification"
        const val TAG_BOOKING_EMAIL = "booking_email"
        const val TAG_PAYMENT_EMAIL = "payment_email"
        const val TAG_ID = "id"
        const val TAG_NAME = "name"
        const val TAG_USER_NAME = "user_name"
        const val TAG_EMAIL = "email"
        const val TAG_MOBILE = "mobile"
        const val TAG_USER_IMAGE = "user_image"
        const val TAG_IMAGE = "image"
        const val TAG_RATING = "rating"
        const val TAG_LOCATION = "location"
        const val TAG_SOURCE_LOCATION = "source_location"
        const val TAG_SOURCE_LAT = "source_lat"
        const val TAG_SOURCE_LON = "source_lon"
        const val TAG_DEST_LOCATION = "dest_location"
        const val TAG_DEST_LAT = "dest_lat"
        const val TAG_DEST_LON = "dest_lon"

        // ============================================================
        // LexOne placeholder address.
        //
        // In LexOne the client never enters their own address — every
        // request is bound to the lawyer's office. The address fields
        // are hidden in the UI (locationLay / destLocationLay set to
        // visibility="gone"), but the existing TUDO backend still
        // expects source_location / dest_location strings on the
        // postNeed and bookservice endpoints. This constant is sent
        // for both so the request validates without changing the API.
        //
        // Coordinates are an approximation for Col. San Fernando,
        // Chihuahua city. Replace with the real office geo when the
        // production address is finalised.
        // ============================================================
        const val PLACEHOLDER_OFFICE_ADDRESS =
            "C. Priv. de Urquidi 905, San Fernando, 31060 Chihuahua, Chih., Mexico"
        const val PLACEHOLDER_OFFICE_LAT = "28.6164"
        const val PLACEHOLDER_OFFICE_LON = "-106.0820"

        const val TAG_ABOUT = "about"
        const val TAG_STRIPE_PUBLIC_KEY = "stripe_public_key"
        const val TAG_STRIPE_PRIVATE_KEY = "stripe_private_key"
        const val TAG_PASSWORD = "password"
        const val TAG_CURRENT_PASSWORD = "current_password"
        const val TAG_NEW_PASSWORD = "new_password"
        const val TAG_IS_LOGGED_IN = "logged_in"
        const val TAG_ID_TOKEN = "id_token"
        const val TAG_GOOGLE = "google"
        const val TAG_LOGIN_TYPE = "login_type"
        const val TAG_LOGIN_ID = "login_id"
        const val TAG_DEVICE_TOKEN = "device_token"
        const val TAG_DEVICE_MODE = "device_mode"
        const val TAG_DEVICE_PLATFORM = "device_platform"
        const val TAG_ANDROID = "android"
        const val ANDROID = "1"
        const val TAG_HOME = "home"
        const val TAG_ITEM_ID = "item_id"
        const val TAG_ITEM_NAME = "item_name"
        const val TAG_ITEM_TYPE = "item_type"
        const val TAG_ITEM_URL = "item_url"
        const val TAG_ADD = "add"
        const val TAG_MINUS = "minus"
        const val TAG_EDIT = "edit"
        const val TAG_VIEW = "view"
        const val TAG_DELETE = "delete"
        const val TAG_SENT = "sent"
        const val TAG_RECEIVE = "receive"
        const val TAG_NEED = "need"
        const val TAG_FILE_PATH = "file_path"
        const val TAG_FROM = "from"
        const val TAG_WEEK = "week"
        const val TAG_MONTH = "month"
        const val TAG_YEAR = "year"
        const val TAG_TERMS = "terms"
        const val TAG_USER_TERMS = "user_terms"
        const val TAG_TASKER_TERMS = "tasker_terms"
        const val TAG_TYPE = "type"
        const val TAG_BANNER = "banner"
        const val TAG_SERVICES = "services"
        const val TAG_PROFESSIONAL = "professional"
        const val TAG_MARKETPLACE = "marketplace"
        const val TAG_USER_NEEDS = "userneeds"
        const val TAG_TASKS = "tasks"
        const val TAG_CATEGORY = "category"
        const val TAG_SUBCATEGORY = "subcategory"
        const val TAG_PARENT_CATEGORY = "parent_category"
        const val TAG_PARENT_CATEGORY_ID = "parent_category_id"
        const val TAG_PARENT_CATEGORY_NAME = "parent_category_name"
        const val TAG_PARENT_CATEGORY_IMAGE = "parent_category_image"
        const val TAG_PARENT_CATEGORY_TYPE = "parent_category_type"
        const val TAG_PARENT_CATEGORY_STATUS = "parent_category_status"
        const val TAG_FEATURE_CATEGORY = "feature_category"
        const val TAG_CATEGORY_ID = "category_id"
        const val TAG_SUBCATEGORY_ID = "subcategory_id"
        const val TAG_SERVICE_ID = "service_id"
        const val TAG_SERVICE_PRICE = "service_price"
        const val TAG_PRICING_TYPE = "pricing_type"
        const val TAG_CATEGORY_NAME = "category_name"
        const val TAG_SUBCATEGORY_NAME = "subcategory_name"
        const val TAG_SERVICE_NAME = "service_name"
        const val TAG_CATEGORY_IMAGE = "category_image"
        const val TAG_CATEGORY_TYPE = "category_type"
        const val TAG_SUBCATEGORY_IMAGE = "subcategory_image"
        const val TAG_SERVICE_IMAGE = "service_image"
        const val TAG_SERVICE_STATUS = "service_status"
        const val TAG_IS_NEW = "is_new"
        const val TAG_CATEGORY_DATA = "category_data"
        const val TAG_SUBCATEGORY_DATA = "subcategory_data"
        const val TAG_SERVICE_DATA = "service_data"
        const val TAG_RECENT_TASK = "recent_task"
        const val TAG_RECENT = "recent"
        const val TAG_LIMIT = "limit"
        const val TAG_OFFSET = "offset"
        const val TAG_PAGE = "page"
        const val TAG_HELP = "help"
        const val TAG_TITLE = "title"
        const val TAG_DESCRIPTION = "description"
        const val TAG_DATA = "data"
        const val TAG_LOGOUT = "logout"
        const val TAG_DEACTIVATE = "deactivate"
        const val TAG_PENDING = "pending"
        const val TAG_EXPIRED = "expired"
        const val TAG_ONGOING = "ongoing"
        const val TAG_ASSIGNED_TO = "assigned_to"
        const val TAG_DECLINE = "decline"
        const val TAG_DUE_STATUS = "due_status"
        const val TAG_ACTIVE = "active"
        const val TAG_DISABLED = "disabled"
        const val TAG_REVIEW = "review"
        const val TAG_REVIEWS = "reviews"
        const val TAG_REVIEW_ID = "review_id"
        const val TAG_REWARD = "reward"
        const val TAG_TASKER_ACCEPT = "tasker_accept"
        const val TAG_POSITION = "position"
        const val TAG_QUOTE_PRICE = "quote_price"
        const val TAG_SIGNUP = "signup"
        const val TAG_SERVICE = "service"
        const val TAG_DOCUMENT = "document"
        const val TAG_PORTFOLIO = "portfolio"
        const val TAG_UPLOAD = "upload"
        const val TAG_DOWNLOAD = "download"
        const val TAG_REMOVE = "remove"
        const val TAG_MEDIA = "media"
        const val TAG_MEDIA_ID = "media_id"
        const val TAG_MEDIA_NAME = "media_name"
        const val TAG_MEDIA_URL = "media_url"
        const val TAG_AUDIO = "audio"
        const val TAG_SEARCH_KEY = "search_key"
        const val TAG_MY_SERVICE = "my_service"
        const val TAG_TASKER_SERVICE = "tasker_service"
        const val TAG_TASKER_PRICE = "tasker_price"
        const val TAG_SERVICE_QUANTITY = "service_quantity"
        const val TAG_NEED_ID = "need_id"
        const val TAG_PRICE = "price"
        const val TAG_TOTAL = "total"
        const val TAG_DATE = "date"
        const val TAG_SERVICE_TOTAL = "service_total"
        const val TAG_AVAILABILITY = "availability"
        const val TAG_BOOKING_ID = "booking_id"
        const val TAG_BOOKING = "booking"
        const val TAG_BOOKING_TYPE = "booking_type"
        const val TAG_PAYMENT = "payment"
        const val TAG_BOOKING_PAYMENT = "booking_payment"
        const val TAG_PAYMENT_TOKEN = "payment_token"
        const val TAG_PAYMENT_FOR = "payment_for"
        const val TAG_SETTLEMENT = "settlement"
        const val TAG_SORT = "sort"
        const val TAG_HIRE = "hire"
        const val TAG_OTP = "otp"
        const val TAG_UNAVAILABLE_SERVICES = "unavailable_services"
        const val TAG_AMOUNT = "amount"
        const val TAG_STRIPE = "stripe"
        const val TAG_CHAT = "chat"
        const val TAG_CHAT_ID = "chat_id"
        const val TAG_RECEIVER_ID = "receiver_id"
        const val TAG_RECEIVER_NAME = "receiver_name"
        const val TAG_RECEIVER_IMAGE = "receiver_image"
        const val TAG_MESSAGE_ID = "message_id"
        const val TAG_MESSAGE = "message"
        const val TAG_MESSAGE_TYPE = "message_type"
        const val TAG_ATTACHMENT = "attachment"
        const val TAG_DURATION = "duration"
        const val TAG_LAT = "lat"
        const val TAG_LON = "lon"
        const val TAG_LAST_SEEN = "last_seen"
        const val TAG_IS_ACTIVE = "isActive"
        const val TAG_BLOCKED = "blocked"
        const val TAG_BLOCKED_BY = "blocked_by"
        const val TAG_SCOPE = "scope"
        const val TAG_ADMIN = "admin"
        const val TAG_UNIT = "unit"
        const val TAG_HOUR = "hour"
        const val TAG_DASHBOARD = "dashboard"
        const val TAG_TRANSLATE_LANGUAGE_CODE = "translate_language_code"
        const val TAG_TRANSLATE = "translate"
        const val TAG_SOURCE = "source"
        const val TAG_DESTINATION = "destination"
        const val TAG_LOCATION_TYPE = "location_type"
        const val TAG_TRACK = "track"

        const val VIEW_TYPE_LOADING = 0
        const val VIEW_TYPE_ITEM = 1
        const val VIEW_TYPE_TEXT_SENT = 2
        const val VIEW_TYPE_TEXT_RECEIVE = 3
        const val VIEW_TYPE_REQUEST_SENT = 4
        const val VIEW_TYPE_REQUEST_RECEIVE = 5
        const val VIEW_TYPE_REQUEST_ACCEPT = 6
        const val VIEW_TYPE_REQUEST_DECLINE = 7
        const val VIEW_TYPE_IMAGE_SENT = 8
        const val VIEW_TYPE_IMAGE_RECEIVE = 9
        const val VIEW_TYPE_LOCATION_SENT = 10
        const val VIEW_TYPE_LOCATION_RECEIVE = 11
        const val VIEW_TYPE_DATE = 12
        const val VIEW_TYPE_PROFESSIONAL = 13
        const val VIEW_TYPE_MARKETPLACE = 14
        const val VIEW_TYPE_ADMIN_CHAT = 15
        const val VIEW_TYPE_QUOTE_SENT = 15
        const val VIEW_TYPE_QUOTE_RECEIVE = 16
        const val VIEW_TYPE_GIF_SENT = 17
        const val VIEW_TYPE_GIF_RECEIVE = 18
        const val VIEW_TYPE_AUDIO_SENT = 19
        const val VIEW_TYPE_AUDIO_RECEIVE = 20

        const val REQUEST_UPDATE = 20
        const val SERVICE_EDIT_REQ_CODE = 200
        const val POST_NEED_REQ_CODE = 201
        const val PAY_REWARD_REQ_CODE = 202
        const val REVIEW_REQ_CODE = 203
        const val LOCATION_REQ_CODE = 204
        const val BOOKING_REQ_CODE = 205
        const val PAYMENT_REQ_CODE = 206
        const val TAG_DELETE_ACCOUNT="deleteaccount"
        const val TAG_PIN = "pin"

    }
}
