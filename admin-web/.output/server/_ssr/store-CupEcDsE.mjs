import { i as __toESM } from "../_runtime.mjs";
import { u as require_react } from "../_libs/@floating-ui/react-dom+[...].mjs";
import { n as clsx, t as cva } from "../_libs/class-variance-authority+clsx.mjs";
import { t as twMerge } from "../_libs/tailwind-merge.mjs";
import { t as require_jsx_dev_runtime } from "../_libs/react.mjs";
import { I as Slot } from "../_libs/@radix-ui/react-alert-dialog+[...].mjs";
//#region node_modules/.nitro/vite/services/ssr/assets/store-CupEcDsE.js
var import_react = /* @__PURE__ */ __toESM(require_react());
var import_jsx_dev_runtime = require_jsx_dev_runtime();
function cn(...inputs) {
	return twMerge(clsx(inputs));
}
var _jsxFileName = "/app/applet/admin-web/src/components/ui/button.tsx";
var buttonVariants = cva("inline-flex items-center justify-center gap-2 whitespace-nowrap rounded-md text-sm font-medium cursor-pointer transition-colors focus-visible:outline-none focus-visible:ring-1 focus-visible:ring-ring disabled:pointer-events-none disabled:opacity-50 disabled:cursor-not-allowed [&_svg]:pointer-events-none [&_svg]:size-4 [&_svg]:shrink-0", {
	variants: {
		variant: {
			default: "bg-primary text-primary-foreground shadow hover:bg-primary/90",
			destructive: "bg-destructive text-destructive-foreground shadow-sm hover:bg-destructive/90",
			outline: "border border-input bg-background shadow-sm hover:bg-accent hover:text-accent-foreground",
			secondary: "bg-secondary text-secondary-foreground shadow-sm hover:bg-secondary/80",
			ghost: "hover:bg-accent hover:text-accent-foreground",
			link: "text-primary underline-offset-4 hover:underline"
		},
		size: {
			default: "h-9 px-4 py-2",
			sm: "h-8 rounded-md px-3 text-xs",
			lg: "h-10 rounded-md px-8",
			icon: "h-9 w-9"
		}
	},
	defaultVariants: {
		variant: "default",
		size: "default"
	}
});
var Button = import_react.forwardRef(({ className, variant, size, asChild = false, ...props }, ref) => {
	return /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(asChild ? Slot : "button", {
		className: cn(buttonVariants({
			variant,
			size,
			className
		})),
		ref,
		...props
	}, void 0, false, {
		fileName: _jsxFileName,
		lineNumber: 43,
		columnNumber: 7
	}, void 0);
});
Button.displayName = "Button";
var DEMO_DATA = {
	catalog: [
		{
			id: "c1",
			tmdbId: "demo-1001",
			title: "Ember Tide",
			type: "anime",
			visibility: "visible",
			year: "2024",
			overview: "A wandering swordswoman guards a coastal shrine.",
			imageKey: "poster-1"
		},
		{
			id: "c2",
			tmdbId: "demo-1002",
			title: "Night Ledger",
			type: "movie",
			visibility: "visible",
			year: "2023",
			overview: "A detective follows a paper trail through a rain-soaked city.",
			imageKey: "poster-2"
		},
		{
			id: "c3",
			tmdbId: "demo-1003",
			title: "The Estate",
			type: "series",
			visibility: "visible",
			year: "2025",
			overview: "Three generations, one tea estate in the hills.",
			imageKey: "poster-3"
		},
		{
			id: "c4",
			tmdbId: "demo-1004",
			title: "Iron Dune",
			type: "anime",
			visibility: "hidden",
			year: "2022",
			overview: "A buried machine wakes in the desert.",
			imageKey: "banner-1"
		}
	],
	curated: [{
		id: "l1",
		name: "Curated anime",
		description: "Hand-picked anime IDs",
		tmdbIds: ["demo-1001", "demo-1004"]
	}, {
		id: "l2",
		name: "Hindi-dubbed anime",
		description: "Anime with Hindi dub available",
		tmdbIds: ["demo-1001"]
	}],
	banners: [
		{
			id: "b1",
			tmdbId: "demo-1004",
			title: "Iron Dune",
			type: "anime",
			tagline: "The machine remembers.",
			enabled: true,
			imageKey: "banner-1"
		},
		{
			id: "b2",
			tmdbId: "demo-1003",
			title: "The Estate",
			type: "series",
			tagline: "New season streaming now.",
			enabled: true,
			imageKey: "poster-3"
		},
		{
			id: "b3",
			tmdbId: "demo-1002",
			title: "Night Ledger",
			type: "movie",
			tagline: "Every debt gets paid.",
			enabled: false,
			imageKey: "poster-2"
		}
	],
	sections: [
		{
			id: "s1",
			key: "demo_trending",
			title: "Trending (demo)",
			enabled: true,
			config: {
				itemLimit: 20,
				source: "trending"
			}
		},
		{
			id: "s2",
			key: "demo_anime",
			title: "Anime (demo)",
			enabled: true,
			config: {
				itemLimit: 20,
				source: "curated:l1"
			}
		},
		{
			id: "s3",
			key: "demo_hindi",
			title: "Hindi Dubbed (demo)",
			enabled: true,
			config: {
				itemLimit: 15,
				source: "curated:l2"
			}
		},
		{
			id: "s4",
			key: "demo_series",
			title: "Web Series (demo)",
			enabled: false,
			config: {
				itemLimit: 20,
				source: "type:series"
			}
		}
	],
	providers: [
		{
			id: "p1",
			name: "Provider A (demo)",
			movieTemplate: "https://provider-a.example/embed/movie/{tmdbId}",
			tvTemplate: "https://provider-a.example/embed/tv/{tmdbId}/{season}/{episode}",
			enabled: true
		},
		{
			id: "p2",
			name: "Provider B (demo)",
			movieTemplate: "https://provider-b.example/m?id={tmdbId}",
			tvTemplate: "https://provider-b.example/tv?id={tmdbId}&s={season}&e={episode}",
			enabled: true
		},
		{
			id: "p3",
			name: "Provider C (demo)",
			movieTemplate: "https://provider-c.example/v/{tmdbId}",
			tvTemplate: "",
			enabled: false
		}
	],
	admins: [{
		email: "owner@demo.invalid",
		role: "owner",
		addedAt: "2026-01-04"
	}, {
		email: "editor@demo.invalid",
		role: "editor",
		addedAt: "2026-06-18"
	}]
};
var WORKER_BASE = "https://modi.aabito986f.workers.dev";
var AUTH_TOKEN = "maqi_sec_786_auth_gate_v1";
var adminService = {
	mode: "live",
	async load() {
		try {
			const res = await fetch(`${WORKER_BASE}/api/config`, { headers: { "X-Maqi-App-Token": AUTH_TOKEN } });
			if (!res.ok) throw new Error(`Worker returned ${res.status}: ${res.statusText}`);
			const json = await res.json();
			const providers = [];
			if (json.streaming_servers && typeof json.streaming_servers === "object") for (const [key, srv] of Object.entries(json.streaming_servers)) providers.push({
				id: srv.id || key,
				name: srv.name || key,
				movieTemplate: (srv.movie_template || srv.movie || "").replaceAll("{id}", "{tmdbId}"),
				tvTemplate: (srv.tv_template || srv.tv || "").replaceAll("{id}", "{tmdbId}"),
				enabled: srv.enabled !== false
			});
			const sections = (json.home_sections || []).map((sec, idx) => ({
				id: sec.id || `sec_${idx}`,
				key: sec.id || `key_${idx}`,
				title: sec.title || `Section ${idx + 1}`,
				enabled: sec.enabled !== false,
				badge: sec.badge || "",
				card_type: sec.card_type || "STANDARD",
				config: {
					itemLimit: sec.limit || 20,
					source: sec.endpoint || "trending"
				}
			}));
			const curated = (json.curated_collections || []).map((col, idx) => ({
				id: col.id || `col_${idx}`,
				name: col.title || col.name || `Collection ${idx + 1}`,
				description: col.subtitle || "",
				badge: col.badge || "",
				bannerImage: col.banner_image || "",
				themeColor: col.theme_color || "#E50914",
				enabled: col.enabled !== false,
				tmdbIds: (col.items || []).map((item) => String(item.tmdb_id || item.id))
			}));
			const banners = (json.hero_items || []).map((item, idx) => ({
				id: `banner_${item.tmdb_id || idx}`,
				tmdbId: String(item.tmdb_id || ""),
				title: item.title || "",
				type: item.media_type === "tv" ? "series" : "movie",
				tagline: item.subtitle || "",
				enabled: item.is_active !== false
			}));
			return {
				catalog: DEMO_DATA.catalog,
				curated: curated.length > 0 ? curated : DEMO_DATA.curated,
				banners: banners.length > 0 ? banners : DEMO_DATA.banners,
				sections: sections.length > 0 ? sections : DEMO_DATA.sections,
				providers: providers.length > 0 ? providers : DEMO_DATA.providers,
				admins: [{
					email: "aabito986f@gmail.com",
					role: "owner",
					addedAt: (/* @__PURE__ */ new Date()).toISOString().slice(0, 10)
				}]
			};
		} catch (err) {
			console.warn("Failed to load live config from worker, falling back to cached demo data:", err);
			return structuredClone(DEMO_DATA);
		}
	},
	async publish(data) {
		try {
			const streaming_servers = {};
			for (const p of data.providers) {
				if (!p.enabled) continue;
				const upper = p.id.toUpperCase();
				streaming_servers[upper] = {
					id: upper,
					name: p.name,
					movie_template: p.movieTemplate.replaceAll("{tmdbId}", "{id}"),
					tv_template: p.tvTemplate.replaceAll("{tmdbId}", "{id}"),
					category: "Fast",
					badge: "HD"
				};
			}
			const payload = {
				streaming_servers,
				home_sections: data.sections.map((s) => ({
					id: s.key || s.id,
					title: s.title,
					endpoint: s.config.source,
					badge: s.badge ? s.badge.trim() : null,
					card_type: s.card_type || "STANDARD",
					enabled: s.enabled
				})),
				curated_collections: data.curated.map((c) => ({
					id: c.id,
					title: c.name,
					subtitle: c.description || "",
					badge: c.badge || "",
					banner_image: c.bannerImage || "",
					theme_color: c.themeColor || "#E50914",
					enabled: c.enabled !== false,
					items: c.tmdbIds.map((id, idx) => ({
						tmdb_id: parseInt(id.trim(), 10) || 0,
						media_type: "movie",
						type: "movie",
						custom_badge: `RANK #${idx + 1}`
					}))
				})),
				hero_items: data.banners.map((b) => ({
					type: "tmdb",
					tmdb_id: parseInt(b.tmdbId, 10) || 0,
					title: b.title,
					subtitle: b.tagline,
					media_type: b.type === "series" ? "tv" : "movie",
					is_active: b.enabled
				}))
			};
			const res = await fetch(`${WORKER_BASE}/api/admin/config`, {
				method: "POST",
				headers: {
					"Content-Type": "application/json",
					"X-Maqi-App-Token": AUTH_TOKEN
				},
				body: JSON.stringify(payload)
			});
			if (!res.ok) {
				const text = await res.text();
				return {
					status: "error",
					message: `Worker error ${res.status}: ${text}`
				};
			}
			return {
				status: "confirmed",
				at: (/* @__PURE__ */ new Date()).toISOString()
			};
		} catch (err) {
			return {
				status: "error",
				message: err instanceof Error ? err.message : "Publish failed"
			};
		}
	}
};
var LS_KEY = "maqi-admin-demo-v1";
var INITIAL = {
	status: "idle",
	draft: null,
	published: null,
	log: []
};
var state = INITIAL;
var listeners = /* @__PURE__ */ new Set();
function set(next) {
	state = {
		...state,
		...next
	};
	if (typeof window !== "undefined" && state.draft) localStorage.setItem(LS_KEY, JSON.stringify({
		draft: state.draft,
		published: state.published,
		log: state.log
	}));
	listeners.forEach((l) => l());
}
function useAdmin() {
	return (0, import_react.useSyncExternalStore)((l) => (listeners.add(l), () => listeners.delete(l)), () => state, () => INITIAL);
}
var uid = () => Math.random().toString(36).slice(2, 10);
async function loadAdmin() {
	if (state.status === "loading" || state.status === "ready") return;
	set({ status: "loading" });
	try {
		const saved = localStorage.getItem(LS_KEY);
		if (saved && adminService.mode === "demo") {
			const p = JSON.parse(saved);
			set({
				status: "ready",
				draft: p.draft,
				published: p.published,
				log: p.log ?? []
			});
			return;
		}
		const data = await adminService.load();
		set({
			status: "ready",
			draft: data,
			published: structuredClone(data)
		});
	} catch (e) {
		set({
			status: "error",
			error: e instanceof Error ? e.message : "Failed to load"
		});
	}
}
function mutate(key, fn, action, target) {
	if (!state.draft) return;
	set({
		draft: {
			...state.draft,
			[key]: fn(structuredClone(state.draft[key]))
		},
		log: [{
			id: uid(),
			at: (/* @__PURE__ */ new Date()).toISOString(),
			action,
			target
		}, ...state.log].slice(0, 200)
	});
}
function changedKeys(s) {
	if (!s.draft || !s.published) return [];
	return Object.keys(s.draft).filter((k) => JSON.stringify(s.draft[k]) !== JSON.stringify(s.published[k]));
}
function discardDraft() {
	if (!state.published) return;
	set({ draft: structuredClone(state.published) });
}
async function publishDraft() {
	if (!state.draft) return {
		status: "error",
		message: "Nothing loaded"
	};
	const res = await adminService.publish(state.draft);
	if (res.status === "confirmed" || res.status === "demo") {
		const entry = {
			id: uid(),
			at: (/* @__PURE__ */ new Date()).toISOString(),
			action: res.status === "demo" ? "Demo publish (not sent)" : "Published",
			target: "All changes"
		};
		set({
			published: structuredClone(state.draft),
			log: [entry, ...state.log]
		});
	}
	return res;
}
function resetDemo() {
	localStorage.removeItem(LS_KEY);
	state = {
		status: "idle",
		draft: null,
		published: null,
		log: []
	};
	loadAdmin();
}
function move(arr, i, dir) {
	const j = i + dir;
	if (j < 0 || j >= arr.length) return arr;
	const a = [...arr];
	[a[i], a[j]] = [a[j], a[i]];
	return a;
}
function buildUrl(tpl, v) {
	return tpl.replaceAll("{tmdbId}", encodeURIComponent(v.tmdbId)).replaceAll("{season}", encodeURIComponent(v.season ?? "")).replaceAll("{episode}", encodeURIComponent(v.episode ?? ""));
}
//#endregion
export { changedKeys as a, loadAdmin as c, publishDraft as d, resetDemo as f, buttonVariants as i, move as l, useAdmin as m, adminService as n, cn as o, uid as p, buildUrl as r, discardDraft as s, Button as t, mutate as u };
