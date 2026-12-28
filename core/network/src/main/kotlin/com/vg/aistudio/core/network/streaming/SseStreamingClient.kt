package com.vg.aistudio.core.network.streaming

import com.vg.aistudio.core.network.model.StreamChunk
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.sse.EventSource
import okhttp3.sse.EventSourceListener
import okhttp3.sse.EventSources
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Reusable Server-Sent Events (SSE) streaming client built on OkHttp.
 * Ready for Part 2 AI token streaming and GitHub Actions live logs.
 */
@Singleton
class SseStreamingClient @Inject constructor(
    private val okHttpClient: OkHttpClient
) {
    fun stream(url: String, headers: Map<String, String> = emptyMap()): Flow<StreamChunk> =
        callbackFlow {
            val requestBuilder = Request.Builder().url(url)
            headers.forEach { (key, value) -> requestBuilder.addHeader(key, value) }

            val listener = object : EventSourceListener() {
                override fun onEvent(
                    eventSource: EventSource,
                    id: String?,
                    type: String?,
                    data: String
                ) {
                    if (data == "[DONE]") {
                        trySend(StreamChunk(text = "", isDone = true))
                        close()
                    } else {
                        trySend(StreamChunk(text = data))
                    }
                }

                override fun onClosed(eventSource: EventSource) {
                    trySend(StreamChunk(text = "", isDone = true))
                    close()
                }

                override fun onFailure(
                    eventSource: EventSource,
                    t: Throwable?,
                    response: Response?
                ) {
                    trySend(
                        StreamChunk(
                            text = "",
                            isDone = true,
                            error = t?.message ?: "HTTP ${response?.code ?: -1}"
                        )
                    )
                    close()
                }
            }

            val eventSource = EventSources.createFactory(okHttpClient)
                .newEventSource(requestBuilder.build(), listener)

            awaitClose {
                eventSource.cancel()
            }
        }
}
