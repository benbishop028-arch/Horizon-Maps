package com.headunit.launcher

import android.content.Context
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import org.json.JSONObject

/** Stable SharedPreferences names. Keep these values unchanged to preserve existing user settings. */
internal object PreferenceKeys {
    const val API_KEY = "apikey"
    const val MAP_STYLE = "mapstyle"
    const val MAP_DETAIL = "mapdetail"
    const val MAP_LITE = "maplite"
    const val GOOGLE_API_KEY = "gkey"
    const val LOCATOR = "locator"
    const val LOCATOR_IMAGE = "locimg"
    const val LOCATOR_IMAGE_TURNS = "locimgturn"
    const val LOCATOR_IMAGE_CIRCLE = "locimgcircle"
    const val LOCATOR_IMAGE_CLEAR = "locimgclear"
    const val MODEL_SHAPE = "modelshape"
    const val MODEL_GLOW = "modelglow"
    /** Your own 3D model: "<stamp>|<bytes>|<longest side>|<file name>" (the file itself is in the app's storage). */
    const val OWN_MODEL = "ownmodel"
    /** How far your own 3D model is turned, in degrees, so it points the way you drive. */
    const val MODEL_TURN = "modelturn"
    const val CAR_COLOUR = "carcolour"
    const val ARROW_COLOUR = "arrowcolour"
    const val TRAFFIC = "traffic"
    const val SATELLITE = "satellite"
    const val BUILDINGS_3D = "buildings3d"
    /** How see-through the 3D buildings are, 0 (solid) to 85 (%) (Settings > Light & 3D). */
    const val BUILDING_SEE = "buildingsee"
    /** Sloped roofs on ordinary houses (Settings > Light & 3D). */
    const val ROOFS = "slopedroofs"
    const val SIGNALS = "signals"
    const val HAZARD_ICONS = "hazardicons"
    const val LAMPS = "lamps"
    const val TREES = "trees"
    const val SEASONAL = "seasonal"
    const val SOFT_BUILDINGS = "softbuildings"
    const val PATHS = "paths"
    const val RAIN_RADAR = "radar"
    const val RAIN_EFFECTS = "rainfx"
    /** Settings > Weather: which kinds of weather are shown on the map (with live weather on). */
    const val WX_RAIN = "wxrain"
    const val WX_SNOW = "wxsnow"
    const val WX_FOG = "wxfog"
    const val MAP_FPS = "mapfps"
    const val UI_SCALE = "uiscale"
    const val UI_AUTO_SCALE = "uiauto"
    /** One-time migration marker for the 85%-based UI scale baseline. */
    const val UI_SCALE_BASELINE_V2 = "uiscalebaselinev2"
    const val SOUND_MODE = "soundmode"
    /** Spoken turns on a walk or ride (on by default). */
    const val WALK_VOICE = "walkvoice"
    const val FUEL_TYPE = "fueltype"
    const val PACK_REGION = "packregion"
    const val ETA_NUMBER = "etanum"
    const val ETA_NAME = "etaname"
    const val LANE_STYLE = "lanestyle"
    const val LANE_STRIP = "lanestrip"
    const val THEN_MODE = "thenmode"
    const val THEN_STYLE = "thenstyle"
    const val MAIN_CARD_SIZE = "maincardsize"
    const val MAIN_TEXT_SIZE = "maintextsize"
    const val MAIN_BUTTON_SIZE = "mainbuttonsize"
    const val MAIN_ARROW_SIZE = "mainarrowsize"
    const val CAR_CARD_SIZE = "carcardsize"
    /** The trip card's own size on Android Auto (%); follows [CAR_CARD_SIZE] until it is set (lucslav #662). */
    const val CAR_TRIP_SIZE = "cartripsize"
    /** The turn card's arrow, height and width (%), on the phone / head unit and on Android Auto (ZarulOfficial #317). */
    const val TURN_ARROW = "turnarrow"
    const val TURN_HEIGHT = "turnheight"
    /** The full turn card (distance and exit on top, road under it) however far off the turn is, not one slim line beyond about 2 km (desko1973 #574). */
    const val TURN_FULL_FAR = "turnfullfar"
    const val TURN_WIDTH = "turnwidth"
    /** The same on Android Auto, where it's on unless turned off (fahadfadi #743). */
    const val CAR_TURN_FULL_FAR = "carturnfullfar"
    const val CAR_TURN_ARROW = "carturnarrow"
    const val CAR_TURN_HEIGHT = "carturnheight"
    const val CAR_TURN_WIDTH = "carturnwidth"
    /** The Overall size (percent) the car's turn card was sized at with its own sliders, which it then keeps; 0 = follows Overall size. */
    const val CAR_TURN_AT_SCALE = "carturnatscale"
    const val CAR_TEXT_SIZE = "cartextsize"
    const val CAR_SPEED_SIZE = "carspeedsize"
    /** The speed limit sign on the car screen, as a percentage of its usual size (pc4096: it looked too small beside the speedometer). */
    const val CAR_LIMIT_SIZE = "carlimitsize"
    const val CAR_BUTTON_SIZE = "carbuttonsize"
    const val CAR_ARROW_SIZE = "cararrowsize"
    const val MAP_THEME = "maptheme"
    const val MAP_COLOURS = "mapcolours"
    /** The map's lettering: "" = Mapbox's own (DIN Pro), or one of Mapbox's fonts (karthikeyansr: easier to read). */
    const val MAP_FONT = "mapfont"
    /** The Google Play testers invitation (GitHub edition): "never", or when to show it next (milliseconds); "" = not shown yet. */
    const val PLAY_INVITE = "playinvite"
    /** Your own places in the row next to Home and Work (the starred ones). */
    const val ROW_PLACES = "rowplaces"
    const val MAP_RESOLUTION = "mapres"
    /** Met Office Weather DataHub key (Site-Specific): current weather from the Met Office instead of Open-Meteo. */
    const val METOFFICE_KEY = "metofficekey"
    const val MAP_LOGO = "mblogo"
    /** The arrow's size as it used to be kept (its usual size was 180, then the owner's choice of 250 became the new 100%): only read to
     *  carry an older choice over to [ARROW_SIZE], see [arrowPercent]. */
    const val ARROW_PERCENT = "arrowpct"
    /** Settings › Your arrow › Arrow size, in percent of its usual size. */
    const val ARROW_SIZE = "arrowsize2"
    /** Your own 3D model's size, in percent, kept apart from the arrow's and the car's (#878). Blank: the same as theirs. */
    const val OWN_MODEL_SIZE = "ownmodelsize"
    const val SPEED_SIZE = "speedsize"
    const val THEME = "theme"
    const val NIGHT_FROM = "nightfrom"
    const val DAY_FROM = "dayfrom"
    const val SETUP_DONE = "setupdone"
    const val OFF_MAP = "offmap"
    const val OFFLINE_MODE = "offlinemode"
    const val SHORTCUTS = "shortcuts"
    const val LIVE_ALTERNATIVES = "livealts"
    const val ALT_ROUTE_COLOUR = "altroutecolour"
    const val ROUTE_COLOUR = "routecolour"
    const val ROUTE_NIGHT = "routenight"
    const val FASTER_ROUTE = "fasterroute"
    const val CAMERA_WARNINGS = "cameras"
    /** How speed cameras are warned about (#436): "both" (chime and voice), "voice", "chime" or "silent" (the screen only). */
    const val CAM_HOW = "camhow"
    /** The camera banner on screen as you come up to one (#436). */
    const val CAM_POPUP = "campopup"
    /** Keep the camera pop-up banner on screen until you pass the camera, instead of hiding it after a few seconds. */
    const val CAM_POPUP_STAY = "campopupstay"
    /** How far before a camera you are warned: "normal" (500 m) or "far" (1 km), see [CamWarn]. */
    const val CAM_WARN = "camwarn"
    /** Upright screen: the trip sheet is slim; these keep a part of it showing all the time (all off to start with). */
    const val SHEET_BAR_FULL = "sheetbarfull"
    const val SHEET_NEXT_STOP = "sheetnextstop"
    const val SHEET_CHIPS = "sheetchips"
    const val SHEET_FUEL = "sheetfuel"
    /** Upright screen, home sheet: every notice shows when it's folded (off: the two most important, and how many more). */
    const val SHEET_ALL_NOTICES = "sheetallnotices"
    /** Upright screen, not on a route: the search bar at the bottom, within reach, instead of at the top (off to start with). */
    const val SEARCH_BOTTOM = "searchbottom"
    /** The car screen as last reported ("1801x809@240") and whether its dpi looks wrong for its size ("small", "large" or ""), written by the
     *  car's session and read by the phone, which asks once whether the text there is the right size. */
    const val CAR_SCREEN_KEY = "carscreenkey"
    const val CAR_DPI_DOUBT = "cardpidoubt"
    /** The car screen (its key) the question was last answered for. */
    const val CAR_DPI_ANSWERED = "cardpianswered"
    /** The map buttons at the bottom right, above or beside the speed, where a thumb reaches, instead of at the side or top (off to start with). */
    const val RAIL_REACH = "railreach"
    /** Say a new speed limit when it goes up too (off: only when it goes down). */
    const val LIMIT_UP_TOO = "limituptoo"
    /** Pop-ups for every warning (schools, bumps, weather…); off (the default) only cameras, sharp bends and traffic jams pop up. */
    const val ALL_POPUPS = "allpopups"
    /** The services list along the route: motorway services only, without rest and picnic areas (#437). */
    const val SERVICES_MW_ONLY = "svcmwonly"
    const val VOICE = "voice"
    const val TRIPS = "trips"
    const val PLACES_CUSTOM = "places_custom"
    const val PLACES_FAVOURITES = "places_fav"
    /** Settings > On the map: your favourites as stars on the map (#249). */
    const val FAVS_ON_MAP = "favsonmap"
    /** Size of the saved places on the map (Home, Work, favourites, starred places), in percent. */
    const val SAVED_ICON_SIZE = "savediconsize"
    const val PLACES_ROUTES = "places_routes"
    const val CAR_TRIP_BTNS = "car_trip_btns"
    /** Set once the Add stop button has been added to a trip card whose buttons were already picked by hand. */
    const val CAR_TRIP_STOP_ADDED = "car_trip_stop_added"
    const val CAR_TRIP_BTN_SIZE = "car_trip_btn_size"
    /** Android Auto split screen: the trip card as a "bar" along the bottom or a "column" on the left (GitHub). */
    const val CAR_SPLIT_TRIP = "car_split_trip"
    const val PLACES_RECENT = "places_recent"
    const val PLACES_SEEN = "places_seen"
    const val PLACE_PARKED = "place_parked"
    const val DRIVE = "drive"
    const val DISTANCE_UNIT = "distunit"
    const val TEMPERATURE_UNIT = "tempunit"
    const val TRAFFIC_WARNING = "warntol"
    /** The limit sign flashes when you're over by more than these (desko1973 #323): on, the margins in towns (limits up to
     *  60 km/h or 40 mph) and outside, and whether they're km/h / mph or % of the limit. */
    const val FLASH_OVER = "flashover"
    /** The speed limit's beeps and voice (over the limit, and when it changes) on or off on their own, the other alerts kept (testers). */
    const val LIMIT_SOUNDS = "limitsounds"
    /** Says "Slow down" after the beep for going over the limit (Dotancom #345). */
    const val SAY_SLOW_DOWN = "sayslowdown"
    /** How much further over than the beep it's said, in your units: 0 with the beep (read-my-comments on Reddit). */
    const val SLOW_DOWN_MORE = "slowdownmore"
    /** The speed alert's own loudness, as a percentage; not set, it's [CHIME_VOL]'s. */
    const val SPEED_ALERT_VOL = "speedalertvol"
    /** Says "Slow down" when the driver's chosen top speed is reached (#345). */
    const val SAY_TOP_SPEED = "saytopspeed"
    /** The sound of the over-the-limit and top-speed alerts: "double" (the usual beep), "siren" or "buzz" (ILDEMONICO, #335). */
    const val SPEED_ALERT_SOUND = "speedalertsound"
    /** Keeps the speed alert going with the app in the background, with or without a route (ILDEMONICO, #335). */
    const val BG_SPEED_ALERT = "bgspeedalert"
    /** A top speed of your own (km/h, or mph in miles): a beep and "Slow down" when you reach it, whatever the limit. "0" is off (Dotancom #345). */
    const val ALERT_TOP_SPEED = "topspeed"
    /** The pop-up banner when the limit changes (karthikeyansr #328): off leaves the sign itself (it pulses) and the one on the route. */
    const val LIMIT_POPUP = "limitpopup"
    const val FLASH_TOWN = "flashtown"
    const val FLASH_OUT = "flashout"
    const val FLASH_PCT = "flashpct"
    const val RIBBON = "ribbon"
    const val LANE_VIEW = "laneview"
    const val JUNCTION_VIEW = "junctionview"
    /** How close the lane view and junction close-up come in: "-1" further, "0" usual, "1" closer, "2" closest (#415). */
    const val JUNCTION_ZOOM = "junctionzoom"
    /** How closely the map follows you on a route: -1 further, 0 usual, 1 closer, 2 closest. */
    const val ROUTE_ZOOM = "routezoom"
    /** Keeps the map close behind you, lane markings showing, the whole way on a route, not just near junctions (karthikeyansr-lgtm #573). Off by default. */
    const val CLOSE_VIEW = "closeview"
    const val PERFORMANCE_METER = "perfmeter"
    const val UPDATE_LAST_CHECK = "updlast"
    const val WHATS_NEW_SEEN_VERSION = "whatsnew_seen_version"
    /** Every change the What's new card has already shown on this unit (one tidied line each), so it never shows one twice. */
    const val WHATS_NEW_SHOWN = "whatsnew_shown"
    const val AUTO_START_ROUTE = "autostartroute"
    const val AUTO_START_SECONDS = "autostartseconds"
    /** A place asked for by voice starts by itself after the countdown too, instead of waiting for a tap (JoCarBin #923). */
    const val VOICE_AUTO_START = "voiceautostart"
    /** Your speed and the limit sign straight on the map, with no card behind them (bug67 #938). */
    const val SPEED_PLAIN = "speedplain"
    // Additional legacy keys centralised without changing their persisted names.
    const val AMBMAP = "ambmap"
    const val AMBREACT = "ambreact"
    const val ARRIVALFX = "arrivalfx"
    const val AVGZONES = "avgzones"
    const val AVOID_FERRY = "avoid_ferry"
    /** Keep off car trains (the Channel Tunnel shuttle, the Swiss and Austrian Alpine ones): Resul9704, #176 */
    const val AVOID_TRAIN = "avoid_train"
    /** A clock with the speedometer, for head units whose status bar is covered (bijindas) */
    const val CLOCK_MAP = "clockmap"
    /** Your height above sea level, above the speedometer (Inaccurate21, #867) */
    const val ALTITUDE_MAP = "altitudemap"
    /** The same on Android Auto (#907) */
    const val CAR_ALTITUDE = "caraltitude"
    /** Automatic backup (bijindas): the folder it goes to ("" = off), one file or a week of them, and when it last ran */
    const val AUTO_BACKUP_DIR = "autobackupdir"
    const val AUTO_BACKUP_KEEP = "autobackupkeep"
    const val AUTO_BACKUP_AT = "autobackupat"
    const val AVOID_MOTORWAY = "avoid_motorway"
    /** Avoid motorways only on short trips (with [AVOID_MOTORWAY] off), and how short, in metres in a straight line (#413). */
    const val AVOID_MOTORWAY_SHORT = "avoid_motorway_short"
    const val AVOID_MOTORWAY_UNDER = "avoid_motorway_under"
    const val AVOID_TOLL = "avoid_toll"
    const val AVOID_UNPAVED = "avoid_unpaved"
    /** Soft preference for higher-class roads in offline Valhalla car routes only. */
    const val PREFER_MAIN_ROADS = "prefer_main_roads"
    const val AVOIDZONES = "avoidzones"
    const val BREAKREMIND = "breakremind"
    const val BRIGHT = "bright"
    const val BUMPS = "bumps"
    const val CAMBANOBEY = "cambanobey"
    /** Your own cameras and speed-check zones ([MyCams]): the list, and whether they're shown and warned about. */
    const val MY_CAM_LIST = "mycamlist"
    const val MY_CAMS = "mycams"
    /** Countries whose "camera alerts are off here" message has already been shown (comma-separated codes): it's said once, ever. */
    const val CAMBAN_SEEN = "cambanseen"
    const val CARSCALE = "carscale"
    const val CARTHEME = "cartheme"
    const val CINEMATIC = "cinematic"
    const val CLEARVIEW = "clearview"
    const val COUNTRY = "country"
    const val COUNTRYDETECTED = "countrydetected"
    const val CRUISE = "cruise"
    /** "Heading E" after the road name in that pill (liamstears: a switch of its own). */
    const val CRUISE_HEADING = "cruise_heading"
    /** Where the road name goes while driving: "arrow" (under your arrow), "bottom" (a steady pill at the bottom) or "off" (#582). */
    const val ROAD_NAME_AT = "roadnameat"
    /** The town or district on a second line under the road name ([Towns], #513). Off unless switched on. */
    const val ROAD_AREA = "roadarea"
    const val WELCOME = "welcome"
    const val ALL_SETTINGS = "allsettings"
    /** Petrol stations, chargers and car parks as their own icons on the map, which stay on while driving (#577). */
    const val POI_FUEL = "poifuel"
    const val POI_EV = "poiev"
    const val POI_PARK = "poipark"
    /** Names and icons of shops, cafés and other places, apart from stations, hospitals and parks (#920). */
    const val POI_SHOPS = "poishops"
    /** Lights in the windows of 3D buildings after dark (#920). */
    const val LIT_WINDOWS = "litwindows"
    /** Driving a GPX track and off it: "route" (a new route, as on any trip) or "back" (the way back to the track, no new route, #885). */
    const val GPX_LEFT = "gpxleft"
    /** How big the place icons are on the map: "small" (as they were before #806), "normal" or "large". */
    const val POI_SIZE = "poisize"
    /** The same on Android Auto, where they look smaller: also "largest" (#889). Not set: as on the phone. */
    const val CAR_POI_SIZE = "car_poisize"
    /** A portrait screen with no route: just the search bar at the top, and your places, music and notices in a sheet along the bottom. */
    const val PORTRAIT_SHEET = "portraitsheet"
    const val DATASNOOZE = "datasnooze"
    const val DEMO = "demo"
    const val DIMNIGHT = "dimnight"
    /** Dim the screen while the route goes through a tunnel, day or night (desko1973 #471). */
    const val DIMTUNNEL = "dimtunnel"
    const val DRIVELOCK = "drivelock"
    /** The media bar on the driving screen (Reddit, mrEnmi). */
    const val MEDIA_BAR = "media_bar"
    /** The Clean view button on the map: 0 full view, 2 map only. Value 1 is the retired Minimal view (#358). */
    const val CLEAN_VIEW = "cleanview"
    /** Map buttons switched off in Settings > Map buttons, comma separated (compass, report, sound, routes, clean, overview). Overview starts off. */
    const val RAIL_HIDDEN = "rail_hidden"
    const val EVMPK = "evmpk"
    const val EVPPK = "evppk"
    const val FACADES = "facades"
    const val FFID = "ffid"
    const val FFSECRET = "ffsecret"
    const val FLYOVER = "flyover"
    const val FORCESETUP = "forcesetup"
    const val FUELMPG = "fuelmpg"
    const val FUELPPL = "fuelppl"
    /** The fuel (or charging) the trip has really cost so far, on the trip card, and its total when you arrive (ZarulOfficial #316). */
    const val LIVE_FUEL = "livefuel"
    const val FURNITURE3D = "furniture3d"
    const val GLASS = "glass"
    /** Settings › Screen › App theme: "dock" (shown as Horizon, the default) or "classic" (flat cards). An earlier "horizon" counts as "dock". */
    const val APP_STYLE = "appstyle"
    const val HABITS = "habits"
    const val HAZARDRADAR = "hazardradar"
    const val INCIDENTS = "incidents"
    const val HOLDUP_WARN = "holdupwarn"
    const val KEEPON = "keepon"
    /** Phone: keep the screen on with no route too, for watching the traffic on the map (#369). */
    const val KEEPON_NOROUTE = "keepon_noroute"
    const val LAMPGAP = "lampgap"
    const val LANDMARKS3D = "landmarks3d"
    const val LANEMAP = "lanemap"
    /** How lanes show on the map: "lit" (the lane to use lit up; on motorways where the real lanes are known, the route line moves
     *  into it), "closeup" (a drawn picture of the junction's lanes in a corner of the map) or "sign" (a sign over the road). */
    const val LANE_MAP_STYLE = "lanemapstyle"
    const val LASTLAT = "lastlat"
    const val LASTLON = "lastlon"
    const val LIMITCHANGE = "limitchange"
    /** How a limit change is told: "both" chime then voice, "voice", "chime" (LIMITCHANGE off: not at all). */
    const val LIMITCHANGE_HOW = "limitchange_how"
    const val LIMITEST = "limitest"
    /** Show speed limits at all (Settings › Screen & sizes › Speed display); off hides the sign, the over-the-limit warnings and the signs on the map. */
    const val SHOW_LIMITS = "showlimits"
    const val LIVECARD = "livecard"
    const val MAPSPEED = "mapspeed"
    const val NIGHTSKY = "nightsky"
    const val PACKINSTALLED = "packinstalled"
    const val PACKNAG = "packnag"
    const val PARKPROMPT = "parkprompt"
    const val PLACE_HOME = "place_home"
    const val PLANNED = "planned"
    /** The scheduled trips (their numbers) whose notification has been shown, so none is shown twice. */
    const val PLANNED_TOLD = "planned_told"
    const val POLICEALERTS = "policealerts"
    /** Warnings for the traffic service's "Police directing traffic" incidents (on by default; Settings > Alerts > Hazards). */
    const val POLICE_WARN = "policewarn"
    const val POLICEREP = "policerep"
    const val PREDICT = "predict"
    const val CALENDAR_NEXT = "calnext"
    const val FIND_CONTACTS = "findcontacts"
    const val QUICKLIST = "quicklist"
    /** Turn card colour: green (usual), black, grey, navy, purple. */
    const val TURN_CARD_COLOUR = "turncardcolour"
    /** Android Auto: search bar height, 70 to 100 per cent. */
    const val CAR_BAR_HEIGHT = "carbarheight"
    /** Search as you type (on), or only when you press the keyboard's search key (off). */
    const val SEARCH_AS_TYPE = "searchastype"
    /** The largest Overall size (%) the car screen last seen fits without a cramped layout (written by the car, shown in the setting). */
    const val CARSCALE_MAX = "carscale_max"
    /** Overall size (Android Auto) has been turned into the setting that looks the same with the automatic size (#681). */
    const val CARSCALE_AA = "carscale_aa"
    /** Android Auto: the search bar, Home / Work and shortcuts drawn on the map (off for rotary-knob cars that can't tap them, #222). */
    const val CAR_MAPUI = "car_mapui"
    /** Settings > Android Auto > Round screen: "auto", "on" or "off". */
    const val CAR_ROUND = "car_round"
    /** When one of your saved routes fits the trip (#321): "offer" (listed first, and picked), "start" (start on it straight away) or "off". */
    const val MY_ROUTES = "myroutes"
    /** On a phone, on a route: leaving the app keeps the map going in a small picture-in-picture window (Srikanth1022v #301). */
    const val PIP = "pip"
    /** The traffic colours on the route line and the route bar blend into each other instead of changing in steps (#334). */
    const val BLEND_TRAFFIC = "blendtraffic"
    /** Android Auto's cool running (TheDMAl #327): "off", "auto" (when the phone says it's getting hot) or "always". */
    const val CAR_COOL = "car_cool"
    /** Seconds without a touch before the search bar and places fold away on Android Auto ("0" = never; ZarulOfficial #315). */
    const val CAR_MAPUI_HIDE = "car_mapui_hide"
    /** Android Auto: with no route, the search folds to its round button while you drive (mronion212, #843). */
    const val CAR_SEARCH_FOLD = "car_search_fold"
    /** Android Auto: the sound button (Sound on / Alerts only / Muted) on the map when not navigating. */
    const val CAR_SOUND_BTN = "car_soundbtn"
    /** Android Auto: Report stays up while the other buttons fade (on by default, GitHub #768). */
    const val CAR_REPORT_KEEP = "car_reportkeep"
    /** Android Auto: close the app on the phone too (ending its trip) when the car disconnects. Off by default (SonicBjork, #705). */
    const val CAR_CLOSE_ON_UNPLUG = "car_closeunplug"
    /** When the car disconnected with that on and the app not closed yet (ms), 0 otherwise. */
    const val CAR_UNPLUGGED_AT = "car_unpluggedat"
    /** The map in 3D (true) or flat 2D: remembered between drives, and shared by the phone / head unit and Android Auto. */
    const val VIEW_3D = "view3d"
    /** The donate card has been shown (it's shown once, a day or more after install). */
    const val DONATE_SHOWN = "donateshown"
    /** Your own normal zoom when not on a route, in zoom levels from the standard one (-2 to +2; 0 = standard). */
    const val DEFAULT_ZOOM = "defzoom"
    /** Off: the zoom stays put instead of following your speed and the junctions (GitHub #154). */
    const val AUTO_ZOOM = "autozoom"
    /** On: on a route, re-centre keeps the zoom you chose (pinch, + or -) instead of going back to automatic (GitHub #623). Off by default. */
    const val KEEP_ZOOM = "keepzoom"
    /** With no route, a round search button in the corner instead of the search bar and its buttons (GitHub #154). */
    const val SEARCH_BUTTON = "search_button"
    /** Clock times: "auto" (the device's own 12 / 24-hour setting), "12" or "24". */
    const val CLOCK = "clock"
    /** The + / - zoom last used when not on a route, kept for next time: on the phone / head unit, and on Android Auto. */
    const val FREE_ZOOM = "freezoom"
    const val FREE_ZOOM_CAR = "freezoomcar"
    /** North up (instead of the way you're heading) chosen last time: on the phone / head unit, and on Android Auto. */
    const val NORTH_UP = "northup"
    /** Number-plate (ALPR) cameras such as Flock's shown on the map (Settings > Map). */
    const val ALPR_CAMS = "alprcams"
    /** The map on the driver's display (Android Auto's instrument cluster), on cars that offer it. */
    const val CLUSTER_MAP = "clustermap"
    /** Your arrow's own size on the driver's display, in percent (it used to follow the car screen's Arrow size). */
    const val CLUSTER_ARROW = "clusterarrow"
    /** Card positions: the turn card's side ("auto" follows the steering wheel side, "left", "right"). */
    const val CARDS_SIDE = "cardsside"
    /** Card positions: the trip card ("auto" under the turn card, "left", "centre", "right"). */
    const val TRIP_POS = "trippos"
    /** Card positions: the speedometer's side ("auto" away from the cards, "left", "right"). */
    const val SPEED_SIDE = "speedside"
    /** Card positions on the Android Auto screen: the trip card and the speedometer. */
    const val CAR_TRIP_POS = "cartrippos"
    /** Which top corner the turn card is in on Android Auto: "auto" (by the driving side), "left" or "right". */
    const val CAR_CARDS_SIDE = "carcardsside"
    /** The trip saved on the phone for Android Auto (see [SavedTrip]). */
    const val SAVED_TRIP = "savedtrip"
    /** The last route you set off on, stops included, to start again in one tap (Inaccurate21, #867). */
    const val LAST_ROUTE = "lastroute"
    const val CAR_SPEED_SIDE = "carspeedside"
    /** Mapbox's HD roads: "auto" (on in the UK only), "on" or "off". */
    const val HD_ROADS = "hdroads"
    /** Whether the technical HD lane matching toast is shown during Demo mode (off by default). */
    const val HD_LANE_DIAGNOSTICS = "hdlanediag"
    /** Sharp bends: the yellow chevron stretch on the route and the warning before each. */
    const val BEND_WARN = "bendwarn"
    /** The headlight beam ahead of the arrow at night. */
    const val BEAM = "beam"
    /** On arrival: the building lit, its entrance marked and the walk from the car park. */
    const val ARRIVAL_PLACE = "arrivalplace"
    /** Chimes (speeding, limit change, cameras) as a percentage of full strength, on the voice's channel. */
    const val CHIME_VOL = "chimevol"
    /** On a wide screen, the arrow stays to the side when the cards fold away (instead of moving back to the middle). */
    const val ARROW_SIDE = "arrowside"
    /** Buttons on a remote or keyboard and what each does ([RemoteKeys], JoCarBin #828). */
    const val REMOTE_KEYS = "remotekeys"
    /** Saved vehicles as a list, and which is in use ([Garage], mronion212 #876). */
    const val VEHICLES = "vehicles"
    const val VEHICLE_IN_USE = "vehicleinuse"
    /** Preferred fuel brands (names with commas), and whether they come first ("first") or alone ("only") (mronion212 #880). */
    const val FUEL_BRANDS = "fuelbrands"
    const val FUEL_BRANDS_MODE = "fuelbrandsmode"
    /** Android Auto: your arrow in the middle of the screen unless a card would cover it (leedank93 #896). */
    const val CAR_ARROW_MIDDLE = "cararrowmiddle"
    /** Android Auto: the phone's temperature beside its battery level (desko1973 #891). */
    const val CAR_PHONE_TEMP = "carphonetemp"
    /** The head unit's headlight setting (car_mode) reads the other way round on this unit. */
    const val LAMPS_INVERT = "lampsinvert"
    /** How close the map on the driver's display is: -2 (furthest out) to 1 (closest), 0 normal. */
    const val CLUSTER_ZOOM = "clusterzoom"
    /** Android Auto: use the car's own GPS (position and direction) when it gives one; off uses only the phone's (on by default). */
    const val CAR_GPS = "cargps"
    /** Android Auto: use the car's own speed, battery level and position (on by default); off ignores them even when allowed. */
    const val CAR_DATA = "cardata"
    /** Android Auto: learn the electric car's battery use from its battery level (on by default, needs car data). */
    const val EV_LEARN = "evlearn"
    /** The writing on the driver's display (the turn, time left, distance and arrival): -1 smaller, 0 normal (bigger than it was), 1 larger, 2 largest. */
    const val CLUSTER_TEXT = "clustertext"
    /** Where the turn card sits on the driver's display: 0 (top, as it always was) to 100 (bottom) percent of the part the car shows. */
    const val CLUSTER_CARD_POS = "clustercardpos"
    /** The driver's display shows the main car screen's map and colours, kept flat (on by default); off: Mapbox's plain driving map. */
    /** The speed camera badge's size on the map, in percent (50 to 350, 100 as it always was). */
    const val CAM_SIZE = "camsize"
    /** Roadworks, closures and hazard signs on the map (50 to 300%; Strong_Force1302, Reddit). */
    const val HAZ_SIZE = "hazsize"
    /** The speed limit signs drawn on the route (50 to 250%, of a size half as big again as they used to be). */
    const val ROUTE_LIMIT_SIZE = "routelimsize"
    const val LIGHT_SIZE = "lightsize"
    /** Update downloaded data by itself (offline maps, town names): "wifi" (the default), "always" (mobile data too) or "off" (#428). */
    const val DATA_AUTO = "dataauto"
    /** Download the roads a trip needs on mobile data without asking first, when nothing is downloaded and there's no key ([RoadPieces]). */
    const val ROADS_MOBILE = "roadsmobile"
    /** The phone's battery level beside the speedometer on the car screen (off unless chosen; joel941703-hash #430). */
    const val CAR_PHONE_BATTERY = "carphonebattery"
    /** Where the phone's battery shows on the car screen ("speed", "tr", "br", "tl") and its size in per cent (#856). */
    const val CAR_BATTERY_AT = "carbatteryat"
    const val CAR_BATTERY_SIZE = "carbatterysize"
    /** Moonlight at night: a low blue light with long shadows in place of Mapbox's flat night light. */
    const val MOONLIT = "moonlit"
    /** Night looks like dusk: the map keeps the evening light at night instead of going fully dark (off to start with). */
    const val NIGHT_AS_DUSK = "nightasdusk"
    /** The app's cards and buttons: "horizon" (its own colours) or "system" (from the wallpaper), #676. */
    const val APP_COLOURS = "appcolours"
    /** Light and weather (Settings > Map look): night brightness and moon strength in percent (100 as Mapbox / as first made). */
    const val NIGHT_BRIGHT = "nightbright"
    /** How bright the day map is (%), as Night brightness is for the night one: the map options panel's slider sets whichever is showing. */
    const val DAY_BRIGHT = "daybright"
    const val MOON_STR = "moonstr"
    const val SHADOWS = "shadows"
    const val SUN_REAL = "sunreal"
    const val OVERCAST = "overcast"
    const val WEATHER_LIGHT = "weatherlight"
    /** "Match my car" colours: the car's interior lighting colour, and how strong (percent). */
    const val CAR_TINT = "cartint"
    const val CAR_TINT_STR = "cartintstr"
    /** The Custom theme: the theme it starts from, day and night colours (JSON, see [CustomLook]), route width in percent, saved themes. */
    const val CUSTOM_BASE = "custombase"
    const val CUSTOM_DAY = "customday"
    const val CUSTOM_NIGHT = "customnight"
    const val CUSTOM_ROUTE_W = "customroutew"
    const val CUSTOM_SAVED = "customsaved"
    /** Arrive on your side of the road (Mapbox and offline routes). */
    const val ARRIVE_SIDE = "arriveside"
    /** Holding on the map shows what's there first (road, limit, area), with Go and Add as a stop. */
    const val WHATS_HERE = "whatshere"
    /** The next speed limit ahead, shown small beside the current one. */
    const val NEXT_LIMIT = "nextlimit"
    /** The next limit by the speedometer too, not only as a sign on the route. */
    const val NEXT_LIMIT_SPEED = "nextlimitspeed"
    /** Tall 3D flags at the destination and your stops. */
    const val FLAGS_3D = "flags3d"
    /** Belisha beacons as 3D models (on) or the flat pictures (off) (#605). */
    const val BEACONS_3D = "beacons3d"
    /** Soft shading on hillsides. */
    const val HILLSHADE = "hillshade"
    /** Where the speed limit and speedometer sit, on the side away from the cards: "bottom" (as it always was), "middle" or "top". */
    const val SPEED_POS = "speedpos"
    /** The same for the Android Auto screen: "bottom" (the bottom corner), "middle" (under the turn card; the name is from when
     *  it was the middle of the right-hand side) or "top" (top right: in the corner itself while navigating, making way while
     *  Android Auto's buttons are showing there; under those buttons otherwise). */
    const val SPEED_POS_CAR = "speedposcar"
    /** The speedometer's look on the Android Auto screen: "app" (the same as the app: the ring or the block) or "compact"
     *  (a small dark pill with the limit sign and your speed side by side, easy to tuck into a corner). */
    const val CAR_SPEED_STYLE = "carspeedstyle"
    /** Set the first time a car passes a tap on its screen to the app (not every car does): only then can the app's own
     *  buttons stand in for Android Auto's (the trip card's red button for Stop). */
    const val CAR_TAPS_SEEN = "cartapsseen"
    /** The Home and Work buttons under the search bar (the app and the Android Auto screen alike): each can be left off. */
    const val HOME_BTN = "homebtn"
    const val WORK_BTN = "workbtn"
    /** Settings > Backup: put the API keys (TomTom, Met Office) in the backup file too. Off unless switched on: the file is plain text. */
    const val BACKUP_KEYS = "backupkeys"
    /** Electric car: still show the Fuel (petrol station) button on the map page. */
    const val EV_SHOW_FUEL = "evshowfuel"
    /** While navigating, the notification shows the next turn (arrow, distance, road) for launchers, watches and other screens. */
    const val TURN_NOTIF = "turnnotif"
    /** Your arrow before the motorcycle took its place ([Vehicle.choose]). */
    const val VEHICLE_LOOK = "vehiclelook"
    /** What routes are planned for: "car", "moto" (routes as for a car) or "lorry" (Settings > Routes > Vehicle), and the lorry's measurements:
     *  height, width and length in cm, weight and axle weight in tonnes x 10, and whether it carries hazardous goods. */
    const val VEHICLE = "vehicle"
    /** Top speed for arrival times (GitHub #134): the number, and whether it's in "mph" or "kmh"; 0 = off. */
    const val TOP_SPEED = "top_speed"
    const val TOP_SPEED_UNIT = "top_speed_unit"
    /** Arrival times at the speed you usually drive ([YourPace]); off also forgets what was learned (Cirrus-Nova). */
    const val LEARN_PACE = "learnpace"
    const val LORRY_HEIGHT = "lorryh"
    const val LORRY_WIDTH = "lorryw"
    const val LORRY_LENGTH = "lorryl"
    const val LORRY_WEIGHT = "lorryt"
    const val LORRY_AXLE = "lorryaxle"
    const val LORRY_HAZMAT = "lorryhaz"
    /** The load's ADR tunnel code: "any" (not set), or "B" to "E" (#677). */
    const val LORRY_ADR = "lorryadr"
    const val NORTH_UP_CAR = "northupcar"
    /** Stopped for 30 s: the map pulls back to a top-down view of the traffic round you. */
    const val STOPPED_OVERVIEW = "stopview"
    /** Circle the car when stopped (ZarulOfficial #376): on, after how many seconds, how fast ("slow" / "medium"), which way ("cw" / "ccw"). */
    const val ORBIT = "orbitstopped"
    const val ORBIT_AFTER = "orbitafter"
    const val ORBIT_SPEED = "orbitspeed"
    const val ORBIT_DIR = "orbitdir"
    /** Where you left the car, "lat,lon,time" (saved on the phone when Android Auto disconnects). */
    const val PARKED_SPOT = "parkedspot"
    /** When you were last driving (wall-clock ms), so "Park here" still shows if the app was closed just after you stopped (#485). */
    const val LAST_DRIVING = "lastdriving"
    /** Phone-to-car link: the pairing code, this device's part ("car" receives, "phone" sends), and the last message taken. */
    const val LINK_CODE = "linkcode"
    const val LINK_ROLE = "linkrole"
    const val LINK_LAST = "linklast"
    const val RAILFORD = "railford"
    const val REPORTS = "reports"
    /** Official reports hidden, and other drivers' ones said to be gone, on this device (see HiddenReports). */
    const val HIDDEN_REPORTS = "hiddenreports"
    /** Shared road reports (SharedReportSync): show other drivers' reports ("true"/"false"; unset: on, except in Lite mode), share
     *  your own ("yes"/"no"; unset: not asked yet), the types you've switched off, the random ID sent to the server, and the
     *  server's country rules as last received. */
    const val SHARED_SHOW = "sharedshow"
    /** The route line on the streets as the map draws them ([RoadLine]); on unless switched off. */
    const val ROAD_LINE = "road_line"
    const val SHARED_SEND = "sharedsend"
    const val SHARED_OFF = "sharedoff"
    const val SHARED_INSTALL = "sharedinstall"
    const val SHARED_RULES = "sharedrules"
    /** Your reports go to Pusula Maps' drivers as well ("yes"/"no"; unset: not asked yet), and which halves of the swap the server
     *  said are on ("get,send"). */
    const val SHARED_PARTNER = "sharedpartner"
    const val SHARED_PARTNER_ON = "sharedpartneron"
    /** The server's IDs of the reports you shared, so removing one removes it for everyone (SharedReportLogic.noteSent). */
    const val SHARED_SENT = "sharedsent"
    const val RESUME = "resume"
    const val ROADFAM = "roadfam"
    const val ROUTE_ECO = "route_eco"
    const val PREFER_SIMPLE = "prefer_simple"
    const val ROUTEBACK = "routeback"
    const val ROUTEBAR = "routebar"
    const val ROUTECHEVRONS = "routechevrons"
    const val ROUTEFLOW = "routeflow"
    const val ROUTETRAFFICONLY = "routetrafficonly"
    const val ROUTEWX = "routewx"
    const val SCHOOLS = "schools"
    const val SERVICESCARD = "servicescard"
    const val SKYWEATHER = "skyweather"
    const val SMARTFUEL = "smartfuel"
    /** With [SMARTFUEL] on: a fuel stop is suggested on every route, not just the long ones. */
    const val FUEL_ALWAYS = "fuelalways"
    const val SMARTVOICE = "smartvoice"
    const val SNAPROAD = "snaproad"
    const val SPEEDRING = "speedring"
    /** Settings > Speed display > Big speed limit sign: the limit sign big where the speedometer was, your speed small beside it (ole1993). */
    const val SPEED_SWAP = "speedswap"
    const val SPEEDTILT = "speedtilt"
    /** Blue sky, clouds and grey days above the horizon, by the weather. */
    const val SKY_CLOUDS = "skyclouds"
    const val SPEEDWARN = "speedwarn"
    const val STARTPOS = "startpos"
    const val SYSDARKSEEN = "sysdarkseen"
    const val TERRAIN = "terrain"
    const val TUNNELDIM = "tunneldim"
    const val TURN2D = "turn2d"
    const val TURNARROWS = "turnarrows"
    const val UKSIGNS = "uksigns"
    const val UPDCHECK = "updcheck"
    const val UPDSNOOZE = "updsnooze"
    const val WRONGWAY = "wrongway"
    const val WXADVICE = "wxadvice"
    const val ZEBRAS = "zebras"
    const val ZONEWARN = "zonewarn"
    const val VOICE_CHANNEL = "voicechan"
    /** The music is paused while the voice speaks, instead of lowered (bluelions25 #338: lowered, but not low enough). */
    const val VOICE_PAUSES_MUSIC = "voicepausesmusic"
    /** Whether beeps and spoken alerts lower (or pause) the music. Off plays them over the music; turn-by-turn directions still lower it. */
    const val ALERT_DUCK = "alertduck"
    /** The voice is made into a sound file and played by the app itself, like the chimes (bluelions25 #331). */
    const val VOICE_VIA_APP = "voiceviaapp"
    /** How much louder the voice the app plays itself is made, in dB (0 to 18; Mirrrik #362). */
    const val VOICE_GAIN = "voicegain"
    /** Where the voice and chimes come out: "auto" (wherever Android sends them) or "phone" (the phone's own speaker; benkkwok #314). */
    const val VOICE_OUT = "voiceout"
    const val APP_LANG = "applang"
    /** The voice's own language, "" to speak the app's (#672). */
    const val VOICE_LANG = "voicelang"
    const val TANKERKOENIG_KEY = "tkkey"
    /** NSW FuelCheck (Australia: New South Wales and Tasmania): the API key and secret from api.nsw.gov.au. */
    const val NSW_FUEL_KEY = "nswkey"
    /** The 3D view's tilt in degrees on a wide screen, a tall screen and Android Auto (0 = Auto, as the app chooses). */
    const val TILT_WIDE = "tiltwide"
    const val TILT_TALL = "tilttall"
    const val TILT_CAR = "tiltcar"
    /** Full screen: the status and navigation bars hidden (off keeps a head unit's own bars showing). */
    const val FULLSCREEN = "fullscreen"
    /** Sideways, keep the cards and buttons clear of the camera notch (on by default, GitHub #766). */
    const val KEEP_CAMERA = "keepcam"
    const val NSW_FUEL_SECRET = "nswsecret"
    const val VOICE_ROADS = "voiceroads"
    /** Directions that name the traffic lights or stop sign at the turn ("At the traffic lights, turn right"), on the card and in the voice. */
    const val LANDMARK_DIRS = "landmarkdirs"
    const val AVOID_TOLL_COUNTRIES = "avoid_toll_cc"
    /** Also show a route without tolls when the fastest one has them (Luís Pedro Antunes). On unless switched off. */
    const val OFFER_NO_TOLL = "offernotoll"
    const val ROAD_NAME_SIZE = "roadnamesize"
    const val CAR_ROAD_NAME_SIZE = "carroadnamesize"
    /** Street names on the car screen's map: "all", "main" (main roads only) or "off" (#840). */
    const val CAR_STREET_NAMES = "carstreetnames"
    /** The road name under the arrow: "blue", or "white" (black writing and a thin black edge), in the app and on Android Auto. */
    const val ROAD_NAME_LOOK = "roadnamelook"
    const val CAR_MODEL = "carmodel"
    const val TRAFFIC_GREEN = "trafficgreen"
    const val TRAFFIC_HEAVY = "trafficheavy"
    /** Where the traffic colours come from: "tomtom", or "horizon" (our own, being tested; not in the Google Play edition). */
    const val TRAFFIC_FROM = "trafficfrom"
    const val STOP_SIGNS = "stopsigns"
    const val EV_BATTERY_KWH = "evbatt"
    const val EV_PCT_CARD = "evpctcard"
    const val EV_CHARGE_PCT = "evcharge"
    const val EV_MIN_ARRIVE = "evminarr"
    /** Pieces of your own drives (battery used per speed, cold and hills), from the car's battery level, that teach [EvModel] your car. */
    const val EV_SAMPLES = "evsamples"
    const val EV_MIN_KW = "evminkw"
    const val EV_PROVIDERS = "evproviders"
    /** Chargers along a route: the most minutes of detour to show, 0 for the usual (#343). */
    const val EV_DETOUR_MIN = "evdetourmin"
}

/**
 * Tiny observable key/value store (Compose-aware).
 * Every key has its own state, so changing one setting only redraws the screens that actually read that setting
 * (a single shared map would redraw everything that read any setting).
 */
/**
 * The app theme (Settings › Screen › App theme), readable from anywhere, the drawing helpers included. All [Prefs] share one set of
 * values, so any of them will do. Reading [rich] while drawing a screen redraws it when the setting changes.
 */
internal object AppLook {
    @Volatile var prefs: Prefs? = null
    /** The former Horizon theme's square buttons: no longer offered. */
    val rich: Boolean get() = false
    /** Horizon, the standard look (on the phone, the head unit and Android Auto); Classic is the other one. */
    val dock: Boolean get() = prefs?.s(PreferenceKeys.APP_STYLE, "dock") != "classic"
    /** The cards and buttons in the colours Android makes from the wallpaper (Material You, Android 12 and later), #676. */
    val system: Boolean get() = canSystem && prefs?.s(PreferenceKeys.APP_COLOURS, "horizon") == "system"
    val canSystem: Boolean get() = android.os.Build.VERSION.SDK_INT >= 31
}

class Prefs(ctx: Context) {
    private val sp = ctx.applicationContext.getSharedPreferences("drive_launcher", Context.MODE_PRIVATE)
    // values written often while driving (the "carry on with this trip" note, every 20 s) live in a small file of their own: saved
    // in the main file, each write rewrote every setting, past trip and familiar road there too
    private val spOften = ctx.applicationContext.getSharedPreferences("drive_launcher_often", Context.MODE_PRIVATE)
    // one set of values for the whole app: the phone's screen, the Android Auto screen and the services all see a change at once
    private val raw: HashMap<String, String> = synchronized(LOCK) {
        RAW ?: HashMap<String, String>().apply {
            sp.all.forEach { (k, v) -> put(k, v.toString()) }
            spOften.all.forEach { (k, v) -> put(k, v.toString()) }
        }.also { RAW = it }
    }
    private val states get() = STATES
    init { DeviceClass.init(ctx); AppLook.prefs = this }

    private companion object {
        val LOCK = Any()
        /** Kept in the small, often-written file (see spOften). */
        val OFTEN_KEYS = setOf(PreferenceKeys.RESUME)
        /** The API keys: only in a backup when asked for (and an old Mapbox token, which an old backup can bring back). */
        val SECRET_KEYS = setOf("mbtoken", PreferenceKeys.API_KEY, PreferenceKeys.GOOGLE_API_KEY, PreferenceKeys.METOFFICE_KEY,
            // (the random ID for shared reports: two phones restored from one backup shouldn't look like one phone to the server)
            PreferenceKeys.SHARED_INSTALL, PreferenceKeys.SHARED_SENT)
        var RAW: HashMap<String, String>? = null
        val STATES = HashMap<String, MutableState<String?>>()
    }

    private fun state(k: String): MutableState<String?> = synchronized(LOCK) { states.getOrPut(k) { mutableStateOf(raw[k]) } }

    /**
     * The setting as screens watch it. One first asked for on another thread, or while a screen is halfway through being drawn, is
     * newer than what that screen can see, and reading it then closed the app (#825): the value itself is given instead.
     */
    private fun read(k: String): String? = try { state(k).value } catch (e: IllegalStateException) { synchronized(LOCK) { raw[k] } }

    fun s(k: String, d: String) = read(k) ?: d
    fun b(k: String, d: Boolean) = read(k)?.toBooleanStrictOrNull() ?: d
    fun i(k: String, d: Int) = read(k)?.toIntOrNull() ?: d
    fun f(k: String, d: Float) = read(k)?.toFloatOrNull() ?: d

    /** Settings › Turn card colour: what you picked, or with none picked blue in the Horizon theme and the road signs' colours in Classic. */
    fun turnCardColour(): String = s(PreferenceKeys.TURN_CARD_COLOUR, "signs")

    /**
     * Everything as JSON text (settings, saved places, logs...). The API keys go in only with [includeKeys] (Settings > Backup >
     * Include API keys): the file is plain text, so they're left out unless asked for.
     */
    fun exportJson(includeKeys: Boolean = false): String = synchronized(LOCK) {
        val o = JSONObject()
        raw.forEach { (k, v) -> if (includeKeys || k !in SECRET_KEYS) o.put(k, v) }
        o.toString(2)
    }

    /** Restores values from [exportJson] output; validates the complete file before changing settings. */
    fun importJson(text: String): Int {
        require(text.isNotBlank() && text.length <= 2 * 1024 * 1024) { "Backup is empty or too large" }
        val o = JSONObject(text)
        // Parse and validate everything first, so a malformed backup can never leave half the settings restored.
        val pending = LinkedHashMap<String, String>()
        val keys = o.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            require(k.isNotBlank() && k.length <= 200) { "Invalid setting name" }
            val value = o.get(k)
            require(value !is JSONObject && value !is org.json.JSONArray) { "Invalid setting value" }
            val text0 = if (value == JSONObject.NULL) "" else value.toString()
            // API keys are restored when the backup has them (it was made with "Include API keys"); an empty one in the file
            // never wipes a key that's already set here
            if (k in SECRET_KEYS && text0.isBlank()) continue
            pending[k] = text0
        }
        pending.forEach { (k, v) -> put(k, v) }
        return pending.size
    }

    /** Forgets a setting altogether (one the app no longer has). */
    fun remove(k: String) {
        synchronized(LOCK) { raw.remove(k) }
        states[k]?.value = null
        sp.edit().remove(k).apply()
    }

    fun put(k: String, v: Any) {
        val s = v.toString()
        // nothing changed: no disk write and nothing on screen is redrawn
        synchronized(LOCK) { if (raw[k] == s) return; raw[k] = s }
        state(k).value = s
        if (k in OFTEN_KEYS) {
            spOften.edit().putString(k, s).apply()
            // (moved over from the main file the first time it's written)
            if (sp.contains(k)) sp.edit().remove(k).apply()
        } else sp.edit().putString(k, s).apply()
    }
}

/** The map source: always OpenStreetMap's data, drawn in the app's own colours. */
fun Prefs.mapSource(): String = "osm"

/** Whether the driver sits on the right: as chosen in Settings ("lhd"/"rhd"), or by the country; false until that's known. */
internal fun driverOnRight(drive: String, country: String): Boolean = when (drive) { "lhd" -> false; "rhd" -> true; else -> country.uppercase() in KEEP_LEFT }

/** Whether Android Auto has its cards on the right: on the left unless chosen otherwise ("auto": on the driver's side, joebGer19 #811). */
fun Prefs.carCardsRight(): Boolean = when (s(PreferenceKeys.CAR_CARDS_SIDE, "left")) {
    "left" -> false
    "right" -> true
    else -> driverOnRight(s(PreferenceKeys.DRIVE, ""), s(PreferenceKeys.COUNTRYDETECTED, ""))
}

/**
 * Where the speedometer sits on the Android Auto screen, as one choice: "bl" / "br" (a bottom corner), "middle" (under the turn
 * card) or "top" (the top right corner). It's kept as two settings (SPEED_POS_CAR, and CAR_SPEED_SIDE for which bottom corner),
 * which used to be two separate choices in Settings, one of which did nothing unless the other was on Bottom.
 */
fun Prefs.carSpeedSpot(mirrored: Boolean = false): String = when (s(PreferenceKeys.SPEED_POS_CAR, "bottom")) {
    "middle" -> "middle"
    "top", "corner" -> "top"
    // ("auto": away from the trip card, which is on the right only when it's been put there)
    else -> when (s(PreferenceKeys.CAR_SPEED_SIDE, "auto")) { "left" -> "bl"; "right" -> "br"; else -> if ((s(PreferenceKeys.CAR_TRIP_POS, "auto") == "right") != mirrored) "bl" else "br" }
}

fun Prefs.setCarSpeedSpot(spot: String) {
    when (spot) {
        "bl" -> { put(PreferenceKeys.SPEED_POS_CAR, "bottom"); put(PreferenceKeys.CAR_SPEED_SIDE, "left") }
        "br" -> { put(PreferenceKeys.SPEED_POS_CAR, "bottom"); put(PreferenceKeys.CAR_SPEED_SIDE, "right") }
        else -> put(PreferenceKeys.SPEED_POS_CAR, spot)
    }
}

/** Saves a TomTom key. (It's used for search, routes and traffic; it no longer switches the map to TomTom's.) */
/** The user's own TomTom key ("": none). The Google Play edition doesn't use TomTom at all, not even with a key kept from before. */
fun Prefs.tomTomKey(): String = if (BuildConfig.STORE == "play") "" else s(PreferenceKeys.API_KEY, "").ifBlank { BuildConfig.TOMTOM_API_KEY }.trim()
fun Prefs.setApiKey(k: String) {
    put(PreferenceKeys.API_KEY, k.trim())
}

/** The locator setting as the map takes it: its style and colour ("model" takes "<arrow|car>|<colour>"). */
fun Prefs.locatorSpec(): Pair<String, String> {
    val loc = locatorStyle()
    return when (loc) {
        "custom" -> loc to (s(PreferenceKeys.LOCATOR_IMAGE, "0") + "|" + (if (b(PreferenceKeys.LOCATOR_IMAGE_TURNS, true)) "1" else "0") + "|" + (if (b(PreferenceKeys.LOCATOR_IMAGE_CIRCLE, false)) "1" else "0") + "|" + (if (b(PreferenceKeys.LOCATOR_IMAGE_CLEAR, true)) "1" else "0"))
        "model" -> {
            // (your own model, but none saved: the arrow)
            val shape = modelShape()
            val carLike = shape != "arrow"
            loc to (shape + "|" + s(if (carLike) PreferenceKeys.CAR_COLOUR else PreferenceKeys.ARROW_COLOUR, if (carLike) "#F4F5F7" else "#F2F2F6") +
                "|" + (if (b(PreferenceKeys.MODEL_GLOW, true)) "1" else "0") +
                // your own model: its turn and which copy of the file
                (if (shape == "own") "|" + s(PreferenceKeys.MODEL_TURN, "0") + "|" + s(PreferenceKeys.OWN_MODEL, "").substringBefore('|') else ""))
        }
        "car" -> loc to s(PreferenceKeys.CAR_COLOUR, "#F4F5F7")
        else -> loc to s(PreferenceKeys.ARROW_COLOUR, "#F2F2F6")
    }
}

/** The real 3D model selected and allowed by the current subscription, without changing the saved choice. */
internal fun Prefs.modelShape(): String = PlusModels.effectiveShape(s(PreferenceKeys.MODEL_SHAPE, "arrow")).let {
    if (it == "own" && s(PreferenceKeys.OWN_MODEL, "").isBlank()) "arrow" else it
}

/** Android Auto: how much smaller the arrow goes on a small screen, 1 on a big one (#367). Set by CarNav when the screen size is known. */
@Volatile var carScreenFit: Float = 1f

/** How big the map draws the arrow at 100% ([MapBinding.setArrowScale]). */
const val ARROW_FULL = 2.5f

/** The arrow's size in percent (100 the usual one). A size chosen before 100% meant the bigger arrow stays as big as it was. */
fun Prefs.arrowPercent(): Int =
    (if (ownModelShown()) s(PreferenceKeys.OWN_MODEL_SIZE, "").toDoubleOrNull()?.let { Math.round(it).toInt().coerceIn(25, 200) } else null) ?: usualArrowPercent()

/** Your own 3D model is the one picked. */
fun Prefs.ownModelShown(): Boolean = locatorStyle() == "model" && s(PreferenceKeys.MODEL_SHAPE, "arrow") == "own" && OwnModel.info(this) != null

/** The size for everything but your own model. */
internal fun Prefs.usualArrowPercent(): Int =
    arrowPercentOf(s(PreferenceKeys.ARROW_PERCENT, "").toIntOrNull(), i(PreferenceKeys.ARROW_SIZE, 100))

internal fun arrowPercentOf(old: Int?, now: Int): Int = (old?.let { Math.round(it / ARROW_FULL) } ?: now).coerceIn(25, 200)

/** Extra size for a selected, entitled Plus model; the normal slider still reads 100% at its reference size. */
internal fun Prefs.plusModelScale(onCar: Boolean): Float =
    if (locatorStyle() == "model") PlusModels.scale(s(PreferenceKeys.MODEL_SHAPE, "arrow"), onCar) else 1f

internal fun arrowScaleOf(percent: Int, modelScale: Float = 1f): Float = percent / 100f * ARROW_FULL * modelScale

/** The arrow's size as the map takes it. */
fun Prefs.arrowScale(): Float = arrowScaleOf(arrowPercent(), plusModelScale(onCar = false))

/**
 * The arrow's size on the Android Auto map: the app's arrow size, normalised for the smaller car surface (so the main app's
 * default doesn't make an enormous arrow there), times the car screen's own "Navigation arrow size".
 */
fun Prefs.carArrowScale(): Float = carArrowScaleOf(arrowPercent(), i(PreferenceKeys.CAR_ARROW_SIZE, 100), carScreenFit, plusModelScale(onCar = true))

// Start from the unscaled user percentage, not the phone's model multiplier.
internal fun carArrowScaleOf(percent: Int, carPercent: Int, fit: Float, modelScale: Float = 1f): Float =
    fit * arrowScaleOf(percent, modelScale) * 0.9f * (carPercent.coerceIn(30, 180) / 100f)

/** Settings › Performance › Map sharpness, in percent: how many of the screen's pixels the map is really drawn at (full on a strong device). */
fun Prefs.mapSharpness(): Int = (s(PreferenceKeys.MAP_RESOLUTION, "").toIntOrNull() ?: if (DeviceClass.strong()) 100 else 80).coerceIn(50, 100)

/** Settings > Map > Map detail: "full", "lite" or "lightest" (the old "Light map" switch counts as lite). */
// (a choice the old map had. On the app's own map it's always the full map: Settings no longer shows it, and left on "lite", as it was by
// itself on a weaker device, it kept Shadows, Trees, 3D landmarks and the 3D street lamps off whatever their own switches said)
fun Prefs.mapDetail(): String = "full"

/** Your arrow: the real 3D model on a strong device, the 3D arrow (a picture of a 3D shape) on a weaker one, until you choose. */
// (the Horizon theme starts with the flat arrow, drawn as the big blue one in Mapbox's demo; a locator you've picked is kept)
fun Prefs.locatorStyle(): String = s(PreferenceKeys.LOCATOR, if (DeviceClass.strong()) "model" else "arrow")


/** Whether Mapbox's HD roads are wanted: the setting, or by itself only in the UK (elsewhere they could hide the ordinary streets). */
fun hdRoadsWanted(prefs: Prefs, country: String): Boolean = when (prefs.s(PreferenceKeys.HD_ROADS, "auto")) {
    "on" -> true
    "off" -> false
    else -> country.isBlank() || country.equals("GB", true)
}

/**
 * The weather code as the map shows it (rain or snow falling, the fog wash, the haze to the horizon): a kind switched off in
 * Settings > Weather is shown as plain overcast instead. (The light and weather advice still follow the real weather.)
 */
fun Prefs.mapWeather(code: Int?): Int? {
    val c = code ?: return null
    val off = when (c) {
        45, 48 -> !b(PreferenceKeys.WX_FOG, true)
        in 71..77, 85, 86 -> !b(PreferenceKeys.WX_SNOW, true)
        in 51..67, in 80..82, in 95..99 -> !b(PreferenceKeys.WX_RAIN, true)
        else -> false
    }
    return if (off) 3 else c
}
