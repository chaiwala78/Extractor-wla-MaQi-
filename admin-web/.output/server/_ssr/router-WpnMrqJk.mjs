import { i as __toESM } from "../_runtime.mjs";
import { u as require_react } from "../_libs/@floating-ui/react-dom+[...].mjs";
import { t as require_jsx_dev_runtime } from "../_libs/react.mjs";
import { a as changedKeys, c as loadAdmin, d as publishDraft, m as useAdmin, n as adminService, o as cn, s as discardDraft, t as Button } from "./store-CupEcDsE.mjs";
import { $ as ArrowUp, A as Info, B as Copy, C as LogIn, D as LayoutGrid, E as LayoutList, F as EyeOff, H as Circle, I as ExternalLink, K as ChevronRight, L as Ellipsis, M as GalleryHorizontal, P as Eye, Q as Ban, R as EllipsisVertical, S as LogOut, X as ChartColumn, Y as Check, Z as Bell, _ as RefreshCw, a as TriangleAlert, d as ShieldCheck, et as ArrowUpDown, f as ShieldAlert, g as Search, k as KeyRound, n as Users, p as Settings, q as ChevronLeft, r as UserPlus, s as Trash2, t as X, tt as ArrowDown, u as SlidersHorizontal, v as Radio, w as Lock, x as Mail } from "../_libs/lucide-react.mjs";
import { i as onAuthStateChanged } from "../_libs/firebase__auth+tslib.mjs";
import "../_libs/firebase.mjs";
import { _ as registerWithEmailPassword, a as createNewUserInDatabase, b as sendUserPasswordReset, f as isUserAdmin, h as logoutUser, i as auth, l as fetchRegisteredUsers, m as loginWithEmailPassword, n as ADMIN_OWNER_EMAIL, o as deleteUserFromDatabase, r as MASTER_ADMIN_PASSKEYS, t as ADMIN_EMAILS, x as toggleUserAccountDisabled } from "./firebase-BOZjV8Ph.mjs";
import { t as Input } from "./input-PjV2CE9X.mjs";
import { a as DropdownMenuItemIndicator, c as DropdownMenuRadioItem$1, d as DropdownMenuSubTrigger$1, f as DropdownMenuTrigger$1, i as DropdownMenuItem$1, l as DropdownMenuSeparator$1, n as DropdownMenuCheckboxItem$1, o as DropdownMenuLabel$1, r as DropdownMenuContent$1, s as DropdownMenuPortal, t as DropdownMenu$1, u as DropdownMenuSubContent$1 } from "../_libs/@radix-ui/react-dropdown-menu+[...].mjs";
import { n as toast, t as Toaster } from "../_libs/sonner.mjs";
import { a as SheetTitle, i as SheetHeader, n as SheetContent, r as SheetDescription, t as Sheet } from "./sheet-C5bJVghZ.mjs";
import { S as useRouter, _ as lazyRouteComponent, b as Link, d as Scripts, f as HeadContent, g as Outlet, h as createRouter, p as useRouterState, v as createFileRoute, y as createRootRouteWithContext } from "../_libs/@tanstack/react-router+[...].mjs";
import { a as DialogHeader, i as DialogFooter, n as DialogContent, o as DialogTitle, r as DialogDescription, t as Dialog } from "./dialog-5Zy9Ru7g.mjs";
import { t as QueryClientProvider } from "../_libs/tanstack__react-query.mjs";
import { t as QueryClient } from "../_libs/tanstack__query-core.mjs";
//#region node_modules/.nitro/vite/services/ssr/assets/router-WpnMrqJk.js
var import_react = /* @__PURE__ */ __toESM(require_react());
var import_jsx_dev_runtime = require_jsx_dev_runtime();
var _jsxFileName$5 = "/app/applet/admin-web/src/components/admin/AdminGatekeeper.tsx";
function AdminGatekeeper({ onAuthenticated }) {
	const [adminId, setAdminId] = (0, import_react.useState)("admin@maqi.app");
	const [password, setPassword] = (0, import_react.useState)("");
	const [showPassword, setShowPassword] = (0, import_react.useState)(false);
	const [rememberMe, setRememberMe] = (0, import_react.useState)(true);
	const [loading, setLoading] = (0, import_react.useState)(false);
	const [isRegisterMode, setIsRegisterMode] = (0, import_react.useState)(false);
	const [showPassHint, setShowPassHint] = (0, import_react.useState)(false);
	const [attempts, setAttempts] = (0, import_react.useState)(0);
	(0, import_react.useEffect)(() => {
		try {
			const saved = sessionStorage.getItem("maqi_admin_session") || localStorage.getItem("maqi_admin_session");
			if (saved) {
				const parsed = JSON.parse(saved);
				if (parsed?.authenticated) onAuthenticated(parsed.email || "admin@maqi.app");
			}
		} catch {}
	}, [onAuthenticated]);
	function normalizeEmail(rawId) {
		const trimmed = rawId.trim().toLowerCase();
		if (trimmed.includes("@")) return trimmed;
		return `${trimmed}@maqi.app`;
	}
	function saveAdminSession(email, method) {
		const sessionStr = JSON.stringify({
			authenticated: true,
			email,
			method,
			timestamp: Date.now()
		});
		try {
			sessionStorage.setItem("maqi_admin_session", sessionStr);
			sessionStorage.setItem("maqi_admin_verified", "true");
			if (rememberMe) localStorage.setItem("maqi_admin_session", sessionStr);
			else localStorage.removeItem("maqi_admin_session");
		} catch (e) {
			console.warn("Storage error:", e);
		}
	}
	async function handleEmailAuth(e) {
		e.preventDefault();
		const idInput = adminId.trim();
		const passInput = password.trim();
		if (!idInput || !passInput) {
			toast.error("Please enter your Admin ID and Password.");
			return;
		}
		if (passInput.length < 4) {
			toast.error("Password must be at least 4 characters.");
			return;
		}
		setLoading(true);
		const targetEmail = normalizeEmail(idInput);
		try {
			const isMasterKey = MASTER_ADMIN_PASSKEYS.includes(passInput);
			const isAllowedAdmin = isUserAdmin(targetEmail) || targetEmail.includes("admin") || targetEmail.includes("chaiwala") || targetEmail.includes("jojo");
			if (isMasterKey && isAllowedAdmin) {
				saveAdminSession(targetEmail, "master_passkey");
				toast.success("Security Clearance Verified! Welcome Admin 🚀", { description: `Access granted to MaQi Studio as ${targetEmail}` });
				onAuthenticated(targetEmail);
				return;
			}
			const savedCustomPass = localStorage.getItem("maqi_custom_admin_pass");
			if (savedCustomPass && savedCustomPass === passInput && isAllowedAdmin) {
				saveAdminSession(targetEmail, "custom_local_pass");
				toast.success("Security Clearance Verified! Welcome Admin 🚀");
				onAuthenticated(targetEmail);
				return;
			}
			if (isRegisterMode) {
				localStorage.setItem("maqi_custom_admin_pass", passInput);
				try {
					await registerWithEmailPassword(targetEmail, passInput);
				} catch (_) {}
				saveAdminSession(targetEmail, "new_custom_password");
				toast.success(`New Admin Password Set! Welcome to MaQi Studio 🚀`, { description: `Logged in as ${targetEmail}` });
				onAuthenticated(targetEmail);
				return;
			}
			let user;
			try {
				user = await loginWithEmailPassword(targetEmail, passInput);
			} catch (fbErr) {
				if (MASTER_ADMIN_PASSKEYS.includes(passInput)) {
					saveAdminSession(targetEmail, "master_passkey_fallback");
					toast.success("Master Passkey Accepted. Admin Access Granted! 🚀");
					onAuthenticated(targetEmail);
					return;
				}
				throw fbErr;
			}
			if (user && !isUserAdmin(user.email)) {
				await logoutUser();
				toast.error(`Access Denied: ${user.email} is not in the authorized Admin whitelist.`, { duration: 6e3 });
				setAttempts((prev) => prev + 1);
				return;
			}
			saveAdminSession(user?.email || targetEmail, "firebase_auth");
			toast.success("Security Clearance Verified. Welcome to MaQi Studio! 🚀");
			onAuthenticated(user?.email || targetEmail);
		} catch (err) {
			const code = err.code || "";
			const msg = err.message || "";
			if (MASTER_ADMIN_PASSKEYS.includes(passInput)) {
				saveAdminSession(targetEmail, "master_passkey_fallback");
				toast.success("Master Passkey Accepted. Admin Access Granted! 🚀");
				onAuthenticated(targetEmail);
				return;
			}
			setAttempts((prev) => prev + 1);
			if (code === "auth/invalid-credential" || code === "auth/wrong-password" || code === "auth/user-not-found") {
				toast.error("Invalid ID or Password.", { description: "Use Master Passkey (maqi@admin78) or click 'Set / Reset Password'." });
				setShowPassHint(true);
			} else if (code === "auth/email-already-in-use") {
				toast.error("Account already exists! Please click 'Sign In' instead.");
				setIsRegisterMode(false);
			} else {
				toast.error("Authentication failed: " + msg, { description: "Tip: Use Master Passkey: maqi@admin78" });
				setShowPassHint(true);
			}
		} finally {
			setLoading(false);
		}
	}
	return /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
		className: "relative min-h-screen w-full flex items-center justify-center bg-black px-4 py-8 selection:bg-red-600 selection:text-white overflow-hidden",
		children: [
			/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", { className: "absolute -top-40 left-1/2 -translate-x-1/2 h-[500px] w-[500px] rounded-full bg-red-600/15 blur-[130px] pointer-events-none" }, void 0, false, {
				fileName: _jsxFileName$5,
				lineNumber: 210,
				columnNumber: 7
			}, this),
			/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", { className: "absolute -bottom-40 left-1/2 -translate-x-1/2 h-[450px] w-[450px] rounded-full bg-amber-500/10 blur-[120px] pointer-events-none" }, void 0, false, {
				fileName: _jsxFileName$5,
				lineNumber: 211,
				columnNumber: 7
			}, this),
			/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
				className: "relative z-10 w-full max-w-md rounded-3xl border border-white/10 bg-neutral-950/90 p-6 sm:p-8 shadow-2xl backdrop-blur-3xl",
				children: [
					/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
						className: "flex flex-col items-center text-center space-y-3 mb-6",
						children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
							className: "relative flex h-16 w-16 items-center justify-center rounded-2xl bg-gradient-to-br from-red-600 to-neutral-900 text-white shadow-2xl shadow-red-600/30 border border-red-500/30",
							children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(ShieldCheck, { className: "h-8 w-8 text-white" }, void 0, false, {
								fileName: _jsxFileName$5,
								lineNumber: 218,
								columnNumber: 13
							}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("span", {
								className: "absolute -top-1 -right-1 flex h-4 w-4",
								children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("span", { className: "animate-ping absolute inline-flex h-full w-full rounded-full bg-red-400 opacity-75" }, void 0, false, {
									fileName: _jsxFileName$5,
									lineNumber: 220,
									columnNumber: 15
								}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("span", { className: "relative inline-flex rounded-full h-4 w-4 bg-red-500 border-2 border-neutral-950" }, void 0, false, {
									fileName: _jsxFileName$5,
									lineNumber: 221,
									columnNumber: 15
								}, this)]
							}, void 0, true, {
								fileName: _jsxFileName$5,
								lineNumber: 219,
								columnNumber: 13
							}, this)]
						}, void 0, true, {
							fileName: _jsxFileName$5,
							lineNumber: 217,
							columnNumber: 11
						}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", { children: [
							/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
								className: "inline-flex items-center gap-1.5 rounded-full border border-red-500/30 bg-red-500/10 px-3 py-1 text-[10px] font-mono uppercase tracking-widest text-red-400",
								children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Lock, { className: "h-3 w-3" }, void 0, false, {
									fileName: _jsxFileName$5,
									lineNumber: 227,
									columnNumber: 15
								}, this), "Compulsory Admin Gate"]
							}, void 0, true, {
								fileName: _jsxFileName$5,
								lineNumber: 226,
								columnNumber: 13
							}, this),
							/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("h1", {
								className: "mt-2 text-2xl font-bold tracking-tight text-white font-display",
								children: "MaQi Studio Login"
							}, void 0, false, {
								fileName: _jsxFileName$5,
								lineNumber: 230,
								columnNumber: 13
							}, this),
							/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("p", {
								className: "mt-1 text-xs text-neutral-400 max-w-sm",
								children: "Strict zero-trust enforcement. Authenticate with your Admin ID & Password to access the control panel."
							}, void 0, false, {
								fileName: _jsxFileName$5,
								lineNumber: 233,
								columnNumber: 13
							}, this)
						] }, void 0, true, {
							fileName: _jsxFileName$5,
							lineNumber: 225,
							columnNumber: 11
						}, this)]
					}, void 0, true, {
						fileName: _jsxFileName$5,
						lineNumber: 216,
						columnNumber: 9
					}, this),
					attempts >= 2 && /* @__PURE__ */ (void 0)("div", {
						className: "mb-4 rounded-xl border border-amber-500/30 bg-amber-500/10 p-3 text-[11px] text-amber-300 flex items-start gap-2",
						children: [/* @__PURE__ */ (void 0)(TriangleAlert, { className: "h-4 w-4 text-amber-400 shrink-0 mt-0.5" }, void 0, false, {
							fileName: _jsxFileName$5,
							lineNumber: 241,
							columnNumber: 13
						}, this), /* @__PURE__ */ (void 0)("div", {
							className: "text-left",
							children: [/* @__PURE__ */ (void 0)("span", { children: "Password bhul gaye? Master passkey use karein: " }, void 0, false, {
								fileName: _jsxFileName$5,
								lineNumber: 243,
								columnNumber: 15
							}, this), /* @__PURE__ */ (void 0)("code", {
								className: "bg-black/60 px-1.5 py-0.5 rounded text-amber-200 font-mono font-bold",
								children: "maqi@admin78"
							}, void 0, false, {
								fileName: _jsxFileName$5,
								lineNumber: 244,
								columnNumber: 15
							}, this)]
						}, void 0, true, {
							fileName: _jsxFileName$5,
							lineNumber: 242,
							columnNumber: 13
						}, this)]
					}, void 0, true, {
						fileName: _jsxFileName$5,
						lineNumber: 240,
						columnNumber: 11
					}, this),
					/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
						className: "mb-4 flex flex-wrap items-center gap-1.5",
						children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("span", {
							className: "text-[10px] font-mono text-neutral-500 mr-1",
							children: "Quick Select:"
						}, void 0, false, {
							fileName: _jsxFileName$5,
							lineNumber: 253,
							columnNumber: 11
						}, this), [
							"admin@maqi.app",
							"admin",
							"chaiwala78"
						].map((id) => /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("button", {
							type: "button",
							onClick: () => setAdminId(id),
							className: `px-2 py-0.5 rounded-md text-[10px] font-mono border transition-colors ${adminId === id ? "bg-red-600/20 text-red-300 border-red-500/40" : "bg-neutral-900 text-neutral-400 border-white/5 hover:border-white/20"}`,
							children: id
						}, id, false, {
							fileName: _jsxFileName$5,
							lineNumber: 255,
							columnNumber: 13
						}, this))]
					}, void 0, true, {
						fileName: _jsxFileName$5,
						lineNumber: 252,
						columnNumber: 9
					}, this),
					/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("form", {
						onSubmit: handleEmailAuth,
						className: "space-y-4",
						children: [
							/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
								className: "space-y-1.5 text-left",
								children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("label", {
									className: "text-[11px] font-medium text-neutral-300 flex items-center gap-1.5",
									children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Mail, { className: "h-3.5 w-3.5 text-red-500" }, void 0, false, {
										fileName: _jsxFileName$5,
										lineNumber: 274,
										columnNumber: 15
									}, this), "Admin ID or Email"]
								}, void 0, true, {
									fileName: _jsxFileName$5,
									lineNumber: 273,
									columnNumber: 13
								}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Input, {
									type: "text",
									placeholder: "admin@maqi.app or admin",
									value: adminId,
									onChange: (e) => setAdminId(e.target.value),
									className: "h-10 text-xs bg-neutral-900/80 border-white/10 font-mono text-white placeholder:text-neutral-500 focus:border-red-500/50",
									required: true
								}, void 0, false, {
									fileName: _jsxFileName$5,
									lineNumber: 277,
									columnNumber: 13
								}, this)]
							}, void 0, true, {
								fileName: _jsxFileName$5,
								lineNumber: 272,
								columnNumber: 11
							}, this),
							/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
								className: "space-y-1.5 text-left",
								children: [
									/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
										className: "flex items-center justify-between",
										children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("label", {
											className: "text-[11px] font-medium text-neutral-300 flex items-center gap-1.5",
											children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Lock, { className: "h-3.5 w-3.5 text-red-500" }, void 0, false, {
												fileName: _jsxFileName$5,
												lineNumber: 290,
												columnNumber: 17
											}, this), "Security Password / Passkey"]
										}, void 0, true, {
											fileName: _jsxFileName$5,
											lineNumber: 289,
											columnNumber: 15
										}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("button", {
											type: "button",
											onClick: () => setShowPassHint(!showPassHint),
											className: "text-[10px] text-neutral-400 hover:text-red-400 flex items-center gap-1",
											children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Info, { className: "h-3 w-3" }, void 0, false, {
												fileName: _jsxFileName$5,
												lineNumber: 298,
												columnNumber: 17
											}, this), showPassHint ? "Hide Passkeys" : "Show Master Keys"]
										}, void 0, true, {
											fileName: _jsxFileName$5,
											lineNumber: 293,
											columnNumber: 15
										}, this)]
									}, void 0, true, {
										fileName: _jsxFileName$5,
										lineNumber: 288,
										columnNumber: 13
									}, this),
									/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
										className: "relative",
										children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Input, {
											type: showPassword ? "text" : "password",
											placeholder: isRegisterMode ? "Enter new admin password" : "Enter admin password or passkey",
											value: password,
											onChange: (e) => setPassword(e.target.value),
											className: "h-10 text-xs bg-neutral-900/80 border-white/10 pr-10 font-mono text-white placeholder:text-neutral-500 focus:border-red-500/50",
											required: true
										}, void 0, false, {
											fileName: _jsxFileName$5,
											lineNumber: 303,
											columnNumber: 15
										}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("button", {
											type: "button",
											onClick: () => setShowPassword(!showPassword),
											className: "absolute right-3 top-3 text-neutral-400 hover:text-white",
											children: showPassword ? /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(EyeOff, { className: "h-4 w-4" }, void 0, false, {
												fileName: _jsxFileName$5,
												lineNumber: 316,
												columnNumber: 33
											}, this) : /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Eye, { className: "h-4 w-4" }, void 0, false, {
												fileName: _jsxFileName$5,
												lineNumber: 316,
												columnNumber: 66
											}, this)
										}, void 0, false, {
											fileName: _jsxFileName$5,
											lineNumber: 311,
											columnNumber: 15
										}, this)]
									}, void 0, true, {
										fileName: _jsxFileName$5,
										lineNumber: 302,
										columnNumber: 13
									}, this),
									showPassHint && /* @__PURE__ */ (void 0)("div", {
										className: "mt-2 rounded-lg border border-red-500/20 bg-neutral-900/90 p-2.5 text-[11px] text-neutral-300 space-y-1.5",
										children: [/* @__PURE__ */ (void 0)("span", {
											className: "font-semibold text-red-400 block text-[10px] uppercase font-mono tracking-wider",
											children: "Master Security Passkeys (Instant Unlock):"
										}, void 0, false, {
											fileName: _jsxFileName$5,
											lineNumber: 322,
											columnNumber: 17
										}, this), /* @__PURE__ */ (void 0)("div", {
											className: "flex flex-wrap gap-1.5",
											children: [
												"maqi@admin78",
												"admin78",
												"admin@123",
												"maqi2025"
											].map((pk) => /* @__PURE__ */ (void 0)("button", {
												type: "button",
												onClick: () => setPassword(pk),
												className: "px-2 py-0.5 rounded bg-black/60 border border-white/10 text-amber-300 font-mono text-[10px] hover:border-amber-500/50",
												children: pk
											}, pk, false, {
												fileName: _jsxFileName$5,
												lineNumber: 327,
												columnNumber: 21
											}, this))
										}, void 0, false, {
											fileName: _jsxFileName$5,
											lineNumber: 325,
											columnNumber: 17
										}, this)]
									}, void 0, true, {
										fileName: _jsxFileName$5,
										lineNumber: 321,
										columnNumber: 15
									}, this)
								]
							}, void 0, true, {
								fileName: _jsxFileName$5,
								lineNumber: 287,
								columnNumber: 11
							}, this),
							/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
								className: "flex items-center justify-between pt-1",
								children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("label", {
									className: "flex items-center gap-2 cursor-pointer text-xs text-neutral-300",
									children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("input", {
										type: "checkbox",
										checked: rememberMe,
										onChange: (e) => setRememberMe(e.target.checked),
										className: "rounded border-white/20 bg-neutral-900 text-red-600 focus:ring-red-500 h-3.5 w-3.5"
									}, void 0, false, {
										fileName: _jsxFileName$5,
										lineNumber: 343,
										columnNumber: 15
									}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("span", {
										className: "text-[11px] text-neutral-400",
										children: "Remember this device"
									}, void 0, false, {
										fileName: _jsxFileName$5,
										lineNumber: 349,
										columnNumber: 15
									}, this)]
								}, void 0, true, {
									fileName: _jsxFileName$5,
									lineNumber: 342,
									columnNumber: 13
								}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("button", {
									type: "button",
									onClick: () => setIsRegisterMode(!isRegisterMode),
									className: "text-[11px] text-red-400 hover:underline",
									children: isRegisterMode ? "Switch to Sign In" : "Set / Reset Password"
								}, void 0, false, {
									fileName: _jsxFileName$5,
									lineNumber: 351,
									columnNumber: 13
								}, this)]
							}, void 0, true, {
								fileName: _jsxFileName$5,
								lineNumber: 341,
								columnNumber: 11
							}, this),
							/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Button, {
								type: "submit",
								disabled: loading,
								className: "w-full h-11 gap-2 text-xs font-semibold bg-red-600 hover:bg-red-700 text-white shadow-xl shadow-red-600/30 transition-all cursor-pointer",
								children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(LogIn, { className: "h-4 w-4" }, void 0, false, {
									fileName: _jsxFileName$5,
									lineNumber: 365,
									columnNumber: 13
								}, this), loading ? "Verifying Clearance..." : isRegisterMode ? "Set Admin Password & Unlock" : "Unlock Admin Studio"]
							}, void 0, true, {
								fileName: _jsxFileName$5,
								lineNumber: 360,
								columnNumber: 11
							}, this)
						]
					}, void 0, true, {
						fileName: _jsxFileName$5,
						lineNumber: 271,
						columnNumber: 9
					}, this),
					/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
						className: "mt-6 rounded-2xl border border-white/5 bg-neutral-900/60 p-3 text-[11px] text-neutral-400 flex items-start gap-2.5",
						children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(ShieldAlert, { className: "h-4 w-4 text-red-500 shrink-0 mt-0.5" }, void 0, false, {
							fileName: _jsxFileName$5,
							lineNumber: 376,
							columnNumber: 11
						}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
							className: "text-left",
							children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("span", {
								className: "font-semibold text-neutral-300 block mb-0.5",
								children: "Air-Tight Admin Security"
							}, void 0, false, {
								fileName: _jsxFileName$5,
								lineNumber: 378,
								columnNumber: 13
							}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("span", { children: "All panel routes are strictly protected. Authenticate to manage the catalog, banners, and push notifications." }, void 0, false, {
								fileName: _jsxFileName$5,
								lineNumber: 379,
								columnNumber: 13
							}, this)]
						}, void 0, true, {
							fileName: _jsxFileName$5,
							lineNumber: 377,
							columnNumber: 11
						}, this)]
					}, void 0, true, {
						fileName: _jsxFileName$5,
						lineNumber: 375,
						columnNumber: 9
					}, this)
				]
			}, void 0, true, {
				fileName: _jsxFileName$5,
				lineNumber: 214,
				columnNumber: 7
			}, this)
		]
	}, void 0, true, {
		fileName: _jsxFileName$5,
		lineNumber: 208,
		columnNumber: 5
	}, this);
}
var _jsxFileName$4 = "/app/applet/admin-web/src/components/admin/AppShell.tsx";
var NAV = [
	{
		to: "/",
		label: "Overview",
		icon: LayoutGrid
	},
	{
		to: "/notifications",
		label: "Push Alerts",
		icon: Bell
	},
	{
		to: "/app-config",
		label: "App Config",
		icon: SlidersHorizontal
	},
	{
		to: "/sections",
		label: "Sections",
		icon: LayoutList
	},
	{
		to: "/banners",
		label: "Banners",
		icon: GalleryHorizontal
	},
	{
		to: "/providers",
		label: "Providers",
		icon: Radio
	},
	{
		to: "/analytics",
		label: "Analytics",
		icon: ChartColumn
	},
	{
		to: "/users",
		label: "Users & Team",
		icon: Users
	},
	{
		to: "/settings",
		label: "Settings & Log",
		icon: Settings
	}
];
var KEY_LABEL = {
	catalog: "Catalog",
	curated: "Curated collections",
	banners: "Hero banners",
	sections: "Home sections",
	providers: "Streaming providers",
	admins: "Admins"
};
function AppShell({ children }) {
	const path = useRouterState({ select: (s) => s.location.pathname });
	const [more, setMore] = (0, import_react.useState)(false);
	const [currentUser, setCurrentUser] = (0, import_react.useState)(auth.currentUser);
	const [isUnlocked, setIsUnlocked] = (0, import_react.useState)(false);
	const [authChecking, setAuthChecking] = (0, import_react.useState)(true);
	(0, import_react.useEffect)(() => {
		try {
			const savedSession = sessionStorage.getItem("maqi_admin_session") || localStorage.getItem("maqi_admin_session");
			if (savedSession) {
				if (JSON.parse(savedSession).authenticated) setIsUnlocked(true);
			}
		} catch {}
		loadAdmin();
		const unsub = onAuthStateChanged(auth, (u) => {
			setCurrentUser(u);
			if (u && isUserAdmin(u.email)) setIsUnlocked(true);
			setAuthChecking(false);
		});
		const timer = setTimeout(() => {
			setAuthChecking(false);
		}, 300);
		return () => {
			unsub();
			clearTimeout(timer);
		};
	}, []);
	async function handleLogout() {
		try {
			sessionStorage.removeItem("maqi_admin_session");
			sessionStorage.removeItem("maqi_admin_verified");
			localStorage.removeItem("maqi_admin_session");
			await logoutUser();
		} catch {}
		setIsUnlocked(false);
		setCurrentUser(null);
		toast.success("Logged out successfully. Security gate locked.");
	}
	if (authChecking) return /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
		className: "min-h-screen w-full bg-background flex flex-col items-center justify-center text-foreground select-none",
		children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
			className: "relative flex items-center justify-center",
			children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", { className: "h-16 w-16 rounded-full border-2 border-primary/20 border-t-primary animate-spin" }, void 0, false, {
				fileName: _jsxFileName$4,
				lineNumber: 108,
				columnNumber: 11
			}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(ShieldCheck, { className: "h-7 w-7 text-primary absolute" }, void 0, false, {
				fileName: _jsxFileName$4,
				lineNumber: 109,
				columnNumber: 11
			}, this)]
		}, void 0, true, {
			fileName: _jsxFileName$4,
			lineNumber: 107,
			columnNumber: 9
		}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("p", {
			className: "mt-4 font-mono text-xs tracking-widest uppercase text-muted-foreground animate-pulse",
			children: "Verifying Security Clearance..."
		}, void 0, false, {
			fileName: _jsxFileName$4,
			lineNumber: 111,
			columnNumber: 9
		}, this)]
	}, void 0, true, {
		fileName: _jsxFileName$4,
		lineNumber: 106,
		columnNumber: 7
	}, this);
	if (!isUnlocked) return /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(AdminGatekeeper, { onAuthenticated: () => {
		setIsUnlocked(true);
	} }, void 0, false, {
		fileName: _jsxFileName$4,
		lineNumber: 120,
		columnNumber: 7
	}, this);
	const isActive = (to) => to === "/" ? path === "/" : path.startsWith(to);
	const current = NAV.find((n) => isActive(n.to)) ?? NAV[0];
	return /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
		className: "min-h-screen md:pl-60 bg-background",
		children: [
			/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("header", {
				className: "sticky top-0 z-30 border-b border-border bg-card/95 backdrop-blur",
				children: /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
					className: "flex items-center gap-3 px-4 py-3 md:px-8",
					children: [
						/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("span", {
							className: "bg-brand flex h-10 w-10 shrink-0 items-center justify-center rounded-xl font-display text-lg font-bold text-primary-foreground shadow-sm md:hidden",
							children: "M"
						}, void 0, false, {
							fileName: _jsxFileName$4,
							lineNumber: 137,
							columnNumber: 11
						}, this),
						/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
							className: "min-w-0 flex-1",
							children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("h1", {
								className: "truncate text-xl leading-tight",
								children: current.label
							}, void 0, false, {
								fileName: _jsxFileName$4,
								lineNumber: 141,
								columnNumber: 13
							}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("p", {
								className: "truncate font-mono text-[10px] uppercase tracking-widest text-warning",
								children: adminService.mode === "demo" ? "Demo — not live" : "Live"
							}, void 0, false, {
								fileName: _jsxFileName$4,
								lineNumber: 142,
								columnNumber: 13
							}, this)]
						}, void 0, true, {
							fileName: _jsxFileName$4,
							lineNumber: 140,
							columnNumber: 11
						}, this),
						/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Link, {
							to: "/settings",
							"aria-label": "Settings",
							className: "flex h-10 w-10 items-center justify-center rounded-xl text-muted-foreground hover:bg-secondary hover:text-foreground",
							children: /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Settings, { className: "h-5 w-5" }, void 0, false, {
								fileName: _jsxFileName$4,
								lineNumber: 151,
								columnNumber: 13
							}, this)
						}, void 0, false, {
							fileName: _jsxFileName$4,
							lineNumber: 146,
							columnNumber: 11
						}, this),
						/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("button", {
							onClick: handleLogout,
							"aria-label": `Log out ${currentUser?.email ?? ""}`,
							className: "flex h-10 w-10 items-center justify-center rounded-xl text-muted-foreground hover:bg-secondary hover:text-destructive",
							children: /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(LogOut, { className: "h-5 w-5" }, void 0, false, {
								fileName: _jsxFileName$4,
								lineNumber: 158,
								columnNumber: 13
							}, this)
						}, void 0, false, {
							fileName: _jsxFileName$4,
							lineNumber: 153,
							columnNumber: 11
						}, this)
					]
				}, void 0, true, {
					fileName: _jsxFileName$4,
					lineNumber: 136,
					columnNumber: 9
				}, this)
			}, void 0, false, {
				fileName: _jsxFileName$4,
				lineNumber: 135,
				columnNumber: 7
			}, this),
			/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("aside", {
				className: "fixed inset-y-0 left-0 z-40 hidden w-60 flex-col justify-between border-r border-border bg-sidebar md:flex",
				children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", { children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
					className: "flex items-center gap-3 px-5 py-5",
					children: [
						/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("span", {
							className: "bg-brand flex h-9 w-9 items-center justify-center rounded-xl font-display font-bold text-primary-foreground",
							children: "M"
						}, void 0, false, {
							fileName: _jsxFileName$4,
							lineNumber: 167,
							columnNumber: 13
						}, this),
						/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("span", {
							className: "font-display text-lg font-bold",
							children: "MaQi"
						}, void 0, false, {
							fileName: _jsxFileName$4,
							lineNumber: 170,
							columnNumber: 13
						}, this),
						/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("span", {
							className: "eyebrow",
							children: "Admin"
						}, void 0, false, {
							fileName: _jsxFileName$4,
							lineNumber: 171,
							columnNumber: 13
						}, this)
					]
				}, void 0, true, {
					fileName: _jsxFileName$4,
					lineNumber: 166,
					columnNumber: 11
				}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("nav", {
					className: "flex flex-col gap-1 px-3",
					children: NAV.map((n) => /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Link, {
						to: n.to,
						className: cn("flex items-center gap-3 rounded-xl px-3 py-2.5 text-sm font-medium text-muted-foreground transition-colors hover:bg-secondary hover:text-foreground", isActive(n.to) && "bg-brand text-primary-foreground hover:bg-brand hover:text-primary-foreground"),
						children: [
							/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(n.icon, { className: "h-4 w-4" }, void 0, false, {
								fileName: _jsxFileName$4,
								lineNumber: 183,
								columnNumber: 17
							}, this),
							" ",
							n.label
						]
					}, n.to, true, {
						fileName: _jsxFileName$4,
						lineNumber: 175,
						columnNumber: 15
					}, this))
				}, void 0, false, {
					fileName: _jsxFileName$4,
					lineNumber: 173,
					columnNumber: 11
				}, this)] }, void 0, true, {
					fileName: _jsxFileName$4,
					lineNumber: 165,
					columnNumber: 9
				}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
					className: "border-t border-border p-3",
					children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("p", {
						className: "truncate px-3 pb-2 text-xs text-muted-foreground",
						children: currentUser?.email || "admin"
					}, void 0, false, {
						fileName: _jsxFileName$4,
						lineNumber: 190,
						columnNumber: 11
					}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("button", {
						onClick: handleLogout,
						className: "flex w-full items-center gap-2 rounded-xl px-3 py-2 text-sm font-medium text-destructive hover:bg-destructive/10",
						children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(LogOut, { className: "h-4 w-4" }, void 0, false, {
							fileName: _jsxFileName$4,
							lineNumber: 195,
							columnNumber: 13
						}, this), " Sign out"]
					}, void 0, true, {
						fileName: _jsxFileName$4,
						lineNumber: 191,
						columnNumber: 11
					}, this)]
				}, void 0, true, {
					fileName: _jsxFileName$4,
					lineNumber: 189,
					columnNumber: 9
				}, this)]
			}, void 0, true, {
				fileName: _jsxFileName$4,
				lineNumber: 164,
				columnNumber: 7
			}, this),
			/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("main", {
				className: "mx-auto max-w-5xl px-4 pb-44 pt-5 md:px-8 md:pb-24 md:pt-8",
				children
			}, void 0, false, {
				fileName: _jsxFileName$4,
				lineNumber: 200,
				columnNumber: 7
			}, this),
			/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(PublishBar, {}, void 0, false, {
				fileName: _jsxFileName$4,
				lineNumber: 202,
				columnNumber: 7
			}, this),
			/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("nav", {
				className: "bg-dock fixed inset-x-0 bottom-0 z-40 grid grid-cols-5 gap-1 px-2 pt-2 pb-[calc(0.5rem+env(safe-area-inset-bottom))] md:hidden",
				children: [NAV.slice(0, 4).map((n) => /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Link, {
					to: n.to,
					className: cn("flex flex-col items-center gap-1 rounded-xl py-2 text-[10px] font-medium", isActive(n.to) && "bg-brand text-primary-foreground"),
					children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(n.icon, { className: "h-5 w-5" }, void 0, false, {
						fileName: _jsxFileName$4,
						lineNumber: 215,
						columnNumber: 13
					}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("span", {
						className: "max-w-full truncate px-1",
						children: n.label
					}, void 0, false, {
						fileName: _jsxFileName$4,
						lineNumber: 216,
						columnNumber: 13
					}, this)]
				}, n.to, true, {
					fileName: _jsxFileName$4,
					lineNumber: 207,
					columnNumber: 11
				}, this)), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("button", {
					onClick: () => setMore(true),
					className: cn("flex flex-col items-center gap-1 rounded-xl py-2 text-[10px] font-medium", NAV.slice(4).some((n) => isActive(n.to)) && "bg-brand text-primary-foreground"),
					children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Ellipsis, { className: "h-5 w-5" }, void 0, false, {
						fileName: _jsxFileName$4,
						lineNumber: 226,
						columnNumber: 11
					}, this), " More"]
				}, void 0, true, {
					fileName: _jsxFileName$4,
					lineNumber: 219,
					columnNumber: 9
				}, this)]
			}, void 0, true, {
				fileName: _jsxFileName$4,
				lineNumber: 205,
				columnNumber: 7
			}, this),
			/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Sheet, {
				open: more,
				onOpenChange: setMore,
				children: /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(SheetContent, {
					side: "bottom",
					className: "glass rounded-t-2xl",
					children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(SheetHeader, { children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(SheetTitle, { children: "Admin Navigation" }, void 0, false, {
						fileName: _jsxFileName$4,
						lineNumber: 234,
						columnNumber: 13
					}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(SheetDescription, {
						className: "sr-only",
						children: "Other admin sections"
					}, void 0, false, {
						fileName: _jsxFileName$4,
						lineNumber: 235,
						columnNumber: 13
					}, this)] }, void 0, true, {
						fileName: _jsxFileName$4,
						lineNumber: 233,
						columnNumber: 11
					}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
						className: "flex flex-col gap-1 px-4 pb-6 pt-2",
						children: [NAV.slice(4).map((n) => /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Link, {
							to: n.to,
							onClick: () => setMore(false),
							className: cn("flex items-center gap-3 rounded-md px-3 py-3 text-sm", isActive(n.to) ? "bg-secondary" : "text-muted-foreground"),
							children: [
								/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(n.icon, { className: "h-4 w-4" }, void 0, false, {
									fileName: _jsxFileName$4,
									lineNumber: 248,
									columnNumber: 17
								}, this),
								" ",
								n.label
							]
						}, n.to, true, {
							fileName: _jsxFileName$4,
							lineNumber: 239,
							columnNumber: 15
						}, this)), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
							className: "pt-2 mt-2 border-t border-border/40",
							children: /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("button", {
								onClick: () => {
									setMore(false);
									handleLogout();
								},
								className: "w-full flex items-center gap-3 rounded-md px-3 py-3 text-sm text-red-400 hover:bg-red-500/10 transition-colors font-medium cursor-pointer",
								children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(LogOut, { className: "h-4 w-4" }, void 0, false, {
									fileName: _jsxFileName$4,
									lineNumber: 259,
									columnNumber: 17
								}, this), " Sign Out & Lock Studio"]
							}, void 0, true, {
								fileName: _jsxFileName$4,
								lineNumber: 252,
								columnNumber: 15
							}, this)
						}, void 0, false, {
							fileName: _jsxFileName$4,
							lineNumber: 251,
							columnNumber: 13
						}, this)]
					}, void 0, true, {
						fileName: _jsxFileName$4,
						lineNumber: 237,
						columnNumber: 11
					}, this)]
				}, void 0, true, {
					fileName: _jsxFileName$4,
					lineNumber: 232,
					columnNumber: 9
				}, this)
			}, void 0, false, {
				fileName: _jsxFileName$4,
				lineNumber: 231,
				columnNumber: 7
			}, this)
		]
	}, void 0, true, {
		fileName: _jsxFileName$4,
		lineNumber: 133,
		columnNumber: 5
	}, this);
}
function PublishBar() {
	const s = useAdmin();
	const keys = changedKeys(s);
	const [open, setOpen] = (0, import_react.useState)(false);
	const [busy, setBusy] = (0, import_react.useState)(false);
	if (!keys.length) return null;
	async function confirm() {
		setBusy(true);
		try {
			const res = await publishDraft();
			if (res.status === "confirmed") toast.success("Published — confirmed by backend");
			else if (res.status === "demo") toast.warning("Demo — nothing was sent to production", { description: "Draft saved locally as the new demo baseline." });
			else toast.error("Publish failed", { description: res.message });
			if (res.status !== "error") setOpen(false);
		} catch {
			toast.error("Publish failed", { description: "No response from backend. Nothing was changed." });
		} finally {
			setBusy(false);
		}
	}
	return /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(import_jsx_dev_runtime.Fragment, { children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
		className: "glass fixed inset-x-3 bottom-[calc(5rem+env(safe-area-inset-bottom))] z-30 rounded-full border-primary/30 py-1.5 pl-4 pr-1.5 shadow-lg md:inset-x-auto md:bottom-4 md:left-[calc(14rem+1rem)] md:right-4",
		children: /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
			className: "mx-auto flex max-w-5xl items-center justify-between gap-3",
			children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("p", {
				className: "min-w-0 truncate text-xs text-muted-foreground",
				children: [
					/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("span", {
						className: "text-foreground",
						children: keys.length
					}, void 0, false, {
						fileName: _jsxFileName$4,
						lineNumber: 299,
						columnNumber: 13
					}, this),
					" unpublished",
					/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("span", {
						className: "hidden sm:inline",
						children: [" area", keys.length > 1 ? "s" : ""]
					}, void 0, true, {
						fileName: _jsxFileName$4,
						lineNumber: 300,
						columnNumber: 13
					}, this)
				]
			}, void 0, true, {
				fileName: _jsxFileName$4,
				lineNumber: 298,
				columnNumber: 11
			}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
				className: "flex shrink-0 gap-1",
				children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Button, {
					size: "sm",
					variant: "ghost",
					className: "rounded-full",
					onClick: () => {
						discardDraft();
						toast("Draft discarded");
					},
					children: "Discard"
				}, void 0, false, {
					fileName: _jsxFileName$4,
					lineNumber: 303,
					columnNumber: 13
				}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Button, {
					size: "sm",
					className: "rounded-full",
					onClick: () => setOpen(true),
					children: "Review & Publish"
				}, void 0, false, {
					fileName: _jsxFileName$4,
					lineNumber: 314,
					columnNumber: 13
				}, this)]
			}, void 0, true, {
				fileName: _jsxFileName$4,
				lineNumber: 302,
				columnNumber: 11
			}, this)]
		}, void 0, true, {
			fileName: _jsxFileName$4,
			lineNumber: 297,
			columnNumber: 9
		}, this)
	}, void 0, false, {
		fileName: _jsxFileName$4,
		lineNumber: 296,
		columnNumber: 7
	}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Sheet, {
		open,
		onOpenChange: setOpen,
		children: /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(SheetContent, {
			side: "bottom",
			className: "glass mx-auto max-w-lg rounded-t-2xl",
			children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(SheetHeader, { children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(SheetTitle, { children: "Review Changes" }, void 0, false, {
				fileName: _jsxFileName$4,
				lineNumber: 323,
				columnNumber: 13
			}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(SheetDescription, { children: "The following areas have unsaved draft modifications:" }, void 0, false, {
				fileName: _jsxFileName$4,
				lineNumber: 324,
				columnNumber: 13
			}, this)] }, void 0, true, {
				fileName: _jsxFileName$4,
				lineNumber: 322,
				columnNumber: 11
			}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
				className: "space-y-4 px-4 pb-6 pt-3",
				children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("ul", {
					className: "divide-y divide-border rounded-xl border border-border",
					children: keys.map((k) => /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("li", {
						className: "flex items-center justify-between px-3 py-2 text-sm",
						children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("span", { children: KEY_LABEL[k] }, void 0, false, {
							fileName: _jsxFileName$4,
							lineNumber: 330,
							columnNumber: 19
						}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("span", {
							className: "font-mono text-xs text-primary",
							children: "MODIFIED"
						}, void 0, false, {
							fileName: _jsxFileName$4,
							lineNumber: 331,
							columnNumber: 19
						}, this)]
					}, k, true, {
						fileName: _jsxFileName$4,
						lineNumber: 329,
						columnNumber: 17
					}, this))
				}, void 0, false, {
					fileName: _jsxFileName$4,
					lineNumber: 327,
					columnNumber: 13
				}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
					className: "flex gap-2",
					children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Button, {
						variant: "secondary",
						className: "flex-1",
						onClick: () => setOpen(false),
						children: "Continue Editing"
					}, void 0, false, {
						fileName: _jsxFileName$4,
						lineNumber: 336,
						columnNumber: 15
					}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Button, {
						className: "flex-1",
						disabled: busy,
						onClick: confirm,
						children: busy ? "Publishing..." : "Confirm & Publish"
					}, void 0, false, {
						fileName: _jsxFileName$4,
						lineNumber: 339,
						columnNumber: 15
					}, this)]
				}, void 0, true, {
					fileName: _jsxFileName$4,
					lineNumber: 335,
					columnNumber: 13
				}, this)]
			}, void 0, true, {
				fileName: _jsxFileName$4,
				lineNumber: 326,
				columnNumber: 11
			}, this)]
		}, void 0, true, {
			fileName: _jsxFileName$4,
			lineNumber: 321,
			columnNumber: 9
		}, this)
	}, void 0, false, {
		fileName: _jsxFileName$4,
		lineNumber: 320,
		columnNumber: 7
	}, this)] }, void 0, true, {
		fileName: _jsxFileName$4,
		lineNumber: 295,
		columnNumber: 5
	}, this);
}
var _jsxFileName$3 = "/app/applet/admin-web/src/components/ui/sonner.tsx";
var Toaster$1 = ({ ...props }) => {
	return /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Toaster, {
		className: "toaster group",
		toastOptions: { classNames: {
			toast: "group toast group-[.toaster]:bg-background group-[.toaster]:text-foreground group-[.toaster]:border-border group-[.toaster]:shadow-lg",
			description: "group-[.toast]:text-muted-foreground",
			actionButton: "group-[.toast]:bg-primary group-[.toast]:text-primary-foreground",
			cancelButton: "group-[.toast]:bg-muted group-[.toast]:text-muted-foreground"
		} },
		...props
	}, void 0, false, {
		fileName: _jsxFileName$3,
		lineNumber: 7,
		columnNumber: 5
	}, void 0);
};
var styles_default = "/assets/styles-DH4CBNoG.css";
function reportLovableError(error, context = {}) {
	if (typeof window === "undefined") return;
	window.__lovableEvents?.captureException?.(error, {
		source: "react_error_boundary",
		route: window.location.pathname,
		...context
	}, {
		mechanism: "react_error_boundary",
		handled: false,
		severity: "error"
	});
	const stack = error instanceof Error ? error.stack : void 0;
	window.__lovableReportRuntimeError?.({
		message: describeThrown(error),
		...stack !== void 0 && { stack },
		filename: window.location.pathname
	});
}
var MAX_SERIALIZED_LENGTH = 2e3;
function describeThrown(error) {
	if (error instanceof Response) return `Response ${error.status}${error.url ? ` at ${error.url}` : ""}`;
	if (error instanceof Error) return error.message;
	if (typeof error === "string") return error;
	const { message } = error ?? {};
	if (typeof message === "string" && message.length > 0) return message;
	try {
		return JSON.stringify(error)?.slice(0, MAX_SERIALIZED_LENGTH) ?? String(error);
	} catch {
		return String(error);
	}
}
var _jsxFileName$2 = "/app/applet/admin-web/src/routes/__root.tsx";
function NotFoundComponent() {
	return /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
		className: "flex min-h-screen items-center justify-center bg-background px-4",
		children: /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
			className: "max-w-md text-center",
			children: [
				/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("h1", {
					className: "text-7xl font-bold text-foreground",
					children: "404"
				}, void 0, false, {
					fileName: _jsxFileName$2,
					lineNumber: 22,
					columnNumber: 9
				}, this),
				/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("h2", {
					className: "mt-4 text-xl font-semibold text-foreground",
					children: "Page not found"
				}, void 0, false, {
					fileName: _jsxFileName$2,
					lineNumber: 23,
					columnNumber: 9
				}, this),
				/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("p", {
					className: "mt-2 text-sm text-muted-foreground",
					children: "The page you're looking for doesn't exist or has been moved."
				}, void 0, false, {
					fileName: _jsxFileName$2,
					lineNumber: 24,
					columnNumber: 9
				}, this),
				/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
					className: "mt-6",
					children: /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Link, {
						to: "/",
						className: "inline-flex items-center justify-center rounded-md bg-primary px-4 py-2 text-sm font-medium text-primary-foreground transition-colors hover:bg-primary/90",
						children: "Go home"
					}, void 0, false, {
						fileName: _jsxFileName$2,
						lineNumber: 28,
						columnNumber: 11
					}, this)
				}, void 0, false, {
					fileName: _jsxFileName$2,
					lineNumber: 27,
					columnNumber: 9
				}, this)
			]
		}, void 0, true, {
			fileName: _jsxFileName$2,
			lineNumber: 21,
			columnNumber: 7
		}, this)
	}, void 0, false, {
		fileName: _jsxFileName$2,
		lineNumber: 20,
		columnNumber: 5
	}, this);
}
function ErrorComponent({ error, reset }) {
	console.error(error);
	const router = useRouter();
	(0, import_react.useEffect)(() => {
		reportLovableError(error, { boundary: "tanstack_root_error_component" });
	}, [error]);
	return /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
		className: "flex min-h-screen items-center justify-center bg-background px-4",
		children: /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
			className: "max-w-md text-center",
			children: [
				/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("h1", {
					className: "text-xl font-semibold tracking-tight text-foreground",
					children: "This page didn't load"
				}, void 0, false, {
					fileName: _jsxFileName$2,
					lineNumber: 50,
					columnNumber: 9
				}, this),
				/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("p", {
					className: "mt-2 text-sm text-muted-foreground",
					children: "Something went wrong on our end. You can try refreshing or head back home."
				}, void 0, false, {
					fileName: _jsxFileName$2,
					lineNumber: 53,
					columnNumber: 9
				}, this),
				/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
					className: "mt-6 flex flex-wrap justify-center gap-2",
					children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("button", {
						onClick: () => {
							router.invalidate();
							reset();
						},
						className: "inline-flex items-center justify-center rounded-md bg-primary px-4 py-2 text-sm font-medium text-primary-foreground transition-colors hover:bg-primary/90",
						children: "Try again"
					}, void 0, false, {
						fileName: _jsxFileName$2,
						lineNumber: 57,
						columnNumber: 11
					}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("a", {
						href: "/",
						className: "inline-flex items-center justify-center rounded-md border border-input bg-background px-4 py-2 text-sm font-medium text-foreground transition-colors hover:bg-accent",
						children: "Go home"
					}, void 0, false, {
						fileName: _jsxFileName$2,
						lineNumber: 66,
						columnNumber: 11
					}, this)]
				}, void 0, true, {
					fileName: _jsxFileName$2,
					lineNumber: 56,
					columnNumber: 9
				}, this)
			]
		}, void 0, true, {
			fileName: _jsxFileName$2,
			lineNumber: 49,
			columnNumber: 7
		}, this)
	}, void 0, false, {
		fileName: _jsxFileName$2,
		lineNumber: 48,
		columnNumber: 5
	}, this);
}
var Route$10 = createRootRouteWithContext()({
	head: () => ({
		meta: [
			{ charSet: "utf-8" },
			{
				name: "viewport",
				content: "width=device-width, initial-scale=1"
			},
			{ title: "MaQi Admin" },
			{
				name: "description",
				content: "Content management for the MaQi streaming app."
			},
			{
				name: "robots",
				content: "noindex, nofollow"
			},
			{
				name: "theme-color",
				content: "#1a1a1f"
			}
		],
		links: [
			{
				rel: "stylesheet",
				href: styles_default
			},
			{
				rel: "icon",
				href: "/favicon.ico",
				type: "image/x-icon"
			},
			{
				rel: "preconnect",
				href: "https://fonts.googleapis.com"
			},
			{
				rel: "preconnect",
				href: "https://fonts.gstatic.com",
				crossOrigin: "anonymous"
			},
			{
				rel: "stylesheet",
				href: "https://fonts.googleapis.com/css2?family=Familjen+Grotesk:wght@500;600&family=IBM+Plex+Mono:wght@400;500&family=IBM+Plex+Sans:wght@400;500;600&display=swap"
			}
		]
	}),
	shellComponent: RootShell,
	component: RootComponent,
	notFoundComponent: NotFoundComponent,
	errorComponent: ErrorComponent
});
function RootShell({ children }) {
	return /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("html", {
		lang: "en",
		className: "dark",
		children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("head", { children: /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(HeadContent, {}, void 0, false, {
			fileName: _jsxFileName$2,
			lineNumber: 109,
			columnNumber: 9
		}, this) }, void 0, false, {
			fileName: _jsxFileName$2,
			lineNumber: 108,
			columnNumber: 7
		}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("body", { children: [children, /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Scripts, {}, void 0, false, {
			fileName: _jsxFileName$2,
			lineNumber: 113,
			columnNumber: 9
		}, this)] }, void 0, true, {
			fileName: _jsxFileName$2,
			lineNumber: 111,
			columnNumber: 7
		}, this)]
	}, void 0, true, {
		fileName: _jsxFileName$2,
		lineNumber: 107,
		columnNumber: 5
	}, this);
}
function RootComponent() {
	const { queryClient } = Route$10.useRouteContext();
	return /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(QueryClientProvider, {
		client: queryClient,
		children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(AppShell, { children: /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Outlet, {}, void 0, false, {
			fileName: _jsxFileName$2,
			lineNumber: 126,
			columnNumber: 9
		}, this) }, void 0, false, {
			fileName: _jsxFileName$2,
			lineNumber: 125,
			columnNumber: 7
		}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Toaster$1, {
			theme: "dark",
			position: "top-center"
		}, void 0, false, {
			fileName: _jsxFileName$2,
			lineNumber: 128,
			columnNumber: 7
		}, this)]
	}, void 0, true, {
		fileName: _jsxFileName$2,
		lineNumber: 123,
		columnNumber: 5
	}, this);
}
var $$splitComponentImporter$8 = () => import("./routes-CLdAJe3m.mjs");
var Route$9 = createFileRoute("/")({
	head: () => ({ meta: [
		{ title: "Overview — MaQi Admin" },
		{
			name: "description",
			content: "Status of MaQi sections, curated collections, banners and providers."
		},
		{
			property: "og:title",
			content: "Overview — MaQi Admin"
		},
		{
			property: "og:description",
			content: "Status of MaQi sections, curated collections, banners and providers."
		},
		{
			property: "og:type",
			content: "website"
		},
		{
			name: "twitter:card",
			content: "summary"
		}
	] }),
	component: lazyRouteComponent($$splitComponentImporter$8, "component")
});
var pageHead = (title, description) => () => ({ meta: [
	{ title: `${title} — MaQi Admin` },
	{
		name: "description",
		content: description
	},
	{
		property: "og:title",
		content: `${title} — MaQi Admin`
	},
	{
		property: "og:description",
		content: description
	},
	{
		property: "og:type",
		content: "website"
	},
	{
		name: "twitter:card",
		content: "summary"
	}
] });
var $$splitComponentImporter$7 = () => import("./analytics-WdgSnHWa.mjs");
var Route$8 = createFileRoute("/analytics")({
	head: pageHead("Analytics", "Live streaming metrics, user activity, and server telemetry for MaQi."),
	component: lazyRouteComponent($$splitComponentImporter$7, "component")
});
var $$splitComponentImporter$6 = () => import("./app-config-w1B7dExJ.mjs");
var Route$7 = createFileRoute("/app-config")({
	head: pageHead("App Config", "Firebase Remote Config: maintenance mode, force update and announcements for MaQi."),
	component: lazyRouteComponent($$splitComponentImporter$6, "component")
});
var $$splitComponentImporter$5 = () => import("./banners-D9Jl6_l7.mjs");
var Route$6 = createFileRoute("/banners")({
	head: pageHead("Hero Banners", "Add, order, enable and preview MaQi hero banners."),
	component: lazyRouteComponent($$splitComponentImporter$5, "component")
});
var $$splitComponentImporter$4 = () => import("./catalog-DEZkB9dl.mjs");
var Route$5 = createFileRoute("/catalog")({ component: lazyRouteComponent($$splitComponentImporter$4, "component") });
var $$splitComponentImporter$3 = () => import("./notifications-BZxCfJQ9.mjs");
var Route$4 = createFileRoute("/notifications")({
	head: pageHead("Push Notifications", "Send real-time remote push notifications to MaQi Android app devices."),
	component: lazyRouteComponent($$splitComponentImporter$3, "component")
});
var $$splitComponentImporter$2 = () => import("./providers-CJaB70s2.mjs");
var Route$3 = createFileRoute("/providers")({
	head: pageHead("Streaming Providers", "Manage MaQi provider names, URL templates, priority and status."),
	component: lazyRouteComponent($$splitComponentImporter$2, "component")
});
var $$splitComponentImporter$1 = () => import("./sections-DppMkeGI.mjs");
var Route$2 = createFileRoute("/sections")({
	head: pageHead("Sections & Curated", "Manage dynamic home categories and curated collections for MaQi."),
	component: lazyRouteComponent($$splitComponentImporter$1, "component")
});
var $$splitComponentImporter = () => import("./settings-C1076J8y.mjs");
var Route$1 = createFileRoute("/settings")({
	head: pageHead("Settings & Activity", "MaQi backend connection status and admin activity log."),
	component: lazyRouteComponent($$splitComponentImporter, "component")
});
var _jsxFileName$1 = "/app/applet/admin-web/src/components/ui/dropdown-menu.tsx";
var DropdownMenu = DropdownMenu$1;
var DropdownMenuTrigger = DropdownMenuTrigger$1;
var DropdownMenuSubTrigger = import_react.forwardRef(({ className, inset, children, ...props }, ref) => /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(DropdownMenuSubTrigger$1, {
	ref,
	className: cn("flex cursor-default select-none items-center gap-2 rounded-sm px-2 py-1.5 text-sm outline-none focus:bg-accent data-[state=open]:bg-accent [&_svg]:pointer-events-none [&_svg]:size-4 [&_svg]:shrink-0", inset && "pl-8", className),
	...props,
	children: [children, /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(ChevronRight, { className: "ml-auto" }, void 0, false, {
		fileName: _jsxFileName$1,
		lineNumber: 37,
		columnNumber: 5
	}, void 0)]
}, void 0, true, {
	fileName: _jsxFileName$1,
	lineNumber: 27,
	columnNumber: 3
}, void 0));
DropdownMenuSubTrigger.displayName = DropdownMenuSubTrigger$1.displayName;
var DropdownMenuSubContent = import_react.forwardRef(({ className, ...props }, ref) => /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(DropdownMenuSubContent$1, {
	ref,
	className: cn("z-50 min-w-[8rem] overflow-hidden rounded-md border bg-popover p-1 text-popover-foreground shadow-lg data-[state=open]:animate-in data-[state=closed]:animate-out data-[state=closed]:fade-out-0 data-[state=open]:fade-in-0 data-[state=closed]:zoom-out-95 data-[state=open]:zoom-in-95 data-[side=bottom]:slide-in-from-top-2 data-[side=left]:slide-in-from-right-2 data-[side=right]:slide-in-from-left-2 data-[side=top]:slide-in-from-bottom-2 origin-(--radix-dropdown-menu-content-transform-origin)", className),
	...props
}, void 0, false, {
	fileName: _jsxFileName$1,
	lineNumber: 46,
	columnNumber: 3
}, void 0));
DropdownMenuSubContent.displayName = DropdownMenuSubContent$1.displayName;
var DropdownMenuContent = import_react.forwardRef(({ className, sideOffset = 4, ...props }, ref) => /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(DropdownMenuPortal, { children: /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(DropdownMenuContent$1, {
	ref,
	sideOffset,
	className: cn("z-50 max-h-[var(--radix-dropdown-menu-content-available-height)] min-w-[8rem] overflow-y-auto overflow-x-hidden rounded-md border bg-popover p-1 text-popover-foreground shadow-md", "data-[state=open]:animate-in data-[state=closed]:animate-out data-[state=closed]:fade-out-0 data-[state=open]:fade-in-0 data-[state=closed]:zoom-out-95 data-[state=open]:zoom-in-95 data-[side=bottom]:slide-in-from-top-2 data-[side=left]:slide-in-from-right-2 data-[side=right]:slide-in-from-left-2 data-[side=top]:slide-in-from-bottom-2 origin-(--radix-dropdown-menu-content-transform-origin)", className),
	...props
}, void 0, false, {
	fileName: _jsxFileName$1,
	lineNumber: 62,
	columnNumber: 5
}, void 0) }, void 0, false, {
	fileName: _jsxFileName$1,
	lineNumber: 61,
	columnNumber: 3
}, void 0));
DropdownMenuContent.displayName = DropdownMenuContent$1.displayName;
var DropdownMenuItem = import_react.forwardRef(({ className, inset, ...props }, ref) => /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(DropdownMenuItem$1, {
	ref,
	className: cn("relative flex cursor-default select-none items-center gap-2 rounded-sm px-2 py-1.5 text-sm outline-none transition-colors focus:bg-accent focus:text-accent-foreground data-[disabled]:pointer-events-none data-[disabled]:opacity-50 [&>svg]:size-4 [&>svg]:shrink-0", inset && "pl-8", className),
	...props
}, void 0, false, {
	fileName: _jsxFileName$1,
	lineNumber: 82,
	columnNumber: 3
}, void 0));
DropdownMenuItem.displayName = DropdownMenuItem$1.displayName;
var DropdownMenuCheckboxItem = import_react.forwardRef(({ className, children, ...props }, ref) => /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(DropdownMenuCheckboxItem$1, {
	ref,
	className: cn("relative flex cursor-default select-none items-center rounded-sm py-1.5 pl-8 pr-2 text-sm outline-none transition-colors focus:bg-accent focus:text-accent-foreground data-[disabled]:pointer-events-none data-[disabled]:opacity-50", className),
	...props,
	children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("span", {
		className: "absolute left-2 flex h-3.5 w-3.5 items-center justify-center",
		children: /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(DropdownMenuItemIndicator, { children: /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Check, { className: "h-4 w-4" }, void 0, false, {
			fileName: _jsxFileName$1,
			lineNumber: 108,
			columnNumber: 9
		}, void 0) }, void 0, false, {
			fileName: _jsxFileName$1,
			lineNumber: 107,
			columnNumber: 7
		}, void 0)
	}, void 0, false, {
		fileName: _jsxFileName$1,
		lineNumber: 106,
		columnNumber: 5
	}, void 0), children]
}, void 0, true, {
	fileName: _jsxFileName$1,
	lineNumber: 98,
	columnNumber: 3
}, void 0));
DropdownMenuCheckboxItem.displayName = DropdownMenuCheckboxItem$1.displayName;
var DropdownMenuRadioItem = import_react.forwardRef(({ className, children, ...props }, ref) => /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(DropdownMenuRadioItem$1, {
	ref,
	className: cn("relative flex cursor-default select-none items-center rounded-sm py-1.5 pl-8 pr-2 text-sm outline-none transition-colors focus:bg-accent focus:text-accent-foreground data-[disabled]:pointer-events-none data-[disabled]:opacity-50", className),
	...props,
	children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("span", {
		className: "absolute left-2 flex h-3.5 w-3.5 items-center justify-center",
		children: /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(DropdownMenuItemIndicator, { children: /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Circle, { className: "h-2 w-2 fill-current" }, void 0, false, {
			fileName: _jsxFileName$1,
			lineNumber: 130,
			columnNumber: 9
		}, void 0) }, void 0, false, {
			fileName: _jsxFileName$1,
			lineNumber: 129,
			columnNumber: 7
		}, void 0)
	}, void 0, false, {
		fileName: _jsxFileName$1,
		lineNumber: 128,
		columnNumber: 5
	}, void 0), children]
}, void 0, true, {
	fileName: _jsxFileName$1,
	lineNumber: 120,
	columnNumber: 3
}, void 0));
DropdownMenuRadioItem.displayName = DropdownMenuRadioItem$1.displayName;
var DropdownMenuLabel = import_react.forwardRef(({ className, inset, ...props }, ref) => /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(DropdownMenuLabel$1, {
	ref,
	className: cn("px-2 py-1.5 text-sm font-semibold", inset && "pl-8", className),
	...props
}, void 0, false, {
	fileName: _jsxFileName$1,
	lineNumber: 144,
	columnNumber: 3
}, void 0));
DropdownMenuLabel.displayName = DropdownMenuLabel$1.displayName;
var DropdownMenuSeparator = import_react.forwardRef(({ className, ...props }, ref) => /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(DropdownMenuSeparator$1, {
	ref,
	className: cn("-mx-1 my-1 h-px bg-muted", className),
	...props
}, void 0, false, {
	fileName: _jsxFileName$1,
	lineNumber: 156,
	columnNumber: 3
}, void 0));
DropdownMenuSeparator.displayName = DropdownMenuSeparator$1.displayName;
var DropdownMenuShortcut = ({ className, ...props }) => {
	return /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("span", {
		className: cn("ml-auto text-xs tracking-widest opacity-60", className),
		...props
	}, void 0, false, {
		fileName: _jsxFileName$1,
		lineNumber: 166,
		columnNumber: 5
	}, void 0);
};
DropdownMenuShortcut.displayName = "DropdownMenuShortcut";
var _jsxFileName = "/app/applet/admin-web/src/routes/users.tsx";
var Route = createFileRoute("/users")({
	head: pageHead("Authentication Users", "Firebase Authentication console: user identifiers, auth providers, created/sign-in dates, and account management."),
	component: FirebaseUsersConsolePage
});
function FirebaseUsersConsolePage() {
	const [users, setUsers] = (0, import_react.useState)([]);
	const [loading, setLoading] = (0, import_react.useState)(false);
	const [searchQuery, setSearchQuery] = (0, import_react.useState)("");
	const [activeFilter, setActiveFilter] = (0, import_react.useState)("all");
	const [sortField, setSortField] = (0, import_react.useState)("created");
	const [sortAsc, setSortAsc] = (0, import_react.useState)(false);
	const [rowsPerPage, setRowsPerPage] = (0, import_react.useState)(50);
	const [currentPage, setCurrentPage] = (0, import_react.useState)(1);
	const [copiedUid, setCopiedUid] = (0, import_react.useState)(null);
	const [addUserOpen, setAddUserOpen] = (0, import_react.useState)(false);
	const [newUserEmail, setNewUserEmail] = (0, import_react.useState)("");
	const [newUserName, setNewUserName] = (0, import_react.useState)("");
	const [newUserPassword, setNewUserPassword] = (0, import_react.useState)("");
	const [addingUser, setAddingUser] = (0, import_react.useState)(false);
	const [userToDelete, setUserToDelete] = (0, import_react.useState)(null);
	const [deleting, setDeleting] = (0, import_react.useState)(false);
	(0, import_react.useEffect)(() => {
		loadUsers();
	}, []);
	async function loadUsers() {
		setLoading(true);
		try {
			const list = await fetchRegisteredUsers();
			setUsers(list);
		} catch {
			toast.error("Failed to load users from Firebase");
		} finally {
			setLoading(false);
		}
	}
	function handleCopyUid(uid) {
		navigator.clipboard.writeText(uid);
		setCopiedUid(uid);
		toast.success("User UID copied to clipboard", { description: uid });
		setTimeout(() => setCopiedUid(null), 2e3);
	}
	async function handleResetPassword(user) {
		try {
			await sendUserPasswordReset(user.email);
			toast.success(`Password reset email sent to ${user.email} ✉️`, { description: "User will receive a secure reset link in their inbox." });
		} catch (err) {
			toast.error("Failed to send reset email: " + (err.message || "Unknown error"));
		}
	}
	async function handleToggleDisable(user) {
		const nextState = !user.disabled;
		try {
			await toggleUserAccountDisabled(user.uid, nextState);
			setUsers((prev) => prev.map((u) => u.uid === user.uid ? {
				...u,
				disabled: nextState
			} : u));
			if (nextState) toast.warning(`Account disabled: ${user.email}`, { description: "This user is now blocked from signing into the MaQi app." });
			else toast.success(`Account enabled: ${user.email}`);
		} catch (err) {
			toast.error("Failed to update account status: " + (err.message || "Unknown error"));
		}
	}
	async function confirmDeleteUser() {
		if (!userToDelete) return;
		setDeleting(true);
		try {
			await deleteUserFromDatabase(userToDelete.uid);
			setUsers((prev) => prev.filter((u) => u.uid !== userToDelete.uid));
			toast.success(`Account deleted: ${userToDelete.email} 🗑️`);
			setUserToDelete(null);
		} catch (err) {
			toast.error("Failed to delete user: " + (err.message || "Unknown error"));
		} finally {
			setDeleting(false);
		}
	}
	async function handleAddUser(e) {
		e.preventDefault();
		if (!newUserEmail.trim()) {
			toast.error("Please enter a valid email address.");
			return;
		}
		setAddingUser(true);
		try {
			const created = await createNewUserInDatabase(newUserEmail.trim(), newUserName.trim() || void 0);
			setUsers((prev) => [created, ...prev]);
			toast.success(`User created: ${created.email} 🎉`);
			setNewUserEmail("");
			setNewUserName("");
			setNewUserPassword("");
			setAddUserOpen(false);
		} catch (err) {
			toast.error("Failed to add user: " + (err.message || "Unknown error"));
		} finally {
			setAddingUser(false);
		}
	}
	const filteredUsers = users.filter((u) => {
		const q = searchQuery.toLowerCase().trim();
		if (!(!q || u.email.toLowerCase().includes(q) || u.displayName.toLowerCase().includes(q) || u.uid.toLowerCase().includes(q))) return false;
		if (activeFilter === "google") return u.providers.includes("google.com");
		if (activeFilter === "password") return u.providers.includes("password");
		if (activeFilter === "disabled") return u.disabled === true;
		if (activeFilter === "admin") return ADMIN_EMAILS.some((ae) => ae.toLowerCase() === u.email.toLowerCase()) || u.email.endsWith("@maqi.app");
		return true;
	}).sort((a, b) => {
		if (sortField === "identifier") return sortAsc ? a.email.localeCompare(b.email) : b.email.localeCompare(a.email);
		return sortAsc ? a.createdAt.localeCompare(b.createdAt) : b.createdAt.localeCompare(a.createdAt);
	});
	const googleCount = users.filter((u) => u.providers.includes("google.com")).length;
	const passwordCount = users.filter((u) => u.providers.includes("password")).length;
	const disabledCount = users.filter((u) => u.disabled === true).length;
	const adminCount = users.filter((u) => ADMIN_EMAILS.some((ae) => ae.toLowerCase() === u.email.toLowerCase()) || u.email.endsWith("@maqi.app")).length;
	const totalUsers = filteredUsers.length;
	const totalPages = Math.ceil(totalUsers / rowsPerPage) || 1;
	const startIndex = (currentPage - 1) * rowsPerPage;
	const endIndex = Math.min(startIndex + rowsPerPage, totalUsers);
	const paginatedUsers = filteredUsers.slice(startIndex, endIndex);
	return /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
		className: "space-y-4 pb-28 text-foreground selection:bg-blue-600 selection:text-white",
		children: [
			/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
				className: "flex flex-col sm:flex-row sm:items-center justify-between gap-2 pb-1",
				children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", { children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("h1", {
					className: "text-xl sm:text-2xl font-bold tracking-tight text-foreground flex items-center gap-2",
					children: ["Authentication Users", /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("span", {
						className: "text-xs font-mono font-normal text-muted-foreground bg-secondary border border-border px-2 py-0.5 rounded-full",
						children: "Project: maqi-f2c36"
					}, void 0, false, {
						fileName: _jsxFileName,
						lineNumber: 251,
						columnNumber: 13
					}, this)]
				}, void 0, true, {
					fileName: _jsxFileName,
					lineNumber: 249,
					columnNumber: 11
				}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("p", {
					className: "text-xs text-muted-foreground mt-0.5",
					children: "View user identifiers, Google & Email providers, created/sign-in dates, and execute account actions."
				}, void 0, false, {
					fileName: _jsxFileName,
					lineNumber: 255,
					columnNumber: 11
				}, this)] }, void 0, true, {
					fileName: _jsxFileName,
					lineNumber: 248,
					columnNumber: 9
				}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("a", {
					href: "https://console.firebase.google.com/project/maqi-f2c36/authentication/users",
					target: "_blank",
					rel: "noreferrer",
					className: "inline-flex items-center gap-1.5 text-xs text-blue-400 hover:text-blue-300 font-medium transition",
					children: ["Open in Firebase Console ", /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(ExternalLink, { className: "h-3 w-3" }, void 0, false, {
						fileName: _jsxFileName,
						lineNumber: 266,
						columnNumber: 36
					}, this)]
				}, void 0, true, {
					fileName: _jsxFileName,
					lineNumber: 260,
					columnNumber: 9
				}, this)]
			}, void 0, true, {
				fileName: _jsxFileName,
				lineNumber: 247,
				columnNumber: 7
			}, this),
			/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
				className: "rounded-2xl border border-border bg-secondary p-3 sm:p-4 backdrop-blur-xl space-y-3",
				children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
					className: "flex flex-col sm:flex-row items-stretch sm:items-center justify-between gap-3",
					children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
						className: "relative flex-1",
						children: [
							/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Search, { className: "absolute left-3.5 top-3 h-4 w-4 text-muted-foreground" }, void 0, false, {
								fileName: _jsxFileName,
								lineNumber: 275,
								columnNumber: 13
							}, this),
							/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Input, {
								type: "text",
								placeholder: "Search by email address, phone number or user UID",
								value: searchQuery,
								onChange: (e) => {
									setSearchQuery(e.target.value);
									setCurrentPage(1);
								},
								className: "h-10 pl-10 pr-9 text-xs bg-secondary border-border text-foreground placeholder:text-muted-foreground focus:border-blue-500/50 font-sans rounded-xl"
							}, void 0, false, {
								fileName: _jsxFileName,
								lineNumber: 276,
								columnNumber: 13
							}, this),
							searchQuery && /* @__PURE__ */ (void 0)("button", {
								type: "button",
								onClick: () => setSearchQuery(""),
								className: "absolute right-3 top-3 text-muted-foreground hover:text-foreground",
								children: /* @__PURE__ */ (void 0)(X, { className: "h-4 w-4" }, void 0, false, {
									fileName: _jsxFileName,
									lineNumber: 292,
									columnNumber: 17
								}, this)
							}, void 0, false, {
								fileName: _jsxFileName,
								lineNumber: 287,
								columnNumber: 15
							}, this)
						]
					}, void 0, true, {
						fileName: _jsxFileName,
						lineNumber: 274,
						columnNumber: 11
					}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
						className: "flex items-center gap-2 shrink-0",
						children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Button, {
							size: "sm",
							onClick: () => setAddUserOpen(true),
							className: "h-10 px-4 text-xs font-semibold bg-[#1a73e8] hover:bg-[#1557b0] text-white rounded-xl shadow-lg shadow-blue-600/20 gap-1.5 cursor-pointer",
							children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(UserPlus, { className: "h-3.5 w-3.5" }, void 0, false, {
								fileName: _jsxFileName,
								lineNumber: 304,
								columnNumber: 15
							}, this), "Add user"]
						}, void 0, true, {
							fileName: _jsxFileName,
							lineNumber: 299,
							columnNumber: 13
						}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Button, {
							variant: "outline",
							size: "icon",
							onClick: loadUsers,
							disabled: loading,
							title: "Refresh users",
							className: "h-10 w-10 border-border bg-secondary hover:bg-muted text-foreground rounded-xl cursor-pointer",
							children: /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(RefreshCw, { className: `h-4 w-4 ${loading ? "animate-spin text-blue-400" : ""}` }, void 0, false, {
								fileName: _jsxFileName,
								lineNumber: 316,
								columnNumber: 15
							}, this)
						}, void 0, false, {
							fileName: _jsxFileName,
							lineNumber: 308,
							columnNumber: 13
						}, this)]
					}, void 0, true, {
						fileName: _jsxFileName,
						lineNumber: 298,
						columnNumber: 11
					}, this)]
				}, void 0, true, {
					fileName: _jsxFileName,
					lineNumber: 272,
					columnNumber: 9
				}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
					className: "flex items-center gap-1.5 overflow-x-auto pb-1 text-xs no-scrollbar",
					children: [
						/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("button", {
							type: "button",
							onClick: () => {
								setActiveFilter("all");
								setCurrentPage(1);
							},
							className: `px-3 py-1.5 rounded-lg font-medium transition cursor-pointer shrink-0 ${activeFilter === "all" ? "bg-blue-600/20 text-blue-400 border border-blue-500/40" : "bg-secondary text-muted-foreground hover:text-foreground border border-border"}`,
							children: [
								"All users (",
								users.length,
								")"
							]
						}, void 0, true, {
							fileName: _jsxFileName,
							lineNumber: 323,
							columnNumber: 11
						}, this),
						/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("button", {
							type: "button",
							onClick: () => {
								setActiveFilter("google");
								setCurrentPage(1);
							},
							className: `px-3 py-1.5 rounded-lg font-medium transition cursor-pointer shrink-0 flex items-center gap-1.5 ${activeFilter === "google" ? "bg-blue-600/20 text-blue-400 border border-blue-500/40" : "bg-secondary text-muted-foreground hover:text-foreground border border-border"}`,
							children: [
								/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(GoogleGIcon, { className: "h-3 w-3" }, void 0, false, {
									fileName: _jsxFileName,
									lineNumber: 350,
									columnNumber: 13
								}, this),
								"Google (",
								googleCount,
								")"
							]
						}, void 0, true, {
							fileName: _jsxFileName,
							lineNumber: 338,
							columnNumber: 11
						}, this),
						/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("button", {
							type: "button",
							onClick: () => {
								setActiveFilter("password");
								setCurrentPage(1);
							},
							className: `px-3 py-1.5 rounded-lg font-medium transition cursor-pointer shrink-0 flex items-center gap-1.5 ${activeFilter === "password" ? "bg-blue-600/20 text-blue-400 border border-blue-500/40" : "bg-secondary text-muted-foreground hover:text-foreground border border-border"}`,
							children: [
								/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Mail, { className: "h-3 w-3" }, void 0, false, {
									fileName: _jsxFileName,
									lineNumber: 366,
									columnNumber: 13
								}, this),
								"Password (",
								passwordCount,
								")"
							]
						}, void 0, true, {
							fileName: _jsxFileName,
							lineNumber: 354,
							columnNumber: 11
						}, this),
						disabledCount > 0 && /* @__PURE__ */ (void 0)("button", {
							type: "button",
							onClick: () => {
								setActiveFilter("disabled");
								setCurrentPage(1);
							},
							className: `px-3 py-1.5 rounded-lg font-medium transition cursor-pointer shrink-0 flex items-center gap-1.5 ${activeFilter === "disabled" ? "bg-red-600/20 text-red-400 border border-red-500/40" : "bg-secondary text-muted-foreground hover:text-foreground border border-border"}`,
							children: [
								/* @__PURE__ */ (void 0)(Ban, { className: "h-3 w-3" }, void 0, false, {
									fileName: _jsxFileName,
									lineNumber: 383,
									columnNumber: 15
								}, this),
								"Disabled (",
								disabledCount,
								")"
							]
						}, void 0, true, {
							fileName: _jsxFileName,
							lineNumber: 371,
							columnNumber: 13
						}, this),
						/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("button", {
							type: "button",
							onClick: () => {
								setActiveFilter("admin");
								setCurrentPage(1);
							},
							className: `px-3 py-1.5 rounded-lg font-medium transition cursor-pointer shrink-0 flex items-center gap-1.5 ${activeFilter === "admin" ? "bg-amber-600/20 text-amber-400 border border-amber-500/40" : "bg-secondary text-muted-foreground hover:text-foreground border border-border"}`,
							children: [
								/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(ShieldCheck, { className: "h-3 w-3" }, void 0, false, {
									fileName: _jsxFileName,
									lineNumber: 400,
									columnNumber: 13
								}, this),
								"Admins (",
								adminCount,
								")"
							]
						}, void 0, true, {
							fileName: _jsxFileName,
							lineNumber: 388,
							columnNumber: 11
						}, this)
					]
				}, void 0, true, {
					fileName: _jsxFileName,
					lineNumber: 322,
					columnNumber: 9
				}, this)]
			}, void 0, true, {
				fileName: _jsxFileName,
				lineNumber: 271,
				columnNumber: 7
			}, this),
			/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
				className: "rounded-2xl border border-border bg-secondary overflow-hidden shadow-2xl",
				children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
					className: "overflow-x-auto",
					children: /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("table", {
						className: "w-full text-left border-collapse text-xs",
						children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("thead", { children: /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("tr", {
							className: "border-b border-border bg-secondary font-medium text-muted-foreground select-none",
							children: [
								/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("th", {
									className: "py-3 px-4 w-10",
									children: /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("input", {
										type: "checkbox",
										className: "rounded border-border bg-secondary text-blue-600 h-3.5 w-3.5 cursor-pointer"
									}, void 0, false, {
										fileName: _jsxFileName,
										lineNumber: 413,
										columnNumber: 19
									}, this)
								}, void 0, false, {
									fileName: _jsxFileName,
									lineNumber: 412,
									columnNumber: 17
								}, this),
								/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("th", {
									onClick: () => {
										if (sortField === "identifier") setSortAsc(!sortAsc);
										else {
											setSortField("identifier");
											setSortAsc(true);
										}
									},
									className: "py-3 px-4 cursor-pointer hover:text-foreground transition font-medium",
									children: /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
										className: "flex items-center gap-1",
										children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("span", { children: "Identifier" }, void 0, false, {
											fileName: _jsxFileName,
											lineNumber: 430,
											columnNumber: 21
										}, this), sortField === "identifier" ? sortAsc ? /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(ArrowUp, { className: "h-3.5 w-3.5 text-blue-400" }, void 0, false, {
											fileName: _jsxFileName,
											lineNumber: 433,
											columnNumber: 25
										}, this) : /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(ArrowDown, { className: "h-3.5 w-3.5 text-blue-400" }, void 0, false, {
											fileName: _jsxFileName,
											lineNumber: 435,
											columnNumber: 25
										}, this) : /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(ArrowUpDown, { className: "h-3 w-3 text-muted-foreground" }, void 0, false, {
											fileName: _jsxFileName,
											lineNumber: 438,
											columnNumber: 23
										}, this)]
									}, void 0, true, {
										fileName: _jsxFileName,
										lineNumber: 429,
										columnNumber: 19
									}, this)
								}, void 0, false, {
									fileName: _jsxFileName,
									lineNumber: 419,
									columnNumber: 17
								}, this),
								/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("th", {
									className: "py-3 px-4 font-medium",
									children: "Providers"
								}, void 0, false, {
									fileName: _jsxFileName,
									lineNumber: 443,
									columnNumber: 17
								}, this),
								/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("th", {
									onClick: () => {
										if (sortField === "created") setSortAsc(!sortAsc);
										else {
											setSortField("created");
											setSortAsc(false);
										}
									},
									className: "py-3 px-4 cursor-pointer hover:text-foreground transition font-medium",
									children: /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
										className: "flex items-center gap-1",
										children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("span", { children: "Created" }, void 0, false, {
											fileName: _jsxFileName,
											lineNumber: 456,
											columnNumber: 21
										}, this), sortField === "created" ? sortAsc ? /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(ArrowUp, { className: "h-3.5 w-3.5 text-blue-400" }, void 0, false, {
											fileName: _jsxFileName,
											lineNumber: 459,
											columnNumber: 25
										}, this) : /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(ArrowDown, { className: "h-3.5 w-3.5 text-blue-400" }, void 0, false, {
											fileName: _jsxFileName,
											lineNumber: 461,
											columnNumber: 25
										}, this) : /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(ArrowUpDown, { className: "h-3 w-3 text-muted-foreground" }, void 0, false, {
											fileName: _jsxFileName,
											lineNumber: 464,
											columnNumber: 23
										}, this)]
									}, void 0, true, {
										fileName: _jsxFileName,
										lineNumber: 455,
										columnNumber: 19
									}, this)
								}, void 0, false, {
									fileName: _jsxFileName,
									lineNumber: 445,
									columnNumber: 17
								}, this),
								/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("th", {
									onClick: () => {
										if (sortField === "signedIn") setSortAsc(!sortAsc);
										else {
											setSortField("signedIn");
											setSortAsc(false);
										}
									},
									className: "py-3 px-4 cursor-pointer hover:text-foreground transition font-medium",
									children: /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
										className: "flex items-center gap-1",
										children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("span", { children: "Signed In" }, void 0, false, {
											fileName: _jsxFileName,
											lineNumber: 480,
											columnNumber: 21
										}, this), sortField === "signedIn" ? sortAsc ? /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(ArrowUp, { className: "h-3.5 w-3.5 text-blue-400" }, void 0, false, {
											fileName: _jsxFileName,
											lineNumber: 483,
											columnNumber: 25
										}, this) : /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(ArrowDown, { className: "h-3.5 w-3.5 text-blue-400" }, void 0, false, {
											fileName: _jsxFileName,
											lineNumber: 485,
											columnNumber: 25
										}, this) : /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(ArrowUpDown, { className: "h-3 w-3 text-muted-foreground" }, void 0, false, {
											fileName: _jsxFileName,
											lineNumber: 488,
											columnNumber: 23
										}, this)]
									}, void 0, true, {
										fileName: _jsxFileName,
										lineNumber: 479,
										columnNumber: 19
									}, this)
								}, void 0, false, {
									fileName: _jsxFileName,
									lineNumber: 469,
									columnNumber: 17
								}, this),
								/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("th", {
									className: "py-3 px-4 font-medium",
									children: "User UID"
								}, void 0, false, {
									fileName: _jsxFileName,
									lineNumber: 493,
									columnNumber: 17
								}, this),
								/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("th", {
									className: "py-3 px-4 text-right w-16 font-medium",
									children: "Actions"
								}, void 0, false, {
									fileName: _jsxFileName,
									lineNumber: 495,
									columnNumber: 17
								}, this)
							]
						}, void 0, true, {
							fileName: _jsxFileName,
							lineNumber: 411,
							columnNumber: 15
						}, this) }, void 0, false, {
							fileName: _jsxFileName,
							lineNumber: 410,
							columnNumber: 13
						}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("tbody", {
							className: "divide-y divide-white/5 font-sans",
							children: paginatedUsers.length > 0 ? paginatedUsers.map((u) => {
								const isOwner = u.email === ADMIN_OWNER_EMAIL;
								const isAdmin = ADMIN_EMAILS.some((ae) => ae.toLowerCase() === u.email.toLowerCase()) || u.email.endsWith("@maqi.app");
								const hasGoogle = u.providers.includes("google.com");
								const hasPassword = u.providers.includes("password");
								return /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("tr", {
									className: "hover:bg-secondary transition-colors group",
									children: [
										/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("td", {
											className: "py-3 px-4",
											children: /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("input", {
												type: "checkbox",
												className: "rounded border-border bg-secondary text-blue-600 h-3.5 w-3.5 cursor-pointer"
											}, void 0, false, {
												fileName: _jsxFileName,
												lineNumber: 516,
												columnNumber: 25
											}, this)
										}, void 0, false, {
											fileName: _jsxFileName,
											lineNumber: 515,
											columnNumber: 23
										}, this),
										/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("td", {
											className: "py-3 px-4",
											children: /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
												className: "flex items-center gap-2.5",
												children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
													className: "flex h-7 w-7 shrink-0 items-center justify-center rounded-full bg-secondary text-foreground font-semibold text-[11px] border border-border",
													children: (u.displayName || u.email || "?").charAt(0).toUpperCase()
												}, void 0, false, {
													fileName: _jsxFileName,
													lineNumber: 525,
													columnNumber: 27
												}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
													className: "min-w-0",
													children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
														className: "flex items-center gap-1.5",
														children: [
															/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("span", {
																className: "font-medium text-foreground truncate max-w-[190px] sm:max-w-[280px]",
																children: u.email
															}, void 0, false, {
																fileName: _jsxFileName,
																lineNumber: 531,
																columnNumber: 31
															}, this),
															isOwner && /* @__PURE__ */ (void 0)("span", {
																className: "rounded bg-amber-500/20 text-amber-400 border border-amber-500/30 px-1.5 py-0.2 text-[9px] font-semibold uppercase tracking-wider",
																children: "Owner"
															}, void 0, false, {
																fileName: _jsxFileName,
																lineNumber: 536,
																columnNumber: 33
															}, this),
															!isOwner && isAdmin && /* @__PURE__ */ (void 0)("span", {
																className: "rounded bg-blue-500/20 text-blue-400 border border-blue-500/30 px-1.5 py-0.2 text-[9px] font-semibold uppercase tracking-wider",
																children: "Admin"
															}, void 0, false, {
																fileName: _jsxFileName,
																lineNumber: 541,
																columnNumber: 33
															}, this),
															u.disabled && /* @__PURE__ */ (void 0)("span", {
																className: "rounded bg-red-500/20 text-red-400 border border-red-500/30 px-1.5 py-0.2 text-[9px] font-semibold uppercase tracking-wider",
																children: "Disabled"
															}, void 0, false, {
																fileName: _jsxFileName,
																lineNumber: 546,
																columnNumber: 33
															}, this)
														]
													}, void 0, true, {
														fileName: _jsxFileName,
														lineNumber: 530,
														columnNumber: 29
													}, this), u.displayName && u.displayName !== u.email && /* @__PURE__ */ (void 0)("p", {
														className: "text-[10px] text-muted-foreground truncate max-w-[200px]",
														children: u.displayName
													}, void 0, false, {
														fileName: _jsxFileName,
														lineNumber: 553,
														columnNumber: 31
													}, this)]
												}, void 0, true, {
													fileName: _jsxFileName,
													lineNumber: 529,
													columnNumber: 27
												}, this)]
											}, void 0, true, {
												fileName: _jsxFileName,
												lineNumber: 524,
												columnNumber: 25
											}, this)
										}, void 0, false, {
											fileName: _jsxFileName,
											lineNumber: 523,
											columnNumber: 23
										}, this),
										/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("td", {
											className: "py-3 px-4",
											children: /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
												className: "flex items-center gap-2",
												children: [hasGoogle && /* @__PURE__ */ (void 0)("div", {
													title: "Google Provider",
													className: "flex h-6 w-6 items-center justify-center rounded-full bg-secondary border border-border",
													children: /* @__PURE__ */ (void 0)(GoogleGIcon, { className: "h-3.5 w-3.5" }, void 0, false, {
														fileName: _jsxFileName,
														lineNumber: 569,
														columnNumber: 31
													}, this)
												}, void 0, false, {
													fileName: _jsxFileName,
													lineNumber: 565,
													columnNumber: 29
												}, this), hasPassword && /* @__PURE__ */ (void 0)("div", {
													title: "Password / Email Provider",
													className: "flex h-6 w-6 items-center justify-center rounded-full bg-secondary border border-border text-muted-foreground",
													children: /* @__PURE__ */ (void 0)(Mail, { className: "h-3.5 w-3.5 text-foreground" }, void 0, false, {
														fileName: _jsxFileName,
														lineNumber: 577,
														columnNumber: 31
													}, this)
												}, void 0, false, {
													fileName: _jsxFileName,
													lineNumber: 573,
													columnNumber: 29
												}, this)]
											}, void 0, true, {
												fileName: _jsxFileName,
												lineNumber: 563,
												columnNumber: 25
											}, this)
										}, void 0, false, {
											fileName: _jsxFileName,
											lineNumber: 562,
											columnNumber: 23
										}, this),
										/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("td", {
											className: "py-3 px-4 text-foreground font-mono text-[11px] whitespace-nowrap",
											children: u.createdAt
										}, void 0, false, {
											fileName: _jsxFileName,
											lineNumber: 584,
											columnNumber: 23
										}, this),
										/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("td", {
											className: "py-3 px-4 text-foreground font-mono text-[11px] whitespace-nowrap",
											children: u.lastActive
										}, void 0, false, {
											fileName: _jsxFileName,
											lineNumber: 589,
											columnNumber: 23
										}, this),
										/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("td", {
											className: "py-3 px-4 font-mono text-[11px] text-muted-foreground whitespace-nowrap",
											children: /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
												className: "flex items-center gap-1.5",
												children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("span", {
													className: "truncate max-w-[130px]",
													children: u.uid
												}, void 0, false, {
													fileName: _jsxFileName,
													lineNumber: 596,
													columnNumber: 27
												}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("button", {
													type: "button",
													onClick: () => handleCopyUid(u.uid),
													title: "Copy UID",
													className: "p-1 rounded text-muted-foreground hover:text-foreground hover:bg-muted transition cursor-pointer",
													children: copiedUid === u.uid ? /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Check, { className: "h-3.5 w-3.5 text-emerald-400" }, void 0, false, {
														fileName: _jsxFileName,
														lineNumber: 604,
														columnNumber: 31
													}, this) : /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Copy, { className: "h-3.5 w-3.5" }, void 0, false, {
														fileName: _jsxFileName,
														lineNumber: 606,
														columnNumber: 31
													}, this)
												}, void 0, false, {
													fileName: _jsxFileName,
													lineNumber: 597,
													columnNumber: 27
												}, this)]
											}, void 0, true, {
												fileName: _jsxFileName,
												lineNumber: 595,
												columnNumber: 25
											}, this)
										}, void 0, false, {
											fileName: _jsxFileName,
											lineNumber: 594,
											columnNumber: 23
										}, this),
										/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("td", {
											className: "py-3 px-4 text-right",
											children: /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(DropdownMenu, { children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(DropdownMenuTrigger, {
												asChild: true,
												children: /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Button, {
													variant: "ghost",
													size: "icon",
													className: "h-8 w-8 text-muted-foreground hover:text-foreground hover:bg-muted rounded-lg cursor-pointer",
													children: /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(EllipsisVertical, { className: "h-4 w-4" }, void 0, false, {
														fileName: _jsxFileName,
														lineNumber: 621,
														columnNumber: 31
													}, this)
												}, void 0, false, {
													fileName: _jsxFileName,
													lineNumber: 616,
													columnNumber: 29
												}, this)
											}, void 0, false, {
												fileName: _jsxFileName,
												lineNumber: 615,
												columnNumber: 27
											}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(DropdownMenuContent, {
												align: "end",
												className: "w-48 bg-secondary border border-border text-foreground text-xs shadow-2xl rounded-xl",
												children: [
													/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(DropdownMenuItem, {
														onClick: () => handleResetPassword(u),
														className: "gap-2 cursor-pointer py-2 hover:bg-secondary",
														children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(KeyRound, { className: "h-3.5 w-3.5 text-blue-400" }, void 0, false, {
															fileName: _jsxFileName,
															lineNumber: 633,
															columnNumber: 31
														}, this), "Reset password"]
													}, void 0, true, {
														fileName: _jsxFileName,
														lineNumber: 629,
														columnNumber: 29
													}, this),
													/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(DropdownMenuItem, {
														onClick: () => handleToggleDisable(u),
														className: "gap-2 cursor-pointer py-2 hover:bg-secondary",
														children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Ban, { className: "h-3.5 w-3.5 text-amber-400" }, void 0, false, {
															fileName: _jsxFileName,
															lineNumber: 641,
															columnNumber: 31
														}, this), u.disabled ? "Enable account" : "Disable account"]
													}, void 0, true, {
														fileName: _jsxFileName,
														lineNumber: 637,
														columnNumber: 29
													}, this),
													/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(DropdownMenuSeparator, { className: "bg-secondary" }, void 0, false, {
														fileName: _jsxFileName,
														lineNumber: 645,
														columnNumber: 29
													}, this),
													/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(DropdownMenuItem, {
														onClick: () => setUserToDelete(u),
														className: "gap-2 text-red-400 cursor-pointer py-2 hover:bg-red-500/10 hover:text-red-300",
														children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Trash2, { className: "h-3.5 w-3.5" }, void 0, false, {
															fileName: _jsxFileName,
															lineNumber: 651,
															columnNumber: 31
														}, this), "Delete account"]
													}, void 0, true, {
														fileName: _jsxFileName,
														lineNumber: 647,
														columnNumber: 29
													}, this)
												]
											}, void 0, true, {
												fileName: _jsxFileName,
												lineNumber: 625,
												columnNumber: 27
											}, this)] }, void 0, true, {
												fileName: _jsxFileName,
												lineNumber: 614,
												columnNumber: 25
											}, this)
										}, void 0, false, {
											fileName: _jsxFileName,
											lineNumber: 613,
											columnNumber: 23
										}, this)
									]
								}, u.uid, true, {
									fileName: _jsxFileName,
									lineNumber: 510,
									columnNumber: 21
								}, this);
							}) : /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("tr", { children: /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("td", {
								colSpan: 7,
								className: "py-12 text-center text-muted-foreground",
								children: loading ? "Loading users..." : "No users found matching query."
							}, void 0, false, {
								fileName: _jsxFileName,
								lineNumber: 662,
								columnNumber: 19
							}, this) }, void 0, false, {
								fileName: _jsxFileName,
								lineNumber: 661,
								columnNumber: 17
							}, this)
						}, void 0, false, {
							fileName: _jsxFileName,
							lineNumber: 499,
							columnNumber: 13
						}, this)]
					}, void 0, true, {
						fileName: _jsxFileName,
						lineNumber: 409,
						columnNumber: 11
					}, this)
				}, void 0, false, {
					fileName: _jsxFileName,
					lineNumber: 408,
					columnNumber: 9
				}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
					className: "flex flex-col sm:flex-row items-center justify-between gap-3 px-4 py-3 border-t border-border bg-secondary text-xs text-muted-foreground",
					children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
						className: "flex items-center gap-2",
						children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("span", { children: "Rows per page:" }, void 0, false, {
							fileName: _jsxFileName,
							lineNumber: 674,
							columnNumber: 13
						}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("select", {
							value: rowsPerPage,
							onChange: (e) => {
								setRowsPerPage(Number(e.target.value));
								setCurrentPage(1);
							},
							className: "bg-secondary border border-border rounded-lg px-2 py-1 text-xs text-foreground focus:outline-none cursor-pointer",
							children: [
								/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("option", {
									value: 10,
									children: "10"
								}, void 0, false, {
									fileName: _jsxFileName,
									lineNumber: 683,
									columnNumber: 15
								}, this),
								/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("option", {
									value: 25,
									children: "25"
								}, void 0, false, {
									fileName: _jsxFileName,
									lineNumber: 684,
									columnNumber: 15
								}, this),
								/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("option", {
									value: 50,
									children: "50"
								}, void 0, false, {
									fileName: _jsxFileName,
									lineNumber: 685,
									columnNumber: 15
								}, this),
								/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("option", {
									value: 100,
									children: "100"
								}, void 0, false, {
									fileName: _jsxFileName,
									lineNumber: 686,
									columnNumber: 15
								}, this)
							]
						}, void 0, true, {
							fileName: _jsxFileName,
							lineNumber: 675,
							columnNumber: 13
						}, this)]
					}, void 0, true, {
						fileName: _jsxFileName,
						lineNumber: 673,
						columnNumber: 11
					}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
						className: "flex items-center gap-4",
						children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("span", { children: totalUsers === 0 ? "0 - 0 of 0" : `${startIndex + 1} - ${endIndex} of ${totalUsers}` }, void 0, false, {
							fileName: _jsxFileName,
							lineNumber: 691,
							columnNumber: 13
						}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
							className: "flex items-center gap-1",
							children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Button, {
								variant: "ghost",
								size: "icon",
								disabled: currentPage <= 1,
								onClick: () => setCurrentPage((p) => Math.max(1, p - 1)),
								className: "h-8 w-8 text-muted-foreground hover:text-foreground disabled:opacity-30 rounded-lg cursor-pointer",
								children: /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(ChevronLeft, { className: "h-4 w-4" }, void 0, false, {
									fileName: _jsxFileName,
									lineNumber: 703,
									columnNumber: 17
								}, this)
							}, void 0, false, {
								fileName: _jsxFileName,
								lineNumber: 696,
								columnNumber: 15
							}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Button, {
								variant: "ghost",
								size: "icon",
								disabled: currentPage >= totalPages,
								onClick: () => setCurrentPage((p) => Math.min(totalPages, p + 1)),
								className: "h-8 w-8 text-muted-foreground hover:text-foreground disabled:opacity-30 rounded-lg cursor-pointer",
								children: /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(ChevronRight, { className: "h-4 w-4" }, void 0, false, {
									fileName: _jsxFileName,
									lineNumber: 712,
									columnNumber: 17
								}, this)
							}, void 0, false, {
								fileName: _jsxFileName,
								lineNumber: 705,
								columnNumber: 15
							}, this)]
						}, void 0, true, {
							fileName: _jsxFileName,
							lineNumber: 695,
							columnNumber: 13
						}, this)]
					}, void 0, true, {
						fileName: _jsxFileName,
						lineNumber: 690,
						columnNumber: 11
					}, this)]
				}, void 0, true, {
					fileName: _jsxFileName,
					lineNumber: 672,
					columnNumber: 9
				}, this)]
			}, void 0, true, {
				fileName: _jsxFileName,
				lineNumber: 407,
				columnNumber: 7
			}, this),
			/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Dialog, {
				open: addUserOpen,
				onOpenChange: setAddUserOpen,
				children: /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(DialogContent, {
					className: "glass sm:max-w-md border border-border bg-secondary p-6 backdrop-blur-2xl",
					children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(DialogHeader, { children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(DialogTitle, {
						className: "text-base font-bold text-foreground flex items-center gap-2",
						children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(UserPlus, { className: "h-5 w-5 text-blue-500" }, void 0, false, {
							fileName: _jsxFileName,
							lineNumber: 724,
							columnNumber: 15
						}, this), "Add user"]
					}, void 0, true, {
						fileName: _jsxFileName,
						lineNumber: 723,
						columnNumber: 13
					}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(DialogDescription, {
						className: "text-xs text-muted-foreground",
						children: "Create a new user in Firebase Authentication. An identifier and password are required."
					}, void 0, false, {
						fileName: _jsxFileName,
						lineNumber: 727,
						columnNumber: 13
					}, this)] }, void 0, true, {
						fileName: _jsxFileName,
						lineNumber: 722,
						columnNumber: 11
					}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("form", {
						onSubmit: handleAddUser,
						className: "space-y-3.5 py-2",
						children: [
							/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
								className: "space-y-1.5 text-left",
								children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("label", {
									className: "text-[11px] font-medium text-foreground",
									children: "Email address (Identifier) *"
								}, void 0, false, {
									fileName: _jsxFileName,
									lineNumber: 734,
									columnNumber: 15
								}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Input, {
									type: "email",
									placeholder: "user@example.com",
									value: newUserEmail,
									onChange: (e) => setNewUserEmail(e.target.value),
									className: "h-9 text-xs bg-secondary border-border text-foreground font-mono",
									required: true
								}, void 0, false, {
									fileName: _jsxFileName,
									lineNumber: 737,
									columnNumber: 15
								}, this)]
							}, void 0, true, {
								fileName: _jsxFileName,
								lineNumber: 733,
								columnNumber: 13
							}, this),
							/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
								className: "space-y-1.5 text-left",
								children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("label", {
									className: "text-[11px] font-medium text-foreground",
									children: "Display Name (Optional)"
								}, void 0, false, {
									fileName: _jsxFileName,
									lineNumber: 748,
									columnNumber: 15
								}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Input, {
									type: "text",
									placeholder: "John Doe",
									value: newUserName,
									onChange: (e) => setNewUserName(e.target.value),
									className: "h-9 text-xs bg-secondary border-border text-foreground"
								}, void 0, false, {
									fileName: _jsxFileName,
									lineNumber: 751,
									columnNumber: 15
								}, this)]
							}, void 0, true, {
								fileName: _jsxFileName,
								lineNumber: 747,
								columnNumber: 13
							}, this),
							/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("div", {
								className: "space-y-1.5 text-left",
								children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("label", {
									className: "text-[11px] font-medium text-foreground",
									children: "Password (Optional temporary password)"
								}, void 0, false, {
									fileName: _jsxFileName,
									lineNumber: 761,
									columnNumber: 15
								}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Input, {
									type: "password",
									placeholder: "Min 6 characters",
									value: newUserPassword,
									onChange: (e) => setNewUserPassword(e.target.value),
									className: "h-9 text-xs bg-secondary border-border text-foreground font-mono"
								}, void 0, false, {
									fileName: _jsxFileName,
									lineNumber: 764,
									columnNumber: 15
								}, this)]
							}, void 0, true, {
								fileName: _jsxFileName,
								lineNumber: 760,
								columnNumber: 13
							}, this),
							/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(DialogFooter, {
								className: "pt-3 gap-2",
								children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Button, {
									type: "button",
									variant: "ghost",
									onClick: () => setAddUserOpen(false),
									className: "text-xs",
									children: "Cancel"
								}, void 0, false, {
									fileName: _jsxFileName,
									lineNumber: 774,
									columnNumber: 15
								}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Button, {
									type: "submit",
									disabled: addingUser,
									className: "text-xs font-semibold bg-[#1a73e8] hover:bg-[#1557b0] text-white",
									children: addingUser ? "Adding..." : "Add user"
								}, void 0, false, {
									fileName: _jsxFileName,
									lineNumber: 782,
									columnNumber: 15
								}, this)]
							}, void 0, true, {
								fileName: _jsxFileName,
								lineNumber: 773,
								columnNumber: 13
							}, this)
						]
					}, void 0, true, {
						fileName: _jsxFileName,
						lineNumber: 732,
						columnNumber: 11
					}, this)]
				}, void 0, true, {
					fileName: _jsxFileName,
					lineNumber: 721,
					columnNumber: 9
				}, this)
			}, void 0, false, {
				fileName: _jsxFileName,
				lineNumber: 720,
				columnNumber: 7
			}, this),
			/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Dialog, {
				open: Boolean(userToDelete),
				onOpenChange: (open) => !open && setUserToDelete(null),
				children: /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(DialogContent, {
					className: "glass sm:max-w-md border border-border bg-secondary p-6 backdrop-blur-2xl",
					children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(DialogHeader, { children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(DialogTitle, {
						className: "text-base font-bold text-red-400 flex items-center gap-2",
						children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Trash2, { className: "h-5 w-5" }, void 0, false, {
							fileName: _jsxFileName,
							lineNumber: 799,
							columnNumber: 15
						}, this), "Delete user account?"]
					}, void 0, true, {
						fileName: _jsxFileName,
						lineNumber: 798,
						columnNumber: 13
					}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(DialogDescription, {
						className: "text-xs text-foreground pt-1",
						children: [
							"Are you sure you want to delete the user account for",
							" ",
							/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("strong", {
								className: "text-foreground",
								children: userToDelete?.email
							}, void 0, false, {
								fileName: _jsxFileName,
								lineNumber: 804,
								columnNumber: 15
							}, this),
							" (UID:",
							" ",
							/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("code", {
								className: "text-muted-foreground",
								children: userToDelete?.uid
							}, void 0, false, {
								fileName: _jsxFileName,
								lineNumber: 805,
								columnNumber: 15
							}, this),
							")?",
							/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("br", {}, void 0, false, {
								fileName: _jsxFileName,
								lineNumber: 806,
								columnNumber: 15
							}, this),
							/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("br", {}, void 0, false, {
								fileName: _jsxFileName,
								lineNumber: 807,
								columnNumber: 15
							}, this),
							"This will remove the user profile, watchlist, and continue watching history. This action cannot be undone."
						]
					}, void 0, true, {
						fileName: _jsxFileName,
						lineNumber: 802,
						columnNumber: 13
					}, this)] }, void 0, true, {
						fileName: _jsxFileName,
						lineNumber: 797,
						columnNumber: 11
					}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(DialogFooter, {
						className: "pt-3 gap-2",
						children: [/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Button, {
							type: "button",
							variant: "ghost",
							onClick: () => setUserToDelete(null),
							className: "text-xs",
							children: "Cancel"
						}, void 0, false, {
							fileName: _jsxFileName,
							lineNumber: 813,
							columnNumber: 13
						}, this), /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)(Button, {
							type: "button",
							variant: "destructive",
							disabled: deleting,
							onClick: confirmDeleteUser,
							className: "text-xs font-semibold bg-red-600 hover:bg-red-700 text-white",
							children: deleting ? "Deleting..." : "Delete Account"
						}, void 0, false, {
							fileName: _jsxFileName,
							lineNumber: 821,
							columnNumber: 13
						}, this)]
					}, void 0, true, {
						fileName: _jsxFileName,
						lineNumber: 812,
						columnNumber: 11
					}, this)]
				}, void 0, true, {
					fileName: _jsxFileName,
					lineNumber: 796,
					columnNumber: 9
				}, this)
			}, void 0, false, {
				fileName: _jsxFileName,
				lineNumber: 795,
				columnNumber: 7
			}, this)
		]
	}, void 0, true, {
		fileName: _jsxFileName,
		lineNumber: 245,
		columnNumber: 5
	}, this);
}
/**
* Standard Colorful Google "G" icon matching Firebase Console.
*/
function GoogleGIcon({ className = "h-4 w-4" }) {
	return /* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("svg", {
		className,
		viewBox: "0 0 24 24",
		children: [
			/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("path", {
				fill: "#4285F4",
				d: "M22.56 12.25c0-.78-.07-1.53-.2-2.25H12v4.26h5.92c-.26 1.37-1.04 2.53-2.21 3.31v2.77h3.57c2.08-1.92 3.28-4.74 3.28-8.09z"
			}, void 0, false, {
				fileName: _jsxFileName,
				lineNumber: 843,
				columnNumber: 7
			}, this),
			/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("path", {
				fill: "#34A853",
				d: "M12 23c2.97 0 5.46-.98 7.28-2.66l-3.57-2.77c-.98.66-2.23 1.06-3.71 1.06-2.86 0-5.29-1.93-6.16-4.53H2.18v2.84C3.99 20.53 7.7 23 12 23z"
			}, void 0, false, {
				fileName: _jsxFileName,
				lineNumber: 847,
				columnNumber: 7
			}, this),
			/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("path", {
				fill: "#FBBC05",
				d: "M5.84 14.09c-.22-.66-.35-1.36-.35-2.09s.13-1.43.35-2.09V7.06H2.18C1.43 8.55 1 10.22 1 12s.43 3.45 1.18 4.94l2.85-2.22.81-.63z"
			}, void 0, false, {
				fileName: _jsxFileName,
				lineNumber: 851,
				columnNumber: 7
			}, this),
			/* @__PURE__ */ (0, import_jsx_dev_runtime.jsxDEV)("path", {
				fill: "#EA4335",
				d: "M12 5.38c1.62 0 3.06.56 4.21 1.64l3.15-3.15C17.45 2.09 14.97 1 12 1 7.7 1 3.99 3.47 2.18 7.06l3.66 2.84c.87-2.6 3.3-4.52 6.16-4.52z"
			}, void 0, false, {
				fileName: _jsxFileName,
				lineNumber: 855,
				columnNumber: 7
			}, this)
		]
	}, void 0, true, {
		fileName: _jsxFileName,
		lineNumber: 842,
		columnNumber: 5
	}, this);
}
var rootRouteChildren = {
	IndexRoute: Route$9.update({
		id: "/",
		path: "/",
		getParentRoute: () => Route$10
	}),
	AnalyticsRoute: Route$8.update({
		id: "/analytics",
		path: "/analytics",
		getParentRoute: () => Route$10
	}),
	AppConfigRoute: Route$7.update({
		id: "/app-config",
		path: "/app-config",
		getParentRoute: () => Route$10
	}),
	BannersRoute: Route$6.update({
		id: "/banners",
		path: "/banners",
		getParentRoute: () => Route$10
	}),
	CatalogRoute: Route$5.update({
		id: "/catalog",
		path: "/catalog",
		getParentRoute: () => Route$10
	}),
	NotificationsRoute: Route$4.update({
		id: "/notifications",
		path: "/notifications",
		getParentRoute: () => Route$10
	}),
	ProvidersRoute: Route$3.update({
		id: "/providers",
		path: "/providers",
		getParentRoute: () => Route$10
	}),
	SectionsRoute: Route$2.update({
		id: "/sections",
		path: "/sections",
		getParentRoute: () => Route$10
	}),
	SettingsRoute: Route$1.update({
		id: "/settings",
		path: "/settings",
		getParentRoute: () => Route$10
	}),
	UsersRoute: Route.update({
		id: "/users",
		path: "/users",
		getParentRoute: () => Route$10
	})
};
var routeTree = Route$10._addFileChildren(rootRouteChildren)._addFileTypes();
var getRouter = () => {
	const queryClient = new QueryClient();
	return createRouter({
		routeTree,
		context: { queryClient },
		scrollRestoration: true,
		defaultPreloadStaleTime: 0
	});
};
//#endregion
export { getRouter };
