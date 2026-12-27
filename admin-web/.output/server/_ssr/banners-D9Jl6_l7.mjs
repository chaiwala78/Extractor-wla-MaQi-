import { i as __toESM } from "../_runtime.mjs";
import { u as require_react } from "../_libs/@floating-ui/react-dom+[...].mjs";
import { t as require_jsx_dev_runtime } from "../_libs/react.mjs";
import { l as move, m as useAdmin, p as uid, t as Button, u as mutate } from "./store-CupEcDsE.mjs";
import { P as Eye, b as Pencil, y as Plus } from "../_libs/lucide-react.mjs";
import { a as PageHeader, c as Tag, i as OrderButtons, n as Empty, o as Poster, r as Field, s as Ready, t as ConfirmDelete } from "./kit-D9Bfy9_N.mjs";
import { t as Input } from "./input-PjV2CE9X.mjs";
import { t as Switch } from "./switch-DSIRs_3L.mjs";
import { n as toast } from "../_libs/sonner.mjs";
import { a as SheetTitle, i as SheetHeader, n as SheetContent, r as SheetDescription, t as Sheet } from "./sheet-C5bJVghZ.mjs";
import { a as SelectValue, i as SelectTrigger, n as SelectContent, r as SelectItem, t as Select } from "./select-CNdIsiod.mjs";
//#region node_modules/.nitro/vite/services/ssr/assets/banners-D9Jl6_l7.js
var import_react = /* @__PURE__ */ __toESM(require_react());
var import_jsx_dev_runtime = require_jsx_dev_runtime();
var _jsxFileName = "/app/applet/admin-web/src/routes/banners.tsx?tsr-split=component";
function BannerPreview({ b }) {
	return /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
		className: "relative aspect-[16/9] overflow-hidden glass rounded-2xl",
		children: [
			/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Poster, {
				imageKey: b.imageKey,
				title: b.title,
				className: "absolute inset-0 aspect-auto h-full w-full rounded-none"
			}, void 0, false, {
				fileName: _jsxFileName,
				lineNumber: 17,
				columnNumber: 7
			}, this),
			/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", { className: "scrim-bottom absolute inset-0" }, void 0, false, {
				fileName: _jsxFileName,
				lineNumber: 18,
				columnNumber: 7
			}, this),
			/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
				className: "absolute bottom-0 p-4",
				children: [
					/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Tag, { children: b.type }, void 0, false, {
						fileName: _jsxFileName,
						lineNumber: 20,
						columnNumber: 9
					}, this),
					/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("p", {
						className: "mt-1 font-display text-2xl font-semibold",
						children: b.title || "Untitled"
					}, void 0, false, {
						fileName: _jsxFileName,
						lineNumber: 21,
						columnNumber: 9
					}, this),
					/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("p", {
						className: "text-sm text-muted-foreground",
						children: b.tagline
					}, void 0, false, {
						fileName: _jsxFileName,
						lineNumber: 22,
						columnNumber: 9
					}, this)
				]
			}, void 0, true, {
				fileName: _jsxFileName,
				lineNumber: 19,
				columnNumber: 7
			}, this)
		]
	}, void 0, true, {
		fileName: _jsxFileName,
		lineNumber: 16,
		columnNumber: 10
	}, this);
}
function BannersPage() {
	const s = useAdmin();
	const [editing, setEditing] = (0, import_react.useState)(null);
	const [preview, setPreview] = (0, import_react.useState)(null);
	return /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(import_jsx_dev_runtime.Fragment, { children: [
		/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(PageHeader, {
			eyebrow: "Home",
			title: "Hero Banners",
			action: /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Button, {
				onClick: () => setEditing({
					id: uid(),
					tmdbId: "",
					title: "",
					type: "movie",
					tagline: "",
					enabled: false
				}),
				children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Plus, { className: "h-4 w-4" }, void 0, false, {
					fileName: _jsxFileName,
					lineNumber: 38,
					columnNumber: 9
				}, this), " Add"]
			}, void 0, true, {
				fileName: _jsxFileName,
				lineNumber: 31,
				columnNumber: 63
			}, this),
			children: "Order here is the display order in the app. New banners start disabled."
		}, void 0, false, {
			fileName: _jsxFileName,
			lineNumber: 31,
			columnNumber: 7
		}, this),
		/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Ready, { children: s.draft?.banners.length ? /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("ul", {
			className: "space-y-2",
			children: s.draft.banners.map((b, i, arr) => /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("li", {
				className: "glass flex items-center gap-3 rounded-2xl p-2",
				children: [
					/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(OrderButtons, {
						index: i,
						length: arr.length,
						onMove: (d) => mutate("banners", (a) => move(a, i, d), "Reordered banner", b.title)
					}, void 0, false, {
						fileName: _jsxFileName,
						lineNumber: 44,
						columnNumber: 17
					}, this),
					/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("button", {
						onClick: () => setPreview(b),
						className: "relative w-16 shrink-0 overflow-hidden rounded sm:w-24 md:w-36",
						"aria-label": `Preview ${b.title}`,
						children: /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Poster, {
							imageKey: b.imageKey,
							title: b.title,
							className: "aspect-video w-full"
						}, void 0, false, {
							fileName: _jsxFileName,
							lineNumber: 46,
							columnNumber: 19
						}, this)
					}, void 0, false, {
						fileName: _jsxFileName,
						lineNumber: 45,
						columnNumber: 17
					}, this),
					/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
						className: "min-w-0 flex-1",
						children: [
							/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("p", {
								className: "truncate text-sm font-medium",
								children: [
									i + 1,
									". ",
									b.title
								]
							}, void 0, true, {
								fileName: _jsxFileName,
								lineNumber: 49,
								columnNumber: 19
							}, this),
							/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("p", {
								className: "truncate font-mono text-[11px] text-muted-foreground",
								children: ["TMDB ", b.tmdbId]
							}, void 0, true, {
								fileName: _jsxFileName,
								lineNumber: 50,
								columnNumber: 19
							}, this),
							/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("p", {
								className: "text-[11px] capitalize text-muted-foreground",
								children: b.type
							}, void 0, false, {
								fileName: _jsxFileName,
								lineNumber: 51,
								columnNumber: 19
							}, this)
						]
					}, void 0, true, {
						fileName: _jsxFileName,
						lineNumber: 48,
						columnNumber: 17
					}, this),
					/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Switch, {
						checked: b.enabled,
						"aria-label": "Enabled",
						onCheckedChange: (v) => mutate("banners", (a) => a.map((x) => x.id === b.id ? {
							...x,
							enabled: v
						} : x), v ? "Enabled banner" : "Disabled banner", b.title)
					}, void 0, false, {
						fileName: _jsxFileName,
						lineNumber: 53,
						columnNumber: 17
					}, this),
					/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
						className: "flex flex-col md:flex-row",
						children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Button, {
							variant: "ghost",
							size: "icon",
							className: "h-8 w-8",
							"aria-label": "Edit",
							onClick: () => setEditing(b),
							children: /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Pencil, { className: "h-4 w-4" }, void 0, false, {
								fileName: _jsxFileName,
								lineNumber: 58,
								columnNumber: 123
							}, this)
						}, void 0, false, {
							fileName: _jsxFileName,
							lineNumber: 58,
							columnNumber: 19
						}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(ConfirmDelete, {
							what: b.title,
							onConfirm: () => mutate("banners", (a) => a.filter((x) => x.id !== b.id), "Removed banner", b.title)
						}, void 0, false, {
							fileName: _jsxFileName,
							lineNumber: 59,
							columnNumber: 19
						}, this)]
					}, void 0, true, {
						fileName: _jsxFileName,
						lineNumber: 57,
						columnNumber: 17
					}, this)
				]
			}, b.id, true, {
				fileName: _jsxFileName,
				lineNumber: 43,
				columnNumber: 49
			}, this))
		}, void 0, false, {
			fileName: _jsxFileName,
			lineNumber: 42,
			columnNumber: 36
		}, this) : /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Empty, { children: "No hero banners." }, void 0, false, {
			fileName: _jsxFileName,
			lineNumber: 62,
			columnNumber: 19
		}, this) }, void 0, false, {
			fileName: _jsxFileName,
			lineNumber: 41,
			columnNumber: 7
		}, this),
		editing && /* @__PURE__ */ (void 0)(BannerEditor, {
			item: editing,
			onClose: () => setEditing(null)
		}, editing.id, false, {
			fileName: _jsxFileName,
			lineNumber: 64,
			columnNumber: 19
		}, this),
		/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Sheet, {
			open: !!preview,
			onOpenChange: (o) => !o && setPreview(null),
			children: /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(SheetContent, {
				side: "bottom",
				className: "mx-auto max-w-2xl rounded-t-xl",
				children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(SheetHeader, { children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(SheetTitle, { children: "Banner preview" }, void 0, false, {
					fileName: _jsxFileName,
					lineNumber: 67,
					columnNumber: 24
				}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(SheetDescription, { children: "Approximation of the hero area. The real app layout is unchanged." }, void 0, false, {
					fileName: _jsxFileName,
					lineNumber: 67,
					columnNumber: 63
				}, this)] }, void 0, true, {
					fileName: _jsxFileName,
					lineNumber: 67,
					columnNumber: 11
				}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
					className: "px-4 pb-6",
					children: preview && /* @__PURE__ */ (void 0)(BannerPreview, { b: preview }, void 0, false, {
						fileName: _jsxFileName,
						lineNumber: 68,
						columnNumber: 50
					}, this)
				}, void 0, false, {
					fileName: _jsxFileName,
					lineNumber: 68,
					columnNumber: 11
				}, this)]
			}, void 0, true, {
				fileName: _jsxFileName,
				lineNumber: 66,
				columnNumber: 9
			}, this)
		}, void 0, false, {
			fileName: _jsxFileName,
			lineNumber: 65,
			columnNumber: 7
		}, this)
	] }, void 0, true, {
		fileName: _jsxFileName,
		lineNumber: 30,
		columnNumber: 10
	}, this);
}
function BannerEditor({ item, onClose }) {
	const list = useAdmin().draft.banners;
	const [f, setF] = (0, import_react.useState)(item);
	const [showPreview, setShowPreview] = (0, import_react.useState)(false);
	const isNew = !list.some((x) => x.id === item.id);
	function save() {
		if (!/^[A-Za-z0-9-]{1,32}$/.test(f.tmdbId.trim())) {
			toast.error("Enter a valid TMDB ID.");
			return;
		}
		if (!f.title.trim()) {
			toast.error("Title is required.");
			return;
		}
		const n = {
			...f,
			tmdbId: f.tmdbId.trim(),
			title: f.title.trim().slice(0, 120),
			tagline: f.tagline.slice(0, 160)
		};
		mutate("banners", (a) => isNew ? [...a, n] : a.map((x) => x.id === n.id ? n : x), isNew ? "Added banner" : "Edited banner", n.title);
		toast.success("Saved to draft");
		onClose();
	}
	return /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Sheet, {
		open: true,
		onOpenChange: (o) => !o && onClose(),
		children: /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(SheetContent, {
			side: "bottom",
			className: "mx-auto max-h-[92vh] max-w-lg overflow-y-auto rounded-t-xl",
			children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(SheetHeader, { children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(SheetTitle, { children: isNew ? "Add banner" : "Edit banner" }, void 0, false, {
				fileName: _jsxFileName,
				lineNumber: 105,
				columnNumber: 22
			}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(SheetDescription, { children: "Preview before saving to draft." }, void 0, false, {
				fileName: _jsxFileName,
				lineNumber: 105,
				columnNumber: 85
			}, this)] }, void 0, true, {
				fileName: _jsxFileName,
				lineNumber: 105,
				columnNumber: 9
			}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
				className: "space-y-4 px-4 pb-4",
				children: [
					/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Field, {
						label: "TMDB ID",
						children: /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Input, {
							className: "font-mono",
							value: f.tmdbId,
							onChange: (e) => setF({
								...f,
								tmdbId: e.target.value
							})
						}, void 0, false, {
							fileName: _jsxFileName,
							lineNumber: 107,
							columnNumber: 34
						}, this)
					}, void 0, false, {
						fileName: _jsxFileName,
						lineNumber: 107,
						columnNumber: 11
					}, this),
					/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Field, {
						label: "Title",
						children: /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Input, {
							value: f.title,
							onChange: (e) => setF({
								...f,
								title: e.target.value
							})
						}, void 0, false, {
							fileName: _jsxFileName,
							lineNumber: 111,
							columnNumber: 32
						}, this)
					}, void 0, false, {
						fileName: _jsxFileName,
						lineNumber: 111,
						columnNumber: 11
					}, this),
					/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Field, {
						label: "Tagline",
						children: /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Input, {
							value: f.tagline,
							onChange: (e) => setF({
								...f,
								tagline: e.target.value
							})
						}, void 0, false, {
							fileName: _jsxFileName,
							lineNumber: 115,
							columnNumber: 34
						}, this)
					}, void 0, false, {
						fileName: _jsxFileName,
						lineNumber: 115,
						columnNumber: 11
					}, this),
					/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
						className: "grid grid-cols-2 items-end gap-3",
						children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Field, {
							label: "Content type",
							children: /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Select, {
								value: f.type,
								onValueChange: (v) => setF({
									...f,
									type: v
								}),
								children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(SelectTrigger, { children: /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(SelectValue, {}, void 0, false, {
									fileName: _jsxFileName,
									lineNumber: 125,
									columnNumber: 32
								}, this) }, void 0, false, {
									fileName: _jsxFileName,
									lineNumber: 125,
									columnNumber: 17
								}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(SelectContent, { children: [
									/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(SelectItem, {
										value: "anime",
										children: "Anime"
									}, void 0, false, {
										fileName: _jsxFileName,
										lineNumber: 126,
										columnNumber: 32
									}, this),
									/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(SelectItem, {
										value: "movie",
										children: "Movie"
									}, void 0, false, {
										fileName: _jsxFileName,
										lineNumber: 126,
										columnNumber: 76
									}, this),
									/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(SelectItem, {
										value: "series",
										children: "Web series"
									}, void 0, false, {
										fileName: _jsxFileName,
										lineNumber: 126,
										columnNumber: 120
									}, this)
								] }, void 0, true, {
									fileName: _jsxFileName,
									lineNumber: 126,
									columnNumber: 17
								}, this)]
							}, void 0, true, {
								fileName: _jsxFileName,
								lineNumber: 121,
								columnNumber: 15
							}, this)
						}, void 0, false, {
							fileName: _jsxFileName,
							lineNumber: 120,
							columnNumber: 13
						}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("label", {
							className: "flex h-9 items-center gap-2 text-sm",
							children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Switch, {
								checked: f.enabled,
								onCheckedChange: (v) => setF({
									...f,
									enabled: v
								})
							}, void 0, false, {
								fileName: _jsxFileName,
								lineNumber: 129,
								columnNumber: 68
							}, this), " Enabled"]
						}, void 0, true, {
							fileName: _jsxFileName,
							lineNumber: 129,
							columnNumber: 13
						}, this)]
					}, void 0, true, {
						fileName: _jsxFileName,
						lineNumber: 119,
						columnNumber: 11
					}, this),
					/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Button, {
						variant: "secondary",
						className: "w-full",
						onClick: () => setShowPreview((v) => !v),
						children: [
							/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Eye, { className: "h-4 w-4" }, void 0, false, {
								fileName: _jsxFileName,
								lineNumber: 134,
								columnNumber: 98
							}, this),
							" ",
							showPreview ? "Hide preview" : "Preview"
						]
					}, void 0, true, {
						fileName: _jsxFileName,
						lineNumber: 134,
						columnNumber: 11
					}, this),
					showPreview && /* @__PURE__ */ (void 0)(BannerPreview, { b: f }, void 0, false, {
						fileName: _jsxFileName,
						lineNumber: 135,
						columnNumber: 27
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
							lineNumber: 136,
							columnNumber: 39
						}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Button, {
							className: "flex-1",
							onClick: save,
							children: "Save to draft"
						}, void 0, false, {
							fileName: _jsxFileName,
							lineNumber: 136,
							columnNumber: 119
						}, this)]
					}, void 0, true, {
						fileName: _jsxFileName,
						lineNumber: 136,
						columnNumber: 11
					}, this)
				]
			}, void 0, true, {
				fileName: _jsxFileName,
				lineNumber: 106,
				columnNumber: 9
			}, this)]
		}, void 0, true, {
			fileName: _jsxFileName,
			lineNumber: 104,
			columnNumber: 7
		}, this)
	}, void 0, false, {
		fileName: _jsxFileName,
		lineNumber: 103,
		columnNumber: 10
	}, this);
}
//#endregion
export { BannersPage as component };
