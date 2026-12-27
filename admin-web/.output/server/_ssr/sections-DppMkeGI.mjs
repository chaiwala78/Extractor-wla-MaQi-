import { i as __toESM } from "../_runtime.mjs";
import { u as require_react } from "../_libs/@floating-ui/react-dom+[...].mjs";
import { t as require_jsx_dev_runtime } from "../_libs/react.mjs";
import { l as move, m as useAdmin, o as cn, p as uid, t as Button, u as mutate } from "./store-CupEcDsE.mjs";
import { O as Layers, b as Pencil, c as Sparkles, y as Plus } from "../_libs/lucide-react.mjs";
import { a as PageHeader, c as Tag, i as OrderButtons, n as Empty, r as Field, s as Ready, t as ConfirmDelete } from "./kit-D9Bfy9_N.mjs";
import { t as Input } from "./input-PjV2CE9X.mjs";
import { t as Switch } from "./switch-DSIRs_3L.mjs";
import { n as toast } from "../_libs/sonner.mjs";
import { a as SheetTitle, i as SheetHeader, n as SheetContent, r as SheetDescription, t as Sheet } from "./sheet-C5bJVghZ.mjs";
import { i as TabsTrigger$1, n as TabsContent$1, r as TabsList$1, t as Tabs$1 } from "../_libs/radix-ui__react-tabs.mjs";
//#region node_modules/.nitro/vite/services/ssr/assets/sections-DppMkeGI.js
var import_react = /* @__PURE__ */ __toESM(require_react());
var import_jsx_dev_runtime = require_jsx_dev_runtime();
var _jsxFileName$1 = "/app/applet/admin-web/src/components/ui/tabs.tsx";
var Tabs = Tabs$1;
var TabsList = import_react.forwardRef(({ className, ...props }, ref) => /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(TabsList$1, {
	ref,
	className: cn("inline-flex h-9 items-center justify-center rounded-lg bg-muted p-1 text-muted-foreground", className),
	...props
}, void 0, false, {
	fileName: _jsxFileName$1,
	lineNumber: 12,
	columnNumber: 3
}, void 0));
TabsList.displayName = TabsList$1.displayName;
var TabsTrigger = import_react.forwardRef(({ className, ...props }, ref) => /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(TabsTrigger$1, {
	ref,
	className: cn("inline-flex items-center justify-center whitespace-nowrap rounded-md px-3 py-1 text-sm font-medium ring-offset-background cursor-pointer transition-all focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2 disabled:pointer-events-none disabled:opacity-50 disabled:cursor-not-allowed data-[state=active]:bg-background data-[state=active]:text-foreground data-[state=active]:shadow", className),
	...props
}, void 0, false, {
	fileName: _jsxFileName$1,
	lineNumber: 27,
	columnNumber: 3
}, void 0));
TabsTrigger.displayName = TabsTrigger$1.displayName;
var TabsContent = import_react.forwardRef(({ className, ...props }, ref) => /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(TabsContent$1, {
	ref,
	className: cn("mt-2 ring-offset-background focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2", className),
	...props
}, void 0, false, {
	fileName: _jsxFileName$1,
	lineNumber: 42,
	columnNumber: 3
}, void 0));
TabsContent.displayName = TabsContent$1.displayName;
var _jsxFileName = "/app/applet/admin-web/src/routes/sections.tsx?tsr-split=component";
function SectionsPage() {
	const s = useAdmin();
	const [tab, setTab] = (0, import_react.useState)("sections");
	const [editingSection, setEditingSection] = (0, import_react.useState)(null);
	const [editingCollection, setEditingCollection] = (0, import_react.useState)(null);
	const sectionsCount = s.draft?.sections?.length ?? 0;
	const curatedCount = s.draft?.curated?.length ?? 0;
	return /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(import_jsx_dev_runtime.Fragment, { children: [
		/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(PageHeader, {
			eyebrow: "Home Screen Layout",
			title: "Sections & Collections",
			action: tab === "sections" ? /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Button, {
				onClick: () => setEditingSection({
					id: `sec_${uid()}`,
					key: "",
					title: "",
					enabled: true,
					badge: "",
					card_type: "STANDARD",
					config: {
						itemLimit: 20,
						source: "/discover/movie?sort_by=popularity.desc"
					}
				}),
				children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Plus, { className: "mr-1.5 h-4 w-4" }, void 0, false, {
					fileName: _jsxFileName,
					lineNumber: 31,
					columnNumber: 15
				}, this), " Add Section"]
			}, void 0, true, {
				fileName: _jsxFileName,
				lineNumber: 19,
				columnNumber: 108
			}, this) : /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Button, {
				onClick: () => setEditingCollection({
					id: `col_${uid()}`,
					name: "",
					description: "",
					badge: "FEATURED",
					themeColor: "#E50914",
					bannerImage: "",
					enabled: true,
					tmdbIds: []
				}),
				children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Plus, { className: "mr-1.5 h-4 w-4" }, void 0, false, {
					fileName: _jsxFileName,
					lineNumber: 42,
					columnNumber: 15
				}, this), " Add Collection"]
			}, void 0, true, {
				fileName: _jsxFileName,
				lineNumber: 32,
				columnNumber: 25
			}, this),
			children: "Manage both dynamic TMDB/Worker home sections and special curated movie/series spotlight collections."
		}, void 0, false, {
			fileName: _jsxFileName,
			lineNumber: 19,
			columnNumber: 7
		}, this),
		/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Tabs, {
			value: tab,
			onValueChange: (v) => setTab(v),
			className: "space-y-4",
			children: [
				/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(TabsList, {
					className: "glass grid w-full grid-cols-2",
					children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(TabsTrigger, {
						value: "sections",
						className: "gap-2",
						children: [
							/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Layers, { className: "h-4 w-4" }, void 0, false, {
								fileName: _jsxFileName,
								lineNumber: 50,
								columnNumber: 13
							}, this),
							/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("span", { children: "Home Sections" }, void 0, false, {
								fileName: _jsxFileName,
								lineNumber: 51,
								columnNumber: 13
							}, this),
							/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("span", {
								className: "rounded-full bg-secondary px-2 py-0.5 text-xs text-muted-foreground",
								children: sectionsCount
							}, void 0, false, {
								fileName: _jsxFileName,
								lineNumber: 52,
								columnNumber: 13
							}, this)
						]
					}, void 0, true, {
						fileName: _jsxFileName,
						lineNumber: 49,
						columnNumber: 11
					}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(TabsTrigger, {
						value: "curated",
						className: "gap-2",
						children: [
							/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Sparkles, { className: "h-4 w-4" }, void 0, false, {
								fileName: _jsxFileName,
								lineNumber: 55,
								columnNumber: 13
							}, this),
							/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("span", { children: "Curated Collections" }, void 0, false, {
								fileName: _jsxFileName,
								lineNumber: 56,
								columnNumber: 13
							}, this),
							/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("span", {
								className: "rounded-full bg-secondary px-2 py-0.5 text-xs text-muted-foreground",
								children: curatedCount
							}, void 0, false, {
								fileName: _jsxFileName,
								lineNumber: 57,
								columnNumber: 13
							}, this)
						]
					}, void 0, true, {
						fileName: _jsxFileName,
						lineNumber: 54,
						columnNumber: 11
					}, this)]
				}, void 0, true, {
					fileName: _jsxFileName,
					lineNumber: 48,
					columnNumber: 9
				}, this),
				/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(TabsContent, {
					value: "sections",
					children: /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Ready, { children: s.draft?.sections.length ? /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("ul", {
						className: "space-y-2.5",
						children: s.draft.sections.map((x, i, arr) => /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("li", {
							className: "glass flex items-center gap-3 rounded-2xl p-3.5",
							children: [
								/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(OrderButtons, {
									index: i,
									length: arr.length,
									onMove: (d) => mutate("sections", (a) => move(a, i, d), "Reordered section", x.title)
								}, void 0, false, {
									fileName: _jsxFileName,
									lineNumber: 66,
									columnNumber: 21
								}, this),
								/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("span", {
									className: "w-6 font-mono text-xs text-muted-foreground",
									children: ["#", i + 1]
								}, void 0, true, {
									fileName: _jsxFileName,
									lineNumber: 67,
									columnNumber: 21
								}, this),
								/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
									className: "min-w-0 flex-1",
									children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
										className: "flex items-center gap-2",
										children: [
											/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("p", {
												className: "truncate text-sm font-semibold",
												children: x.title
											}, void 0, false, {
												fileName: _jsxFileName,
												lineNumber: 70,
												columnNumber: 25
											}, this),
											x.badge && /* @__PURE__ */ (void 0)("span", {
												className: "rounded bg-primary/20 px-1.5 py-0.5 text-[10px] font-bold text-primary uppercase",
												children: x.badge
											}, void 0, false, {
												fileName: _jsxFileName,
												lineNumber: 71,
												columnNumber: 37
											}, this),
											!x.enabled && /* @__PURE__ */ (void 0)(Tag, {
												tone: "warning",
												children: "Hidden"
											}, void 0, false, {
												fileName: _jsxFileName,
												lineNumber: 74,
												columnNumber: 40
											}, this)
										]
									}, void 0, true, {
										fileName: _jsxFileName,
										lineNumber: 69,
										columnNumber: 23
									}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("p", {
										className: "mt-0.5 truncate font-mono text-[11px] text-muted-foreground",
										children: [
											x.key,
											" · ",
											x.config.source,
											" · max ",
											x.config.itemLimit,
											" items"
										]
									}, void 0, true, {
										fileName: _jsxFileName,
										lineNumber: 76,
										columnNumber: 23
									}, this)]
								}, void 0, true, {
									fileName: _jsxFileName,
									lineNumber: 68,
									columnNumber: 21
								}, this),
								/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Switch, {
									checked: x.enabled,
									"aria-label": "Enabled",
									onCheckedChange: (v) => mutate("sections", (a) => a.map((y) => y.id === x.id ? {
										...y,
										enabled: v
									} : y), v ? "Enabled section" : "Disabled section", x.title)
								}, void 0, false, {
									fileName: _jsxFileName,
									lineNumber: 81,
									columnNumber: 21
								}, this),
								/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
									className: "flex items-center gap-1",
									children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Button, {
										variant: "ghost",
										size: "icon",
										className: "h-8 w-8",
										"aria-label": "Edit",
										onClick: () => setEditingSection(x),
										children: /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Pencil, { className: "h-4 w-4" }, void 0, false, {
											fileName: _jsxFileName,
											lineNumber: 88,
											columnNumber: 25
										}, this)
									}, void 0, false, {
										fileName: _jsxFileName,
										lineNumber: 87,
										columnNumber: 23
									}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(ConfirmDelete, {
										what: x.title,
										onConfirm: () => mutate("sections", (a) => a.filter((y) => y.id !== x.id), "Deleted section", x.title)
									}, void 0, false, {
										fileName: _jsxFileName,
										lineNumber: 90,
										columnNumber: 23
									}, this)]
								}, void 0, true, {
									fileName: _jsxFileName,
									lineNumber: 86,
									columnNumber: 21
								}, this)
							]
						}, x.id, true, {
							fileName: _jsxFileName,
							lineNumber: 65,
							columnNumber: 54
						}, this))
					}, void 0, false, {
						fileName: _jsxFileName,
						lineNumber: 64,
						columnNumber: 41
					}, this) : /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Empty, { children: "No home sections found. Tap 'Add Section' above to create one." }, void 0, false, {
						fileName: _jsxFileName,
						lineNumber: 93,
						columnNumber: 23
					}, this) }, void 0, false, {
						fileName: _jsxFileName,
						lineNumber: 63,
						columnNumber: 11
					}, this)
				}, void 0, false, {
					fileName: _jsxFileName,
					lineNumber: 62,
					columnNumber: 9
				}, this),
				/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(TabsContent, {
					value: "curated",
					children: /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Ready, { children: s.draft?.curated.length ? /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("ul", {
						className: "space-y-3",
						children: s.draft.curated.map((col, i, arr) => {
							const theme = col.themeColor || "#E50914";
							return /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("li", {
								className: "glass flex items-start gap-3 rounded-2xl p-3.5",
								children: [
									/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(OrderButtons, {
										index: i,
										length: arr.length,
										onMove: (d) => mutate("curated", (a) => move(a, i, d), "Reordered collection", col.name)
									}, void 0, false, {
										fileName: _jsxFileName,
										lineNumber: 104,
										columnNumber: 23
									}, this),
									/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
										className: "min-w-0 flex-1",
										children: [
											/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
												className: "flex flex-wrap items-center gap-2",
												children: [
													/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("span", {
														className: "font-mono text-xs text-muted-foreground",
														children: ["#", i + 1]
													}, void 0, true, {
														fileName: _jsxFileName,
														lineNumber: 107,
														columnNumber: 27
													}, this),
													/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("span", {
														className: "h-3 w-3 rounded-full border border-border shrink-0",
														style: { backgroundColor: theme },
														title: `Theme color: ${theme}`
													}, void 0, false, {
														fileName: _jsxFileName,
														lineNumber: 108,
														columnNumber: 27
													}, this),
													/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("p", {
														className: "truncate text-sm font-semibold",
														children: col.name
													}, void 0, false, {
														fileName: _jsxFileName,
														lineNumber: 111,
														columnNumber: 27
													}, this),
													col.badge && /* @__PURE__ */ (void 0)("span", {
														className: "rounded px-1.5 py-0.5 text-[10px] font-bold uppercase tracking-wider text-foreground",
														style: { backgroundColor: theme },
														children: col.badge
													}, void 0, false, {
														fileName: _jsxFileName,
														lineNumber: 112,
														columnNumber: 41
													}, this),
													/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Tag, {
														tone: "muted",
														children: [col.tmdbIds.length, " titles"]
													}, void 0, true, {
														fileName: _jsxFileName,
														lineNumber: 117,
														columnNumber: 27
													}, this),
													col.enabled === false && /* @__PURE__ */ (void 0)(Tag, {
														tone: "warning",
														children: "Hidden"
													}, void 0, false, {
														fileName: _jsxFileName,
														lineNumber: 118,
														columnNumber: 53
													}, this)
												]
											}, void 0, true, {
												fileName: _jsxFileName,
												lineNumber: 106,
												columnNumber: 25
											}, this),
											col.description && /* @__PURE__ */ (void 0)("p", {
												className: "mt-1 text-xs text-muted-foreground",
												children: col.description
											}, void 0, false, {
												fileName: _jsxFileName,
												lineNumber: 121,
												columnNumber: 45
											}, this),
											/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
												className: "mt-2 flex flex-wrap gap-1.5 font-mono text-[11px] text-muted-foreground",
												children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("span", {
													className: "rounded bg-secondary px-2 py-0.5",
													children: ["ID: ", col.id]
												}, void 0, true, {
													fileName: _jsxFileName,
													lineNumber: 124,
													columnNumber: 27
												}, this), col.tmdbIds.length > 0 && /* @__PURE__ */ (void 0)("span", {
													className: "rounded bg-secondary px-2 py-0.5",
													children: [
														"TMDB: ",
														col.tmdbIds.slice(0, 5).join(", "),
														col.tmdbIds.length > 5 ? ` +${col.tmdbIds.length - 5} more` : ""
													]
												}, void 0, true, {
													fileName: _jsxFileName,
													lineNumber: 125,
													columnNumber: 54
												}, this)]
											}, void 0, true, {
												fileName: _jsxFileName,
												lineNumber: 123,
												columnNumber: 25
											}, this)
										]
									}, void 0, true, {
										fileName: _jsxFileName,
										lineNumber: 105,
										columnNumber: 23
									}, this),
									/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Switch, {
										checked: col.enabled !== false,
										"aria-label": "Enabled",
										onCheckedChange: (v) => mutate("curated", (a) => a.map((c) => c.id === col.id ? {
											...c,
											enabled: v
										} : c), v ? "Enabled collection" : "Disabled collection", col.name)
									}, void 0, false, {
										fileName: _jsxFileName,
										lineNumber: 132,
										columnNumber: 23
									}, this),
									/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
										className: "flex flex-col gap-1",
										children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Button, {
											variant: "ghost",
											size: "icon",
											className: "h-8 w-8",
											"aria-label": "Edit",
											onClick: () => setEditingCollection(col),
											children: /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Pencil, { className: "h-4 w-4" }, void 0, false, {
												fileName: _jsxFileName,
												lineNumber: 139,
												columnNumber: 27
											}, this)
										}, void 0, false, {
											fileName: _jsxFileName,
											lineNumber: 138,
											columnNumber: 25
										}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(ConfirmDelete, {
											what: col.name,
											onConfirm: () => mutate("curated", (a) => a.filter((c) => c.id !== col.id), "Deleted collection", col.name)
										}, void 0, false, {
											fileName: _jsxFileName,
											lineNumber: 141,
											columnNumber: 25
										}, this)]
									}, void 0, true, {
										fileName: _jsxFileName,
										lineNumber: 137,
										columnNumber: 23
									}, this)
								]
							}, col.id, true, {
								fileName: _jsxFileName,
								lineNumber: 103,
								columnNumber: 22
							}, this);
						})
					}, void 0, false, {
						fileName: _jsxFileName,
						lineNumber: 100,
						columnNumber: 40
					}, this) : /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Empty, { children: "No curated collections found. Tap 'Add Collection' above to create one." }, void 0, false, {
						fileName: _jsxFileName,
						lineNumber: 145,
						columnNumber: 23
					}, this) }, void 0, false, {
						fileName: _jsxFileName,
						lineNumber: 99,
						columnNumber: 11
					}, this)
				}, void 0, false, {
					fileName: _jsxFileName,
					lineNumber: 98,
					columnNumber: 9
				}, this)
			]
		}, void 0, true, {
			fileName: _jsxFileName,
			lineNumber: 47,
			columnNumber: 7
		}, this),
		editingSection && /* @__PURE__ */ (void 0)(SectionEditorModal, {
			item: editingSection,
			onClose: () => setEditingSection(null)
		}, editingSection.id, false, {
			fileName: _jsxFileName,
			lineNumber: 151,
			columnNumber: 26
		}, this),
		editingCollection && /* @__PURE__ */ (void 0)(CuratedCollectionModal, {
			item: editingCollection,
			onClose: () => setEditingCollection(null)
		}, editingCollection.id, false, {
			fileName: _jsxFileName,
			lineNumber: 154,
			columnNumber: 29
		}, this)
	] }, void 0, true, {
		fileName: _jsxFileName,
		lineNumber: 18,
		columnNumber: 10
	}, this);
}
function SectionEditorModal({ item, onClose }) {
	const [title, setTitle] = (0, import_react.useState)(item.title);
	const [key, setKey] = (0, import_react.useState)(item.key);
	const [limit, setLimit] = (0, import_react.useState)(String(item.config.itemLimit || 20));
	const [source, setSource] = (0, import_react.useState)(item.config.source || "");
	const [badge, setBadge] = (0, import_react.useState)(item.badge || "");
	const [cardType, setCardType] = (0, import_react.useState)(item.card_type || "STANDARD");
	function save() {
		if (!title.trim()) {
			toast.error("Section title is required.");
			return;
		}
		const cleanKey = key.trim() || title.toLowerCase().replace(/[^a-z0-9]+/g, "_");
		const n = Number(limit);
		if (!Number.isInteger(n) || n < 1 || n > 100) {
			toast.error("Item limit must be 1–100.");
			return;
		}
		if (!source.trim()) {
			toast.error("Backend source endpoint is required.");
			return;
		}
		const updated = {
			id: item.id || cleanKey,
			key: cleanKey,
			title: title.trim(),
			enabled: item.enabled !== false,
			badge: badge.trim(),
			card_type: cardType,
			config: {
				itemLimit: n,
				source: source.trim()
			}
		};
		mutate("sections", (a) => {
			if (a.some((x) => x.id === item.id)) return a.map((x) => x.id === item.id ? updated : x);
			return [...a, updated];
		}, item.title ? "Updated section" : "Added new section", updated.title);
		toast.success("Saved to draft");
		onClose();
	}
	return /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Sheet, {
		open: true,
		onOpenChange: (o) => !o && onClose(),
		children: /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(SheetContent, {
			side: "bottom",
			className: "mx-auto max-w-lg max-h-[85vh] overflow-y-auto rounded-t-2xl",
			children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(SheetHeader, { children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(SheetTitle, { children: item.title ? `Edit: ${item.title}` : "Add New Home Section" }, void 0, false, {
				fileName: _jsxFileName,
				lineNumber: 210,
				columnNumber: 11
			}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(SheetDescription, { children: "Configure dynamic movies and web series shelf on the home screen." }, void 0, false, {
				fileName: _jsxFileName,
				lineNumber: 211,
				columnNumber: 11
			}, this)] }, void 0, true, {
				fileName: _jsxFileName,
				lineNumber: 209,
				columnNumber: 9
			}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
				className: "space-y-4 px-4 pb-6 pt-3",
				children: [
					/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Field, {
						label: "Section Title",
						children: /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Input, {
							placeholder: "e.g. ⚡ Action Hits or South Blockbusters",
							value: title,
							onChange: (e) => setTitle(e.target.value)
						}, void 0, false, {
							fileName: _jsxFileName,
							lineNumber: 215,
							columnNumber: 13
						}, this)
					}, void 0, false, {
						fileName: _jsxFileName,
						lineNumber: 214,
						columnNumber: 11
					}, this),
					/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
						className: "grid grid-cols-2 gap-3",
						children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Field, {
							label: "Section ID / Key",
							hint: "Internal key for app",
							children: /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Input, {
								placeholder: "action_hits",
								className: "font-mono text-xs",
								value: key,
								onChange: (e) => setKey(e.target.value)
							}, void 0, false, {
								fileName: _jsxFileName,
								lineNumber: 220,
								columnNumber: 15
							}, this)
						}, void 0, false, {
							fileName: _jsxFileName,
							lineNumber: 219,
							columnNumber: 13
						}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Field, {
							label: "Item Limit",
							hint: "Max titles loaded (1–100)",
							children: /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Input, {
								inputMode: "numeric",
								value: limit,
								onChange: (e) => setLimit(e.target.value)
							}, void 0, false, {
								fileName: _jsxFileName,
								lineNumber: 224,
								columnNumber: 15
							}, this)
						}, void 0, false, {
							fileName: _jsxFileName,
							lineNumber: 223,
							columnNumber: 13
						}, this)]
					}, void 0, true, {
						fileName: _jsxFileName,
						lineNumber: 218,
						columnNumber: 11
					}, this),
					/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Field, {
						label: "Backend Source Endpoint",
						hint: "TMDB discover route or backend proxy endpoint (e.g. /discover/movie?with_genres=28&sort_by=popularity.desc)",
						children: /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Input, {
							className: "font-mono text-xs",
							value: source,
							onChange: (e) => setSource(e.target.value)
						}, void 0, false, {
							fileName: _jsxFileName,
							lineNumber: 229,
							columnNumber: 13
						}, this)
					}, void 0, false, {
						fileName: _jsxFileName,
						lineNumber: 228,
						columnNumber: 11
					}, this),
					/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
						className: "grid grid-cols-2 gap-3",
						children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Field, {
							label: "Badge Label (Optional)",
							hint: "e.g. HOT, NEW, 4K",
							children: /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Input, {
								placeholder: "HOT",
								className: "uppercase text-xs",
								value: badge,
								onChange: (e) => setBadge(e.target.value)
							}, void 0, false, {
								fileName: _jsxFileName,
								lineNumber: 234,
								columnNumber: 15
							}, this)
						}, void 0, false, {
							fileName: _jsxFileName,
							lineNumber: 233,
							columnNumber: 13
						}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Field, {
							label: "Card Style",
							children: /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("select", {
								className: "w-full h-9 rounded-md border border-input bg-background px-3 py-1 text-xs shadow-sm focus-visible:outline-none focus-visible:ring-1 focus-visible:ring-ring",
								value: cardType,
								onChange: (e) => setCardType(e.target.value),
								children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("option", {
									value: "STANDARD",
									children: "STANDARD (Vertical Poster)"
								}, void 0, false, {
									fileName: _jsxFileName,
									lineNumber: 239,
									columnNumber: 17
								}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("option", {
									value: "SMALL",
									children: "SMALL (Compact)"
								}, void 0, false, {
									fileName: _jsxFileName,
									lineNumber: 240,
									columnNumber: 17
								}, this)]
							}, void 0, true, {
								fileName: _jsxFileName,
								lineNumber: 238,
								columnNumber: 15
							}, this)
						}, void 0, false, {
							fileName: _jsxFileName,
							lineNumber: 237,
							columnNumber: 13
						}, this)]
					}, void 0, true, {
						fileName: _jsxFileName,
						lineNumber: 232,
						columnNumber: 11
					}, this),
					/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
						className: "flex gap-2 pt-2",
						children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Button, {
							variant: "secondary",
							className: "flex-1",
							onClick: onClose,
							children: "Cancel"
						}, void 0, false, {
							fileName: _jsxFileName,
							lineNumber: 246,
							columnNumber: 13
						}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Button, {
							className: "flex-1",
							onClick: save,
							children: "Save to draft"
						}, void 0, false, {
							fileName: _jsxFileName,
							lineNumber: 249,
							columnNumber: 13
						}, this)]
					}, void 0, true, {
						fileName: _jsxFileName,
						lineNumber: 245,
						columnNumber: 11
					}, this)
				]
			}, void 0, true, {
				fileName: _jsxFileName,
				lineNumber: 213,
				columnNumber: 9
			}, this)]
		}, void 0, true, {
			fileName: _jsxFileName,
			lineNumber: 208,
			columnNumber: 7
		}, this)
	}, void 0, false, {
		fileName: _jsxFileName,
		lineNumber: 207,
		columnNumber: 10
	}, this);
}
function CuratedCollectionModal({ item, onClose }) {
	const [id, setId] = (0, import_react.useState)(item.id);
	const [name, setName] = (0, import_react.useState)(item.name);
	const [description, setDescription] = (0, import_react.useState)(item.description || "");
	const [badge, setBadge] = (0, import_react.useState)(item.badge || "ACTION");
	const [themeColor, setThemeColor] = (0, import_react.useState)(item.themeColor || "#E50914");
	const [bannerImage, setBannerImage] = (0, import_react.useState)(item.bannerImage || "");
	const [idsInput, setIdsInput] = (0, import_react.useState)(item.tmdbIds.join(", "));
	function save() {
		if (!name.trim()) {
			toast.error("Collection title is required.");
			return;
		}
		const cleanId = id.trim() || name.toLowerCase().replace(/[^a-z0-9]+/g, "_");
		const parsedIds = idsInput.split(/[,\s]+/).map((x) => x.trim()).filter((x) => /^\d+$/.test(x));
		const updated = {
			id: cleanId,
			name: name.trim(),
			description: description.trim(),
			badge: badge.trim().toUpperCase(),
			themeColor: themeColor.trim() || "#E50914",
			bannerImage: bannerImage.trim(),
			enabled: item.enabled !== false,
			tmdbIds: Array.from(new Set(parsedIds))
		};
		mutate("curated", (a) => {
			if (a.some((c) => c.id === item.id)) return a.map((c) => c.id === item.id ? updated : c);
			return [updated, ...a];
		}, item.name ? "Updated collection" : "Added collection", updated.name);
		toast.success("Saved to draft");
		onClose();
	}
	return /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Sheet, {
		open: true,
		onOpenChange: (o) => !o && onClose(),
		children: /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(SheetContent, {
			side: "bottom",
			className: "mx-auto max-w-xl max-h-[85vh] overflow-y-auto rounded-t-2xl",
			children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(SheetHeader, { children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(SheetTitle, { children: item.name ? `Edit: ${item.name}` : "Add New Curated Collection" }, void 0, false, {
				fileName: _jsxFileName,
				lineNumber: 301,
				columnNumber: 11
			}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(SheetDescription, { children: "Curated collections appear as featured shelves and ranking lists on the mobile home screen." }, void 0, false, {
				fileName: _jsxFileName,
				lineNumber: 302,
				columnNumber: 11
			}, this)] }, void 0, true, {
				fileName: _jsxFileName,
				lineNumber: 300,
				columnNumber: 9
			}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
				className: "space-y-4 px-4 pb-6 pt-3",
				children: [
					/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
						className: "grid grid-cols-2 gap-3",
						children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Field, {
							label: "Collection Title",
							children: /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Input, {
								placeholder: "e.g. Action Blockbusters",
								value: name,
								onChange: (e) => setName(e.target.value)
							}, void 0, false, {
								fileName: _jsxFileName,
								lineNumber: 310,
								columnNumber: 15
							}, this)
						}, void 0, false, {
							fileName: _jsxFileName,
							lineNumber: 309,
							columnNumber: 13
						}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Field, {
							label: "Collection ID",
							hint: "Unique key (e.g. action_hits)",
							children: /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Input, {
								placeholder: "action_blockbusters",
								value: id,
								className: "font-mono text-xs",
								onChange: (e) => setId(e.target.value)
							}, void 0, false, {
								fileName: _jsxFileName,
								lineNumber: 314,
								columnNumber: 15
							}, this)
						}, void 0, false, {
							fileName: _jsxFileName,
							lineNumber: 313,
							columnNumber: 13
						}, this)]
					}, void 0, true, {
						fileName: _jsxFileName,
						lineNumber: 308,
						columnNumber: 11
					}, this),
					/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Field, {
						label: "Subtitle / Tagline",
						children: /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Input, {
							placeholder: "e.g. High octane thrillers & battles",
							value: description,
							onChange: (e) => setDescription(e.target.value)
						}, void 0, false, {
							fileName: _jsxFileName,
							lineNumber: 319,
							columnNumber: 13
						}, this)
					}, void 0, false, {
						fileName: _jsxFileName,
						lineNumber: 318,
						columnNumber: 11
					}, this),
					/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
						className: "grid grid-cols-2 gap-3",
						children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Field, {
							label: "Badge Text",
							hint: "Small label on card (e.g. ACTION, SURVIVAL)",
							children: /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Input, {
								placeholder: "ACTION",
								value: badge,
								className: "uppercase",
								onChange: (e) => setBadge(e.target.value)
							}, void 0, false, {
								fileName: _jsxFileName,
								lineNumber: 324,
								columnNumber: 15
							}, this)
						}, void 0, false, {
							fileName: _jsxFileName,
							lineNumber: 323,
							columnNumber: 13
						}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Field, {
							label: "Theme Color",
							hint: "Hex color code",
							children: /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
								className: "flex items-center gap-2",
								children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("input", {
									type: "color",
									value: themeColor.startsWith("#") ? themeColor : "#E50914",
									onChange: (e) => setThemeColor(e.target.value),
									className: "h-9 w-10 cursor-pointer rounded border border-border bg-transparent p-0.5"
								}, void 0, false, {
									fileName: _jsxFileName,
									lineNumber: 329,
									columnNumber: 17
								}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Input, {
									placeholder: "#E50914",
									value: themeColor,
									className: "font-mono text-xs",
									onChange: (e) => setThemeColor(e.target.value)
								}, void 0, false, {
									fileName: _jsxFileName,
									lineNumber: 330,
									columnNumber: 17
								}, this)]
							}, void 0, true, {
								fileName: _jsxFileName,
								lineNumber: 328,
								columnNumber: 15
							}, this)
						}, void 0, false, {
							fileName: _jsxFileName,
							lineNumber: 327,
							columnNumber: 13
						}, this)]
					}, void 0, true, {
						fileName: _jsxFileName,
						lineNumber: 322,
						columnNumber: 11
					}, this),
					/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Field, {
						label: "Banner Image URL (Optional)",
						hint: "Header background image",
						children: /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Input, {
							placeholder: "https://image.tmdb.org/t/p/w1280/...",
							value: bannerImage,
							className: "text-xs",
							onChange: (e) => setBannerImage(e.target.value)
						}, void 0, false, {
							fileName: _jsxFileName,
							lineNumber: 336,
							columnNumber: 13
						}, this)
					}, void 0, false, {
						fileName: _jsxFileName,
						lineNumber: 335,
						columnNumber: 11
					}, this),
					/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Field, {
						label: "TMDB Movie & Series IDs",
						hint: "Enter numeric TMDB IDs separated by commas or spaces. Order determines ranking in app.",
						children: /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("textarea", {
							className: "w-full min-h-[90px] rounded-md border border-input bg-transparent px-3 py-2 text-xs font-mono shadow-sm focus-visible:outline-none focus-visible:ring-1 focus-visible:ring-ring",
							placeholder: "533535, 579974, 866398, 734253, 986056, 27205",
							value: idsInput,
							onChange: (e) => setIdsInput(e.target.value)
						}, void 0, false, {
							fileName: _jsxFileName,
							lineNumber: 340,
							columnNumber: 13
						}, this)
					}, void 0, false, {
						fileName: _jsxFileName,
						lineNumber: 339,
						columnNumber: 11
					}, this),
					/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
						className: "flex gap-2 pt-3",
						children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Button, {
							variant: "secondary",
							className: "flex-1",
							onClick: onClose,
							children: "Cancel"
						}, void 0, false, {
							fileName: _jsxFileName,
							lineNumber: 344,
							columnNumber: 13
						}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Button, {
							className: "flex-1",
							onClick: save,
							children: "Save to draft"
						}, void 0, false, {
							fileName: _jsxFileName,
							lineNumber: 347,
							columnNumber: 13
						}, this)]
					}, void 0, true, {
						fileName: _jsxFileName,
						lineNumber: 343,
						columnNumber: 11
					}, this)
				]
			}, void 0, true, {
				fileName: _jsxFileName,
				lineNumber: 307,
				columnNumber: 9
			}, this)]
		}, void 0, true, {
			fileName: _jsxFileName,
			lineNumber: 299,
			columnNumber: 7
		}, this)
	}, void 0, false, {
		fileName: _jsxFileName,
		lineNumber: 298,
		columnNumber: 10
	}, this);
}
//#endregion
export { SectionsPage as component };
