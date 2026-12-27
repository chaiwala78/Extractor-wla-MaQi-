/**
 * Dedicated TMDB API Client for MaQi Admin Studio.
 * Executes search & metadata queries directly from the client browser
 * to api.themoviedb.org to ensure ZERO load on the Cloudflare Worker!
 */

const DEFAULT_TMDB_API_KEY = "85001ae206a8948cfe17993b61dde595";
const TMDB_KEY_STORAGE = "maqi_admin_tmdb_api_key";
const TMDB_BASE_URL = "https://api.themoviedb.org/3";
export const TMDB_IMAGE_BASE = "https://image.tmdb.org/t/p";

export interface TmdbSearchResult {
  id: number;
  title: string;
  name?: string;
  overview: string;
  media_type: "movie" | "tv" | "person";
  poster_path: string | null;
  backdrop_path: string | null;
  release_date?: string;
  first_air_date?: string;
  vote_average: number;
  vote_count: number;
  genre_ids?: number[];
  popularity: number;
}

export function getTmdbApiKey(): string {
  if (typeof window === "undefined") return DEFAULT_TMDB_API_KEY;
  try {
    return localStorage.getItem(TMDB_KEY_STORAGE) || DEFAULT_TMDB_API_KEY;
  } catch {
    return DEFAULT_TMDB_API_KEY;
  }
}

export function setTmdbApiKey(key: string): void {
  if (typeof window === "undefined") return;
  try {
    if (key.trim()) {
      localStorage.setItem(TMDB_KEY_STORAGE, key.trim());
    } else {
      localStorage.removeItem(TMDB_KEY_STORAGE);
    }
  } catch {}
}

export function getTmdbImageUrl(path: string | null | undefined, size: "w300" | "w500" | "w780" | "original" = "w500"): string {
  if (!path) return "";
  if (path.startsWith("http")) return path;
  return `${TMDB_IMAGE_BASE}/${size}${path}`;
}

export async function searchTmdb(query: string, type: "all" | "movie" | "tv" = "all", page = 1): Promise<{ results: TmdbSearchResult[]; totalPages: number }> {
  if (!query.trim()) return { results: [], totalPages: 0 };
  const key = getTmdbApiKey();
  const endpoint = type === "all" ? "search/multi" : `search/${type}`;
  const url = `${TMDB_BASE_URL}/${endpoint}?api_key=${key}&query=${encodeURIComponent(query.trim())}&page=${page}&include_adult=false`;

  const res = await fetch(url);
  if (!res.ok) {
    throw new Error(`TMDB Error ${res.status}: ${res.statusText}`);
  }
  const data = await res.json();
  const filtered: TmdbSearchResult[] = (data.results || [])
    .filter((r: any) => r.media_type !== "person" && (r.title || r.name))
    .map((r: any) => ({
      id: r.id,
      title: r.title || r.name || "Untitled",
      overview: r.overview || "",
      media_type: r.media_type || (r.first_air_date ? "tv" : "movie"),
      poster_path: r.poster_path,
      backdrop_path: r.backdrop_path,
      release_date: r.release_date || r.first_air_date,
      vote_average: r.vote_average || 0,
      vote_count: r.vote_count || 0,
      popularity: r.popularity || 0,
    }));

  return {
    results: filtered,
    totalPages: data.total_pages || 1,
  };
}

export async function getTrendingTmdb(): Promise<TmdbSearchResult[]> {
  const key = getTmdbApiKey();
  const url = `${TMDB_BASE_URL}/trending/all/day?api_key=${key}`;
  const res = await fetch(url);
  if (!res.ok) return [];
  const data = await res.json();
  return (data.results || [])
    .filter((r: any) => r.media_type !== "person" && (r.title || r.name))
    .map((r: any) => ({
      id: r.id,
      title: r.title || r.name || "Untitled",
      overview: r.overview || "",
      media_type: r.media_type || (r.first_air_date ? "tv" : "movie"),
      poster_path: r.poster_path,
      backdrop_path: r.backdrop_path,
      release_date: r.release_date || r.first_air_date,
      vote_average: r.vote_average || 0,
      vote_count: r.vote_count || 0,
      popularity: r.popularity || 0,
    }));
}

export interface TmdbDetailedItem {
  id: number;
  title: string;
  overview: string;
  media_type: "movie" | "tv";
  poster_path: string | null;
  backdrop_path: string | null;
  release_date?: string;
  vote_average: number;
  genres: string[];
  runtime?: number;
  number_of_seasons?: number;
  number_of_episodes?: number;
  tagline?: string;
}

export async function getTmdbDetails(id: number, type: "movie" | "tv" = "movie"): Promise<TmdbDetailedItem | null> {
  const key = getTmdbApiKey();
  const url = `${TMDB_BASE_URL}/${type}/${id}?api_key=${key}`;
  try {
    const res = await fetch(url);
    if (!res.ok) return null;
    const data = await res.json();
    return {
      id: data.id,
      title: data.title || data.name || "Untitled",
      overview: data.overview || "",
      media_type: type,
      poster_path: data.poster_path,
      backdrop_path: data.backdrop_path,
      release_date: data.release_date || data.first_air_date,
      vote_average: data.vote_average || 0,
      genres: (data.genres || []).map((g: any) => g.name),
      runtime: data.runtime,
      number_of_seasons: data.number_of_seasons,
      number_of_episodes: data.number_of_episodes,
      tagline: data.tagline,
    };
  } catch {
    return null;
  }
}
