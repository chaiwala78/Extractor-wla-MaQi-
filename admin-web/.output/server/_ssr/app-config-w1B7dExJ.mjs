import { i as __toESM } from "../_runtime.mjs";
import { u as require_react } from "../_libs/@floating-ui/react-dom+[...].mjs";
import { t as require_jsx_dev_runtime } from "../_libs/react.mjs";
import { t as Button } from "./store-CupEcDsE.mjs";
import { B as Copy, I as ExternalLink, W as CircleCheck, c as Sparkles, d as ShieldCheck, u as SlidersHorizontal, z as Download } from "../_libs/lucide-react.mjs";
import { a as PageHeader, r as Field } from "./kit-D9Bfy9_N.mjs";
import { d as getSavedGoogleAccessToken, g as publishLiveRemoteConfig, p as loadLiveRemoteConfig, u as generateFirebaseRemoteConfigTemplate, v as requestRemoteConfigGoogleAuth } from "./firebase-BOZjV8Ph.mjs";
import { t as Input } from "./input-PjV2CE9X.mjs";
import { t as Textarea } from "./textarea-Bn5VTdVX.mjs";
import { t as Switch } from "./switch-DSIRs_3L.mjs";
import { n as toast } from "../_libs/sonner.mjs";
//#region node_modules/.nitro/vite/services/ssr/assets/app-config-w1B7dExJ.js
var import_react = /* @__PURE__ */ __toESM(require_react());
var import_jsx_dev_runtime = require_jsx_dev_runtime();
var REMOTE_CONFIG_DEFAULTS = {
	maintenance_mode: false,
	maintenance_message: "FATAL ERROR 403: AndroidRuntime: FATAL EXCEPTION: java.lang.IllegalStateException: Application state validation failed  at android.app.ActivityThread.performLaunchActivity(ActivityThread.java) at android.app.ActivityThread.handleLaunchActivity(ActivityThread.java)  Caused by: java.lang.SecurityException: Application integrity verification failed.  E/AndroidRuntime: FATAL EXCEPTION E/PackageManager: Package validation failed E/System: Unauthorized Modification Detected. App integrity verification failed. Access restricted due to a security policy violation.",
	force_update: false,
	minimum_app_version: "1.0",
	update_url: "https://github.com/mramir21988-blip/Loda-lehsun-/releases/download/Loda/app-debug.-.2026-08-29T021633.668.apk",
	announcement_enabled: false,
	announcement_id: "v1_welcome",
	announcement_title: "Welcome to MaQi!",
	announcement_message: "Enjoy high-speed anime and movie streaming with updated features."
};
function validateRemoteConfig(c) {
	const e = {};
	if (!/^\d+(\.\d+){0,3}$/.test(c.minimum_app_version.trim())) e.minimum_app_version = "Use a version like 1.0 or 1.2.3";
	try {
		if (new URL(c.update_url).protocol !== "https:") e.update_url = "Must start with https://";
	} catch {
		e.update_url = "Enter a valid URL";
	}
	if (!c.announcement_id.trim()) e.announcement_id = "Required — change it to re-show the popup";
	if (c.announcement_title.length > 100) e.announcement_title = "Max 100 characters";
	if (c.announcement_message.length > 500) e.announcement_message = "Max 500 characters";
	if (c.maintenance_message.length > 500) e.maintenance_message = "Max 500 characters";
	return e;
}
var KEY = "maqi-remote-config-demo";
function loadPublishedConfig() {
	try {
		const raw = localStorage.getItem(KEY);
		if (raw) return {
			...REMOTE_CONFIG_DEFAULTS,
			...JSON.parse(raw)
		};
	} catch {}
	return REMOTE_CONFIG_DEFAULTS;
}
/** Demo only: saves locally. Real publish must go through a protected server endpoint using a Firebase service account. */
function saveDemoConfig(c) {
	localStorage.setItem(KEY, JSON.stringify(c));
}
function changedConfigKeys(a, b) {
	return Object.keys(a).filter((k) => a[k] !== b[k]);
}
var _jsxFileName = "/app/applet/admin-web/src/routes/app-config.tsx?tsr-split=component";
function AppConfigPage() {
	const [published, setPublished] = (0, import_react.useState)(REMOTE_CONFIG_DEFAULTS);
	const [draft, setDraft] = (0, import_react.useState)(REMOTE_CONFIG_DEFAULTS);
	const [busy, setBusy] = (0, import_react.useState)(false);
	const [googleConnected, setGoogleConnected] = (0, import_react.useState)(false);
	const [syncingGoogle, setSyncingGoogle] = (0, import_react.useState)(false);
	const [copied, setCopied] = (0, import_react.useState)(false);
	(0, import_react.useEffect)(() => {
		const token = getSavedGoogleAccessToken();
		setGoogleConnected(Boolean(token));
		async function load() {
			const live = await loadLiveRemoteConfig();
			if (live) {
				const merged = {
					...REMOTE_CONFIG_DEFAULTS,
					...live
				};
				setPublished(merged);
				setDraft(merged);
			} else {
				const p = loadPublishedConfig();
				setPublished(p);
				setDraft(p);
			}
		}
		load();
	}, []);
	const set = (k, v) => setDraft((d) => ({
		...d,
		[k]: v
	}));
	const errors = validateRemoteConfig(draft);
	const changed = changedConfigKeys(published, draft);
	const hasErrors = Object.keys(errors).length > 0;
	async function handleConnectGoogle() {
		setSyncingGoogle(true);
		try {
			await requestRemoteConfigGoogleAuth();
			setGoogleConnected(true);
			toast.success("Connected to Google Cloud & Firebase Remote Config! 🚀");
			const live = await loadLiveRemoteConfig();
			if (live) {
				const merged = {
					...REMOTE_CONFIG_DEFAULTS,
					...live
				};
				setPublished(merged);
				setDraft(merged);
			}
		} catch (err) {
			toast.error("Google authentication failed: " + (err.message || "Unknown error"));
		} finally {
			setSyncingGoogle(false);
		}
	}
	async function publish() {
		if (hasErrors) return;
		if (!window.confirm(`Publish ${changed.length} change(s) live to Firebase Remote Config & Mobile App?\n\n${changed.join("\n")}`)) return;
		setBusy(true);
		try {
			const res = await publishLiveRemoteConfig(draft);
			saveDemoConfig(draft);
			setPublished(draft);
			if (res.remoteConfigApiUpdated) toast.success(`Published directly to Firebase Remote Config! Version: ${res.versionNumber || "updated"} 🚀`);
			else if (res.apiError) toast.warning("Saved to Firestore & Cloudflare KV! Note: Firebase Remote Config API returned: " + res.apiError + ". You can use the 1-Click JSON tool below to update Firebase Console in 2 seconds.");
			else toast.success("Saved to Firestore & Edge KV! Connect your Google Account for instant Remote Config API push.");
		} catch (err) {
			toast.error("Failed to publish config: " + (err.message || "Unknown error"));
		} finally {
			setBusy(false);
		}
	}
	function handleCopyJson() {
		const template = generateFirebaseRemoteConfigTemplate(draft);
		const jsonStr = JSON.stringify(template, null, 2);
		navigator.clipboard.writeText(jsonStr);
		setCopied(true);
		toast.success("Firebase Remote Config JSON copied to clipboard! 📋", { description: "Paste into Firebase Console ➔ Remote Config ➔ Publish a template." });
		setTimeout(() => setCopied(false), 2500);
	}
	function handleDownloadJson() {
		const template = generateFirebaseRemoteConfigTemplate(draft);
		const jsonStr = JSON.stringify(template, null, 2);
		const blob = new Blob([jsonStr], { type: "application/json" });
		const url = URL.createObjectURL(blob);
		const a = document.createElement("a");
		a.href = url;
		a.download = `remote_config_maqi_${Date.now()}.json`;
		document.body.appendChild(a);
		a.click();
		document.body.removeChild(a);
		URL.revokeObjectURL(url);
		toast.success("Downloaded remote_config.json 📥");
	}
	return /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(import_jsx_dev_runtime.Fragment, { children: [
		/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(PageHeader, {
			eyebrow: "Firebase Remote Config",
			title: "App Remote Control",
			action: /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
				className: "flex items-center gap-2",
				children: googleConnected ? /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("span", {
					className: "inline-flex items-center gap-1.5 rounded-full border border-emerald-500/30 bg-emerald-500/10 px-3 py-1 text-xs font-medium text-emerald-400",
					children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("span", { className: "h-1.5 w-1.5 rounded-full bg-emerald-400 animate-pulse" }, void 0, false, {
						fileName: _jsxFileName,
						lineNumber: 118,
						columnNumber: 17
					}, this), "Remote Config API Active"]
				}, void 0, true, {
					fileName: _jsxFileName,
					lineNumber: 117,
					columnNumber: 32
				}, this) : /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Button, {
					size: "sm",
					variant: "outline",
					onClick: handleConnectGoogle,
					disabled: syncingGoogle,
					className: "h-8 gap-1.5 text-xs border-amber-500/30 text-amber-400 hover:bg-amber-500/10",
					children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Sparkles, { className: "h-3.5 w-3.5" }, void 0, false, {
						fileName: _jsxFileName,
						lineNumber: 121,
						columnNumber: 17
					}, this), syncingGoogle ? "Connecting..." : "Connect Firebase API"]
				}, void 0, true, {
					fileName: _jsxFileName,
					lineNumber: 120,
					columnNumber: 25
				}, this)
			}, void 0, false, {
				fileName: _jsxFileName,
				lineNumber: 116,
				columnNumber: 87
			}, this),
			children: "Controls the MaQi Android app live in real-time. Changes to maintenance mode, force update, and popup notices reflect immediately on all user devices."
		}, void 0, false, {
			fileName: _jsxFileName,
			lineNumber: 116,
			columnNumber: 7
		}, this),
		/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
			className: "space-y-5 pb-28",
			children: [
				/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
					className: "rounded-2xl border border-border bg-secondary p-4 sm:p-5 backdrop-blur-xl",
					children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
						className: "flex flex-col sm:flex-row sm:items-center justify-between gap-3 pb-3 border-b border-border",
						children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
							className: "flex items-center gap-2.5",
							children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
								className: "flex h-9 w-9 items-center justify-center rounded-xl bg-red-600/20 text-red-500",
								children: /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(SlidersHorizontal, { className: "h-5 w-5" }, void 0, false, {
									fileName: _jsxFileName,
									lineNumber: 134,
									columnNumber: 17
								}, this)
							}, void 0, false, {
								fileName: _jsxFileName,
								lineNumber: 133,
								columnNumber: 15
							}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", { children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("h3", {
								className: "text-sm font-semibold text-foreground",
								children: "Firebase Remote Config Integration"
							}, void 0, false, {
								fileName: _jsxFileName,
								lineNumber: 137,
								columnNumber: 17
							}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("p", {
								className: "text-[11px] text-muted-foreground",
								children: [
									"Project: ",
									/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("code", {
										className: "text-red-400",
										children: "maqi-f2c36"
									}, void 0, false, {
										fileName: _jsxFileName,
										lineNumber: 139,
										columnNumber: 28
									}, this),
									" · Parameter Schema v24"
								]
							}, void 0, true, {
								fileName: _jsxFileName,
								lineNumber: 138,
								columnNumber: 17
							}, this)] }, void 0, true, {
								fileName: _jsxFileName,
								lineNumber: 136,
								columnNumber: 15
							}, this)]
						}, void 0, true, {
							fileName: _jsxFileName,
							lineNumber: 132,
							columnNumber: 13
						}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
							className: "flex flex-wrap items-center gap-2",
							children: [
								/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Button, {
									size: "sm",
									variant: "outline",
									onClick: handleCopyJson,
									className: "h-8 gap-1.5 text-xs bg-secondary hover:bg-muted text-foreground border-border",
									children: [copied ? /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(CircleCheck, { className: "h-3.5 w-3.5 text-emerald-400" }, void 0, false, {
										fileName: _jsxFileName,
										lineNumber: 146,
										columnNumber: 27
									}, this) : /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Copy, { className: "h-3.5 w-3.5" }, void 0, false, {
										fileName: _jsxFileName,
										lineNumber: 146,
										columnNumber: 87
									}, this), copied ? "Copied!" : "Copy Firebase JSON"]
								}, void 0, true, {
									fileName: _jsxFileName,
									lineNumber: 145,
									columnNumber: 15
								}, this),
								/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Button, {
									size: "sm",
									variant: "outline",
									onClick: handleDownloadJson,
									className: "h-8 gap-1.5 text-xs bg-secondary hover:bg-muted text-foreground border-border",
									children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Download, { className: "h-3.5 w-3.5" }, void 0, false, {
										fileName: _jsxFileName,
										lineNumber: 151,
										columnNumber: 17
									}, this), " Download JSON"]
								}, void 0, true, {
									fileName: _jsxFileName,
									lineNumber: 150,
									columnNumber: 15
								}, this),
								/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("a", {
									href: "https://console.firebase.google.com/project/maqi-f2c36/config",
									target: "_blank",
									rel: "noreferrer",
									className: "inline-flex h-8 items-center gap-1.5 rounded-md border border-border bg-secondary px-3 text-xs font-medium text-foreground hover:bg-muted transition",
									children: ["Firebase Console ", /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(ExternalLink, { className: "h-3 w-3" }, void 0, false, {
										fileName: _jsxFileName,
										lineNumber: 155,
										columnNumber: 34
									}, this)]
								}, void 0, true, {
									fileName: _jsxFileName,
									lineNumber: 154,
									columnNumber: 15
								}, this)
							]
						}, void 0, true, {
							fileName: _jsxFileName,
							lineNumber: 144,
							columnNumber: 13
						}, this)]
					}, void 0, true, {
						fileName: _jsxFileName,
						lineNumber: 131,
						columnNumber: 11
					}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
						className: "pt-3 text-[11px] text-muted-foreground flex items-start gap-2",
						children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(ShieldCheck, { className: "h-4 w-4 text-emerald-400 shrink-0 mt-0.5" }, void 0, false, {
							fileName: _jsxFileName,
							lineNumber: 161,
							columnNumber: 13
						}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("span", { children: [
							"Jab aap ",
							/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("strong", {
								className: "text-foreground",
								children: "\"Publish to App\""
							}, void 0, false, {
								fileName: _jsxFileName,
								lineNumber: 163,
								columnNumber: 23
							}, this),
							" dabate hain, ye seedha Firebase Remote Config REST API, Firestore document, aur Cloudflare Worker ko update karta hai."
						] }, void 0, true, {
							fileName: _jsxFileName,
							lineNumber: 162,
							columnNumber: 13
						}, this)]
					}, void 0, true, {
						fileName: _jsxFileName,
						lineNumber: 160,
						columnNumber: 11
					}, this)]
				}, void 0, true, {
					fileName: _jsxFileName,
					lineNumber: 130,
					columnNumber: 9
				}, this),
				/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Card, {
					title: "Maintenance Mode",
					k: "maintenance_mode",
					on: draft.maintenance_mode,
					onToggle: (v) => set("maintenance_mode", v),
					warn: draft.maintenance_mode ? "⚠️ App will be blocked for ALL users with the maintenance screen" : void 0,
					children: /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Field, {
						label: "Maintenance Message shown to users",
						hint: errors.maintenance_message,
						children: /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Textarea, {
							rows: 3,
							value: draft.maintenance_message,
							onChange: (e) => set("maintenance_message", e.target.value),
							className: "font-mono text-xs"
						}, void 0, false, {
							fileName: _jsxFileName,
							lineNumber: 171,
							columnNumber: 13
						}, this)
					}, void 0, false, {
						fileName: _jsxFileName,
						lineNumber: 170,
						columnNumber: 11
					}, this)
				}, void 0, false, {
					fileName: _jsxFileName,
					lineNumber: 169,
					columnNumber: 9
				}, this),
				/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Card, {
					title: "Force App Update",
					k: "force_update",
					on: draft.force_update,
					onToggle: (v) => set("force_update", v),
					warn: draft.force_update ? "Users on an older version must update before watching" : void 0,
					children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Field, {
						label: "Minimum Required Version (e.g. 1.0 or 2.1)",
						hint: errors.minimum_app_version,
						children: /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Input, {
							inputMode: "decimal",
							value: draft.minimum_app_version,
							onChange: (e) => set("minimum_app_version", e.target.value),
							className: "font-mono"
						}, void 0, false, {
							fileName: _jsxFileName,
							lineNumber: 178,
							columnNumber: 13
						}, this)
					}, void 0, false, {
						fileName: _jsxFileName,
						lineNumber: 177,
						columnNumber: 11
					}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Field, {
						label: "New APK Download Link",
						hint: errors.update_url,
						children: /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Textarea, {
							rows: 2,
							value: draft.update_url,
							onChange: (e) => set("update_url", e.target.value),
							className: "font-mono text-xs"
						}, void 0, false, {
							fileName: _jsxFileName,
							lineNumber: 181,
							columnNumber: 13
						}, this)
					}, void 0, false, {
						fileName: _jsxFileName,
						lineNumber: 180,
						columnNumber: 11
					}, this)]
				}, void 0, true, {
					fileName: _jsxFileName,
					lineNumber: 176,
					columnNumber: 9
				}, this),
				/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Card, {
					title: "Global Popup Announcement",
					k: "announcement_enabled",
					on: draft.announcement_enabled,
					onToggle: (v) => set("announcement_enabled", v),
					children: [
						/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Field, {
							label: "Announcement ID",
							hint: errors.announcement_id ?? "Change ID (e.g. v2_update) to re-show the popup to users who already dismissed it",
							children: /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Input, {
								value: draft.announcement_id,
								onChange: (e) => set("announcement_id", e.target.value),
								className: "font-mono"
							}, void 0, false, {
								fileName: _jsxFileName,
								lineNumber: 188,
								columnNumber: 13
							}, this)
						}, void 0, false, {
							fileName: _jsxFileName,
							lineNumber: 187,
							columnNumber: 11
						}, this),
						/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Field, {
							label: "Notice Title",
							hint: errors.announcement_title,
							children: /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Input, {
								value: draft.announcement_title,
								onChange: (e) => set("announcement_title", e.target.value)
							}, void 0, false, {
								fileName: _jsxFileName,
								lineNumber: 191,
								columnNumber: 13
							}, this)
						}, void 0, false, {
							fileName: _jsxFileName,
							lineNumber: 190,
							columnNumber: 11
						}, this),
						/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Field, {
							label: "Notice Message",
							hint: errors.announcement_message,
							children: /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Textarea, {
								rows: 3,
								value: draft.announcement_message,
								onChange: (e) => set("announcement_message", e.target.value)
							}, void 0, false, {
								fileName: _jsxFileName,
								lineNumber: 194,
								columnNumber: 13
							}, this)
						}, void 0, false, {
							fileName: _jsxFileName,
							lineNumber: 193,
							columnNumber: 11
						}, this),
						draft.announcement_enabled && /* @__PURE__ */ (void 0)("div", {
							className: "rounded-xl border border-primary/30 bg-primary/10 p-3.5",
							children: [
								/* @__PURE__ */ (void 0)("p", {
									className: "eyebrow mb-1 text-primary",
									children: "In-App Preview"
								}, void 0, false, {
									fileName: _jsxFileName,
									lineNumber: 197,
									columnNumber: 15
								}, this),
								/* @__PURE__ */ (void 0)("p", {
									className: "font-semibold text-foreground",
									children: draft.announcement_title || "Notice Title"
								}, void 0, false, {
									fileName: _jsxFileName,
									lineNumber: 198,
									columnNumber: 15
								}, this),
								/* @__PURE__ */ (void 0)("p", {
									className: "text-sm text-muted-foreground mt-0.5",
									children: draft.announcement_message || "Message content..."
								}, void 0, false, {
									fileName: _jsxFileName,
									lineNumber: 199,
									columnNumber: 15
								}, this)
							]
						}, void 0, true, {
							fileName: _jsxFileName,
							lineNumber: 196,
							columnNumber: 42
						}, this)
					]
				}, void 0, true, {
					fileName: _jsxFileName,
					lineNumber: 186,
					columnNumber: 9
				}, this)
			]
		}, void 0, true, {
			fileName: _jsxFileName,
			lineNumber: 128,
			columnNumber: 7
		}, this),
		changed.length > 0 && /* @__PURE__ */ (void 0)("div", {
			className: "fixed inset-x-0 bottom-[60px] z-30 border-t border-border bg-card/95 backdrop-blur-xl px-4 py-3 md:bottom-0 md:left-56 shadow-2xl",
			children: /* @__PURE__ */ (void 0)("div", {
				className: "mx-auto flex max-w-5xl items-center justify-between gap-3",
				children: [/* @__PURE__ */ (void 0)("p", {
					className: "text-xs text-muted-foreground",
					children: [
						/* @__PURE__ */ (void 0)("span", {
							className: "text-foreground font-semibold",
							children: changed.length
						}, void 0, false, {
							fileName: _jsxFileName,
							lineNumber: 210,
							columnNumber: 15
						}, this),
						" pending change",
						changed.length > 1 ? "s" : "",
						hasErrors && /* @__PURE__ */ (void 0)("span", {
							className: "text-destructive",
							children: " · please fix errors"
						}, void 0, false, {
							fileName: _jsxFileName,
							lineNumber: 212,
							columnNumber: 29
						}, this)
					]
				}, void 0, true, {
					fileName: _jsxFileName,
					lineNumber: 209,
					columnNumber: 13
				}, this), /* @__PURE__ */ (void 0)("div", {
					className: "flex gap-2",
					children: [/* @__PURE__ */ (void 0)(Button, {
						size: "sm",
						variant: "ghost",
						onClick: () => setDraft(published),
						children: "Discard"
					}, void 0, false, {
						fileName: _jsxFileName,
						lineNumber: 215,
						columnNumber: 15
					}, this), /* @__PURE__ */ (void 0)(Button, {
						size: "sm",
						disabled: hasErrors || busy,
						onClick: publish,
						className: "bg-red-600 hover:bg-red-700 text-white shadow-lg shadow-red-600/20 font-semibold",
						children: busy ? "Publishing..." : "Publish to App & Firebase"
					}, void 0, false, {
						fileName: _jsxFileName,
						lineNumber: 218,
						columnNumber: 15
					}, this)]
				}, void 0, true, {
					fileName: _jsxFileName,
					lineNumber: 214,
					columnNumber: 13
				}, this)]
			}, void 0, true, {
				fileName: _jsxFileName,
				lineNumber: 208,
				columnNumber: 11
			}, this)
		}, void 0, false, {
			fileName: _jsxFileName,
			lineNumber: 207,
			columnNumber: 30
		}, this)
	] }, void 0, true, {
		fileName: _jsxFileName,
		lineNumber: 115,
		columnNumber: 10
	}, this);
}
function Card({ title, k, on, onToggle, warn, children }) {
	return /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("section", {
		className: "glass rounded-2xl p-4 md:p-5 border border-border bg-secondary",
		children: [
			/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
				className: "flex items-center justify-between gap-3 pb-3",
				children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", { children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("h2", {
					className: "text-base font-semibold",
					children: title
				}, void 0, false, {
					fileName: _jsxFileName,
					lineNumber: 244,
					columnNumber: 11
				}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("p", {
					className: "font-mono text-xs text-muted-foreground",
					children: k
				}, void 0, false, {
					fileName: _jsxFileName,
					lineNumber: 245,
					columnNumber: 11
				}, this)] }, void 0, true, {
					fileName: _jsxFileName,
					lineNumber: 243,
					columnNumber: 9
				}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Switch, {
					checked: on,
					"aria-label": title,
					onCheckedChange: onToggle
				}, void 0, false, {
					fileName: _jsxFileName,
					lineNumber: 247,
					columnNumber: 9
				}, this)]
			}, void 0, true, {
				fileName: _jsxFileName,
				lineNumber: 242,
				columnNumber: 7
			}, this),
			warn && /* @__PURE__ */ (void 0)("p", {
				className: "mb-3 rounded-lg border border-warning/30 bg-warning/10 p-2.5 text-xs text-warning",
				children: warn
			}, void 0, false, {
				fileName: _jsxFileName,
				lineNumber: 249,
				columnNumber: 16
			}, this),
			/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
				className: "space-y-3",
				children
			}, void 0, false, {
				fileName: _jsxFileName,
				lineNumber: 252,
				columnNumber: 7
			}, this)
		]
	}, void 0, true, {
		fileName: _jsxFileName,
		lineNumber: 241,
		columnNumber: 10
	}, this);
}
//#endregion
export { AppConfigPage as component };
