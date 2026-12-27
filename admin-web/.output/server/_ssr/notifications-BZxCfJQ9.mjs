import { i as __toESM } from "../_runtime.mjs";
import { u as require_react } from "../_libs/@floating-ui/react-dom+[...].mjs";
import { t as require_jsx_dev_runtime } from "../_libs/react.mjs";
import { t as Button } from "./store-CupEcDsE.mjs";
import { A as Info, B as Copy, C as LogIn, F as EyeOff, I as ExternalLink, P as Eye, S as LogOut, V as Clock, Y as Check, Z as Bell, _ as RefreshCw, c as Sparkles, d as ShieldCheck, f as ShieldAlert, h as Send, i as UserCheck, j as Image, k as KeyRound, l as Smartphone, w as Lock, x as Mail } from "../_libs/lucide-react.mjs";
import { i as onAuthStateChanged } from "../_libs/firebase__auth+tslib.mjs";
import { a as PageHeader, c as Tag, r as Field } from "./kit-D9Bfy9_N.mjs";
import "../_libs/firebase.mjs";
import { _ as registerWithEmailPassword, c as fetchNotificationHistory, f as isUserAdmin, h as logoutUser, i as auth, m as loginWithEmailPassword, s as fetchFcmTokensCount, y as sendBroadcastNotification } from "./firebase-BOZjV8Ph.mjs";
import { t as Input } from "./input-PjV2CE9X.mjs";
import { t as Textarea } from "./textarea-Bn5VTdVX.mjs";
import { n as toast } from "../_libs/sonner.mjs";
import { a as SelectValue, i as SelectTrigger, n as SelectContent, r as SelectItem, t as Select } from "./select-CNdIsiod.mjs";
import { a as DialogHeader, n as DialogContent, o as DialogTitle, r as DialogDescription, s as DialogTrigger, t as Dialog } from "./dialog-5Zy9Ru7g.mjs";
//#region node_modules/.nitro/vite/services/ssr/assets/notifications-BZxCfJQ9.js
var import_react = /* @__PURE__ */ __toESM(require_react());
var import_jsx_dev_runtime = require_jsx_dev_runtime();
var _jsxFileName$1 = "/app/applet/admin-web/src/components/admin/AdminAuthModal.tsx";
function AdminAuthModal({ currentUser, trigger, open: controlledOpen, onOpenChange: setControlledOpen, onSuccess }) {
	const [internalOpen, setInternalOpen] = (0, import_react.useState)(false);
	const isControlled = controlledOpen !== void 0;
	const isOpen = isControlled ? controlledOpen : internalOpen;
	const setIsOpen = isControlled ? setControlledOpen : setInternalOpen;
	const [email, setEmail] = (0, import_react.useState)("admin@maqi.app");
	const [password, setPassword] = (0, import_react.useState)("");
	const [showPassword, setShowPassword] = (0, import_react.useState)(false);
	const [loading, setLoading] = (0, import_react.useState)(false);
	const [isRegisterMode, setIsRegisterMode] = (0, import_react.useState)(false);
	async function handleEmailAuth(e) {
		e.preventDefault();
		if (!email.trim() || !password.trim()) {
			toast.error("Please enter both ID/Email and Password.");
			return;
		}
		if (password.length < 6) {
			toast.error("Password must be at least 6 characters.");
			return;
		}
		setLoading(true);
		try {
			if (isRegisterMode) {
				const u = await registerWithEmailPassword(email, password);
				toast.success(`Admin account created & signed in: ${u.email}! 🎉`);
			} else {
				const u = await loginWithEmailPassword(email, password);
				toast.success(`Welcome Admin: ${u.email}! 🔑`);
			}
			setIsOpen(false);
			onSuccess?.();
		} catch (err) {
			const code = err.code || "";
			const msg = err.message || "";
			if (code === "auth/invalid-credential" || code === "auth/wrong-password" || code === "auth/user-not-found") toast.error("Invalid ID or Password. If you haven't set a password yet, click 'Register / Set Password'.");
			else if (code === "auth/email-already-in-use") {
				toast.error("Account already exists! Please click 'Sign In' instead.");
				setIsRegisterMode(false);
			} else toast.error("Login failed: " + msg);
		} finally {
			setLoading(false);
		}
	}
	async function handleSignOut() {
		await logoutUser();
		toast("Logged out successfully");
		setIsOpen(false);
	}
	return /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Dialog, {
		open: isOpen,
		onOpenChange: setIsOpen,
		children: [trigger && /* @__PURE__ */ (void 0)(DialogTrigger, {
			asChild: true,
			children: trigger
		}, void 0, false, {
			fileName: _jsxFileName$1,
			lineNumber: 84,
			columnNumber: 19
		}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(DialogContent, {
			className: "glass sm:max-w-md border-border/60 bg-neutral-950/95 p-6 backdrop-blur-2xl",
			children: [
				/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(DialogHeader, {
					className: "text-left space-y-1.5",
					children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
						className: "flex items-center gap-2",
						children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
							className: "flex h-8 w-8 items-center justify-center rounded-lg bg-primary/20 text-primary",
							children: /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(KeyRound, { className: "h-4 w-4" }, void 0, false, {
								fileName: _jsxFileName$1,
								lineNumber: 89,
								columnNumber: 15
							}, this)
						}, void 0, false, {
							fileName: _jsxFileName$1,
							lineNumber: 88,
							columnNumber: 13
						}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(DialogTitle, {
							className: "text-base font-bold",
							children: "Admin Portal Access"
						}, void 0, false, {
							fileName: _jsxFileName$1,
							lineNumber: 91,
							columnNumber: 13
						}, this)]
					}, void 0, true, {
						fileName: _jsxFileName$1,
						lineNumber: 87,
						columnNumber: 11
					}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(DialogDescription, {
						className: "text-xs text-muted-foreground",
						children: "Sign in from any phone, computer, or friend's browser using your secure Admin ID & Password."
					}, void 0, false, {
						fileName: _jsxFileName$1,
						lineNumber: 93,
						columnNumber: 11
					}, this)]
				}, void 0, true, {
					fileName: _jsxFileName$1,
					lineNumber: 86,
					columnNumber: 9
				}, this),
				currentUser ? /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
					className: "space-y-4 py-2",
					children: /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
						className: "rounded-xl border border-primary/30 bg-primary/10 p-3.5 flex items-center justify-between",
						children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
							className: "flex items-center gap-2.5 min-w-0",
							children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
								className: "flex h-9 w-9 shrink-0 items-center justify-center rounded-full bg-primary text-white font-bold text-xs",
								children: (currentUser.email || "A").charAt(0).toUpperCase()
							}, void 0, false, {
								fileName: _jsxFileName$1,
								lineNumber: 102,
								columnNumber: 17
							}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
								className: "min-w-0",
								children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("p", {
									className: "text-xs font-semibold truncate text-foreground",
									children: currentUser.email
								}, void 0, false, {
									fileName: _jsxFileName$1,
									lineNumber: 106,
									columnNumber: 19
								}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("p", {
									className: "text-[10px] text-emerald-400 font-medium flex items-center gap-1",
									children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(UserCheck, { className: "h-3 w-3" }, void 0, false, {
										fileName: _jsxFileName$1,
										lineNumber: 108,
										columnNumber: 21
									}, this), isUserAdmin(currentUser.email) ? "Verified Admin Access" : "Signed In"]
								}, void 0, true, {
									fileName: _jsxFileName$1,
									lineNumber: 107,
									columnNumber: 19
								}, this)]
							}, void 0, true, {
								fileName: _jsxFileName$1,
								lineNumber: 105,
								columnNumber: 17
							}, this)]
						}, void 0, true, {
							fileName: _jsxFileName$1,
							lineNumber: 101,
							columnNumber: 15
						}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Button, {
							size: "sm",
							variant: "outline",
							onClick: handleSignOut,
							className: "h-8 gap-1 text-xs shrink-0",
							children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(LogOut, { className: "h-3 w-3" }, void 0, false, {
								fileName: _jsxFileName$1,
								lineNumber: 114,
								columnNumber: 17
							}, this), " Logout"]
						}, void 0, true, {
							fileName: _jsxFileName$1,
							lineNumber: 113,
							columnNumber: 15
						}, this)]
					}, void 0, true, {
						fileName: _jsxFileName$1,
						lineNumber: 100,
						columnNumber: 13
					}, this)
				}, void 0, false, {
					fileName: _jsxFileName$1,
					lineNumber: 99,
					columnNumber: 11
				}, this) : /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
					className: "w-full pt-1",
					children: /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("form", {
						onSubmit: handleEmailAuth,
						className: "space-y-3",
						children: [
							/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
								className: "space-y-1",
								children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("label", {
									className: "text-[11px] font-medium text-muted-foreground flex items-center gap-1",
									children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Mail, { className: "h-3 w-3 text-primary" }, void 0, false, {
										fileName: _jsxFileName$1,
										lineNumber: 123,
										columnNumber: 19
									}, this), " Admin ID / Email"]
								}, void 0, true, {
									fileName: _jsxFileName$1,
									lineNumber: 122,
									columnNumber: 17
								}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Input, {
									type: "text",
									placeholder: "admin@maqi.app or admin",
									value: email,
									onChange: (e) => setEmail(e.target.value),
									className: "h-9 text-xs font-mono",
									required: true
								}, void 0, false, {
									fileName: _jsxFileName$1,
									lineNumber: 125,
									columnNumber: 17
								}, this)]
							}, void 0, true, {
								fileName: _jsxFileName$1,
								lineNumber: 121,
								columnNumber: 15
							}, this),
							/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
								className: "space-y-1",
								children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("label", {
									className: "text-[11px] font-medium text-muted-foreground flex items-center gap-1",
									children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Lock, { className: "h-3 w-3 text-primary" }, void 0, false, {
										fileName: _jsxFileName$1,
										lineNumber: 137,
										columnNumber: 19
									}, this), " Password / Master Passkey"]
								}, void 0, true, {
									fileName: _jsxFileName$1,
									lineNumber: 136,
									columnNumber: 17
								}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
									className: "relative",
									children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Input, {
										type: showPassword ? "text" : "password",
										placeholder: "Enter password or passkey",
										value: password,
										onChange: (e) => setPassword(e.target.value),
										className: "h-9 text-xs pr-8 font-mono",
										required: true
									}, void 0, false, {
										fileName: _jsxFileName$1,
										lineNumber: 140,
										columnNumber: 19
									}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("button", {
										type: "button",
										onClick: () => setShowPassword(!showPassword),
										className: "absolute right-2.5 top-2.5 text-muted-foreground hover:text-foreground",
										children: showPassword ? /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(EyeOff, { className: "h-3.5 w-3.5" }, void 0, false, {
											fileName: _jsxFileName$1,
											lineNumber: 153,
											columnNumber: 37
										}, this) : /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Eye, { className: "h-3.5 w-3.5" }, void 0, false, {
											fileName: _jsxFileName$1,
											lineNumber: 153,
											columnNumber: 74
										}, this)
									}, void 0, false, {
										fileName: _jsxFileName$1,
										lineNumber: 148,
										columnNumber: 19
									}, this)]
								}, void 0, true, {
									fileName: _jsxFileName$1,
									lineNumber: 139,
									columnNumber: 17
								}, this)]
							}, void 0, true, {
								fileName: _jsxFileName$1,
								lineNumber: 135,
								columnNumber: 15
							}, this),
							/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Button, {
								type: "submit",
								disabled: loading,
								className: "w-full gap-2 mt-2 h-9 text-xs font-semibold",
								children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(LogIn, { className: "h-3.5 w-3.5" }, void 0, false, {
									fileName: _jsxFileName$1,
									lineNumber: 159,
									columnNumber: 17
								}, this), loading ? "Authenticating..." : isRegisterMode ? "Register & Create Admin Password" : "Sign In with ID & Password"]
							}, void 0, true, {
								fileName: _jsxFileName$1,
								lineNumber: 158,
								columnNumber: 15
							}, this),
							/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
								className: "pt-1 flex items-center justify-between text-[11px]",
								children: /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("button", {
									type: "button",
									onClick: () => setIsRegisterMode(!isRegisterMode),
									className: "text-primary hover:underline",
									children: isRegisterMode ? "Already have a password? Sign In" : "First time? Set / Register Password"
								}, void 0, false, {
									fileName: _jsxFileName$1,
									lineNumber: 168,
									columnNumber: 17
								}, this)
							}, void 0, false, {
								fileName: _jsxFileName$1,
								lineNumber: 167,
								columnNumber: 15
							}, this)
						]
					}, void 0, true, {
						fileName: _jsxFileName$1,
						lineNumber: 120,
						columnNumber: 13
					}, this)
				}, void 0, false, {
					fileName: _jsxFileName$1,
					lineNumber: 119,
					columnNumber: 11
				}, this),
				/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
					className: "rounded-xl border border-border/40 bg-secondary/30 p-2.5 text-[11px] text-muted-foreground flex items-center gap-2",
					children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(ShieldCheck, { className: "h-4 w-4 text-emerald-400 shrink-0" }, void 0, false, {
						fileName: _jsxFileName$1,
						lineNumber: 181,
						columnNumber: 11
					}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("span", { children: "Session is saved locally. You can log out anytime to clear access from another phone." }, void 0, false, {
						fileName: _jsxFileName$1,
						lineNumber: 182,
						columnNumber: 11
					}, this)]
				}, void 0, true, {
					fileName: _jsxFileName$1,
					lineNumber: 180,
					columnNumber: 9
				}, this)
			]
		}, void 0, true, {
			fileName: _jsxFileName$1,
			lineNumber: 85,
			columnNumber: 7
		}, this)]
	}, void 0, true, {
		fileName: _jsxFileName$1,
		lineNumber: 83,
		columnNumber: 5
	}, this);
}
var _jsxFileName = "/app/applet/admin-web/src/routes/notifications.tsx?tsr-split=component";
var TEMPLATES = [
	{
		name: "New Episode Release",
		title: "Solo Leveling Season 2: Ep 06 Out Now! 🔥",
		body: "Stream the new high-octane episode in ultra-smooth 1080p right now on MaQi.",
		imageUrl: "https://image.tmdb.org/t/p/w780/geCRueV3ElhRTr0xtJuClJknQd7.jpg",
		type: "anime",
		animeId: "1414"
	},
	{
		name: "Trending Movie Added",
		title: "Deadpool & Wolverine Now Streaming! ⚔️",
		body: "The multiverse collision is finally here. Watch in full HD with multiple fast servers.",
		imageUrl: "https://image.tmdb.org/t/p/w780/8cdWjvZQUExUUTzyp4t6EDMubfO.jpg",
		type: "movie",
		animeId: "533535"
	},
	{
		name: "App Update Available",
		title: "MaQi v1.1 Update Available! 🚀",
		body: "Smoother playback, new anime servers, and improved status bar. Tap to update now.",
		imageUrl: "",
		type: "update",
		url: "https://maqiii.web.app/download"
	},
	{
		name: "Community Announcement",
		title: "Weekly Watch Party & Anime Polls! 🍿",
		body: "Join our official discussion community and vote for the next Hindi-dubbed releases.",
		imageUrl: "",
		type: "announcement",
		url: "https://t.me/maqi_anime"
	}
];
var FIRESTORE_RULES_SNIPPET = `rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {

    function isAdmin() {
      return request.auth != null && (
        request.auth.token.email.lower() == 'jojo219884@gmail.com' ||
        request.auth.token.email.lower() == 'aabito986f@gmail.com' ||
        request.auth.token.email.lower() == 'admin@maqi.app' ||
        request.auth.token.email.matches('.*@maqi[.]app')
      );
    }

    match /broadcast_notifications/{notificationId} {
      allow read: if true;
      allow write: if isAdmin();
    }

    match /app_config/{document} {
      allow read: if true;
      allow write: if isAdmin();
    }

    match /fcm_tokens/{token} {
      allow create, update: if true;
      allow read, delete: if isAdmin();
    }

    match /users/{userId} {
      allow read: if isAdmin() || (request.auth != null && request.auth.uid == userId);
      allow write: if request.auth != null && request.auth.uid == userId;
      match /{subcollection=**} {
        allow read, write: if request.auth != null && request.auth.uid == userId;
      }
    }

    match /{document=**} {
      allow read, write: if false;
    }
  }
}`;
function NotificationsPage() {
	const [currentUser, setCurrentUser] = (0, import_react.useState)(null);
	const [title, setTitle] = (0, import_react.useState)("");
	const [body, setBody] = (0, import_react.useState)("");
	const [imageUrl, setImageUrl] = (0, import_react.useState)("");
	const [type, setType] = (0, import_react.useState)("anime");
	const [contentId, setContentId] = (0, import_react.useState)("");
	const [externalUrl, setExternalUrl] = (0, import_react.useState)("");
	const [target, setTarget] = (0, import_react.useState)("all");
	const [activeDeviceCount, setActiveDeviceCount] = (0, import_react.useState)(0);
	const [history, setHistory] = (0, import_react.useState)([]);
	const [isSending, setIsSending] = (0, import_react.useState)(false);
	const [loadingHistory, setLoadingHistory] = (0, import_react.useState)(false);
	const [copiedRules, setCopiedRules] = (0, import_react.useState)(false);
	const [authModalOpen, setAuthModalOpen] = (0, import_react.useState)(false);
	(0, import_react.useEffect)(() => {
		const unsub = onAuthStateChanged(auth, (u) => {
			setCurrentUser(u);
			loadData();
		});
		loadData();
		return () => unsub();
	}, []);
	async function loadData() {
		setLoadingHistory(true);
		try {
			const [count, hist] = await Promise.all([fetchFcmTokensCount(), fetchNotificationHistory()]);
			setActiveDeviceCount(count);
			setHistory(hist);
		} catch {} finally {
			setLoadingHistory(false);
		}
	}
	function copyRules() {
		navigator.clipboard.writeText(FIRESTORE_RULES_SNIPPET);
		setCopiedRules(true);
		toast.success("Secure Admin Rules copied! Paste them in Firebase Console -> Firestore -> Rules.");
		setTimeout(() => setCopiedRules(false), 3e3);
	}
	function applyTemplate(tpl) {
		setTitle(tpl.title);
		setBody(tpl.body);
		setImageUrl(tpl.imageUrl || "");
		setType(tpl.type);
		if (tpl.animeId) setContentId(tpl.animeId);
		if (tpl.url) setExternalUrl(tpl.url);
		toast.success(`Template applied: ${tpl.name}`);
	}
	async function handleSend() {
		if (!title.trim()) {
			toast.error("Please enter a notification title");
			return;
		}
		if (!body.trim()) {
			toast.error("Please enter a notification message");
			return;
		}
		if (!auth.currentUser) {
			toast.info("Please sign in with your Admin ID & Password first.");
			setAuthModalOpen(true);
			return;
		}
		if (!window.confirm(`Broadcast push notification to all connected MaQi devices?\n\nTitle: ${title}\nTarget: ${target}`)) return;
		setIsSending(true);
		try {
			await sendBroadcastNotification({
				title: title.trim(),
				body: body.trim(),
				imageUrl: imageUrl.trim() || void 0,
				type,
				animeId: contentId.trim() || void 0,
				url: externalUrl.trim() || void 0,
				target
			});
			try {
				await fetch("https://modi.aabito986f.workers.dev/api/admin/config", {
					method: "POST",
					headers: {
						"Content-Type": "application/json",
						"X-Maqi-App-Token": "maqi_sec_786_auth_gate_v1"
					},
					body: JSON.stringify({ app_notice: {
						enabled: true,
						id: `notif_${Date.now()}`,
						title: title.trim(),
						message: body.trim(),
						is_cancellable: true
					} })
				});
			} catch (_) {}
			toast.success("Push notification dispatched to all MaQi devices! 🚀");
			setTitle("");
			setBody("");
			setImageUrl("");
			setContentId("");
			setExternalUrl("");
			loadData();
		} catch (err) {
			const msg = err.message || "Unknown error";
			if (msg.toLowerCase().includes("permission")) toast.error("Permission Denied: Please update Firestore Rules in Firebase Console or Sign In with Google.", {
				duration: 9e3,
				description: "See the 'Firebase Setup & Rules' guide below on this page."
			});
			else toast.error("Failed to send notification: " + msg);
		} finally {
			setIsSending(false);
		}
	}
	return /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(import_jsx_dev_runtime.Fragment, { children: [
		/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(PageHeader, {
			eyebrow: "Firebase Cloud Messaging & Firestore",
			title: "Push Notification Dispatcher",
			action: /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
				className: "flex items-center gap-2",
				children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(AdminAuthModal, {
					currentUser,
					open: authModalOpen,
					onOpenChange: setAuthModalOpen,
					onSuccess: loadData,
					trigger: currentUser ? /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
						className: "flex items-center gap-1.5",
						children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("span", {
							className: "hidden text-xs text-muted-foreground sm:inline font-mono",
							children: currentUser.email
						}, void 0, false, {
							fileName: _jsxFileName,
							lineNumber: 221,
							columnNumber: 21
						}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Button, {
							variant: "outline",
							size: "sm",
							className: "gap-1.5 h-8 text-xs",
							children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(LogOut, { className: "h-3 w-3" }, void 0, false, {
								fileName: _jsxFileName,
								lineNumber: 225,
								columnNumber: 23
							}, this), " Account"]
						}, void 0, true, {
							fileName: _jsxFileName,
							lineNumber: 224,
							columnNumber: 21
						}, this)]
					}, void 0, true, {
						fileName: _jsxFileName,
						lineNumber: 220,
						columnNumber: 152
					}, this) : /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Button, {
						size: "sm",
						className: "gap-1.5 h-8 text-xs font-semibold",
						children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(LogIn, { className: "h-3 w-3" }, void 0, false, {
							fileName: _jsxFileName,
							lineNumber: 228,
							columnNumber: 21
						}, this), " 🔑 Admin ID Login"]
					}, void 0, true, {
						fileName: _jsxFileName,
						lineNumber: 227,
						columnNumber: 28
					}, this)
				}, void 0, false, {
					fileName: _jsxFileName,
					lineNumber: 220,
					columnNumber: 13
				}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Tag, {
					tone: "primary",
					children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Smartphone, { className: "inline h-3 w-3 mr-1" }, void 0, false, {
						fileName: _jsxFileName,
						lineNumber: 231,
						columnNumber: 15
					}, this), activeDeviceCount > 0 ? `${activeDeviceCount} Devices` : "FCM Live"]
				}, void 0, true, {
					fileName: _jsxFileName,
					lineNumber: 230,
					columnNumber: 13
				}, this)]
			}, void 0, true, {
				fileName: _jsxFileName,
				lineNumber: 219,
				columnNumber: 111
			}, this),
			children: "Broadcast push notifications with rich images and deep links directly to all MaQi Android users in real-time."
		}, void 0, false, {
			fileName: _jsxFileName,
			lineNumber: 219,
			columnNumber: 7
		}, this),
		/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("section", {
			className: "glass mb-5 rounded-2xl border border-warning/30 bg-warning/5 p-4",
			children: /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
				className: "flex flex-col sm:flex-row sm:items-center justify-between gap-3",
				children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
					className: "flex items-start gap-3",
					children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
						className: "flex h-8 w-8 shrink-0 items-center justify-center rounded-lg bg-warning/20 text-warning",
						children: /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(ShieldAlert, { className: "h-4 w-4" }, void 0, false, {
							fileName: _jsxFileName,
							lineNumber: 243,
							columnNumber: 15
						}, this)
					}, void 0, false, {
						fileName: _jsxFileName,
						lineNumber: 242,
						columnNumber: 13
					}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", { children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("p", {
						className: "text-xs font-semibold text-foreground",
						children: "Firebase Firestore Security Rules Deployment Required"
					}, void 0, false, {
						fileName: _jsxFileName,
						lineNumber: 246,
						columnNumber: 15
					}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("p", {
						className: "text-[11px] text-muted-foreground mt-0.5",
						children: "If you see “Missing or insufficient permissions”, your Firebase project rules block writes. You must publish rules in Firebase Console."
					}, void 0, false, {
						fileName: _jsxFileName,
						lineNumber: 249,
						columnNumber: 15
					}, this)] }, void 0, true, {
						fileName: _jsxFileName,
						lineNumber: 245,
						columnNumber: 13
					}, this)]
				}, void 0, true, {
					fileName: _jsxFileName,
					lineNumber: 241,
					columnNumber: 11
				}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
					className: "flex items-center gap-2 shrink-0",
					children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Button, {
						size: "sm",
						variant: "outline",
						onClick: copyRules,
						className: "h-7 text-xs gap-1",
						children: [copiedRules ? /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Check, { className: "h-3 w-3 text-emerald-400" }, void 0, false, {
							fileName: _jsxFileName,
							lineNumber: 256,
							columnNumber: 30
						}, this) : /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Copy, { className: "h-3 w-3" }, void 0, false, {
							fileName: _jsxFileName,
							lineNumber: 256,
							columnNumber: 79
						}, this), copiedRules ? "Copied!" : "Copy Firestore Rules"]
					}, void 0, true, {
						fileName: _jsxFileName,
						lineNumber: 255,
						columnNumber: 13
					}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("a", {
						href: "https://console.firebase.google.com/project/maqi-f2c36/firestore/rules",
						target: "_blank",
						rel: "noreferrer",
						className: "inline-flex items-center gap-1 text-xs text-primary underline",
						children: ["Open Console ", /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(ExternalLink, { className: "h-3 w-3" }, void 0, false, {
							fileName: _jsxFileName,
							lineNumber: 260,
							columnNumber: 28
						}, this)]
					}, void 0, true, {
						fileName: _jsxFileName,
						lineNumber: 259,
						columnNumber: 13
					}, this)]
				}, void 0, true, {
					fileName: _jsxFileName,
					lineNumber: 254,
					columnNumber: 11
				}, this)]
			}, void 0, true, {
				fileName: _jsxFileName,
				lineNumber: 240,
				columnNumber: 9
			}, this)
		}, void 0, false, {
			fileName: _jsxFileName,
			lineNumber: 239,
			columnNumber: 7
		}, this),
		/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("section", {
			className: "mb-6",
			children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
				className: "flex items-center gap-2 mb-2.5",
				children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Sparkles, { className: "h-4 w-4 text-primary" }, void 0, false, {
					fileName: _jsxFileName,
					lineNumber: 269,
					columnNumber: 11
				}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("span", {
					className: "text-xs font-semibold uppercase tracking-wider text-muted-foreground",
					children: "Quick Presets"
				}, void 0, false, {
					fileName: _jsxFileName,
					lineNumber: 270,
					columnNumber: 11
				}, this)]
			}, void 0, true, {
				fileName: _jsxFileName,
				lineNumber: 268,
				columnNumber: 9
			}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
				className: "grid grid-cols-2 gap-2 sm:grid-cols-4",
				children: TEMPLATES.map((t) => /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("button", {
					type: "button",
					onClick: () => applyTemplate(t),
					className: "glass rounded-xl p-3 text-left transition hover:border-primary/50 hover:bg-primary/5",
					children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("p", {
						className: "text-xs font-semibold text-foreground truncate",
						children: t.name
					}, void 0, false, {
						fileName: _jsxFileName,
						lineNumber: 274,
						columnNumber: 15
					}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("p", {
						className: "mt-0.5 text-[11px] text-muted-foreground truncate",
						children: t.title
					}, void 0, false, {
						fileName: _jsxFileName,
						lineNumber: 275,
						columnNumber: 15
					}, this)]
				}, t.name, true, {
					fileName: _jsxFileName,
					lineNumber: 273,
					columnNumber: 31
				}, this))
			}, void 0, false, {
				fileName: _jsxFileName,
				lineNumber: 272,
				columnNumber: 9
			}, this)]
		}, void 0, true, {
			fileName: _jsxFileName,
			lineNumber: 267,
			columnNumber: 7
		}, this),
		/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
			className: "grid grid-cols-1 gap-6 lg:grid-cols-12 pb-12",
			children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
				className: "space-y-4 lg:col-span-7",
				children: /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
					className: "glass rounded-2xl p-4 sm:p-5 space-y-4",
					children: [
						/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("h3", {
							className: "text-sm font-semibold flex items-center gap-2",
							children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Bell, { className: "h-4 w-4 text-primary" }, void 0, false, {
								fileName: _jsxFileName,
								lineNumber: 286,
								columnNumber: 15
							}, this), "Compose Notification"]
						}, void 0, true, {
							fileName: _jsxFileName,
							lineNumber: 285,
							columnNumber: 13
						}, this),
						/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Field, {
							label: "Notification Title (Headline)",
							hint: "Keep it under 50 characters for clean display",
							children: /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Input, {
								placeholder: "e.g. Solo Leveling Season 2 Ep 05 Out Now! 🔥",
								value: title,
								onChange: (e) => setTitle(e.target.value),
								maxLength: 80
							}, void 0, false, {
								fileName: _jsxFileName,
								lineNumber: 291,
								columnNumber: 15
							}, this)
						}, void 0, false, {
							fileName: _jsxFileName,
							lineNumber: 290,
							columnNumber: 13
						}, this),
						/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Field, {
							label: "Notification Body (Message)",
							hint: "Shown in system tray and Android status bar",
							children: /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Textarea, {
								rows: 3,
								placeholder: "e.g. The decisive dungeon battle begins. Stream in 1080p HD with fast multi-source servers.",
								value: body,
								onChange: (e) => setBody(e.target.value),
								maxLength: 250
							}, void 0, false, {
								fileName: _jsxFileName,
								lineNumber: 295,
								columnNumber: 15
							}, this)
						}, void 0, false, {
							fileName: _jsxFileName,
							lineNumber: 294,
							columnNumber: 13
						}, this),
						/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Field, {
							label: "Poster / Banner Image URL (Optional)",
							hint: "Loads full-width BigPicture in Android notification tray",
							children: /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
								className: "relative",
								children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Input, {
									placeholder: "https://image.tmdb.org/t/p/w780/... or https://...",
									value: imageUrl,
									onChange: (e) => setImageUrl(e.target.value),
									className: "font-mono text-xs pr-8"
								}, void 0, false, {
									fileName: _jsxFileName,
									lineNumber: 300,
									columnNumber: 17
								}, this), imageUrl && /* @__PURE__ */ (void 0)(Image, { className: "absolute right-2.5 top-2.5 h-4 w-4 text-emerald-400" }, void 0, false, {
									fileName: _jsxFileName,
									lineNumber: 301,
									columnNumber: 30
								}, this)]
							}, void 0, true, {
								fileName: _jsxFileName,
								lineNumber: 299,
								columnNumber: 15
							}, this)
						}, void 0, false, {
							fileName: _jsxFileName,
							lineNumber: 298,
							columnNumber: 13
						}, this),
						/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
							className: "grid grid-cols-1 sm:grid-cols-2 gap-3 pt-1",
							children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Field, {
								label: "Action / Destination",
								children: /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Select, {
									value: type,
									onValueChange: (v) => setType(v),
									children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(SelectTrigger, {
										className: "text-xs",
										children: /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(SelectValue, { placeholder: "Select Action" }, void 0, false, {
											fileName: _jsxFileName,
											lineNumber: 309,
											columnNumber: 21
										}, this)
									}, void 0, false, {
										fileName: _jsxFileName,
										lineNumber: 308,
										columnNumber: 19
									}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(SelectContent, { children: [
										/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(SelectItem, {
											value: "anime",
											children: "Anime Details"
										}, void 0, false, {
											fileName: _jsxFileName,
											lineNumber: 312,
											columnNumber: 21
										}, this),
										/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(SelectItem, {
											value: "movie",
											children: "Movie / TV Details (TMDB)"
										}, void 0, false, {
											fileName: _jsxFileName,
											lineNumber: 313,
											columnNumber: 21
										}, this),
										/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(SelectItem, {
											value: "update",
											children: "App Download Link"
										}, void 0, false, {
											fileName: _jsxFileName,
											lineNumber: 314,
											columnNumber: 21
										}, this),
										/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(SelectItem, {
											value: "announcement",
											children: "Announcement Notice"
										}, void 0, false, {
											fileName: _jsxFileName,
											lineNumber: 315,
											columnNumber: 21
										}, this),
										/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(SelectItem, {
											value: "general",
											children: "Open App Home"
										}, void 0, false, {
											fileName: _jsxFileName,
											lineNumber: 316,
											columnNumber: 21
										}, this)
									] }, void 0, true, {
										fileName: _jsxFileName,
										lineNumber: 311,
										columnNumber: 19
									}, this)]
								}, void 0, true, {
									fileName: _jsxFileName,
									lineNumber: 307,
									columnNumber: 17
								}, this)
							}, void 0, false, {
								fileName: _jsxFileName,
								lineNumber: 306,
								columnNumber: 15
							}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Field, {
								label: "Target Audience",
								children: /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Select, {
									value: target,
									onValueChange: (v) => setTarget(v),
									children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(SelectTrigger, {
										className: "text-xs",
										children: /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(SelectValue, { placeholder: "Audience" }, void 0, false, {
											fileName: _jsxFileName,
											lineNumber: 324,
											columnNumber: 21
										}, this)
									}, void 0, false, {
										fileName: _jsxFileName,
										lineNumber: 323,
										columnNumber: 19
									}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(SelectContent, { children: [
										/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(SelectItem, {
											value: "all",
											children: "Broadcast to All Users"
										}, void 0, false, {
											fileName: _jsxFileName,
											lineNumber: 327,
											columnNumber: 21
										}, this),
										/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(SelectItem, {
											value: "topic_releases",
											children: "New Releases Subscribers"
										}, void 0, false, {
											fileName: _jsxFileName,
											lineNumber: 328,
											columnNumber: 21
										}, this),
										/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(SelectItem, {
											value: "topic_announcements",
											children: "Announcements Only"
										}, void 0, false, {
											fileName: _jsxFileName,
											lineNumber: 329,
											columnNumber: 21
										}, this)
									] }, void 0, true, {
										fileName: _jsxFileName,
										lineNumber: 326,
										columnNumber: 19
									}, this)]
								}, void 0, true, {
									fileName: _jsxFileName,
									lineNumber: 322,
									columnNumber: 17
								}, this)
							}, void 0, false, {
								fileName: _jsxFileName,
								lineNumber: 321,
								columnNumber: 15
							}, this)]
						}, void 0, true, {
							fileName: _jsxFileName,
							lineNumber: 305,
							columnNumber: 13
						}, this),
						(type === "anime" || type === "movie" || type === "tv") && /* @__PURE__ */ (void 0)(Field, {
							label: type === "anime" ? "Anime ID (e.g. 1414 for Solo Leveling)" : "TMDB ID (e.g. 533535)",
							hint: "Clicking the notification will open this title directly in the app",
							children: /* @__PURE__ */ (void 0)(Input, {
								placeholder: "Enter content ID...",
								value: contentId,
								onChange: (e) => setContentId(e.target.value),
								className: "font-mono text-xs"
							}, void 0, false, {
								fileName: _jsxFileName,
								lineNumber: 336,
								columnNumber: 17
							}, this)
						}, void 0, false, {
							fileName: _jsxFileName,
							lineNumber: 335,
							columnNumber: 73
						}, this),
						(type === "update" || type === "announcement") && /* @__PURE__ */ (void 0)(Field, {
							label: "External or Web Link (Optional)",
							hint: "Opens in browser or updater when tapped",
							children: /* @__PURE__ */ (void 0)(Input, {
								placeholder: "https://maqiii.web.app/download or https://...",
								value: externalUrl,
								onChange: (e) => setExternalUrl(e.target.value),
								className: "font-mono text-xs"
							}, void 0, false, {
								fileName: _jsxFileName,
								lineNumber: 340,
								columnNumber: 17
							}, this)
						}, void 0, false, {
							fileName: _jsxFileName,
							lineNumber: 339,
							columnNumber: 64
						}, this),
						/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Button, {
							className: "w-full gap-2 mt-2",
							disabled: isSending || !title.trim() || !body.trim(),
							onClick: handleSend,
							children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Send, { className: "h-4 w-4" }, void 0, false, {
								fileName: _jsxFileName,
								lineNumber: 344,
								columnNumber: 15
							}, this), isSending ? "Broadcasting..." : "Send Broadcast Notification"]
						}, void 0, true, {
							fileName: _jsxFileName,
							lineNumber: 343,
							columnNumber: 13
						}, this)
					]
				}, void 0, true, {
					fileName: _jsxFileName,
					lineNumber: 284,
					columnNumber: 11
				}, this)
			}, void 0, false, {
				fileName: _jsxFileName,
				lineNumber: 283,
				columnNumber: 9
			}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
				className: "space-y-4 lg:col-span-5",
				children: /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
					className: "glass rounded-2xl p-4 sm:p-5",
					children: [
						/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("h3", {
							className: "text-sm font-semibold flex items-center gap-2 mb-3",
							children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Smartphone, { className: "h-4 w-4 text-primary" }, void 0, false, {
								fileName: _jsxFileName,
								lineNumber: 354,
								columnNumber: 15
							}, this), "Android System Tray Preview"]
						}, void 0, true, {
							fileName: _jsxFileName,
							lineNumber: 353,
							columnNumber: 13
						}, this),
						/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
							className: "rounded-2xl border border-white/10 bg-neutral-900/90 p-4 shadow-2xl backdrop-blur-xl",
							children: [
								/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
									className: "flex items-center justify-between pb-3 text-[11px] text-neutral-400",
									children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
										className: "flex items-center gap-1.5",
										children: [
											/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
												className: "h-4 w-4 rounded bg-red-600 flex items-center justify-center text-[10px] font-bold text-white",
												children: "M"
											}, void 0, false, {
												fileName: _jsxFileName,
												lineNumber: 363,
												columnNumber: 19
											}, this),
											/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("span", {
												className: "font-semibold text-neutral-200",
												children: "MaQi"
											}, void 0, false, {
												fileName: _jsxFileName,
												lineNumber: 366,
												columnNumber: 19
											}, this),
											/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("span", { children: "•" }, void 0, false, {
												fileName: _jsxFileName,
												lineNumber: 367,
												columnNumber: 19
											}, this),
											/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("span", { children: "Just now" }, void 0, false, {
												fileName: _jsxFileName,
												lineNumber: 368,
												columnNumber: 19
											}, this)
										]
									}, void 0, true, {
										fileName: _jsxFileName,
										lineNumber: 362,
										columnNumber: 17
									}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("span", {
										className: "text-[10px] text-neutral-500 font-mono",
										children: "100% 🔋"
									}, void 0, false, {
										fileName: _jsxFileName,
										lineNumber: 370,
										columnNumber: 17
									}, this)]
								}, void 0, true, {
									fileName: _jsxFileName,
									lineNumber: 361,
									columnNumber: 15
								}, this),
								/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
									className: "space-y-1.5",
									children: [
										/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("p", {
											className: "text-sm font-bold text-white leading-snug",
											children: title || "New Anime Release Alert!"
										}, void 0, false, {
											fileName: _jsxFileName,
											lineNumber: 375,
											columnNumber: 17
										}, this),
										/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("p", {
											className: "text-xs text-neutral-300 leading-relaxed",
											children: body || "Your notification message will appear here in the Android notification tray..."
										}, void 0, false, {
											fileName: _jsxFileName,
											lineNumber: 378,
											columnNumber: 17
										}, this),
										imageUrl && /* @__PURE__ */ (void 0)("div", {
											className: "mt-3 overflow-hidden rounded-xl border border-white/10 bg-black/40",
											children: /* @__PURE__ */ (void 0)("img", {
												src: imageUrl,
												alt: "Notification Preview",
												className: "h-36 w-full object-cover",
												onError: (e) => {
													e.target.style.display = "none";
												}
											}, void 0, false, {
												fileName: _jsxFileName,
												lineNumber: 384,
												columnNumber: 21
											}, this)
										}, void 0, false, {
											fileName: _jsxFileName,
											lineNumber: 383,
											columnNumber: 30
										}, this)
									]
								}, void 0, true, {
									fileName: _jsxFileName,
									lineNumber: 374,
									columnNumber: 15
								}, this),
								/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
									className: "mt-3.5 flex items-center justify-between border-t border-white/10 pt-2.5 text-[11px]",
									children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("span", {
										className: "text-primary font-medium flex items-center gap-1",
										children: "Tap to open in app"
									}, void 0, false, {
										fileName: _jsxFileName,
										lineNumber: 392,
										columnNumber: 17
									}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("span", {
										className: "font-mono text-[10px] text-neutral-500",
										children: "maqi_notifications"
									}, void 0, false, {
										fileName: _jsxFileName,
										lineNumber: 395,
										columnNumber: 17
									}, this)]
								}, void 0, true, {
									fileName: _jsxFileName,
									lineNumber: 391,
									columnNumber: 15
								}, this)
							]
						}, void 0, true, {
							fileName: _jsxFileName,
							lineNumber: 359,
							columnNumber: 13
						}, this),
						/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
							className: "mt-4 rounded-xl border border-border/40 bg-secondary/30 p-3 text-xs text-muted-foreground flex items-start gap-2",
							children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Info, { className: "h-4 w-4 text-primary shrink-0 mt-0.5" }, void 0, false, {
								fileName: _jsxFileName,
								lineNumber: 400,
								columnNumber: 15
							}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("p", { children: [
								"MaQi Android app listens via Firebase Cloud Messaging topics (",
								/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("code", { children: "all_users" }, void 0, false, {
									fileName: _jsxFileName,
									lineNumber: 402,
									columnNumber: 79
								}, this),
								") and a real-time Firestore sync channel, guaranteeing instant notification arrival."
							] }, void 0, true, {
								fileName: _jsxFileName,
								lineNumber: 401,
								columnNumber: 15
							}, this)]
						}, void 0, true, {
							fileName: _jsxFileName,
							lineNumber: 399,
							columnNumber: 13
						}, this)
					]
				}, void 0, true, {
					fileName: _jsxFileName,
					lineNumber: 352,
					columnNumber: 11
				}, this)
			}, void 0, false, {
				fileName: _jsxFileName,
				lineNumber: 351,
				columnNumber: 9
			}, this)]
		}, void 0, true, {
			fileName: _jsxFileName,
			lineNumber: 281,
			columnNumber: 7
		}, this),
		/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("section", {
			className: "mb-12",
			children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
				className: "flex items-center justify-between mb-3",
				children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
					className: "flex items-center gap-2",
					children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Clock, { className: "h-4 w-4 text-primary" }, void 0, false, {
						fileName: _jsxFileName,
						lineNumber: 413,
						columnNumber: 13
					}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("h3", {
						className: "text-sm font-semibold",
						children: "Broadcast History"
					}, void 0, false, {
						fileName: _jsxFileName,
						lineNumber: 414,
						columnNumber: 13
					}, this)]
				}, void 0, true, {
					fileName: _jsxFileName,
					lineNumber: 412,
					columnNumber: 11
				}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Button, {
					variant: "outline",
					size: "sm",
					onClick: loadData,
					disabled: loadingHistory,
					className: "gap-1 text-xs",
					children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(RefreshCw, { className: `h-3 w-3 ${loadingHistory ? "animate-spin" : ""}` }, void 0, false, {
						fileName: _jsxFileName,
						lineNumber: 417,
						columnNumber: 13
					}, this), "Refresh"]
				}, void 0, true, {
					fileName: _jsxFileName,
					lineNumber: 416,
					columnNumber: 11
				}, this)]
			}, void 0, true, {
				fileName: _jsxFileName,
				lineNumber: 411,
				columnNumber: 9
			}, this), history.length > 0 ? /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("ul", {
				className: "glass divide-y divide-border overflow-hidden rounded-2xl",
				children: history.map((n) => /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("li", {
					className: "flex flex-col sm:flex-row sm:items-center justify-between gap-3 p-4",
					children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
						className: "flex items-start gap-3 min-w-0",
						children: [n.imageUrl ? /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("img", {
							src: n.imageUrl,
							alt: "",
							className: "h-12 w-12 rounded-lg object-cover shrink-0 border border-border"
						}, void 0, false, {
							fileName: _jsxFileName,
							lineNumber: 425,
							columnNumber: 33
						}, this) : /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
							className: "h-12 w-12 rounded-lg bg-primary/10 flex items-center justify-center shrink-0 text-primary",
							children: /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Bell, { className: "h-5 w-5" }, void 0, false, {
								fileName: _jsxFileName,
								lineNumber: 426,
								columnNumber: 23
							}, this)
						}, void 0, false, {
							fileName: _jsxFileName,
							lineNumber: 425,
							columnNumber: 143
						}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
							className: "min-w-0",
							children: [
								/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("p", {
									className: "font-semibold text-sm truncate text-foreground",
									children: n.title
								}, void 0, false, {
									fileName: _jsxFileName,
									lineNumber: 429,
									columnNumber: 21
								}, this),
								/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("p", {
									className: "text-xs text-muted-foreground line-clamp-1",
									children: n.body
								}, void 0, false, {
									fileName: _jsxFileName,
									lineNumber: 430,
									columnNumber: 21
								}, this),
								/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
									className: "mt-1 flex flex-wrap items-center gap-2 text-[10px] text-muted-foreground font-mono",
									children: [
										/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("span", { children: new Date(n.timestamp).toLocaleString() }, void 0, false, {
											fileName: _jsxFileName,
											lineNumber: 432,
											columnNumber: 23
										}, this),
										/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("span", { children: "•" }, void 0, false, {
											fileName: _jsxFileName,
											lineNumber: 433,
											columnNumber: 23
										}, this),
										/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("span", {
											className: "uppercase text-primary",
											children: n.type || "general"
										}, void 0, false, {
											fileName: _jsxFileName,
											lineNumber: 434,
											columnNumber: 23
										}, this),
										n.animeId && /* @__PURE__ */ (void 0)("span", { children: ["ID: ", n.animeId] }, void 0, true, {
											fileName: _jsxFileName,
											lineNumber: 435,
											columnNumber: 37
										}, this)
									]
								}, void 0, true, {
									fileName: _jsxFileName,
									lineNumber: 431,
									columnNumber: 21
								}, this)
							]
						}, void 0, true, {
							fileName: _jsxFileName,
							lineNumber: 428,
							columnNumber: 19
						}, this)]
					}, void 0, true, {
						fileName: _jsxFileName,
						lineNumber: 424,
						columnNumber: 17
					}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
						className: "flex items-center gap-2 shrink-0",
						children: /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Tag, {
							tone: "primary",
							children: "Delivered"
						}, void 0, false, {
							fileName: _jsxFileName,
							lineNumber: 441,
							columnNumber: 19
						}, this)
					}, void 0, false, {
						fileName: _jsxFileName,
						lineNumber: 440,
						columnNumber: 17
					}, this)]
				}, n.id, true, {
					fileName: _jsxFileName,
					lineNumber: 423,
					columnNumber: 31
				}, this))
			}, void 0, false, {
				fileName: _jsxFileName,
				lineNumber: 422,
				columnNumber: 31
			}, this) : /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
				className: "glass rounded-2xl p-8 text-center text-xs text-muted-foreground",
				children: loadingHistory ? "Loading broadcast history..." : "No broadcast notifications sent yet. Create your first one above!"
			}, void 0, false, {
				fileName: _jsxFileName,
				lineNumber: 444,
				columnNumber: 19
			}, this)]
		}, void 0, true, {
			fileName: _jsxFileName,
			lineNumber: 410,
			columnNumber: 7
		}, this)
	] }, void 0, true, {
		fileName: _jsxFileName,
		lineNumber: 218,
		columnNumber: 10
	}, this);
}
//#endregion
export { NotificationsPage as component };
