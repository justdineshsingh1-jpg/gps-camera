package com.gpsmapcamera.app.core.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.gpsmapcamera.app.core.camera.OrientationLockMode
import com.gpsmapcamera.app.core.connectivity.ConnectivityMode
import com.gpsmapcamera.app.core.overlay.MapTileType
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "gps_camera_settings")

enum class AppThemeMode(val label: String) {
    SYSTEM_DEFAULT("System Default"),
    LIGHT("Light Mode"),
    DARK("Dark Mode")
}

enum class PhotoQualityOption(val label: String, val maxDimensionPx: Int, val jpegQuality: Int) {
    HIGH("High", 0, 96),
    MEDIUM("Medium", 2560, 88),
    LOW("Low", 1600, 78)
}

enum class VideoQualityOption(val label: String) {
    UHD("UHD"),
    FHD("FHD"),
    HD("HD"),
    SD("SD")
}

enum class VolumeButtonAction(val label: String) {
    PHOTO_CAPTURE("Photo Capture"),
    ZOOM("Zoom"),
    OFF("Off")
}

enum class ScreenTapAction(val label: String) {
    FOCUS("Focus"),
    CAPTURE("Capture"),
    OFF("Off")
}

enum class FlashOption(val label: String) {
    AUTO("Auto"),
    ON("On"),
    TORCH("Torch"),
    OFF("Off")
}

data class AppSettings(
    val appTheme: AppThemeMode = AppThemeMode.SYSTEM_DEFAULT,
    val photoQuality: PhotoQualityOption = PhotoQualityOption.HIGH,
    val videoQuality: VideoQualityOption = VideoQualityOption.FHD,
    val volumeButtonAction: VolumeButtonAction = VolumeButtonAction.PHOTO_CAPTURE,
    val screenTapAction: ScreenTapAction = ScreenTapAction.FOCUS,
    val stampOrientation: OrientationLockMode = OrientationLockMode.PORTRAIT,
    val flashOption: FlashOption = FlashOption.AUTO,
    val isNightMode: Boolean = false,
    val exposureCompensation: Int = 0,
    val showQr: Boolean = true,
    val useDms: Boolean = false,
    val mapTileType: MapTileType = MapTileType.GOOGLE_STREET,
    val connectivityMode: ConnectivityMode = ConnectivityMode.AUTO
)

@Singleton
class AppSettingsRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object Keys {
        val APP_THEME = stringPreferencesKey("app_theme")
        val PHOTO_QUALITY = stringPreferencesKey("photo_quality")
        val VIDEO_QUALITY = stringPreferencesKey("video_quality")
        val VOLUME_ACTION = stringPreferencesKey("volume_action")
        val SCREEN_TAP_ACTION = stringPreferencesKey("screen_tap_action")
        val STAMP_ORIENTATION = stringPreferencesKey("stamp_orientation")
        val FLASH_OPTION = stringPreferencesKey("flash_option")
        val NIGHT_MODE = booleanPreferencesKey("night_mode")
        val EXPOSURE = intPreferencesKey("exposure_ev")
        val SHOW_QR = booleanPreferencesKey("show_qr")
        val USE_DMS = booleanPreferencesKey("use_dms")
        val MAP_TILE_TYPE = stringPreferencesKey("map_tile_type")
        val CONNECTIVITY_MODE = stringPreferencesKey("connectivity_mode")
    }

    val settingsFlow: Flow<AppSettings> = context.settingsDataStore.data.map { prefs ->
        AppSettings(
            appTheme = enumOrDefault(prefs[Keys.APP_THEME], AppThemeMode.SYSTEM_DEFAULT),
            photoQuality = enumOrDefault(prefs[Keys.PHOTO_QUALITY], PhotoQualityOption.HIGH),
            videoQuality = enumOrDefault(prefs[Keys.VIDEO_QUALITY], VideoQualityOption.FHD),
            volumeButtonAction = enumOrDefault(prefs[Keys.VOLUME_ACTION], VolumeButtonAction.PHOTO_CAPTURE),
            screenTapAction = enumOrDefault(prefs[Keys.SCREEN_TAP_ACTION], ScreenTapAction.FOCUS),
            stampOrientation = enumOrDefault(prefs[Keys.STAMP_ORIENTATION], OrientationLockMode.PORTRAIT),
            flashOption = enumOrDefault(prefs[Keys.FLASH_OPTION], FlashOption.AUTO),
            isNightMode = prefs[Keys.NIGHT_MODE] ?: false,
            exposureCompensation = (prefs[Keys.EXPOSURE] ?: 0).coerceIn(-4, 4),
            showQr = prefs[Keys.SHOW_QR] ?: true,
            useDms = prefs[Keys.USE_DMS] ?: false,
            mapTileType = enumOrDefault(prefs[Keys.MAP_TILE_TYPE], MapTileType.GOOGLE_STREET),
            connectivityMode = enumOrDefault(prefs[Keys.CONNECTIVITY_MODE], ConnectivityMode.AUTO)
        )
    }

    suspend fun setAppTheme(theme: AppThemeMode) {
        context.settingsDataStore.edit { it[Keys.APP_THEME] = theme.name }
    }

    suspend fun setPhotoQuality(quality: PhotoQualityOption) {
        context.settingsDataStore.edit { it[Keys.PHOTO_QUALITY] = quality.name }
    }

    suspend fun setVideoQuality(quality: VideoQualityOption) {
        context.settingsDataStore.edit { it[Keys.VIDEO_QUALITY] = quality.name }
    }

    suspend fun setVolumeButtonAction(action: VolumeButtonAction) {
        context.settingsDataStore.edit { it[Keys.VOLUME_ACTION] = action.name }
    }

    suspend fun setScreenTapAction(action: ScreenTapAction) {
        context.settingsDataStore.edit { it[Keys.SCREEN_TAP_ACTION] = action.name }
    }

    suspend fun setStampOrientation(mode: OrientationLockMode) {
        context.settingsDataStore.edit { it[Keys.STAMP_ORIENTATION] = mode.name }
    }

    suspend fun setFlashOption(flash: FlashOption) {
        context.settingsDataStore.edit { it[Keys.FLASH_OPTION] = flash.name }
    }

    suspend fun setNightMode(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.NIGHT_MODE] = enabled }
    }

    suspend fun setExposureCompensation(ev: Int) {
        context.settingsDataStore.edit { it[Keys.EXPOSURE] = ev.coerceIn(-4, 4) }
    }

    suspend fun setShowQr(show: Boolean) {
        context.settingsDataStore.edit { it[Keys.SHOW_QR] = show }
    }

    suspend fun setUseDms(useDms: Boolean) {
        context.settingsDataStore.edit { it[Keys.USE_DMS] = useDms }
    }

    suspend fun setMapTileType(type: MapTileType) {
        context.settingsDataStore.edit { it[Keys.MAP_TILE_TYPE] = type.name }
    }

    suspend fun setConnectivityMode(mode: ConnectivityMode) {
        context.settingsDataStore.edit { it[Keys.CONNECTIVITY_MODE] = mode.name }
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(raw: String?, default: T): T {
        if (raw == null) return default
        return try {
            enumValueOf<T>(raw)
        } catch (_: Exception) {
            default
        }
    }
}
