import { useState, useEffect } from "react";
import {
  Search,
  Plus,
  Copy,
  ExternalLink,
  Film,
  Tv,
  Star,
  Check,
  GalleryHorizontal,
  FolderPlus,
  Loader2,
  Sparkles,
  ArrowLeft,
  X,
  Flame,
  Send,
} from "lucide-react";
import { toast } from "sonner";
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogHeader,
  DialogTitle,
} from "@/components/ui/dialog";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import {
  searchTmdb,
  getTrendingTmdb,
  getTmdbImageUrl,
  type TmdbSearchResult,
} from "@/services/tmdb-service";
import { mutate, uid, useAdmin } from "@/services/store";
import type { HeroBanner } from "@/services/types";
import { useBackHandler } from "@/lib/useBackHandler";
import { TelegramPostModal } from "@/components/admin/TelegramPostModal";

interface TmdbSearchModalProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  target?: "banner" | "curated" | "any";
  onSelect?: (item: TmdbSearchResult) => void;
  defaultQuery?: string;
}

export function TmdbSearchModal({
  open,
  onOpenChange,
  target = "any",
  onSelect,
  defaultQuery = "",
}: TmdbSearchModalProps) {
  const adminState = useAdmin();
  const [query, setQuery] = useState(defaultQuery);
  const [results, setResults] = useState<TmdbSearchResult[]>([]);
  const [loading, setLoading] = useState(false);
  const [typeFilter, setTypeFilter] = useState<"all" | "movie" | "tv">("all");
  const [selectedCollectionId, setSelectedCollectionId] = useState<string>("");
  const [copiedId, setCopiedId] = useState<number | null>(null);

  // Telegram modal integration from search
  const [telegramItem, setTelegramItem] = useState<TmdbSearchResult | null>(null);
  const [telegramOpen, setTelegramOpen] = useState(false);

  // 📱 Mobile Back Button and Gesture Support
  useBackHandler(open, () => onOpenChange(false), "tmdb_search_modal");

  useEffect(() => {
    if (open) {
      if (defaultQuery) {
        setQuery(defaultQuery);
        void handleSearch(defaultQuery, typeFilter);
      } else {
        void loadTrending();
      }
    }
  }, [open, defaultQuery]);

  async function loadTrending() {
    setLoading(true);
    try {
      const data = await getTrendingTmdb();
      setResults(data);
    } catch {
      // ignore
    } finally {
      setLoading(false);
    }
  }

  async function handleSearch(q: string, type: "all" | "movie" | "tv") {
    if (!q.trim()) {
      void loadTrending();
      return;
    }
    setLoading(true);
    try {
      const res = await searchTmdb(q, type);
      setResults(res.results);
    } catch (err: any) {
      toast.error(`TMDB Search failed: ${err.message}`);
    } finally {
      setLoading(false);
    }
  }

  function handleAddToBanners(item: TmdbSearchResult) {
    const backdrop = item.backdrop_path
      ? getTmdbImageUrl(item.backdrop_path, "original")
      : "";
    const banner: HeroBanner = {
      id: `banner_${uid()}`,
      tmdbId: String(item.id),
      title: item.title,
      type: item.media_type === "tv" ? "series" : "movie",
      tagline: item.overview
        ? item.overview.slice(0, 140) + "..."
        : "Now streaming on MaQi",
      imageUrl: backdrop,
      clickUrl: "",
      enabled: true,
    };

    mutate(
      "banners",
      (prev) => [banner, ...prev],
      "Added TMDB Banner",
      item.title
    );
    toast.success(`'${item.title}' added to Hero Banners! 🚀`);
    onSelect?.(item);
    onOpenChange(false);
  }

  function handleAddToCurated(item: TmdbSearchResult, collectionId?: string) {
    const collections = adminState.draft?.curated || [];
    if (collections.length === 0) {
      toast.error("No Curated Collections found. Create one first in Sections!");
      return;
    }

    const targetCol = collectionId
      ? collections.find((c) => c.id === collectionId)
      : collections[0];

    if (!targetCol) {
      toast.error("Please select a valid collection.");
      return;
    }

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

    toast.success(
      `Added '${item.title}' (TMDB #${item.id}) to '${targetCol.name}'! 🎉`
    );
    onSelect?.(item);
  }

  function copyId(id: number) {
    navigator.clipboard.writeText(String(id));
    setCopiedId(id);
    toast.success(`TMDB ID #${id} copied to clipboard! 📋`);
    setTimeout(() => setCopiedId(null), 2000);
  }

  const collections = adminState.draft?.curated || [];

  return (
    <>
      <Dialog open={open} onOpenChange={onOpenChange}>
        <DialogContent className="fixed inset-0 sm:inset-auto sm:top-1/2 sm:left-1/2 sm:-translate-x-1/2 sm:-translate-y-1/2 w-full h-full sm:h-[90vh] sm:max-w-2xl sm:rounded-3xl border-0 sm:border border-white/10 bg-[#0B0E14] text-foreground p-0 flex flex-col overflow-hidden shadow-2xl">
          {/* 📱 MOBILE-FIRST NATIVE APP HEADER */}
          <div className="p-3.5 sm:p-4 border-b border-white/5 bg-[#12161f] flex items-center justify-between shrink-0">
            <div className="flex items-center gap-2.5">
              {/* Back Button (44px touch target) */}
              <button
                type="button"
                onClick={() => onOpenChange(false)}
                aria-label="Back"
                className="flex h-10 w-10 items-center justify-center rounded-xl bg-white/5 hover:bg-white/10 text-neutral-200 border border-white/10 transition active:scale-95 cursor-pointer"
              >
                <ArrowLeft className="h-5 w-5" />
              </button>

              <div>
                <h2 className="text-sm sm:text-base font-bold text-white flex items-center gap-2">
                  TMDB Live Search
                  <span className="text-[9px] font-mono font-medium px-2 py-0.5 rounded-full bg-emerald-500/10 text-emerald-400 border border-emerald-500/20">
                    Fast v3 API
                  </span>
                </h2>
                <p className="text-[11px] text-neutral-400">
                  Search &amp; import directly into Banners or Shelves
                </p>
              </div>
            </div>

            {/* Right Close Button */}
            <button
              type="button"
              onClick={() => onOpenChange(false)}
              className="flex h-9 w-9 items-center justify-center rounded-xl text-neutral-400 hover:text-white hover:bg-white/5 transition"
            >
              <X className="h-5 w-5" />
            </button>
          </div>

          {/* STICKY SEARCH & FILTER CONTROLS */}
          <div className="p-3 sm:p-4 pb-2 space-y-2.5 bg-[#0B0E14] border-b border-white/5 shrink-0">
            {/* Search Input with Clear Button */}
            <div className="relative">
              <Search className="h-4 w-4 text-muted-foreground absolute left-3.5 top-3" />
              <Input
                type="text"
                placeholder="Search movies, series or anime (e.g. Stree 2, Pushpa 2, Solo Leveling)..."
                value={query}
                onChange={(e) => {
                  setQuery(e.target.value);
                  void handleSearch(e.target.value, typeFilter);
                }}
                className="h-10 pl-10 pr-16 text-xs bg-neutral-900 border-white/10 text-white placeholder:text-neutral-500 rounded-xl font-sans"
              />
              <div className="absolute right-2 top-2 flex items-center gap-1">
                {query && (
                  <button
                    type="button"
                    onClick={() => {
                      setQuery("");
                      void loadTrending();
                    }}
                    className="h-6 w-6 rounded-md flex items-center justify-center text-neutral-400 hover:text-white hover:bg-white/10"
                  >
                    <X className="h-3.5 w-3.5" />
                  </button>
                )}
                {loading && (
                  <Loader2 className="h-4 w-4 text-primary animate-spin" />
                )}
              </div>
            </div>

            {/* Filter Pills & Shelf Dropdown */}
            <div className="flex items-center justify-between gap-2 overflow-x-auto no-scrollbar pb-0.5">
              <div className="flex items-center gap-1.5 shrink-0">
                <button
                  type="button"
                  onClick={() => {
                    setQuery("");
                    void loadTrending();
                  }}
                  className="px-2.5 py-1.5 rounded-lg text-xs font-semibold bg-orange-500/10 text-orange-400 border border-orange-500/30 flex items-center gap-1 cursor-pointer"
                >
                  <Flame className="h-3 w-3" /> Trending
                </button>

                {(["all", "movie", "tv"] as const).map((t) => (
                  <button
                    key={t}
                    type="button"
                    onClick={() => {
                      setTypeFilter(t);
                      void handleSearch(query, t);
                    }}
                    className={`px-3 py-1.5 rounded-lg text-xs font-semibold transition cursor-pointer border ${
                      typeFilter === t
                        ? "bg-primary text-white border-primary shadow-sm"
                        : "bg-neutral-900 text-muted-foreground border-white/5 hover:text-foreground"
                    }`}
                  >
                    {t === "all"
                      ? "All"
                      : t === "movie"
                      ? "Movies"
                      : "Series"}
                  </button>
                ))}
              </div>

              {collections.length > 0 && (
                <div className="flex items-center gap-1 text-xs shrink-0 bg-neutral-900 border border-white/10 rounded-xl px-2 py-1">
                  <span className="text-[10px] text-muted-foreground">Shelf:</span>
                  <select
                    value={selectedCollectionId || collections[0]?.id}
                    onChange={(e) => setSelectedCollectionId(e.target.value)}
                    className="bg-transparent text-xs text-white focus:outline-none cursor-pointer max-w-[130px] truncate"
                  >
                    {collections.map((c) => (
                      <option key={c.id} value={c.id} className="bg-neutral-900">
                        {c.name}
                      </option>
                    ))}
                  </select>
                </div>
              )}
            </div>
          </div>

          {/* MOVIE RESULTS SCROLL LIST */}
          <div className="flex-1 overflow-y-auto p-3 sm:p-4 space-y-3 overscroll-contain">
            {loading && results.length === 0 ? (
              <div className="py-20 text-center text-xs text-muted-foreground flex flex-col items-center justify-center gap-2">
                <Loader2 className="h-7 w-7 text-primary animate-spin" />
                <span className="font-medium">Querying official TMDB database...</span>
              </div>
            ) : results.length === 0 ? (
              <div className="py-20 text-center text-xs text-muted-foreground border border-dashed border-white/10 rounded-2xl p-6">
                No titles found for &quot;{query}&quot;. Try a different spelling or keyword.
              </div>
            ) : (
              results.map((item) => {
                const poster = getTmdbImageUrl(item.poster_path, "w300");
                const year = item.release_date?.slice(0, 4) || "";

                return (
                  <div
                    key={`${item.media_type}_${item.id}`}
                    className="p-3 rounded-2xl border border-white/5 bg-[#12161f] hover:border-white/10 transition-all flex flex-col gap-3 shadow-md"
                  >
                    {/* Top Row: Poster + Info */}
                    <div className="flex items-start gap-3">
                      {/* Poster */}
                      <div className="h-24 w-16 sm:h-28 sm:w-20 rounded-xl overflow-hidden bg-neutral-950 shrink-0 border border-white/10 shadow-sm relative">
                        {poster ? (
                          <img
                            src={poster}
                            alt={item.title}
                            className="h-full w-full object-cover"
                            loading="lazy"
                          />
                        ) : (
                          <div className="h-full w-full flex items-center justify-center text-neutral-600">
                            <Film className="h-6 w-6" />
                          </div>
                        )}
                        <span className="absolute bottom-1 right-1 text-[9px] font-mono px-1 rounded bg-black/70 text-neutral-300">
                          {item.media_type.toUpperCase()}
                        </span>
                      </div>

                      {/* Info & Storyline */}
                      <div className="min-w-0 flex-1 space-y-1">
                        <div className="flex items-center gap-1.5 flex-wrap">
                          <h3 className="font-bold text-sm text-white truncate max-w-[200px] sm:max-w-sm">
                            {item.title}
                          </h3>
                          {year && (
                            <span className="text-xs font-mono text-neutral-400">
                              ({year})
                            </span>
                          )}
                        </div>

                        {/* Badges: Rating + TMDB ID */}
                        <div className="flex items-center gap-2 pt-0.5">
                          {item.vote_average > 0 && (
                            <span className="inline-flex items-center gap-1 text-[11px] font-bold text-amber-400 bg-amber-500/10 px-1.5 py-0.5 rounded border border-amber-500/20">
                              <Star className="h-2.5 w-2.5 fill-amber-400" />
                              {item.vote_average.toFixed(1)}
                            </span>
                          )}

                          <button
                            type="button"
                            onClick={() => copyId(item.id)}
                            className="inline-flex items-center gap-1 font-mono text-[10px] text-neutral-400 bg-white/5 hover:bg-white/10 px-1.5 py-0.5 rounded border border-white/5 transition"
                            title="Copy TMDB ID"
                          >
                            <span>#{item.id}</span>
                            {copiedId === item.id ? (
                              <Check className="h-2.5 w-2.5 text-emerald-400" />
                            ) : (
                              <Copy className="h-2.5 w-2.5" />
                            )}
                          </button>
                        </div>

                        {/* Storyline (Clean 2 lines) */}
                        <p className="text-[11px] text-neutral-400 line-clamp-2 leading-relaxed pt-0.5">
                          {item.overview || "No overview available on TMDB."}
                        </p>
                      </div>
                    </div>

                    {/* Action Buttons Row (Thumb-Friendly Height >= 38px) */}
                    <div className="grid grid-cols-3 gap-1.5 pt-1 border-t border-white/5">
                      {/* Add to Banner */}
                      <Button
                        type="button"
                        size="sm"
                        onClick={() => handleAddToBanners(item)}
                        className="h-9 text-[11px] font-semibold bg-red-600 hover:bg-red-500 text-white rounded-xl gap-1 shadow-sm active:scale-95 transition cursor-pointer"
                      >
                        <GalleryHorizontal className="h-3 w-3" />
                        To Banner
                      </Button>

                      {/* Add to Shelf / Collection */}
                      <Button
                        type="button"
                        size="sm"
                        variant="secondary"
                        onClick={() =>
                          handleAddToCurated(item, selectedCollectionId)
                        }
                        className="h-9 text-[11px] font-semibold bg-neutral-800 hover:bg-neutral-700 text-neutral-200 border border-white/5 rounded-xl gap-1 active:scale-95 transition cursor-pointer"
                      >
                        <FolderPlus className="h-3 w-3 text-amber-400" />
                        To Shelf
                      </Button>

                      {/* 1-Tap Telegram Post Creator */}
                      <Button
                        type="button"
                        size="sm"
                        onClick={() => {
                          setTelegramItem(item);
                          setTelegramOpen(true);
                        }}
                        className="h-9 text-[11px] font-semibold bg-sky-600 hover:bg-sky-500 text-white rounded-xl gap-1 shadow-sm active:scale-95 transition cursor-pointer"
                      >
                        <Send className="h-3 w-3" />
                        Telegram
                      </Button>
                    </div>
                  </div>
                );
              })
            )}
          </div>
        </DialogContent>
      </Dialog>

      {/* INTEGRATED TELEGRAM POST CREATOR MODAL */}
      <TelegramPostModal
        open={telegramOpen}
        onClose={() => setTelegramOpen(false)}
        initialItem={telegramItem}
      />
    </>
  );
}
