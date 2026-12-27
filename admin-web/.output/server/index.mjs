globalThis.__nitro_main__ = import.meta.url;
import { i as HTTPError, n as defineLazyEventHandler, t as H3Core } from "./_libs/h3+rou3+srvx.mjs";
import { t as HookableCore } from "./_libs/hookable.mjs";
import { r as FastResponse } from "./_libs/h3-v2+rou3+srvx.mjs";
//#region #nitro-vite-setup
function lazyService(loader) {
	let promise, mod;
	return { fetch(req) {
		if (mod) return mod.fetch(req);
		if (!promise) promise = loader().then((_mod) => mod = _mod.default || _mod);
		return promise.then((mod) => mod.fetch(req));
	} };
}
var services = { ["ssr"]: lazyService(() => import("./_ssr/ssr.mjs")) };
globalThis.__nitro_vite_envs__ = services;
//#endregion
//#region #nitro/virtual/public-assets-data
var public_assets_data_default = {
	"/favicon.ico": {
		"type": "image/vnd.microsoft.icon",
		"etag": "\"4f95-3RXc3p2mhEAs1WBwaIvE0Y0uu0Y\"",
		"mtime": "2026-10-24T12:27:53.831Z",
		"size": 20373,
		"path": "../public/favicon.ico"
	},
	"/assets/app-config-x5eh8AAj.js": {
		"type": "text/javascript; charset=utf-8",
		"etag": "\"3bf1-w7EwX+1HffBTNZtcrC5pO/J8Fbo\"",
		"mtime": "2026-10-24T12:27:52.231Z",
		"size": 15345,
		"path": "../public/assets/app-config-x5eh8AAj.js"
	},
	"/assets/banners-dYlZm_Hu.js": {
		"type": "text/javascript; charset=utf-8",
		"etag": "\"252e-hrqNvAg3RUfphQaaagzcW1e58Hs\"",
		"mtime": "2026-10-24T12:27:52.231Z",
		"size": 9518,
		"path": "../public/assets/banners-dYlZm_Hu.js"
	},
	"/assets/catalog-D4nlV5El.js": {
		"type": "text/javascript; charset=utf-8",
		"etag": "\"12e-DZTHbyFVQ+QClHIhtQr39LHwonc\"",
		"mtime": "2026-10-24T12:27:52.232Z",
		"size": 302,
		"path": "../public/assets/catalog-D4nlV5El.js"
	},
	"/assets/circle-check-xRPEd4Hw.js": {
		"type": "text/javascript; charset=utf-8",
		"etag": "\"a7-vaoH7Kreqhy6MBcVTZF9jhaI+E8\"",
		"mtime": "2026-10-24T12:27:52.232Z",
		"size": 167,
		"path": "../public/assets/circle-check-xRPEd4Hw.js"
	},
	"/assets/clock-Dr2N9ynG.js": {
		"type": "text/javascript; charset=utf-8",
		"etag": "\"9e-nTSEtFxAdl1XGyEB5Oaa4heF71g\"",
		"mtime": "2026-10-24T12:27:52.232Z",
		"size": 158,
		"path": "../public/assets/clock-Dr2N9ynG.js"
	},
	"/assets/jsx-dev-runtime-DWQnfwjN.js": {
		"type": "text/javascript; charset=utf-8",
		"etag": "\"68f9-a8srcan9kSmrgQ8Eqd/b92uwqeo\"",
		"mtime": "2026-10-24T12:27:52.232Z",
		"size": 26873,
		"path": "../public/assets/jsx-dev-runtime-DWQnfwjN.js"
	},
	"/assets/kit-ClZREQMK.js": {
		"type": "text/javascript; charset=utf-8",
		"etag": "\"2990-x4VWmB84w6jUFbZmJje177xBJlc\"",
		"mtime": "2026-10-24T12:27:52.232Z",
		"size": 10640,
		"path": "../public/assets/kit-ClZREQMK.js"
	},
	"/assets/notifications-DOIe5Pqw.js": {
		"type": "text/javascript; charset=utf-8",
		"etag": "\"79a3-Awet+pXQVNnHKmF5Ms/HQuHD7Os\"",
		"mtime": "2026-10-24T12:27:52.232Z",
		"size": 31139,
		"path": "../public/assets/notifications-DOIe5Pqw.js"
	},
	"/assets/poster-1-BCon5O1o.jpg": {
		"type": "image/jpeg",
		"etag": "\"167ce-z3RhCpAx1aYKRmzEJp20T1jMD9E\"",
		"mtime": "2026-10-24T12:27:52.233Z",
		"size": 92110,
		"path": "../public/assets/poster-1-BCon5O1o.jpg"
	},
	"/assets/plus-CP34u_Z2.js": {
		"type": "text/javascript; charset=utf-8",
		"etag": "\"16d-W6gVvBq4S3ZY8POhZUDFSbZ4cQA\"",
		"mtime": "2026-10-24T12:27:52.232Z",
		"size": 365,
		"path": "../public/assets/plus-CP34u_Z2.js"
	},
	"/assets/poster-2-TP6OBHDN.jpg": {
		"type": "image/jpeg",
		"etag": "\"1ac20-bBuNPjVMrECqhcAG3S4vps8cXxo\"",
		"mtime": "2026-10-24T12:27:52.233Z",
		"size": 109600,
		"path": "../public/assets/poster-2-TP6OBHDN.jpg"
	},
	"/assets/providers-DVK8o6Gd.js": {
		"type": "text/javascript; charset=utf-8",
		"etag": "\"21e6-fhtOwYXbWIxPH/wcVO9CMIaWVd0\"",
		"mtime": "2026-10-24T12:27:52.232Z",
		"size": 8678,
		"path": "../public/assets/providers-DVK8o6Gd.js"
	},
	"/assets/poster-3-Bgr4QRsq.jpg": {
		"type": "image/jpeg",
		"etag": "\"17ed6-5xtiKOR0bCFZix8qbWv7ESi+XGc\"",
		"mtime": "2026-10-24T12:27:52.233Z",
		"size": 98006,
		"path": "../public/assets/poster-3-Bgr4QRsq.jpg"
	},
	"/assets/sections-gwTcigXr.js": {
		"type": "text/javascript; charset=utf-8",
		"etag": "\"5abd-zaxtDsf/T+8Gg7ozXJYHpeuxcHY\"",
		"mtime": "2026-10-24T12:27:52.232Z",
		"size": 23229,
		"path": "../public/assets/sections-gwTcigXr.js"
	},
	"/assets/routes-DmexsxpA.js": {
		"type": "text/javascript; charset=utf-8",
		"etag": "\"d9b-ZxBKkFaUkxXHZwB+/APpL+pp85k\"",
		"mtime": "2026-10-24T12:27:52.232Z",
		"size": 3483,
		"path": "../public/assets/routes-DmexsxpA.js"
	},
	"/assets/select-DIQw14IN.js": {
		"type": "text/javascript; charset=utf-8",
		"etag": "\"5eb1-FGxyIjGV1QHOEFbUZGzfdO3OtYs\"",
		"mtime": "2026-10-24T12:27:52.232Z",
		"size": 24241,
		"path": "../public/assets/select-DIQw14IN.js"
	},
	"/assets/settings-yYgHXTU5.js": {
		"type": "text/javascript; charset=utf-8",
		"etag": "\"d34-DK6ym2MfHgesT4q3bQtV1kJ4xcU\"",
		"mtime": "2026-10-24T12:27:52.232Z",
		"size": 3380,
		"path": "../public/assets/settings-yYgHXTU5.js"
	},
	"/assets/sparkles-BBEf_Ik5.js": {
		"type": "text/javascript; charset=utf-8",
		"etag": "\"1e3-kXDtjt1iHF21CDfiI/Bq08qNtvY\"",
		"mtime": "2026-10-24T12:27:52.232Z",
		"size": 483,
		"path": "../public/assets/sparkles-BBEf_Ik5.js"
	},
	"/assets/styles-DH4CBNoG.css": {
		"type": "text/css; charset=utf-8",
		"etag": "\"18790-930P7UG6qyBdv1N4jIoD4DKKijQ\"",
		"mtime": "2026-10-24T12:27:52.233Z",
		"size": 100240,
		"path": "../public/assets/styles-DH4CBNoG.css"
	},
	"/assets/store-Lf-LitWi.js": {
		"type": "text/javascript; charset=utf-8",
		"etag": "\"16f35-NY82OtkEJPNnxp1I6kSDnENhR0o\"",
		"mtime": "2026-10-24T12:27:52.232Z",
		"size": 94005,
		"path": "../public/assets/store-Lf-LitWi.js"
	},
	"/assets/analytics-CEjBY83t.js": {
		"type": "text/javascript; charset=utf-8",
		"etag": "\"6a12c-VZixeTDfHSCSkMrL4W3fSR7vWp0\"",
		"mtime": "2026-10-24T12:27:52.231Z",
		"size": 434476,
		"path": "../public/assets/analytics-CEjBY83t.js"
	},
	"/robots.txt": {
		"type": "text/plain; charset=utf-8",
		"etag": "\"a0-CKGXSIe7TSsqDTmGm/nY1t/o5d0\"",
		"mtime": "2026-10-24T12:27:53.831Z",
		"size": 160,
		"path": "../public/robots.txt"
	},
	"/assets/banner-1-C7SdmLZ2.jpg": {
		"type": "image/jpeg",
		"etag": "\"2b139-tZH1U4amu1hcyvpzt+XR3no3JTI\"",
		"mtime": "2026-10-24T12:27:52.232Z",
		"size": 176441,
		"path": "../public/assets/banner-1-C7SdmLZ2.jpg"
	},
	"/assets/index-CBItte6Y.js": {
		"type": "text/javascript; charset=utf-8",
		"etag": "\"128dc2-VDzKmheEPnPa/EGEGG1AJMTvSjE\"",
		"mtime": "2026-10-24T12:27:52.231Z",
		"size": 1215938,
		"path": "../public/assets/index-CBItte6Y.js"
	},
	"/assets/switch-DyLO7f3G.js": {
		"type": "text/javascript; charset=utf-8",
		"etag": "\"11d1-EGRTI8lE+LeXrM/jwalEjj5Ab24\"",
		"mtime": "2026-10-24T12:27:52.232Z",
		"size": 4561,
		"path": "../public/assets/switch-DyLO7f3G.js"
	},
	"/assets/textarea-CrUJR3X4.js": {
		"type": "text/javascript; charset=utf-8",
		"etag": "\"281-nhQf1yx7kzXF2eD2lmSkHoOBzVk\"",
		"mtime": "2026-10-24T12:27:52.232Z",
		"size": 641,
		"path": "../public/assets/textarea-CrUJR3X4.js"
	}
};
//#endregion
//#region #nitro/virtual/public-assets
var publicAssetBases = {};
function isPublicAssetURL(id = "") {
	if (public_assets_data_default[id]) return true;
	for (const base in publicAssetBases) if (id.startsWith(base)) return true;
	return false;
}
//#endregion
//#region node_modules/nitro/dist/runtime/internal/route-rules.mjs
var headers = ((m) => function headersRouteRule(event) {
	for (const [key, value] of Object.entries(m.options || {})) event.res.headers.set(key, value);
});
//#endregion
//#region #nitro/virtual/routing
var findRouteRules = /* @__PURE__ */ (() => {
	const $0 = [{
		name: "headers",
		route: "/assets/**",
		handler: headers,
		options: { "cache-control": "public, max-age=31536000, immutable" }
	}];
	return (m, p) => {
		let r = [];
		if (p.charCodeAt(p.length - 1) === 47) p = p.slice(0, -1) || "/";
		let s = p.split("/");
		if (s.length > 1) {
			if (s[1] === "assets") r.unshift({
				data: $0,
				params: { "_": s.slice(2).join("/") }
			});
		}
		return r;
	};
})();
var _lazy_yy6qES = defineLazyEventHandler(() => import("./_chunks/ssr-renderer.mjs"));
var findRoute = /* @__PURE__ */ (() => {
	const data = {
		route: "/**",
		handler: _lazy_yy6qES
	};
	return ((_m, p) => {
		return {
			data,
			params: { "_": p.slice(1) }
		};
	});
})();
[].filter(Boolean);
//#endregion
//#region node_modules/nitro/dist/runtime/internal/error/prod.mjs
var errorHandler = (error, event) => {
	const res = defaultHandler(error, event);
	return new FastResponse(typeof res.body === "string" ? res.body : JSON.stringify(res.body, null, 2), res);
};
function defaultHandler(error, event) {
	const unhandled = error.unhandled ?? !HTTPError.isError(error);
	const { status = 500, statusText = "" } = unhandled ? {} : error;
	if (status === 404) {
		const url = event.url || new URL(event.req.url);
		const baseURL = "/";
		if (/^\/[^/]/.test(baseURL) && !url.pathname.startsWith(baseURL)) return {
			status: 302,
			headers: new Headers({ location: `${baseURL}${url.pathname.slice(1)}${url.search}` })
		};
	}
	const headers = new Headers(unhandled ? {} : error.headers);
	headers.set("content-type", "application/json; charset=utf-8");
	return {
		status,
		statusText,
		headers,
		body: {
			error: true,
			...unhandled ? {
				status,
				unhandled: true
			} : typeof error.toJSON === "function" ? error.toJSON() : {
				status,
				statusText,
				message: error.message
			}
		}
	};
}
//#endregion
//#region #nitro/virtual/error-handler
var errorHandlers = [errorHandler];
async function error_handler_default(error, event) {
	for (const handler of errorHandlers) try {
		const response = await handler(error, event, { defaultHandler });
		if (response) return response;
	} catch (error) {
		console.error(error);
	}
}
//#endregion
//#region #nitro/virtual/app
function createNitroApp() {
	const captureError = (error, errorCtx) => {
		if (errorCtx?.event) {
			const errors = errorCtx.event.req.context?.nitro?.errors;
			if (errors) errors.push({
				error,
				context: errorCtx
			});
		}
	};
	const h3App = createH3App({ onError(error, event) {
		return error_handler_default(error, event);
	} });
	let appHandler = (req) => {
		req.context ||= {};
		req.context.nitro = req.context.nitro || { errors: [] };
		return h3App.fetch(req);
	};
	return {
		fetch: appHandler,
		h3: h3App,
		hooks: void 0,
		captureError
	};
}
function createH3App(config) {
	const h3App = new H3Core(config);
	h3App["~findRoute"] = (event) => findRoute(event.req.method, event.url.pathname);
	h3App["~getMiddleware"] = (event, route) => {
		const pathname = event.url.pathname;
		const method = event.req.method;
		const middleware = [];
		const routeRules = getRouteRules(method, pathname);
		event.context.routeRules = routeRules?.routeRules;
		if (routeRules?.routeRuleMiddleware.length) middleware.push(...routeRules.routeRuleMiddleware);
		if (route?.data?.middleware?.length) middleware.push(...route.data.middleware);
		return middleware;
	};
	return h3App;
}
//#endregion
//#region node_modules/nitro/dist/runtime/internal/app.mjs
var APP_ID = "default";
function useNitroApp() {
	let instance = useNitroApp._instance;
	if (instance) return instance;
	instance = useNitroApp._instance = createNitroApp();
	globalThis.__nitro__ = globalThis.__nitro__ || {};
	globalThis.__nitro__[APP_ID] = instance;
	return instance;
}
function useNitroHooks() {
	const nitroApp = useNitroApp();
	const hooks = nitroApp.hooks;
	if (hooks) return hooks;
	return nitroApp.hooks = new HookableCore();
}
function getRouteRules(method, pathname) {
	const m = findRouteRules(method, pathname);
	if (!m?.length) return { routeRuleMiddleware: [] };
	const routeRules = {};
	for (const layer of m) for (const rule of layer.data) {
		const currentRule = routeRules[rule.name];
		if (currentRule) {
			if (rule.options === false) {
				delete routeRules[rule.name];
				continue;
			}
			if (typeof currentRule.options === "object" && typeof rule.options === "object") currentRule.options = {
				...currentRule.options,
				...rule.options
			};
			else currentRule.options = rule.options;
			currentRule.route = rule.route;
			currentRule.params = {
				...currentRule.params,
				...layer.params
			};
		} else if (rule.options !== false) routeRules[rule.name] = {
			...rule,
			params: layer.params
		};
	}
	const middleware = [];
	const orderedRules = Object.values(routeRules).sort((a, b) => (a.handler?.order || 0) - (b.handler?.order || 0));
	for (const rule of orderedRules) {
		if (rule.options === false || !rule.handler) continue;
		middleware.push(rule.handler(rule));
	}
	return {
		routeRules,
		routeRuleMiddleware: middleware
	};
}
//#endregion
//#region node_modules/nitro/dist/presets/cloudflare/runtime/_module-handler.mjs
function createHandler(hooks) {
	const nitroApp = useNitroApp();
	const nitroHooks = useNitroHooks();
	return {
		async fetch(request, env, context) {
			globalThis.__env__ = env;
			augmentReq(request, {
				env,
				context
			});
			const ctxExt = {};
			const url = new URL(request.url);
			if (hooks.fetch) {
				const res = await hooks.fetch(request, env, context, url, ctxExt);
				if (res) return res;
			}
			return await nitroApp.fetch(request);
		},
		scheduled(controller, env, context) {
			globalThis.__env__ = env;
			context.waitUntil(nitroHooks.callHook("cloudflare:scheduled", {
				controller,
				env,
				context
			}) || Promise.resolve());
		},
		email(message, env, context) {
			globalThis.__env__ = env;
			context.waitUntil(nitroHooks.callHook("cloudflare:email", {
				message,
				event: message,
				env,
				context
			}) || Promise.resolve());
		},
		queue(batch, env, context) {
			globalThis.__env__ = env;
			context.waitUntil(nitroHooks.callHook("cloudflare:queue", {
				batch,
				event: batch,
				env,
				context
			}) || Promise.resolve());
		},
		tail(traces, env, context) {
			globalThis.__env__ = env;
			context.waitUntil(nitroHooks.callHook("cloudflare:tail", {
				traces,
				env,
				context
			}) || Promise.resolve());
		},
		trace(traces, env, context) {
			globalThis.__env__ = env;
			context.waitUntil(nitroHooks.callHook("cloudflare:trace", {
				traces,
				env,
				context
			}) || Promise.resolve());
		}
	};
}
function augmentReq(cfReq, ctx) {
	const req = cfReq;
	req.ip = cfReq.headers.get("cf-connecting-ip") || void 0;
	req.runtime ??= { name: "cloudflare" };
	req.runtime.cloudflare = {
		...req.runtime.cloudflare,
		...ctx
	};
	req.waitUntil = ctx.context?.waitUntil.bind(ctx.context);
}
//#endregion
//#region node_modules/nitro/dist/presets/cloudflare/runtime/cloudflare-module.mjs
var cloudflare_module_default = createHandler({ fetch(cfRequest, env, context, url) {
	if (env.ASSETS && isPublicAssetURL(url.pathname)) return env.ASSETS.fetch(cfRequest);
} });
//#endregion
export { cloudflare_module_default as default };
