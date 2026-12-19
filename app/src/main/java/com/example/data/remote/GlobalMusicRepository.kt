package com.example.data.remote

import android.util.Log
import com.example.R
import com.example.model.AlbumDetail
import com.example.model.AppLanguage
import com.example.model.ArtistProfileDetail
import com.example.model.AudioSourceType
import com.example.model.MusicGenre
import com.example.model.OnlineAlbum
import com.example.model.OnlineArtist
import com.example.model.SearchSuggestion
import com.example.model.SuggestionType
import com.example.model.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.text.Normalizer
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

data class GlobalSearchResult(
    val artists: List<OnlineArtist>,
    val songs: List<Track>,
    val albums: List<OnlineAlbum>,
    val providersReachable: Int
)

/**
 * Multi-provider legal public music catalog client.
 * Zero paid API keys required:
 *  - Deezer Public API (artists w/ photos, albums, tracklists, 30s MP3 previews)
 *  - iTunes Search API (global songs, albums, artists, high-res covers, 30s AAC previews)
 *  - Audius Public API (free full-length independent/verified artist streams)
 */
class GlobalMusicRepository {

    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    @Volatile
    private var cachedAudiusHost: String? = null

    suspend fun searchAll(
        rawQuery: String,
        language: AppLanguage
    ): GlobalSearchResult = coroutineScope {
        val query = rawQuery.trim()
        if (query.isEmpty()) {
            return@coroutineScope GlobalSearchResult(emptyList(), emptyList(), emptyList(), 0)
        }

        val country = if (language == AppLanguage.ES) "ES" else "US"

        val deezerArtistsJob = async(Dispatchers.IO) { fetchDeezerArtists(query, limit = 12) }
        val deezerTracksJob = async(Dispatchers.IO) { fetchDeezerTracks(query, limit = 20) }
        val deezerAlbumsJob = async(Dispatchers.IO) { fetchDeezerAlbums(query, limit = 12) }
        val itunesSongsJob = async(Dispatchers.IO) { fetchItunesSongs(query, country, limit = 15) }
        val itunesAlbumsJob = async(Dispatchers.IO) { fetchItunesAlbums(query, country, limit = 10) }
        val audiusTracksJob = async(Dispatchers.IO) { fetchAudiusTracks(query, limit = 8) }

        val dArtists = deezerArtistsJob.await()
        val dTracks = deezerTracksJob.await()
        val dAlbums = deezerAlbumsJob.await()
        val iSongs = itunesSongsJob.await()
        val iAlbums = itunesAlbumsJob.await()
        val aTracks = audiusTracksJob.await()

        val reachableCount = listOf(dArtists, dTracks, dAlbums, iSongs, iAlbums, aTracks)
            .count { it.isSuccess }

        val artists = dArtists.getOrDefault(emptyList())
            .ifEmpty {
                // Fallback: derive artist entries from iTunes results if Deezer didn't return any
                iSongs.getOrDefault(emptyList())
                    .distinctBy { normalizeText(it.artist) }
                    .take(8)
                    .map { song ->
                        OnlineArtist(
                            id = "itunes:${song.artistId ?: normalizeText(song.artist)}",
                            name = song.artist,
                            pictureUrl = song.artworkUrl,
                            sourceProvider = "iTunes",
                            genreLabel = song.genreLabel,
                            externalUrl = song.externalUrl
                        )
                    }
            }
            .sortedByDescending { fuzzyScore(it.name, query) }

        // Combine Deezer + iTunes + Audius songs cleanly and rank by relevance (fuzzy typo-tolerant!)
        val mergedSongs = buildList {
            // Prioritize Audius exact full-length matches when user searches that artist/title
            addAll(aTracks.getOrDefault(emptyList()))
            addAll(dTracks.getOrDefault(emptyList()))
            addAll(iSongs.getOrDefault(emptyList()))
        }

        val dedupedSongs = deduplicateTracks(mergedSongs)
            .sortedByDescending { track ->
                val baseScore = max(
                    fuzzyScore(track.title, query),
                    fuzzyScore(track.artist, query)
                ) + fuzzyScore("${track.artist} ${track.title}", query) * 0.6
                // Slight bonus for playable audio so playable sources appear first among identical matches
                val playBonus = when (track.sourceType) {
                    AudioSourceType.FULL_STREAM -> if (fuzzyScore("${track.artist} ${track.title}", query) >= 0.68) 0.14 else 0.0
                    AudioSourceType.PREVIEW_30S -> 0.08
                    AudioSourceType.LOCAL_SYNTH -> 0.0
                    AudioSourceType.METADATA_ONLY -> -0.15
                }
                baseScore + playBonus
            }

        val mergedAlbums = deduplicateAlbums(
            dAlbums.getOrDefault(emptyList()) + iAlbums.getOrDefault(emptyList())
        ).sortedByDescending { album ->
            max(
                fuzzyScore(album.title, query),
                fuzzyScore(album.artistName, query)
            )
        }

        GlobalSearchResult(
            artists = artists,
            songs = dedupedSongs,
            albums = mergedAlbums,
            providersReachable = reachableCount
        )
    }

    suspend fun fetchSuggestions(
        rawQuery: String,
        language: AppLanguage
    ): List<SearchSuggestion> = coroutineScope {
        val query = rawQuery.trim()
        if (query.length < 2) return@coroutineScope emptyList()

        val country = if (language == AppLanguage.ES) "ES" else "US"
        val artistsJob = async(Dispatchers.IO) { fetchDeezerArtists(query, limit = 3) }
        val tracksJob = async(Dispatchers.IO) { fetchDeezerTracks(query, limit = 4) }
        val albumsJob = async(Dispatchers.IO) { fetchDeezerAlbums(query, limit = 2) }
        val itunesFallbackJob = async(Dispatchers.IO) { fetchItunesSongs(query, country, limit = 4) }

        val artists = artistsJob.await().getOrDefault(emptyList())
        val tracks = tracksJob.await().getOrDefault(emptyList())
            .ifEmpty { itunesFallbackJob.await().getOrDefault(emptyList()) }
        val albums = albumsJob.await().getOrDefault(emptyList())

        buildList {
            artists.take(3).forEach { artist ->
                add(
                    SearchSuggestion(
                        id = "sug_art_${artist.id}",
                        text = artist.name,
                        subtitle = artist.genreLabel ?: artist.sourceProvider,
                        type = SuggestionType.ARTIST,
                        imageUrl = artist.pictureUrl,
                        artistRef = artist
                    )
                )
            }
            tracks.take(4).forEach { track ->
                add(
                    SearchSuggestion(
                        id = "sug_trk_${track.id}",
                        text = track.title,
                        subtitle = track.artist,
                        type = SuggestionType.SONG,
                        imageUrl = track.artworkUrl,
                        trackRef = track
                    )
                )
            }
            albums.take(2).forEach { album ->
                add(
                    SearchSuggestion(
                        id = "sug_alb_${album.id}",
                        text = album.title,
                        subtitle = album.artistName,
                        type = SuggestionType.ALBUM,
                        imageUrl = album.coverUrl,
                        albumRef = album
                    )
                )
            }
        }
    }

    suspend fun loadArtistProfile(
        artist: OnlineArtist,
        language: AppLanguage
    ): Result<ArtistProfileDetail> = withContext(Dispatchers.IO) {
        runCatching {
            when {
                artist.id.startsWith("deezer:") -> {
                    val deezerId = artist.id.removePrefix("deezer:")
                    val infoJson = getJson("https://api.deezer.com/artist/$deezerId")
                    val enrichedArtist = artist.copy(
                        name = infoJson.optString("name", artist.name),
                        pictureUrl = infoJson.optString("picture_xl")
                            .ifBlank { infoJson.optString("picture_big") }
                            .ifBlank { artist.pictureUrl },
                        fansCount = infoJson.optLong("nb_fan", artist.fansCount),
                        albumsCount = infoJson.optInt("nb_album", artist.albumsCount),
                        externalUrl = infoJson.optString("link").ifBlank { artist.externalUrl }
                    )

                    val topTracks = runCatching {
                        val topJson = getJson("https://api.deezer.com/artist/$deezerId/top?limit=25")
                        parseDeezerTracksJson(topJson, defaultArtist = enrichedArtist.name)
                    }.getOrDefault(emptyList())

                    val albums = runCatching {
                        val albJson = getJson("https://api.deezer.com/artist/$deezerId/albums?limit=25")
                        parseDeezerAlbumsJson(albJson, fallbackArtist = enrichedArtist.name, fallbackArtistId = enrichedArtist.id)
                    }.getOrDefault(emptyList())

                    ArtistProfileDetail(
                        artist = enrichedArtist,
                        topTracks = topTracks,
                        albums = albums
                    )
                }

                artist.id.startsWith("itunes:") -> {
                    val rawId = artist.id.removePrefix("itunes:")
                    val country = if (language == AppLanguage.ES) "ES" else "US"
                    val isNumeric = rawId.all { it.isDigit() }
                    val url = if (isNumeric) {
                        "https://itunes.apple.com/lookup?id=$rawId&entity=song&limit=25&country=$country"
                    } else {
                        "https://itunes.apple.com/search?term=${encode(artist.name)}&media=music&entity=song&limit=25&country=$country"
                    }
                    val songsJson = getJson(url)
                    val songs = parseItunesSongsJson(songsJson)

                    val albumsUrl = if (isNumeric) {
                        "https://itunes.apple.com/lookup?id=$rawId&entity=album&limit=20&country=$country"
                    } else {
                        "https://itunes.apple.com/search?term=${encode(artist.name)}&media=music&entity=album&limit=15&country=$country"
                    }
                    val albums = runCatching {
                        parseItunesAlbumsJson(getJson(albumsUrl))
                    }.getOrDefault(emptyList())

                    ArtistProfileDetail(
                        artist = artist.copy(
                            pictureUrl = artist.pictureUrl ?: songs.firstOrNull()?.artworkUrl,
                            albumsCount = albums.size
                        ),
                        topTracks = songs,
                        albums = albums
                    )
                }

                else -> {
                    // Fallback: search by name via Deezer
                    val found = fetchDeezerArtists(artist.name, limit = 1).getOrDefault(emptyList()).firstOrNull()
                    if (found != null) {
                        return@runCatching loadArtistProfile(found, language).getOrThrow()
                    }
                    ArtistProfileDetail(artist, emptyList(), emptyList())
                }
            }
        }
    }

    suspend fun loadAlbumDetail(
        album: OnlineAlbum,
        language: AppLanguage
    ): Result<AlbumDetail> = withContext(Dispatchers.IO) {
        runCatching {
            when {
                album.id.startsWith("deezer:") -> {
                    val deezerId = album.id.removePrefix("deezer:")
                    val json = getJson("https://api.deezer.com/album/$deezerId")
                    val coverBig = json.optString("cover_xl")
                        .ifBlank { json.optString("cover_big") }
                        .ifBlank { album.coverUrl }
                    val artistObj = json.optJSONObject("artist")
                    val artistName = artistObj?.optString("name")?.ifBlank { album.artistName } ?: album.artistName
                    val artistId = artistObj?.optLong("id")?.takeIf { it > 0 }?.let { "deezer:$it" } ?: album.artistId
                    val releaseDate = json.optString("release_date").ifBlank { album.releaseDate }
                    val label = json.optString("label").takeIf { it.isNotBlank() }

                    val tracksArray = json.optJSONObject("tracks")?.optJSONArray("data")
                    val tracks = buildList {
                        if (tracksArray != null) {
                            for (i in 0 until tracksArray.length()) {
                                val obj = tracksArray.getJSONObject(i)
                                val preview = obj.optString("preview").takeIf { it.isNotBlank() }
                                val durationSec = obj.optLong("duration", 0L)
                                val trackArtist = obj.optJSONObject("artist")?.optString("name")?.ifBlank { artistName } ?: artistName
                                add(
                                    Track(
                                        id = "deezer:${obj.optLong("id")}",
                                        title = obj.optString("title", "—"),
                                        artist = trackArtist,
                                        album = json.optString("title", album.title),
                                        genre = MusicGenre.ALL,
                                        durationMs = (durationSec * 1000L).coerceAtLeast(1000L),
                                        coverRes = R.drawable.img_bg_vinyl,
                                        artworkUrl = coverBig,
                                        audioStreamUrl = preview,
                                        externalUrl = obj.optString("link").takeIf { it.isNotBlank() },
                                        sourceProvider = "Deezer",
                                        sourceType = if (preview != null) AudioSourceType.PREVIEW_30S else AudioSourceType.METADATA_ONLY,
                                        artistId = artistId,
                                        albumId = album.id,
                                        releaseDate = releaseDate,
                                        isExplicit = obj.optBoolean("explicit_lyrics", false)
                                    )
                                )
                            }
                        }
                    }

                    AlbumDetail(
                        album = album.copy(
                            artistName = artistName,
                            artistId = artistId,
                            coverUrl = coverBig,
                            releaseDate = releaseDate,
                            trackCount = tracks.size.takeIf { it > 0 } ?: album.trackCount,
                            externalUrl = json.optString("link").ifBlank { album.externalUrl }
                        ),
                        tracks = tracks,
                        label = label
                    )
                }

                album.id.startsWith("itunes:") -> {
                    val collectionId = album.id.removePrefix("itunes:")
                    val country = if (language == AppLanguage.ES) "ES" else "US"
                    val json = getJson("https://itunes.apple.com/lookup?id=$collectionId&entity=song&country=$country")
                    val tracks = parseItunesSongsJson(json)
                    val firstArt = tracks.firstOrNull()?.artworkUrl ?: album.coverUrl
                    AlbumDetail(
                        album = album.copy(
                            coverUrl = firstArt,
                            trackCount = tracks.size.takeIf { it > 0 } ?: album.trackCount
                        ),
                        tracks = tracks,
                        label = null
                    )
                }

                else -> AlbumDetail(album, emptyList(), null)
            }
        }
    }

    private fun fetchDeezerArtists(query: String, limit: Int): Result<List<OnlineArtist>> = runCatching {
        val json = getJson("https://api.deezer.com/search/artist?q=${encode(query)}&limit=$limit")
        val data = json.optJSONArray("data") ?: return@runCatching emptyList()
        buildList {
            for (i in 0 until data.length()) {
                val obj = data.getJSONObject(i)
                val id = obj.optLong("id")
                val pic = obj.optString("picture_big")
                    .ifBlank { obj.optString("picture_medium") }
                    .ifBlank { obj.optString("picture") }
                    .takeIf { it.isNotBlank() }
                add(
                    OnlineArtist(
                        id = "deezer:$id",
                        name = obj.optString("name"),
                        pictureUrl = pic,
                        sourceProvider = "Deezer",
                        fansCount = obj.optLong("nb_fan", 0L),
                        albumsCount = obj.optInt("nb_album", 0),
                        externalUrl = obj.optString("link").takeIf { it.isNotBlank() }
                    )
                )
            }
        }
    }.onFailure { Log.w("GlobalMusicRepo", "Deezer artists failed", it) }

    private fun fetchDeezerTracks(query: String, limit: Int): Result<List<Track>> = runCatching {
        val json = getJson("https://api.deezer.com/search/track?q=${encode(query)}&limit=$limit")
        parseDeezerTracksJson(json)
    }.onFailure { Log.w("GlobalMusicRepo", "Deezer tracks failed", it) }

    private fun fetchDeezerAlbums(query: String, limit: Int): Result<List<OnlineAlbum>> = runCatching {
        val json = getJson("https://api.deezer.com/search/album?q=${encode(query)}&limit=$limit")
        parseDeezerAlbumsJson(json)
    }.onFailure { Log.w("GlobalMusicRepo", "Deezer albums failed", it) }

    private fun parseDeezerTracksJson(json: JSONObject, defaultArtist: String = ""): List<Track> {
        val data = json.optJSONArray("data") ?: return emptyList()
        return buildList {
            for (i in 0 until data.length()) {
                val obj = data.getJSONObject(i)
                val artistObj = obj.optJSONObject("artist")
                val albumObj = obj.optJSONObject("album")
                val preview = obj.optString("preview").takeIf { it.isNotBlank() }
                val cover = albumObj?.optString("cover_big")
                    ?.ifBlank { albumObj.optString("cover_medium") }
                    ?.ifBlank { albumObj.optString("cover") }
                    ?.takeIf { it.isNotBlank() }
                val artistId = artistObj?.optLong("id")?.takeIf { it > 0 }?.let { "deezer:$it" }
                val albumId = albumObj?.optLong("id")?.takeIf { it > 0 }?.let { "deezer:$it" }
                add(
                    Track(
                        id = "deezer:${obj.optLong("id")}",
                        title = obj.optString("title", "—"),
                        artist = artistObj?.optString("name")?.ifBlank { defaultArtist } ?: defaultArtist,
                        album = albumObj?.optString("title", "") ?: "",
                        genre = MusicGenre.ALL,
                        durationMs = (obj.optLong("duration", 30L) * 1000L).coerceAtLeast(1000L),
                        coverRes = R.drawable.img_bg_nocturne,
                        artworkUrl = cover,
                        audioStreamUrl = preview,
                        externalUrl = obj.optString("link").takeIf { it.isNotBlank() },
                        sourceProvider = "Deezer",
                        sourceType = if (preview != null) AudioSourceType.PREVIEW_30S else AudioSourceType.METADATA_ONLY,
                        artistId = artistId,
                        albumId = albumId,
                        isExplicit = obj.optBoolean("explicit_lyrics", false)
                    )
                )
            }
        }
    }

    private fun parseDeezerAlbumsJson(
        json: JSONObject,
        fallbackArtist: String = "",
        fallbackArtistId: String? = null
    ): List<OnlineAlbum> {
        val data = json.optJSONArray("data") ?: return emptyList()
        return buildList {
            for (i in 0 until data.length()) {
                val obj = data.getJSONObject(i)
                val artistObj = obj.optJSONObject("artist")
                val cover = obj.optString("cover_big")
                    .ifBlank { obj.optString("cover_medium") }
                    .ifBlank { obj.optString("cover") }
                    .takeIf { it.isNotBlank() }
                val aName = artistObj?.optString("name")?.ifBlank { fallbackArtist } ?: fallbackArtist
                val aId = artistObj?.optLong("id")?.takeIf { it > 0 }?.let { "deezer:$it" } ?: fallbackArtistId
                add(
                    OnlineAlbum(
                        id = "deezer:${obj.optLong("id")}",
                        title = obj.optString("title", "—"),
                        artistName = aName,
                        artistId = aId,
                        coverUrl = cover,
                        releaseDate = obj.optString("release_date").takeIf { it.isNotBlank() },
                        trackCount = obj.optInt("nb_tracks", 0),
                        sourceProvider = "Deezer",
                        externalUrl = obj.optString("link").takeIf { it.isNotBlank() }
                    )
                )
            }
        }
    }

    private fun fetchItunesSongs(query: String, country: String, limit: Int): Result<List<Track>> = runCatching {
        val json = getJson(
            "https://itunes.apple.com/search?term=${encode(query)}&media=music&entity=song&limit=$limit&country=$country"
        )
        parseItunesSongsJson(json)
    }.onFailure { Log.w("GlobalMusicRepo", "iTunes songs failed", it) }

    private fun fetchItunesAlbums(query: String, country: String, limit: Int): Result<List<OnlineAlbum>> = runCatching {
        val json = getJson(
            "https://itunes.apple.com/search?term=${encode(query)}&media=music&entity=album&limit=$limit&country=$country"
        )
        parseItunesAlbumsJson(json)
    }.onFailure { Log.w("GlobalMusicRepo", "iTunes albums failed", it) }

    private fun parseItunesSongsJson(json: JSONObject): List<Track> {
        val results = json.optJSONArray("results") ?: return emptyList()
        return buildList {
            for (i in 0 until results.length()) {
                val obj = results.getJSONObject(i)
                if (obj.optString("wrapperType") != "track") continue
                val trackId = obj.optLong("trackId", 0L)
                if (trackId == 0L) continue
                val preview = obj.optString("previewUrl").takeIf { it.isNotBlank() }
                val art100 = obj.optString("artworkUrl100")
                val art600 = art100.replace("100x100bb", "600x600bb").takeIf { it.isNotBlank() }
                val artistId = obj.optLong("artistId", 0L).takeIf { it > 0 }?.let { "itunes:$it" }
                val albumId = obj.optLong("collectionId", 0L).takeIf { it > 0 }?.let { "itunes:$it" }
                add(
                    Track(
                        id = "itunes:$trackId",
                        title = obj.optString("trackName", "—"),
                        artist = obj.optString("artistName", "—"),
                        album = obj.optString("collectionName", ""),
                        genre = MusicGenre.ALL,
                        durationMs = obj.optLong("trackTimeMillis", 30_000L).coerceAtLeast(1000L),
                        coverRes = R.drawable.img_bg_sunset,
                        artworkUrl = art600,
                        audioStreamUrl = preview,
                        externalUrl = obj.optString("trackViewUrl").takeIf { it.isNotBlank() },
                        sourceProvider = "iTunes",
                        sourceType = if (preview != null) AudioSourceType.PREVIEW_30S else AudioSourceType.METADATA_ONLY,
                        artistId = artistId,
                        albumId = albumId,
                        releaseDate = obj.optString("releaseDate").take(10).takeIf { it.isNotBlank() },
                        genreLabel = obj.optString("primaryGenreName").takeIf { it.isNotBlank() },
                        isExplicit = obj.optString("trackExplicitness") == "explicit"
                    )
                )
            }
        }
    }

    private fun parseItunesAlbumsJson(json: JSONObject): List<OnlineAlbum> {
        val results = json.optJSONArray("results") ?: return emptyList()
        return buildList {
            for (i in 0 until results.length()) {
                val obj = results.getJSONObject(i)
                if (obj.optString("collectionType") != "Album" && obj.optString("wrapperType") != "collection") continue
                val collectionId = obj.optLong("collectionId", 0L)
                if (collectionId == 0L) continue
                val art100 = obj.optString("artworkUrl100")
                val art600 = art100.replace("100x100bb", "600x600bb").takeIf { it.isNotBlank() }
                add(
                    OnlineAlbum(
                        id = "itunes:$collectionId",
                        title = obj.optString("collectionName", "—"),
                        artistName = obj.optString("artistName", "—"),
                        artistId = obj.optLong("artistId", 0L).takeIf { it > 0 }?.let { "itunes:$it" },
                        coverUrl = art600,
                        releaseDate = obj.optString("releaseDate").take(10).takeIf { it.isNotBlank() },
                        trackCount = obj.optInt("trackCount", 0),
                        sourceProvider = "iTunes",
                        externalUrl = obj.optString("collectionViewUrl").takeIf { it.isNotBlank() },
                        genreLabel = obj.optString("primaryGenreName").takeIf { it.isNotBlank() }
                    )
                )
            }
        }
    }

    private fun fetchAudiusTracks(query: String, limit: Int): Result<List<Track>> = runCatching {
        val host = resolveAudiusHost() ?: return@runCatching emptyList()
        val json = getJson("$host/v1/tracks/search?query=${encode(query)}&app_name=SONIQMusic")
        val data = json.optJSONArray("data") ?: return@runCatching emptyList()
        buildList {
            val count = min(data.length(), limit)
            for (i in 0 until count) {
                val obj = data.getJSONObject(i)
                val trackId = obj.optString("id")
                if (trackId.isBlank()) continue
                val userObj = obj.optJSONObject("user")
                val artworkObj = obj.optJSONObject("artwork")
                val cover = artworkObj?.optString("480x480")
                    ?.ifBlank { artworkObj.optString("150x150") }
                    ?.takeIf { it.isNotBlank() }
                val permalink = obj.optString("permalink")
                val isStreamable = obj.optBoolean("is_streamable", true)
                val streamUrl = if (isStreamable) "$host/v1/tracks/$trackId/stream?app_name=SONIQMusic" else null
                add(
                    Track(
                        id = "audius:$trackId",
                        title = obj.optString("title", "—"),
                        artist = userObj?.optString("name", "—") ?: "—",
                        album = obj.optString("genre", "Audius"),
                        genre = MusicGenre.ALL,
                        durationMs = (obj.optLong("duration", 0L) * 1000L).coerceAtLeast(1000L),
                        coverRes = R.drawable.img_bg_aurora,
                        artworkUrl = cover,
                        audioStreamUrl = streamUrl,
                        externalUrl = if (permalink.isNotBlank()) "https://audius.co$permalink" else null,
                        sourceProvider = "Audius",
                        sourceType = if (streamUrl != null) AudioSourceType.FULL_STREAM else AudioSourceType.METADATA_ONLY,
                        genreLabel = obj.optString("genre").takeIf { it.isNotBlank() }
                    )
                )
            }
        }
    }.onFailure { Log.w("GlobalMusicRepo", "Audius tracks failed", it) }

    private fun resolveAudiusHost(): String? {
        cachedAudiusHost?.let { return it }
        return runCatching {
            val json = getJson("https://api.audius.co")
            val arr = json.optJSONArray("data")
            val host = if (arr != null && arr.length() > 0) arr.getString(0).trimEnd('/') else null
            if (!host.isNullOrBlank()) {
                cachedAudiusHost = host
            }
            host
        }.getOrDefault("https://discoveryprovider.audius.co")
    }

    private fun getJson(url: String): JSONObject {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "SONIQMusicAndroid/1.1")
            .header("Accept", "application/json")
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("HTTP ${response.code} for $url")
            }
            val body = response.body?.string() ?: "{}"
            return JSONObject(body)
        }
    }

    private fun encode(value: String): String = URLEncoder.encode(value, "UTF-8")

    private fun deduplicateTracks(tracks: List<Track>): List<Track> {
        val seen = HashSet<String>()
        val result = mutableListOf<Track>()
        for (track in tracks) {
            val key = "${normalizeText(track.title)}|${normalizeText(track.artist)}"
            if (seen.add(key)) {
                result.add(track)
            }
        }
        return result
    }

    private fun deduplicateAlbums(albums: List<OnlineAlbum>): List<OnlineAlbum> {
        val seen = HashSet<String>()
        val result = mutableListOf<OnlineAlbum>()
        for (album in albums) {
            val key = "${normalizeText(album.title)}|${normalizeText(album.artistName)}"
            if (seen.add(key)) {
                result.add(album)
            }
        }
        return result
    }

    private fun normalizeText(raw: String): String {
        val decomposed = Normalizer.normalize(raw.lowercase().trim(), Normalizer.Form.NFD)
        return decomposed.replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
            .replace(Regex("[^a-z0-9\\s]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    /**
     * Accent-insensitive + typo-tolerant relevance score in [0.0, 1.0].
     */
    private fun fuzzyScore(candidate: String, query: String): Double {
        val c = normalizeText(candidate)
        val q = normalizeText(query)
        if (c.isEmpty() || q.isEmpty()) return 0.0
        if (c == q) return 1.0
        if (c.startsWith(q)) return 0.94
        if (c.contains(q)) return 0.85

        val cTokens = c.split(" ").filter { it.isNotBlank() }
        val qTokens = q.split(" ").filter { it.isNotBlank() }
        if (qTokens.isEmpty()) return 0.0

        var matched = 0.0
        for (qt in qTokens) {
            val bestTokenScore = cTokens.maxOfOrNull { ct ->
                when {
                    ct == qt -> 1.0
                    ct.startsWith(qt) || qt.startsWith(ct) -> 0.88
                    else -> {
                        val maxLen = max(ct.length, qt.length).coerceAtLeast(1)
                        val dist = levenshtein(ct, qt)
                        if (abs(ct.length - qt.length) <= 3) {
                            (1.0 - dist.toDouble() / maxLen.toDouble()).coerceAtLeast(0.0)
                        } else 0.0
                    }
                }
            } ?: 0.0
            matched += bestTokenScore
        }
        return (matched / qTokens.size.toDouble()).coerceIn(0.0, 1.0)
    }

    private fun levenshtein(a: String, b: String): Int {
        if (a == b) return 0
        if (a.isEmpty()) return b.length
        if (b.isEmpty()) return a.length
        val prev = IntArray(b.length + 1) { it }
        val curr = IntArray(b.length + 1)
        for (i in 1..a.length) {
            curr[0] = i
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                curr[j] = min(min(curr[j - 1] + 1, prev[j] + 1), prev[j - 1] + cost)
            }
            System.arraycopy(curr, 0, prev, 0, prev.size)
        }
        return prev[b.length]
    }
}
