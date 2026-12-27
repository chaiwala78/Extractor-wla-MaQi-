import { createFileRoute } from "@tanstack/react-router";
import { useState, useEffect } from "react";
import {
  Search,
  Film,
  Tv,
  Star,
  Plus,
  Key,
  CheckCircle2,
  Copy,
  ExternalLink,
  Sparkles,
  Layers,
  Flame,
  Send,
} from "lucide-react";
import { PageHeader, Ready, Tag } from "@/components/admin/kit";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { pageHead } from "@/lib/head";
import { toast } from "sonner";
import {
  searchTmdb,
  getTrendingTmdb,
  getTmdbImageUrl,
  getTmdbApiKey,
  setTmdbApiKey,
  type TmdbSearchResult,
} from "@/services/tmdb-service";
import { mutate, uid, useAdmin } from "@/services/store";
import type { HeroBanner } from "@/services/types";
import { TelegramPostModal } from "@/components/admin/TelegramPostModal";

export const Route = createFileRoute("/tools")({
  head: pageHead(
    "TMDB Content Search",
    "Search TMDB directly using client-side dedicated API key with zero Cloudflare Worker load."
  ),
  component: TmdbImporterPage,
});

function TmdbImporterPage() {
  const adminState = useAdmin();
  const [query, setQuery] = useState("");
  const [filter, setFilter] = useState<"all" | "movie" | "tv">("all");
  const [results, setResults] = useState<TmdbSearchResult[]>([]);
  const [loading, setLoading] = useState(false);
  const [apiKeyInput, setApiKeyInput] = useState(getTmdbApiKey());
  const [showKeySetting, setShowKeySetting] = useState(false);
  const [selectedCollectionId, setSelectedCollectionId] = useState("");
  const [telegramModalOpen, setTelegramModalOpen] = useState(false);
  const [selectedForTelegram, setSelectedForTelegram] = useState<TmdbSearchResult | null>(null);

  const curatedCollections = adminState.draft?.curated || [];

  useEffect(() => {
    void handleSearch("Avengers");
    if (curatedCollections.length > 0 && !selectedCollectionId) {
      setSelectedCollectionId(curatedCollections[0].id);
    }
  }, []);

  async function handleSearch(q: string) {
    if (!q.trim()) {
      setLoading(true);
      try {
        const trend = await getTrendingTmdb();
        setResults(trend);
      } catch (err: any) {
        toast.error(`TMDB trending failed: ${err.message}`);
      } finally {
        setLoading(false);
      }
      return;
    }

    setLoading(true);
    try {
      const res = await searchTmdb(q);
      setResults(res.results);
    } catch (err: any) {
      toast.error(`TMDB Search failed: ${err.message}`);
    } finally {
      setLoading(false);
    }
  }

  function handleSaveApiKey() {
    setTmdbApiKey(apiKeyInput);
    setShowKeySetting(false);
    toast.success("Dedicated TMDB API Key updated! 🔑");
    void handleSearch(query || "Avengers");
  }

  function handleAddBanner(item: TmdbSearchResult) {
    const backdrop = item.backdrop_path ? getTmdbImageUrl(item.backdrop_path, "original") : "";
    const banner: HeroBanner = {
      id: `banner_${uid()}`,
      tmdbId: String(item.id),
      title: item.title,
      type: item.media_type === "tv" ? "series" : "movie",
      tagline: item.overview ? item.overview.slice(0, 140) + "..." : "Now streaming on MaQi",
      imageUrl: backdrop,
      clickUrl: "",
      enabled: true,
    };

    mutate("banners", (prev) => [banner, ...prev], "Added TMDB Banner", item.title);
    toast.success(`'${item.title}' added to Hero Banners! 🚀`);
  }

  function handleAddToCurated(item: TmdbSearchResult) {
    if (curatedCollections.length === 0) {
      toast.error("No Curated Collections exist. Create one in Sections first!");
      return;
    }
    const targetCol = curatedCollections.find((c) => c.id === selectedCollectionId) || curatedCollections[0];
    const idStr = String(item.id);
    if (targetCol.tmdbIds.includes(idStr)) {
      toast.info(`'${item.title}' is already in '${targetCol.name}'.`);
      return;
    }

    mutate(
      "curated",
      (prev) =>
        prev.map((c) =>
          c.id === targetCol.id ? { ...c, tmdbIds: [idStr, ...c.tmdbIds] } : c
        ),
      "Added title to Collection",
      item.title
    );
    toast.success(`'${item.title}' added to '${targetCol.name}'! 🎉`);
  }

  const filteredResults = results.filter((r) => {
    if (filter === "all") return true;
    return r.media_type === filter;
  });

  return (
    <>
      <PageHeader
        eyebrow="Content Hub"
        title="TMDB Live Search & Importer"
        action={
          <div className="flex items-center gap-2 flex-wrap">
            <Button
              size="sm"
              onClick={() => {
                setSelectedForTelegram(results[0] || null);
                setTelegramModalOpen(true);
              }}
              className="text-xs gap-1.5 bg-sky-600 hover:bg-sky-500 text-white font-semibold shadow-md shadow-sky-900/30 cursor-pointer"
            >
              <Send className="h-3.5 w-3.5" />
              Telegram Post Creator
            </Button>
            <Button
              size="sm"
              variant="outline"
              onClick={() => setShowKeySetting(!showKeySetting)}
              className="text-xs gap-1.5 border-primary/30 text-primary hover:bg-primary/10 cursor-pointer"
            >
              <Key className="h-3.5 w-3.5" />
              TMDB Key
            </Button>
          </div>
        }
      >
        Direct browser-to-TMDB search engine using your dedicated API key. <strong>0% load on Cloudflare Worker</strong>. Search any movie, anime, or series and import it in 1-click.
      </PageHeader>

      <Ready>
        <div className="space-y-6 pb-20">
          {/* DEDICATED KEY SETTINGS DRAWER / CARD */}
          {showKeySetting && (
            <div className="glass rounded-2xl p-4 border border-primary/40 bg-primary/5 space-y-3">
              <div className="flex items-center justify-between">
                <span className="text-xs font-semibold text-foreground flex items-center gap-1.5">
                  <Key className="h-3.5 w-3.5 text-primary" />
                  Your TMDB v3 API Key (Client-Side Search)
                </span>
                <span className="text-[10px] text-emerald-400 font-mono flex items-center gap-1">
                  <CheckCircle2 className="h-3 w-3" /> Zero Worker Load
                </span>
              </div>
              <p className="text-[11px] text-muted-foreground">
                All searches and image previews run directly in your browser against <code className="font-mono text-primary">api.themoviedb.org</code>.
              </p>
              <div className="flex gap-2">
                <Input
                  value={apiKeyInput}
                  onChange={(e) => setApiKeyInput(e.target.value)}
                  placeholder="Paste TMDB API Key..."
                  className="font-mono text-xs bg-neutral-900 border-white/10"
                />
                <Button size="sm" onClick={handleSaveApiKey} className="text-xs shrink-0">
                  Save Key
                </Button>
              </div>
            </div>
          )}

          {/* SEARCH & FILTERS BAR */}
          <div className="glass rounded-2xl p-4 border border-border/60 space-y-3">
            <form
              onSubmit={(e) => {
                e.preventDefault();
                void handleSearch(query);
              }}
              className="flex gap-2"
            >
              <div className="relative flex-1">
                <Search className="absolute left-3 top-1/2 -translate-y-1/2 h-4 w-4 text-muted-foreground" />
                <Input
                  value={query}
                  onChange={(e) => setQuery(e.target.value)}
                  placeholder="Search movies, anime, web series (e.g. Solo Leveling, Inception, Dark)..."
                  className="pl-9 h-10 text-xs bg-neutral-900 border-white/10"
                />
              </div>
              <Button type="submit" disabled={loading} className="h-10 text-xs px-4 font-semibold gap-1.5">
                <Search className="h-3.5 w-3.5" />
                {loading ? "Searching..." : "Search"}
              </Button>
              <Button
                type="button"
                variant="outline"
                onClick={() => {
                  setQuery("");
                  void handleSearch("");
                }}
                className="h-10 text-xs gap-1.5 border-white/10 hover:bg-secondary"
              >
                <Flame className="h-3.5 w-3.5 text-orange-400" />
                Trending
              </Button>
            </form>

            <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3 pt-1 border-t border-border/40">
              {/* FILTER BUTTONS */}
              <div className="flex items-center gap-1.5">
                <button
                  type="button"
                  onClick={() => setFilter("all")}
                  className={`py-1 px-3 rounded-lg text-xs font-medium transition-all ${
                    filter === "all" ? "bg-primary text-white" : "text-muted-foreground hover:text-foreground"
                  }`}
                >
                  All Titles ({results.length})
                </button>
                <button
                  type="button"
                  onClick={() => setFilter("movie")}
                  className={`py-1 px-3 rounded-lg text-xs font-medium transition-all ${
                    filter === "movie" ? "bg-primary text-white" : "text-muted-foreground hover:text-foreground"
                  }`}
                >
                  Movies
                </button>
                <button
                  type="button"
                  onClick={() => setFilter("tv")}
                  className={`py-1 px-3 rounded-lg text-xs font-medium transition-all ${
                    filter === "tv" ? "bg-primary text-white" : "text-muted-foreground hover:text-foreground"
                  }`}
                >
                  Series &amp; Anime
                </button>
              </div>

              {/* TARGET COLLECTION SELECTOR */}
              {curatedCollections.length > 0 && (
                <div className="flex items-center gap-2">
                  <span className="text-[11px] text-muted-foreground shrink-0 flex items-center gap-1">
                    <Layers className="h-3 w-3 text-primary" /> Target Shelf:
                  </span>
                  <select
                    value={selectedCollectionId}
                    onChange={(e) => setSelectedCollectionId(e.target.value)}
                    className="h-8 text-xs font-mono bg-neutral-900 border border-white/10 rounded-md px-2 text-foreground"
                  >
                    {curatedCollections.map((c) => (
                      <option key={c.id} value={c.id}>
                        {c.name}
                      </option>
                    ))}
                  </select>
                </div>
              )}
            </div>
          </div>

          {/* SEARCH RESULTS GRID */}
          {loading ? (
            <div className="py-20 text-center space-y-3">
              <div className="h-10 w-10 mx-auto rounded-full border-2 border-primary border-t-transparent animate-spin" />
              <p className="text-xs text-muted-foreground font-mono">Querying TMDB servers directly...</p>
            </div>
          ) : filteredResults.length > 0 ? (
            <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-4 gap-4">
              {filteredResults.map((item) => {
                const poster = getTmdbImageUrl(item.poster_path, "w500");
                const backdrop = getTmdbImageUrl(item.backdrop_path, "w780");
                const year = (item.release_date || item.first_air_date || "").slice(0, 4);

                return (
                  <div
                    key={item.id}
                    className="glass rounded-2xl overflow-hidden border border-border/60 hover:border-border transition-all flex flex-col group"
                  >
                    {/* BACKDROP / POSTER HEADER */}
                    <div className="relative aspect-[16/9] w-full bg-neutral-900 overflow-hidden">
                      {backdrop ? (
                        <img
                          src={backdrop}
                          alt={item.title}
                          className="h-full w-full object-cover group-hover:scale-105 transition-transform duration-300"
                          loading="lazy"
                        />
                      ) : (
                        <div className="h-full w-full flex items-center justify-center text-muted-foreground">
                          <Film className="h-8 w-8 opacity-40" />
                        </div>
                      )}

                      <div className="absolute inset-0 bg-gradient-to-t from-black via-black/30 to-transparent" />

                      {/* BADGES */}
                      <div className="absolute top-2 left-2 flex items-center gap-1.5">
                        <Tag tone="primary">{item.media_type.toUpperCase()}</Tag>
                        {item.vote_average > 0 && (
                          <span className="inline-flex items-center gap-1 rounded-full bg-black/60 backdrop-blur px-2 py-0.5 text-[10px] font-bold text-amber-400 border border-amber-400/30">
                            <Star className="h-2.5 w-2.5 fill-amber-400" />
                            {item.vote_average.toFixed(1)}
                          </span>
                        )}
                      </div>

                      <div className="absolute bottom-2 left-2 right-2 flex items-center justify-between">
                        <span className="font-mono text-[10px] text-neutral-300 bg-black/60 backdrop-blur px-2 py-0.5 rounded border border-white/10">
                          TMDB #{item.id}
                        </span>
                        {year && (
                          <span className="font-mono text-[10px] text-neutral-300 bg-black/60 backdrop-blur px-2 py-0.5 rounded border border-white/10">
                            {year}
                          </span>
                        )}
                      </div>
                    </div>

                    {/* CONTENT DETAILS */}
                    <div className="p-3.5 flex-1 flex flex-col justify-between space-y-3">
                      <div>
                        <p className="font-bold text-sm text-foreground line-clamp-1">{item.title}</p>
                        <p className="text-[11px] text-muted-foreground line-clamp-2 mt-1">
                          {item.overview || "No overview available."}
                        </p>
                      </div>

                      {/* ACTIONS */}
                      <div className="space-y-1.5 pt-1 border-t border-border/40">
                        <div className="grid grid-cols-2 gap-1.5">
                          <Button
                            size="sm"
                            onClick={() => handleAddBanner(item)}
                            className="h-8 text-[11px] gap-1 bg-red-600 hover:bg-red-700 text-white font-medium cursor-pointer"
                          >
                            <Sparkles className="h-3 w-3" />
                            To Banner
                          </Button>
                          <Button
                            size="sm"
                            variant="secondary"
                            onClick={() => handleAddToCurated(item)}
                            className="h-8 text-[11px] gap-1 hover:bg-muted font-medium cursor-pointer"
                          >
                            <Plus className="h-3 w-3" />
                            To Shelf
                          </Button>

                          {/* 1-TAP TELEGRAM POST CREATOR BUTTON */}
                          <Button
                            size="sm"
                            onClick={() => {
                              setSelectedForTelegram(item);
                              setTelegramModalOpen(true);
                            }}
                            className="h-8 text-[11px] gap-1.5 bg-sky-600 hover:bg-sky-500 text-white font-medium col-span-2 cursor-pointer shadow-sm shadow-sky-900/30"
                          >
                            <Send className="h-3 w-3" />
                            Telegram Post Creator
                          </Button>
                        </div>

                        <div className="flex items-center gap-1">
                          <Button
                            size="sm"
                            variant="ghost"
                            onClick={() => {
                              navigator.clipboard.writeText(String(item.id));
                              toast.success(`Copied TMDB ID #${item.id}`);
                            }}
                            className="h-6 text-[10px] text-muted-foreground hover:text-foreground flex-1"
                          >
                            <Copy className="h-2.5 w-2.5 mr-1" /> Copy ID
                          </Button>
                          {poster && (
                            <Button
                              size="sm"
                              variant="ghost"
                              onClick={() => {
                                navigator.clipboard.writeText(poster);
                                toast.success("Copied Poster image URL!");
                              }}
                              className="h-6 text-[10px] text-muted-foreground hover:text-foreground flex-1"
                            >
                              <ExternalLink className="h-2.5 w-2.5 mr-1" /> Copy Poster
                            </Button>
                          )}
                        </div>
                      </div>
                    </div>
                  </div>
                );
              })}
            </div>
          ) : (
            <div className="py-20 text-center space-y-2 glass rounded-2xl border border-border/60">
              <Search className="h-8 w-8 text-muted-foreground mx-auto opacity-50" />
              <p className="text-sm font-medium text-foreground">No matching titles found on TMDB</p>
              <p className="text-xs text-muted-foreground">Try searching with a different movie, series or anime title.</p>
            </div>
          )}
        </div>
      </Ready>

      {/* 📱 1-TAP TELEGRAM POST CREATOR MODAL */}
      <TelegramPostModal
        open={telegramModalOpen}
        onClose={() => setTelegramModalOpen(false)}
        initialItem={selectedForTelegram}
      />
    </>
  );
}
