import { t as require_jsx_dev_runtime } from "../_libs/react.mjs";
import { a as changedKeys, m as useAdmin } from "./store-CupEcDsE.mjs";
import { a as PageHeader, o as Poster, s as Ready } from "./kit-D9Bfy9_N.mjs";
import { b as Link } from "../_libs/@tanstack/react-router+[...].mjs";
//#region node_modules/.nitro/vite/services/ssr/assets/routes-CLdAJe3m.js
var import_jsx_dev_runtime = require_jsx_dev_runtime();
var _jsxFileName = "/app/applet/admin-web/src/routes/index.tsx?tsr-split=component";
function Overview() {
	const s = useAdmin();
	return /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(import_jsx_dev_runtime.Fragment, { children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(PageHeader, {
		eyebrow: "MaQi Admin",
		title: "Overview"
	}, void 0, false, {
		fileName: _jsxFileName,
		lineNumber: 8,
		columnNumber: 7
	}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Ready, { children: s.draft && (() => {
		const d = s.draft;
		const stats = [
			{
				to: "/sections",
				label: "Curated Collections",
				value: d.curated.length,
				sub: `${d.curated.filter((c) => c.enabled !== false).length} active`
			},
			{
				to: "/banners",
				label: "Hero banners",
				value: d.banners.filter((b) => b.enabled).length,
				sub: `of ${d.banners.length} active`
			},
			{
				to: "/sections",
				label: "Home sections",
				value: d.sections.filter((x) => x.enabled).length,
				sub: `of ${d.sections.length} enabled`
			},
			{
				to: "/providers",
				label: "Providers",
				value: d.providers.filter((p) => p.enabled).length,
				sub: `of ${d.providers.length} enabled`
			}
		];
		const pending = changedKeys(s).length;
		const hero = d.banners.find((b) => b.enabled);
		return /* @__PURE__ */ (void 0)("div", {
			className: "space-y-6",
			children: [
				hero && /* @__PURE__ */ (void 0)(Link, {
					to: "/banners",
					className: "group relative block aspect-[16/9] overflow-hidden glass rounded-2xl md:aspect-[21/8]",
					children: [
						/* @__PURE__ */ (void 0)(Poster, {
							imageKey: hero.imageKey,
							title: hero.title,
							className: "absolute inset-0 aspect-auto h-full w-full rounded-none"
						}, void 0, false, {
							fileName: _jsxFileName,
							lineNumber: 37,
							columnNumber: 19
						}, this),
						/* @__PURE__ */ (void 0)("div", { className: "scrim-bottom absolute inset-0" }, void 0, false, {
							fileName: _jsxFileName,
							lineNumber: 38,
							columnNumber: 19
						}, this),
						/* @__PURE__ */ (void 0)("div", {
							className: "absolute bottom-0 p-4",
							children: [
								/* @__PURE__ */ (void 0)("p", {
									className: "eyebrow",
									children: "Current lead banner"
								}, void 0, false, {
									fileName: _jsxFileName,
									lineNumber: 40,
									columnNumber: 21
								}, this),
								/* @__PURE__ */ (void 0)("p", {
									className: "font-display text-2xl font-semibold",
									children: hero.title
								}, void 0, false, {
									fileName: _jsxFileName,
									lineNumber: 41,
									columnNumber: 21
								}, this),
								/* @__PURE__ */ (void 0)("p", {
									className: "text-sm text-muted-foreground",
									children: hero.tagline
								}, void 0, false, {
									fileName: _jsxFileName,
									lineNumber: 42,
									columnNumber: 21
								}, this)
							]
						}, void 0, true, {
							fileName: _jsxFileName,
							lineNumber: 39,
							columnNumber: 19
						}, this)
					]
				}, void 0, true, {
					fileName: _jsxFileName,
					lineNumber: 36,
					columnNumber: 24
				}, this),
				/* @__PURE__ */ (void 0)("div", {
					className: "grid grid-cols-2 gap-px overflow-hidden glass rounded-2xl bg-border md:grid-cols-4",
					children: stats.map((x) => /* @__PURE__ */ (void 0)(Link, {
						to: x.to,
						className: "bg-background p-4 hover:bg-card",
						children: [
							/* @__PURE__ */ (void 0)("p", {
								className: "eyebrow",
								children: x.label
							}, void 0, false, {
								fileName: _jsxFileName,
								lineNumber: 47,
								columnNumber: 21
							}, this),
							/* @__PURE__ */ (void 0)("p", {
								className: "mt-2 font-display text-3xl font-semibold",
								children: x.value
							}, void 0, false, {
								fileName: _jsxFileName,
								lineNumber: 48,
								columnNumber: 21
							}, this),
							/* @__PURE__ */ (void 0)("p", {
								className: "text-xs text-muted-foreground",
								children: x.sub
							}, void 0, false, {
								fileName: _jsxFileName,
								lineNumber: 49,
								columnNumber: 21
							}, this)
						]
					}, x.label, true, {
						fileName: _jsxFileName,
						lineNumber: 46,
						columnNumber: 33
					}, this))
				}, void 0, false, {
					fileName: _jsxFileName,
					lineNumber: 45,
					columnNumber: 15
				}, this),
				/* @__PURE__ */ (void 0)("p", {
					className: "text-sm text-muted-foreground",
					children: pending ? /* @__PURE__ */ (void 0)(import_jsx_dev_runtime.Fragment, { children: [/* @__PURE__ */ (void 0)("span", {
						className: "text-foreground",
						children: pending
					}, void 0, false, {
						fileName: _jsxFileName,
						lineNumber: 53,
						columnNumber: 30
					}, this), " area(s) have unpublished draft changes."] }, void 0, true, {
						fileName: _jsxFileName,
						lineNumber: 53,
						columnNumber: 28
					}, this) : "No unpublished changes."
				}, void 0, false, {
					fileName: _jsxFileName,
					lineNumber: 52,
					columnNumber: 15
				}, this)
			]
		}, void 0, true, {
			fileName: _jsxFileName,
			lineNumber: 35,
			columnNumber: 16
		}, this);
	})() }, void 0, false, {
		fileName: _jsxFileName,
		lineNumber: 9,
		columnNumber: 7
	}, this)] }, void 0, true, {
		fileName: _jsxFileName,
		lineNumber: 7,
		columnNumber: 10
	}, this);
}
//#endregion
export { Overview as component };
