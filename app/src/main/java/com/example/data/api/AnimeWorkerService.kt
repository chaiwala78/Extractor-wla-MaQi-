package com.example.data.api

import com.example.data.model.anime.AnimeRawItem
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.Url

/**
 * Clean HTTP interface to communicate with the Anime Cloudflare Worker proxy & cache.
 */
interface AnimeWorkerService {

    /**
     * Fetches the complete anime catalog from the Cloudflare Worker API (Vault v2 encrypted or raw).
     * Supports ETag for bandwidth-saving 304 Not Modified responses.
     */
    @GET
    suspend fun getAnimeCatalog(
        @Url url: String,
        @Header("If-None-Match") ifNoneMatch: String? = null
    ): Response<ResponseBody>

    /**
     * Searches anime through worker if requested (optional remote query)
     */
    @GET
    suspend fun searchAnimeRemote(
        @Url url: String,
        @Query("q") query: String
    ): Response<List<AnimeRawItem>>

    /**
     * Fetches a single anime item by its ID from the worker
     */
    @GET
    suspend fun getAnimeById(
        @Url url: String
    ): Response<AnimeRawItem>
}
