// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.app.di

import android.content.Context
import android.os.Build
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import tv.stationbreak.app.BuildConfig
import tv.stationbreak.app.net.AndroidSystemTrust
import tv.stationbreak.app.net.PinSyncingServerSettings
import tv.stationbreak.core.domain.AccountCache
import tv.stationbreak.core.domain.DeviceIdProvider
import tv.stationbreak.core.domain.MediaServer
import tv.stationbreak.core.domain.MediaServerRouter
import tv.stationbreak.core.domain.SecretStore
import tv.stationbreak.core.domain.SelectionStore
import tv.stationbreak.core.domain.ServerKindSelection
import tv.stationbreak.core.domain.ServerSettings
import tv.stationbreak.core.domain.SessionRepository
import tv.stationbreak.core.domain.StoredDeviceIdProvider
import tv.stationbreak.core.model.ClientIdentity
import tv.stationbreak.data.jellyfin.JellyfinMediaServer
import tv.stationbreak.data.net.AdapterLog
import tv.stationbreak.data.net.BaseHttpClient
import tv.stationbreak.data.net.HttpClientSource
import tv.stationbreak.data.net.trust.PinRegistry
import tv.stationbreak.data.net.trust.PinnedHttpClients
import tv.stationbreak.data.settings.keystore.KeystoreSecretStore
import tv.stationbreak.data.settings.server.FileServerSettings
import javax.inject.Singleton
import kotlin.time.Clock

/**
 * The bindings for the media server port (ADR-0005): the router behind [MediaServer] (Jellyfin is its only adapter),
 * the pinned base client it derives its own from, the stored server record, the Keystore-backed secret store
 * (ADR-0009) and the system clock (ADR-0004). The `[KMP]` and `[JVM]` modules hold no Hilt; they are wired here.
 */
@Module
@InstallIn(SingletonComponent::class)
internal interface MediaServerModule {
    /** What everyone reads the settings through: no selection write (spec 26, Part 4: one writer). */
    @Binds
    fun serverSettings(store: SelectionStore): ServerSettings

    @Suppress("TooManyFunctions") // One provider each for the port's collaborators.
    companion object {
        /**
         * The port: the router, with only Jellyfin registered unless the Emby (#43) or Plex (#1492) flag is on. It is
         * one instance, so the kind selection it reads is the one place that says which server type the calls before a
         * session go to.
         */
        @Provides
        @Singleton
        fun mediaServer(
            adapter: JellyfinMediaServer,
            emby: EmbyServerFactory,
            plex: PlexServerFactory,
            selection: ServerKindSelection,
        ): MediaServer =
            MediaServerRouter(
                registeredServers(
                    jellyfin = adapter,
                    embyEnabled = BuildConfig.EMBY_ENABLED,
                    emby = { emby.create() },
                    plexEnabled = BuildConfig.PLEX_ENABLED,
                    plex = { plex.create() },
                ),
                selection,
                // Plex has no kind detection yet: the Plex flag alone does not turn it on (#1493 and later).
                detectKind = BuildConfig.EMBY_ENABLED,
            )

        /**
         * The one selection of which adapter the calls before a session go to (#1350). The router reads it, detection
         * writes it, and the stored server record sets it at launch (see `PinSyncingServerSettings`).
         */
        @Provides
        @Singleton
        fun serverKindSelection(): ServerKindSelection = ServerKindSelection()

        /**
         * The one pinned client (S0.5.2, Angua (Security)): system trust through the Network Security Config's trust
         * manager, plus an exact-host SPKI pin when the user has trusted a self-signed certificate. The adapter drops
         * its interceptors, cookie jar and authenticators and keeps its trust configuration. It is replaced whenever a
         * pin changes, so it is handed out through [HttpClientSource], never as a client to keep.
         */
        @Provides
        @Singleton
        fun pinnedHttpClients(): PinnedHttpClients = PinnedHttpClients(AndroidSystemTrust(), OkHttpClient())

        @Provides
        @BaseHttpClient
        fun baseHttpClient(clients: PinnedHttpClients): HttpClientSource = clients

        @Provides
        fun pinRegistry(clients: PinnedHttpClients): PinRegistry = clients

        /**
         * The stored server record (address and pin), on a file out of backup. It keeps the pinned client in step with
         * what is stored, and its first read applies the stored pin.
         */
        @Provides
        @Singleton
        fun selectionStore(
            @ApplicationContext context: Context,
            clients: PinnedHttpClients,
            selection: ServerKindSelection,
        ): SelectionStore = PinSyncingServerSettings(FileServerSettings(context), clients, selection)

        @Provides
        fun clock(): Clock = Clock.System

        @Provides
        @Singleton
        fun identity(
            @ApplicationContext context: Context,
        ): ClientIdentity {
            val version = context.packageManager.getPackageInfo(context.packageName, 0).versionName
            return ClientIdentity("StationBreak", Build.MODEL, version ?: "0")
        }

        /**
         * The Keystore-backed store (ADR-0009): the session and the device ID survive a restart and fail closed. No
         * screen can consume [MediaServer] without real storage (#213).
         */
        @Provides
        @Singleton
        fun secretStore(
            @ApplicationContext context: Context,
        ): SecretStore = KeystoreSecretStore(context)

        /**
         * The one stored session (F0.4): sign-in saves through it, and launch routing (task 4.0) restores via it. It
         * tells the saved library (F0.6) who is signed in and who signed out, so another account's copy never lingers.
         */
        @Provides
        @Singleton
        fun sessionRepository(
            store: SecretStore,
            server: MediaServer,
            library: AccountCache,
        ): SessionRepository = SessionRepository(store, server, library)

        @Provides
        @Singleton
        fun deviceIds(store: SecretStore): DeviceIdProvider = StoredDeviceIdProvider(store)

        /**
         * Silent for now, but already behind the redactor (F0.4): whichever sink a later task plugs in sees only masked
         * lines and error messages. The sink goes here, inside the decorator, never around it.
         */
        @Provides
        fun adapterLog(): AdapterLog = AdapterLog.redacting(AdapterLog.NONE)
    }
}
