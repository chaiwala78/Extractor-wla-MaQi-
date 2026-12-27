import { i as __toESM } from "../_runtime.mjs";
import { u as require_react } from "../_libs/@floating-ui/react-dom+[...].mjs";
import { t as require_jsx_dev_runtime } from "../_libs/react.mjs";
import { l as move, m as useAdmin, p as uid, r as buildUrl, t as Button, u as mutate } from "./store-CupEcDsE.mjs";
import { b as Pencil, y as Plus } from "../_libs/lucide-react.mjs";
import { a as PageHeader, c as Tag, i as OrderButtons, n as Empty, r as Field, s as Ready, t as ConfirmDelete } from "./kit-D9Bfy9_N.mjs";
import { t as Input } from "./input-PjV2CE9X.mjs";
import { t as Switch } from "./switch-DSIRs_3L.mjs";
import { n as toast } from "../_libs/sonner.mjs";
import { a as SheetTitle, i as SheetHeader, n as SheetContent, r as SheetDescription, t as Sheet } from "./sheet-C5bJVghZ.mjs";
//#region node_modules/.nitro/vite/services/ssr/assets/providers-CJaB70s2.js
var import_react = /* @__PURE__ */ __toESM(require_react());
var import_jsx_dev_runtime = require_jsx_dev_runtime();
var _jsxFileName = "/app/applet/admin-web/src/routes/providers.tsx?tsr-split=component";
function ProvidersPage() {
	const s = useAdmin();
	const [editing, setEditing] = (0, import_react.useState)(null);
	return /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(import_jsx_dev_runtime.Fragment, { children: [
		/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(PageHeader, {
			eyebrow: "Playback",
			title: "Streaming Providers",
			action: /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Button, {
				onClick: () => setEditing({
					id: uid(),
					name: "",
					movieTemplate: "",
					tvTemplate: "",
					enabled: false
				}),
				children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Plus, { className: "h-4 w-4" }, void 0, false, {
					fileName: _jsxFileName,
					lineNumber: 20,
					columnNumber: 9
				}, this), " Add"]
			}, void 0, true, {
				fileName: _jsxFileName,
				lineNumber: 14,
				columnNumber: 74
			}, this),
			children: "List order is priority (top = first tried). Only templates are managed here — playback, ad-blocking and history in the app stay as they are."
		}, void 0, false, {
			fileName: _jsxFileName,
			lineNumber: 14,
			columnNumber: 7
		}, this),
		/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Ready, { children: s.draft?.providers.length ? /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("ul", {
			className: "space-y-2",
			children: s.draft.providers.map((p, i, arr) => /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("li", {
				className: "flex items-start gap-3 glass rounded-2xl p-3",
				children: [
					/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(OrderButtons, {
						index: i,
						length: arr.length,
						onMove: (d) => mutate("providers", (a) => move(a, i, d), "Changed priority", p.name)
					}, void 0, false, {
						fileName: _jsxFileName,
						lineNumber: 26,
						columnNumber: 17
					}, this),
					/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
						className: "min-w-0 flex-1",
						children: [
							/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
								className: "flex items-center gap-2",
								children: [
									/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("span", {
										className: "font-mono text-xs text-muted-foreground",
										children: ["#", i + 1]
									}, void 0, true, {
										fileName: _jsxFileName,
										lineNumber: 28,
										columnNumber: 60
									}, this),
									/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("p", {
										className: "truncate text-sm font-medium",
										children: p.name
									}, void 0, false, {
										fileName: _jsxFileName,
										lineNumber: 28,
										columnNumber: 133
									}, this),
									!p.tvTemplate && /* @__PURE__ */ (void 0)(Tag, {
										tone: "warning",
										children: "movie only"
									}, void 0, false, {
										fileName: _jsxFileName,
										lineNumber: 28,
										columnNumber: 207
									}, this)
								]
							}, void 0, true, {
								fileName: _jsxFileName,
								lineNumber: 28,
								columnNumber: 19
							}, this),
							/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("p", {
								className: "mt-1 break-all font-mono text-[11px] text-muted-foreground",
								children: p.movieTemplate
							}, void 0, false, {
								fileName: _jsxFileName,
								lineNumber: 29,
								columnNumber: 19
							}, this),
							p.tvTemplate && /* @__PURE__ */ (void 0)("p", {
								className: "break-all font-mono text-[11px] text-muted-foreground",
								children: p.tvTemplate
							}, void 0, false, {
								fileName: _jsxFileName,
								lineNumber: 30,
								columnNumber: 36
							}, this)
						]
					}, void 0, true, {
						fileName: _jsxFileName,
						lineNumber: 27,
						columnNumber: 17
					}, this),
					/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Switch, {
						checked: p.enabled,
						"aria-label": "Enabled",
						onCheckedChange: (v) => mutate("providers", (a) => a.map((x) => x.id === p.id ? {
							...x,
							enabled: v
						} : x), v ? "Enabled provider" : "Disabled provider", p.name)
					}, void 0, false, {
						fileName: _jsxFileName,
						lineNumber: 32,
						columnNumber: 17
					}, this),
					/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
						className: "flex flex-col",
						children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Button, {
							variant: "ghost",
							size: "icon",
							className: "h-8 w-8",
							"aria-label": "Edit",
							onClick: () => setEditing(p),
							children: /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Pencil, { className: "h-4 w-4" }, void 0, false, {
								fileName: _jsxFileName,
								lineNumber: 37,
								columnNumber: 123
							}, this)
						}, void 0, false, {
							fileName: _jsxFileName,
							lineNumber: 37,
							columnNumber: 19
						}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(ConfirmDelete, {
							what: p.name,
							onConfirm: () => mutate("providers", (a) => a.filter((x) => x.id !== p.id), "Removed provider", p.name)
						}, void 0, false, {
							fileName: _jsxFileName,
							lineNumber: 38,
							columnNumber: 19
						}, this)]
					}, void 0, true, {
						fileName: _jsxFileName,
						lineNumber: 36,
						columnNumber: 17
					}, this)
				]
			}, p.id, true, {
				fileName: _jsxFileName,
				lineNumber: 25,
				columnNumber: 51
			}, this))
		}, void 0, false, {
			fileName: _jsxFileName,
			lineNumber: 24,
			columnNumber: 38
		}, this) : /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Empty, { children: "No providers configured." }, void 0, false, {
			fileName: _jsxFileName,
			lineNumber: 41,
			columnNumber: 19
		}, this) }, void 0, false, {
			fileName: _jsxFileName,
			lineNumber: 23,
			columnNumber: 7
		}, this),
		editing && /* @__PURE__ */ (void 0)(ProviderEditor, {
			item: editing,
			onClose: () => setEditing(null)
		}, editing.id, false, {
			fileName: _jsxFileName,
			lineNumber: 43,
			columnNumber: 19
		}, this)
	] }, void 0, true, {
		fileName: _jsxFileName,
		lineNumber: 13,
		columnNumber: 10
	}, this);
}
function validTemplate(t, needsEpisode) {
	try {
		if (new URL(t.replaceAll(/\{\w+\}/g, "x")).protocol !== "https:") return "Template must use https.";
	} catch {
		return "Not a valid URL.";
	}
	if (!t.includes("{tmdbId}")) return "Must include {tmdbId}.";
	if (needsEpisode && !(t.includes("{season}") && t.includes("{episode}"))) return "TV template needs {season} and {episode}.";
	return null;
}
function ProviderEditor({ item, onClose }) {
	const list = useAdmin().draft.providers;
	const [f, setF] = (0, import_react.useState)(item);
	const [sample, setSample] = (0, import_react.useState)({
		tmdbId: "12345",
		season: "1",
		episode: "1"
	});
	const isNew = !list.some((x) => x.id === item.id);
	function save() {
		if (!f.name.trim()) {
			toast.error("Display name is required.");
			return;
		}
		const m = validTemplate(f.movieTemplate.trim(), false);
		if (m) {
			toast.error(`Movie template: ${m}`);
			return;
		}
		if (f.tvTemplate.trim()) {
			const t = validTemplate(f.tvTemplate.trim(), true);
			if (t) {
				toast.error(`TV template: ${t}`);
				return;
			}
		}
		const n = {
			...f,
			name: f.name.trim().slice(0, 60),
			movieTemplate: f.movieTemplate.trim(),
			tvTemplate: f.tvTemplate.trim()
		};
		mutate("providers", (a) => isNew ? [...a, n] : a.map((x) => x.id === n.id ? n : x), isNew ? "Added provider" : "Edited provider", n.name);
		toast.success("Saved to draft");
		onClose();
	}
	return /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Sheet, {
		open: true,
		onOpenChange: (o) => !o && onClose(),
		children: /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(SheetContent, {
			side: "bottom",
			className: "mx-auto max-h-[92vh] max-w-lg overflow-y-auto rounded-t-xl",
			children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(SheetHeader, { children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(SheetTitle, { children: isNew ? "Add provider" : "Edit provider" }, void 0, false, {
				fileName: _jsxFileName,
				lineNumber: 101,
				columnNumber: 22
			}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(SheetDescription, { children: [
				"Placeholders: ",
				"{tmdbId}",
				", ",
				"{season}",
				", ",
				"{episode}"
			] }, void 0, true, {
				fileName: _jsxFileName,
				lineNumber: 101,
				columnNumber: 89
			}, this)] }, void 0, true, {
				fileName: _jsxFileName,
				lineNumber: 101,
				columnNumber: 9
			}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
				className: "space-y-4 px-4 pb-4",
				children: [
					/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Field, {
						label: "Display name",
						children: /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Input, {
							value: f.name,
							onChange: (e) => setF({
								...f,
								name: e.target.value
							})
						}, void 0, false, {
							fileName: _jsxFileName,
							lineNumber: 103,
							columnNumber: 39
						}, this)
					}, void 0, false, {
						fileName: _jsxFileName,
						lineNumber: 103,
						columnNumber: 11
					}, this),
					/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Field, {
						label: "Movie URL template",
						children: /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Input, {
							className: "font-mono text-xs",
							value: f.movieTemplate,
							onChange: (e) => setF({
								...f,
								movieTemplate: e.target.value
							})
						}, void 0, false, {
							fileName: _jsxFileName,
							lineNumber: 107,
							columnNumber: 45
						}, this)
					}, void 0, false, {
						fileName: _jsxFileName,
						lineNumber: 107,
						columnNumber: 11
					}, this),
					/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Field, {
						label: "TV / episode URL template",
						hint: "Leave empty if the provider is movie-only.",
						children: /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Input, {
							className: "font-mono text-xs",
							value: f.tvTemplate,
							onChange: (e) => setF({
								...f,
								tvTemplate: e.target.value
							})
						}, void 0, false, {
							fileName: _jsxFileName,
							lineNumber: 111,
							columnNumber: 102
						}, this)
					}, void 0, false, {
						fileName: _jsxFileName,
						lineNumber: 111,
						columnNumber: 11
					}, this),
					/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("label", {
						className: "flex items-center gap-2 text-sm",
						children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Switch, {
							checked: f.enabled,
							onCheckedChange: (v) => setF({
								...f,
								enabled: v
							})
						}, void 0, false, {
							fileName: _jsxFileName,
							lineNumber: 115,
							columnNumber: 62
						}, this), " Enabled"]
					}, void 0, true, {
						fileName: _jsxFileName,
						lineNumber: 115,
						columnNumber: 11
					}, this),
					/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
						className: "rounded-md border border-border p-3",
						children: [
							/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("p", {
								className: "eyebrow mb-2",
								children: "URL preview (not opened)"
							}, void 0, false, {
								fileName: _jsxFileName,
								lineNumber: 120,
								columnNumber: 13
							}, this),
							/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
								className: "mb-2 grid grid-cols-3 gap-2",
								children: [
									/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Input, {
										"aria-label": "Sample TMDB ID",
										className: "font-mono text-xs",
										value: sample.tmdbId,
										onChange: (e) => setSample({
											...sample,
											tmdbId: e.target.value
										})
									}, void 0, false, {
										fileName: _jsxFileName,
										lineNumber: 122,
										columnNumber: 15
									}, this),
									/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Input, {
										"aria-label": "Season",
										className: "font-mono text-xs",
										value: sample.season,
										onChange: (e) => setSample({
											...sample,
											season: e.target.value
										})
									}, void 0, false, {
										fileName: _jsxFileName,
										lineNumber: 126,
										columnNumber: 15
									}, this),
									/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Input, {
										"aria-label": "Episode",
										className: "font-mono text-xs",
										value: sample.episode,
										onChange: (e) => setSample({
											...sample,
											episode: e.target.value
										})
									}, void 0, false, {
										fileName: _jsxFileName,
										lineNumber: 130,
										columnNumber: 15
									}, this)
								]
							}, void 0, true, {
								fileName: _jsxFileName,
								lineNumber: 121,
								columnNumber: 13
							}, this),
							/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("p", {
								className: "break-all font-mono text-[11px]",
								children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("span", {
									className: "text-muted-foreground",
									children: "movie "
								}, void 0, false, {
									fileName: _jsxFileName,
									lineNumber: 135,
									columnNumber: 60
								}, this), f.movieTemplate ? buildUrl(f.movieTemplate, sample) : "—"]
							}, void 0, true, {
								fileName: _jsxFileName,
								lineNumber: 135,
								columnNumber: 13
							}, this),
							/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("p", {
								className: "break-all font-mono text-[11px]",
								children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("span", {
									className: "text-muted-foreground",
									children: "tv "
								}, void 0, false, {
									fileName: _jsxFileName,
									lineNumber: 136,
									columnNumber: 60
								}, this), f.tvTemplate ? buildUrl(f.tvTemplate, sample) : "—"]
							}, void 0, true, {
								fileName: _jsxFileName,
								lineNumber: 136,
								columnNumber: 13
							}, this)
						]
					}, void 0, true, {
						fileName: _jsxFileName,
						lineNumber: 119,
						columnNumber: 11
					}, this),
					/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
						className: "flex gap-2",
						children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Button, {
							variant: "secondary",
							className: "flex-1",
							onClick: onClose,
							children: "Cancel"
						}, void 0, false, {
							fileName: _jsxFileName,
							lineNumber: 138,
							columnNumber: 39
						}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Button, {
							className: "flex-1",
							onClick: save,
							children: "Save to draft"
						}, void 0, false, {
							fileName: _jsxFileName,
							lineNumber: 138,
							columnNumber: 119
						}, this)]
					}, void 0, true, {
						fileName: _jsxFileName,
						lineNumber: 138,
						columnNumber: 11
					}, this)
				]
			}, void 0, true, {
				fileName: _jsxFileName,
				lineNumber: 102,
				columnNumber: 9
			}, this)]
		}, void 0, true, {
			fileName: _jsxFileName,
			lineNumber: 100,
			columnNumber: 7
		}, this)
	}, void 0, false, {
		fileName: _jsxFileName,
		lineNumber: 99,
		columnNumber: 10
	}, this);
}
//#endregion
export { ProvidersPage as component };
