package com.radi0dud3.core.resolver

import com.radi0dud3.core.datastore.CustomStationsStore
import com.radi0dud3.core.model.Candidate
import com.radi0dud3.core.model.ResolveResult
import com.radi0dud3.core.model.Station
import com.radi0dud3.core.network.HttpClient
import com.radi0dud3.core.network.HttpError
import com.radi0dud3.core.network.RadioBrowserApi
import com.radi0dud3.core.network.RecordApi
import com.radi0dud3.core.network.TimeoutError
import com.radi0dud3.core.network.decodeText
import javax.inject.Inject
import javax.inject.Singleton

class ResolveError(message: String) : Exception(message)

@Singleton
class StreamResolver @Inject constructor(
    private val http: HttpClient,
    private val radioBrowser: RadioBrowserApi,
    private val customStationsStore: CustomStationsStore,
    private val recordApi: RecordApi,
) {
    private suspend fun enrichCandidate(
        cand: PartialCandidate,
        fallbackTitle: String = "",
    ): Candidate {
        var stream = cand.stream.orEmpty()
        var title = cand.title?.trim().orEmpty()
        var icon = cand.icon.orEmpty()
        var page = cand.page.orEmpty()
        var hls = cand.hls || hasExt(stream, ResolverConstants.HLS_EXT)
        var country = cand.country
        var state = cand.state
        var language = cand.language
        var tags = cand.tags
        var codec = cand.codec
        var bitrate = cand.bitrate
        val needsCatalog = country.isBlank() && state.isBlank() && language.isBlank() &&
            tags.isBlank() && codec.isBlank() && bitrate <= 0
        if (stream.isNotEmpty() && (title.isEmpty() || needsCatalog)) {
            radioBrowser.radioBrowserByUrl(stream)?.let { meta ->
                title = title.ifEmpty { meta.title }
                icon = icon.ifEmpty { meta.icon }
                page = page.ifEmpty { meta.page }
                hls = hls || meta.hls
                country = country.ifBlank { meta.country }
                state = state.ifBlank { meta.state }
                language = language.ifBlank { meta.language }
                tags = tags.ifBlank { meta.tags }
                codec = codec.ifBlank { meta.codec }
                if (bitrate <= 0) bitrate = meta.bitrate
            }
        }
        if (title.isEmpty()) {
            title = fallbackTitle.ifEmpty { hostOf(stream).ifEmpty { "Station" } }
        }
        return Candidate(
            title = title.take(80),
            stream = stream,
            icon = icon,
            page = page,
            hls = hls,
            country = country,
            state = state,
            language = language,
            tags = tags,
            codec = codec,
            bitrate = bitrate,
        )
    }

    private suspend fun propose(cand: PartialCandidate, fallbackTitle: String = ""): ResolveResult {
        return ResolveResult.Candidates(listOf(enrichCandidate(cand, fallbackTitle)))
    }

    private suspend fun persist(cand: Candidate): Station {
        if (cand.stream.isEmpty()) throw ResolveError("No stream URL")
        val known = listOf(cand.country, cand.state, cand.language, cand.tags, cand.codec).any { it.isNotBlank() } ||
            cand.bitrate > 0
        return customStationsStore.addCustomStation(
            CustomStationsStore.CandidateInput(
                title = cand.title,
                stream = cand.stream,
                icon = cand.icon,
                page = cand.page,
                hls = cand.hls,
                country = cand.country,
                state = cand.state,
                language = cand.language,
                tags = cand.tags,
                codec = cand.codec,
                bitrate = cand.bitrate,
                catalogFetched = known,
            ),
        )
    }

    private suspend fun resolvePlaylist(url: String, title: String = ""): ResolveResult {
        val fetched = http.fetchBytes(url)
        val text = decodeText(fetched.raw)
        if (isHlsText(text, fetched.contentType) || hasExt(url, ResolverConstants.HLS_EXT)) {
            return propose(PartialCandidate(title = title, stream = fetched.finalUrl, hls = true, page = url))
        }
        val urls = parsePlaylist(text, fetched.finalUrl)
        if (urls.isEmpty()) throw ResolveError("Playlist has no stream URLs")
        if (urls.size == 1) {
            return propose(
                PartialCandidate(
                    title = title,
                    stream = urls[0],
                    page = url,
                    hls = hasExt(urls[0], ResolverConstants.HLS_EXT),
                ),
            )
        }
        return ResolveResult.Candidates(
            urls.take(8).map { item ->
                enrichCandidate(
                    PartialCandidate(title = title, stream = item, page = url, hls = hasExt(item, ResolverConstants.HLS_EXT)),
                )
            },
        )
    }

    private suspend fun resolveHtml(url: String, title: String, raw: ByteArray): ResolveResult {
        val html = decodeText(raw)
        val pageTitle = title.ifEmpty { htmlTitle(html) }
        val found = extractFromHtml(html, url)
        if (found.isEmpty()) {
            throw ResolveError("No audio stream found on this page. Paste a direct URL or station name.")
        }
        if (found.size == 1) {
            return propose(
                PartialCandidate(
                    title = pageTitle,
                    stream = found[0],
                    page = url,
                    hls = hasExt(found[0], ResolverConstants.HLS_EXT),
                ),
            )
        }
        return ResolveResult.Candidates(
            found.map { item ->
                enrichCandidate(
                    PartialCandidate(title = pageTitle, stream = item, page = url, hls = hasExt(item, ResolverConstants.HLS_EXT)),
                )
            },
        )
    }

    private suspend fun resolveUrl(url: String, title: String = ""): ResolveResult {
        isBlocked(url)?.let { throw ResolveError(it) }

        recordStationPrefix(url)?.let { prefix ->
            val station = try {
                recordApi.fetchStationByPrefix(prefix)
            } catch (err: HttpError) {
                throw ResolveError("Could not load Radio Record catalog (HTTP ${err.code})")
            } catch (_: TimeoutError) {
                throw ResolveError("Radio Record did not respond in time")
            } catch (err: Exception) {
                throw ResolveError("Could not load Radio Record station: ${err.message ?: err}")
            }
            if (station == null) {
                throw ResolveError("Radio Record station not found. Check the link or paste a direct stream URL.")
            }
            if (station.stream.isEmpty()) {
                throw ResolveError("No audio stream found for this Radio Record station.")
            }
            return propose(
                PartialCandidate(
                    title = title.ifEmpty { station.title },
                    stream = station.stream,
                    icon = station.icon,
                    page = url,
                    hls = false,
                ),
            )
        }

        if (hostOf(url).contains("radio-browser.info")) {
            val match = ResolverConstants.UUID_RE.find(url)
            if (match != null) {
                val cand = radioBrowser.radioBrowserByUuid(match.value)
                if (cand != null) {
                    return ResolveResult.Candidates(listOf(cand.copy(title = title.ifEmpty { cand.title })))
                }
            }
            throw ResolveError("Could not parse radio-browser.info link")
        }

        if (hasExt(url, ResolverConstants.PLAYLIST_EXT)) return resolvePlaylist(url, title)
        if (hasExt(url, ResolverConstants.HLS_EXT)) {
            return propose(PartialCandidate(title = title, stream = url, page = url, hls = true))
        }
        if (hasExt(url, ResolverConstants.STREAM_EXT)) {
            return propose(PartialCandidate(title = title, stream = url, page = url))
        }

        val fetched = try {
            http.fetchBytes(url)
        } catch (err: HttpError) {
            throw ResolveError("Server returned HTTP ${err.code}")
        } catch (_: TimeoutError) {
            throw ResolveError("Site did not respond in time")
        } catch (err: Exception) {
            throw ResolveError("Could not open link: ${err.message ?: err}")
        }

        isBlocked(fetched.finalUrl)?.let { throw ResolveError(it) }

        val textHead = decodeText(fetched.raw.copyOfRange(0, minOf(fetched.raw.size, 8000)))
        var icyName = fetched.headers["icy-name"] ?: fetched.headers["ice-name"] ?: ""
        if (icyName.isEmpty()) {
            icyName = ResolverConstants.ICY_NAME_RE.find(textHead)?.groupValues?.get(1)?.trim().orEmpty()
        }
        val guessed = title.ifEmpty { icyName }

        if (isHlsText(textHead, fetched.contentType) || hasExt(fetched.finalUrl, ResolverConstants.HLS_EXT)) {
            return propose(PartialCandidate(title = guessed, stream = fetched.finalUrl, page = url, hls = true))
        }
        if (isPlaylistText(textHead, fetched.contentType, fetched.finalUrl)) {
            return resolvePlaylist(fetched.finalUrl, guessed)
        }
        if (isAudioType(fetched.contentType, fetched.headers)) {
            return propose(PartialCandidate(title = guessed, stream = fetched.finalUrl, page = url))
        }
        if (isHtmlType(fetched.contentType, fetched.raw)) {
            return resolveHtml(fetched.finalUrl, guessed, fetched.raw)
        }
        if (looksLikeStreamUrl(fetched.finalUrl) || looksLikeStreamUrl(url)) {
            return propose(PartialCandidate(title = guessed, stream = fetched.finalUrl, page = url))
        }
        throw ResolveError("Could not find an audio stream for this link")
    }

    suspend fun resolveInput(text: String, title: String = ""): ResolveResult {
        val input = text.trim()
        val givenTitle = title.trim()
        if (input.isEmpty()) throw ResolveError("Enter a URL or station name")
        if (looksLikeUrl(input)) return resolveUrl(input, givenTitle)

        val results = radioBrowser.radioBrowserSearch(input)
        if (results.isEmpty()) {
            throw ResolveError("Station not found. Try the exact name or a direct stream URL.")
        }
        return ResolveResult.Candidates(
            if (givenTitle.isNotEmpty()) results.map { it.copy(title = givenTitle) } else results,
        )
    }

    suspend fun confirmCandidate(cand: Candidate): Station = persist(cand)

    private data class PartialCandidate(
        val title: String? = null,
        val stream: String? = null,
        val icon: String? = null,
        val page: String? = null,
        val hls: Boolean = false,
        val country: String = "",
        val state: String = "",
        val language: String = "",
        val tags: String = "",
        val codec: String = "",
        val bitrate: Int = 0,
    )
}
