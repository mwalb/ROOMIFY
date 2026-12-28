/*
 * ============================================================
 * ROOMIFY MARKET MAP (RAMANI YA MADUKA & BIDHAA) IMPLEMENTATION
 * ============================================================
 * Strictly separated Google Maps JS runtime for Market Map.
 * Does not share map instances, runtime state, markers, filters, or popups with Rooms Map.
 */

(function () {
    "use strict";

    window.marketMap = null;
    window.marketMarkers = [];
    window.marketInfoOverlay = null;
    window.marketSelectedMarkerId = null;
    window.marketUserLocationMarker = null;
    window.marketUserRadiusCircle = null;
    window.marketIsMapPage = false;
    window.marketLang = "en";
    window.marketLastOverlayArgs = null;

    function mt(key) {
        var sw = window.marketLang === "sw";
        var dict = {
            legendShopsItems: sw ? "Maduka & Bidhaa" : "Shops & Products",
            legendSponsored: sw ? "Imedhaminiwa" : "Sponsored",
            legendVerified: sw ? "Imethibitishwa" : "Verified",
            physicalVerified: sw ? "Duka/Karani Imethibitishwa" : "Physical Shop/Workshop Verified",
            nearby: sw ? "Karibu nami" : "Nearby",
            results: sw ? "matokeo" : "results",
            connectionIssue: sw ? "Tatizo la Mtandao" : "Connection Issue",
            noResults: sw ? "Hakuna Maduka au Bidhaa Zilizopatikana" : "No Shops or Products Found",
            tryFilters: sw ? "Jaribu kubadilisha eneo, kategoria au bajeti." : "Try changing your area, category, or budget filters.",
            clearFilter: sw ? "Futa Kichujio" : "Clear Filter",
            mapLabel: sw ? "Ramani" : "Map",
            satelliteLabel: sw ? "Setilaiti" : "Satellite",
            kindItem: sw ? "Bidhaa" : "Product",
            kindFundi: sw ? "Fundi" : "Craftsman",
            kindShop: sw ? "Duka" : "Shop",
            priceLabel: sw ? "BEI" : "PRICE",
            fromPrefix: sw ? "Kuanzia " : "From ",
            negotiable: sw ? "Bei ya Maelewano" : "Negotiable",
            readyMade: sw ? "Tayari Dukani" : "Ready-Made",
            customFundi: sw ? "Kwa Oda / Kuchongesha" : "Custom by Fundi",
            usedMovingOut: sw ? "Vitu vya Kuhama" : "Used / Moving-Out",
            viewDetails: sw ? "Tazama Maelezo" : "View Details",
            navigateLabel: sw ? "Elekeza" : "Navigate",
            whatsapp: "WhatsApp",
            callNow: sw ? "Piga Simu" : "Call Now",
            sellerDefault: sw ? "Muuzaji wa Roomify" : "Roomify Seller",
            generalCategory: sw ? "Jumla" : "General"
        };
        return dict[key] || key;
    }

    window.marketSetLanguage = function (lang) {
        window.marketLang = (String(lang || "en").toLowerCase().indexOf("sw") === 0) ? "sw" : "en";
        var lBtn = document.getElementById("market-layers-control");
        if (lBtn && typeof window.marketRenderLayersBtn === "function") {
            window.marketRenderLayersBtn(lBtn);
        }
        if (window.marketLastOverlayArgs) {
            var a = window.marketLastOverlayArgs;
            window.marketUpdateOverlayState(a[0], a[1], a[2], a[3], a[4], a[5], a[6], a[7], a[8]);
        }
    };
    window.marketViewport = {
        left: 400,
        top: 64,
        width: 0,
        height: 0,
        visible: true,
        hasViewport: false
    };

    function escapeHtml(str) {
        if (!str) return "";
        return String(str)
            .replace(/&/g, "&amp;")
            .replace(/</g, "&lt;")
            .replace(/>/g, "&gt;")
            .replace(/"/g, "&quot;")
            .replace(/'/g, "&#039;");
    }

    function resolveMediaUrl(path) {
        if (!path) return "";
        var clean = String(path).trim()
            .replace(/^https?:\/\/(localhost|127\.0\.0\.1|\[::1\]|10\.\d+\.\d+\.\d+|172\.(1[6-9]|2\d|3[01])\.\d+\.\d+|192\.168\.\d+\.\d+)(:\d+)?/i, "")
            .replace(/^(localhost|127\.0\.0\.1|\[::1\]|10\.\d+\.\d+\.\d+|172\.(1[6-9]|2\d|3[01])\.\d+\.\d+|192\.168\.\d+\.\d+):\d+/i, "")
            .replace(/^https?:\/\/(roomify-api3|roomifytz-api3|roomifytz-api|roomify-api)\.fly\.dev(?=\/uploads\/)/i, "");
        if (clean.indexOf("http://") === 0 || clean.indexOf("https://") === 0 || clean.indexOf("data:") === 0 || clean.indexOf("blob:") === 0) {
            return clean;
        }
        var base = window.roomifyApiBaseUrlOverride || window.roomifyApiBaseUrl;
        if (!base) {
            if (window.location.hostname === "localhost" || window.location.hostname === "127.0.0.1") {
                base = "http://" + window.location.hostname + ":8080";
            } else {
                base = window.roomifyRemoteApiBaseUrl || "https://roomify-api3.fly.dev";
            }
        }
        base = String(base).replace(/\/+$/, "");
        var cleanPath = clean.indexOf("/") === 0 ? clean : "/" + clean;
        return base + cleanPath;
    }

    window.marketActiveCurrency = "TZS";
    window.marketSetCurrency = function (curr) {
        if (!curr) return;
        var newCurr = String(curr).toUpperCase() === "USD" ? "USD" : "TZS";
        if (window.marketActiveCurrency === newCurr) return;
        window.marketActiveCurrency = newCurr;
        if (typeof renderMarketMarkers === "function") {
            renderMarketMarkers();
        }
    };

    function formatCompactNumberJs(val) {
        function trimZero(num) {
            var rounded = Math.round(num * 10.0) / 10.0;
            return (rounded % 1.0 === 0.0) ? rounded.toFixed(0) : rounded.toString();
        }
        var num = Number(val);
        if (!isFinite(num) || num <= 0) return "0";
        if (num >= 1000000.0) {
            return trimZero(num / 1000000.0) + "M";
        }
        if (num >= 1000.0) {
            return trimZero(num / 1000.0) + "k";
        }
        return Math.round(num).toString();
    }

    function formatCompactPrice(val) {
        var n = Number(val);
        if (!isFinite(n) || n <= 0) return "Free";
        var curr = window.marketActiveCurrency || "TZS";
        if (curr === "USD") {
            var usdVal = n / 2650.0;
            return "$" + formatCompactNumberJs(usdVal);
        }
        return formatCompactNumberJs(n);
    }

    function formatFullPrice(val) {
        var n = Number(val);
        if (!isFinite(n) || n <= 0) return "Free";
        var curr = window.marketActiveCurrency || "TZS";
        if (curr === "USD") {
            var usdVal = Math.round(n / 2650.0);
            return "$" + usdVal.toLocaleString("en-US");
        }
        return "TZS " + Math.round(n).toLocaleString("en-US");
    }

    function ensureMarketStyles() {
        if (document.getElementById("roomify-market-map-styles")) return;
        var style = document.createElement("style");
        style.id = "roomify-market-map-styles";
        style.textContent =
            "@keyframes marketLoadingSlide { 0% { transform: translateX(-100%); } 100% { transform: translateX(350%); } }" +
            "@keyframes marketPopupPopIn { 0% { opacity: 0; transform: translateY(8px) scale(0.96); } 100% { opacity: 1; transform: translateY(0) scale(1); } }" +
            "#market-map-container { background: #E8EEF7; overflow: hidden; }" +
            "#market-map-canvas { position: absolute; inset: 0; width: 100%; height: 100%; }" +
            "#market-map-overlay { position: absolute; inset: 0; z-index: 25; pointer-events: none; font-family: system-ui, -apple-system, 'Inter', Arial, sans-serif; }" +
            ".market-popup-wrapper { cursor: default; pointer-events: auto; padding-bottom: 18px; }" +
            ".market-popup-wrapper * { pointer-events: auto; box-sizing: border-box; }" +
            ".market-popup { font-family: system-ui, -apple-system, sans-serif; padding: 14px; width: 320px; max-width: calc(100vw - 32px); background: #FFFFFF; border-radius: 18px; box-shadow: 0 14px 34px rgba(15, 23, 42, 0.22); border: 1px solid #D5E0F0; color: #0F172A; animation: marketPopupPopIn 0.2s cubic-bezier(0.16, 1, 0.3, 1); }" +
            ".market-popup-header { display: flex; align-items: center; margin-bottom: 8px; gap: 10px; }" +
            ".market-popup-icon { width: 38px; height: 38px; border-radius: 12px; background: linear-gradient(135deg, #142170, #283593); color: #FFFFFF; display: flex; align-items: center; justify-content: center; font-size: 17px; flex-shrink: 0; box-shadow: 0 4px 10px rgba(20, 33, 112, 0.22); }" +
            ".market-popup-type { font-size: 10.5px; font-weight: 800; color: #142170; letter-spacing: 0.6px; text-transform: uppercase; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }" +
            ".market-popup-title { font-size: 15.5px; font-weight: 800; color: #0F172A; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; margin-top: 1px; }" +
            ".market-popup-close { width: 30px; height: 30px; border: 0; border-radius: 50%; background: #F1F5F9; cursor: pointer; color: #334155; font-size: 13px; font-weight: 800; display: flex; align-items: center; justify-content: center; flex-shrink: 0; transition: background 0.18s ease; }" +
            ".market-popup-close:hover { background: #E2E8F0; }" +
            ".market-popup-image-box { width: 100%; height: 145px; margin: 8px 0 10px 0; border-radius: 12px; overflow: hidden; background: #F1F5F9; border: 1px solid #E2E8F0; position: relative; }" +
            ".market-popup-image { width: 100%; height: 100%; object-fit: cover; transition: transform 0.35s cubic-bezier(0.4, 0, 0.2, 1); }" +
            ".market-popup:hover .market-popup-image { transform: scale(1.03); }" +
            ".market-popup-location { display: flex; align-items: center; gap: 5px; font-size: 12px; font-weight: 600; color: #64748B; margin-bottom: 8px; }" +
            ".market-popup-badges { display: flex; flex-wrap: wrap; gap: 6px; margin-bottom: 10px; }" +
            ".market-popup-badge { display: inline-flex; align-items: center; gap: 4px; padding: 3px 9px; border-radius: 999px; font-size: 10.5px; font-weight: 800; }" +
            ".market-popup-badge.is-verified { background: #DCFCE7; color: #15803D; border: 1px solid #BBF7D0; }" +
            ".market-popup-badge.is-boosted { background: #FEF3C7; color: #B45309; border: 1px solid #FDE68A; }" +
            ".market-popup-badge.is-kind { background: #EEF2FF; color: #142170; border: 1px solid #C7D2FE; }" +
            ".market-popup-price-row { display: flex; align-items: center; justify-content: space-between; padding: 8px 10px; border-radius: 12px; background: #F8FAFC; border: 1px solid #E2E8F0; margin-bottom: 10px; }" +
            ".market-popup-price-label { font-size: 9.5px; font-weight: 800; color: #64748B; letter-spacing: 0.6px; text-transform: uppercase; }" +
            ".market-popup-price { font-size: 16.5px; font-weight: 900; color: #142170; }" +
            ".market-popup-button { display: block; width: 100%; height: 40px; padding: 0 12px; border: 0; border-radius: 12px; background: linear-gradient(135deg, #142170, #283593); color: #FFFFFF; font-family: inherit; font-size: 13px; font-weight: 800; cursor: pointer; box-shadow: 0 6px 14px rgba(20, 33, 112, 0.24); transition: transform 0.16s ease, box-shadow 0.16s ease; }" +
            ".market-popup-button:hover { transform: translateY(-1px); box-shadow: 0 8px 18px rgba(20, 33, 112, 0.34); }";
        document.head.appendChild(style);
    }

    function ensureMarketContainerAndCanvas() {
        ensureMarketStyles();
        var container = document.getElementById("market-map-container");
        if (!container) {
            container = document.createElement("div");
            container.id = "market-map-container";
            document.body.appendChild(container);
        }

        var canvas = document.getElementById("market-map-canvas");
        if (!canvas) {
            canvas = document.createElement("div");
            canvas.id = "market-map-canvas";
            container.appendChild(canvas);
        }

        var overlay = document.getElementById("market-map-overlay");
        if (!overlay) {
            overlay = document.createElement("div");
            overlay.id = "market-map-overlay";
            container.appendChild(overlay);
        }

        return { container: container, canvas: canvas, overlay: overlay };
    }

    function applyContainerLayout() {
        var parts = ensureMarketContainerAndCanvas();
        var container = parts.container;
        var vp = window.marketViewport;

        if (!window.marketIsMapPage || !vp.visible) {
            container.style.display = "none";
            container.style.visibility = "hidden";
            container.style.opacity = "0";
            container.style.pointerEvents = "none";
            container.style.zIndex = "-1";
            return;
        }

        container.style.position = "fixed";
        container.style.display = "block";
        container.style.visibility = "visible";
        container.style.opacity = "1";
        container.style.pointerEvents = "auto";
        container.style.zIndex = "20";

        if (vp.hasViewport && vp.width > 0 && vp.height > 0) {
            container.style.left = Math.round(vp.left) + "px";
            container.style.top = Math.round(vp.top) + "px";
            container.style.width = Math.round(vp.width) + "px";
            container.style.height = Math.round(vp.height) + "px";
        } else {
            var isSmall = window.innerWidth < 600;
            var leftFallback = isSmall ? 0 : 400;
            var topFallback = 64;
            container.style.left = leftFallback + "px";
            container.style.top = topFallback + "px";
            container.style.width = "calc(100vw - " + leftFallback + "px)";
            container.style.height = "calc(100dvh - " + topFallback + "px)";
        }

        if (window.marketMap && window.google && window.google.maps) {
            google.maps.event.trigger(window.marketMap, "resize");
        }
    }

    var marketHoverHideTimer = null;

    function cancelMarketHoverHide() {
        if (marketHoverHideTimer) {
            clearTimeout(marketHoverHideTimer);
            marketHoverHideTimer = null;
        }
    }

    function scheduleMarketHoverHide() {
        cancelMarketHoverHide();
        marketHoverHideTimer = setTimeout(function () {
            if (window.marketInfoOverlay && window.marketInfoOverlay.hoverMode && !window.marketSelectedMarkerId) {
                window.marketInfoOverlay.hide();
            }
        }, 240);
    }

    /*
     * Custom Market Info OverlayView
     */
    function MarketInfoOverlay() {
        this.container = document.createElement("div");
        this.container.className = "market-custom-info-overlay";
        this.container.style.position = "absolute";
        this.container.style.zIndex = "1000";
        this.container.style.display = "none";
        this.container.style.transform = "translate(-50%, -100%)";
        this.container.style.marginTop = "-12px";
        this.position = null;
        this.hoverMode = false;

        var self = this;
        this.container.onmouseenter = function () {
            cancelMarketHoverHide();
        };
        this.container.onmouseleave = function () {
            if (self.hoverMode && !window.marketSelectedMarkerId) {
                scheduleMarketHoverHide();
            }
        };
        ["click", "mousedown", "mouseup", "dblclick", "wheel", "touchstart", "touchmove"].forEach(function (evtName) {
            self.container.addEventListener(evtName, function (e) {
                e.stopPropagation();
            }, { passive: true });
        });
    }

    function setupOverlayPrototype() {
        if (MarketInfoOverlay.prototype.onAdd) return;
        MarketInfoOverlay.prototype = new google.maps.OverlayView();

        MarketInfoOverlay.prototype.onAdd = function () {
            var panes = this.getPanes();
            if (panes && panes.floatPane) {
                panes.floatPane.appendChild(this.container);
            }
        };

        MarketInfoOverlay.prototype.draw = function () {
            if (!this.position) return;
            var projection = this.getProjection();
            if (!projection) return;
            var point = projection.fromLatLngToDivPixel(this.position);
            if (point) {
                this.container.style.left = point.x + "px";
                this.container.style.top = point.y + "px";
            }
        };

        MarketInfoOverlay.prototype.onRemove = function () {
            if (this.container && this.container.parentNode) {
                this.container.parentNode.removeChild(this.container);
            }
        };

        MarketInfoOverlay.prototype.setPosition = function (latLng) {
            this.position = latLng;
            this.draw();
        };

        MarketInfoOverlay.prototype.setContent = function (html) {
            this.container.innerHTML = html;
            var self = this;
            var closeBtn = this.container.querySelector("[data-market-close-popup]");
            if (closeBtn) {
                closeBtn.onclick = function (e) {
                    if (e) e.stopPropagation();
                    self.hide();
                };
            }
        };

        MarketInfoOverlay.prototype.show = function (hoverMode) {
            this.hoverMode = !!hoverMode;
            this.container.style.display = "block";
            this.draw();
        };

        MarketInfoOverlay.prototype.hide = function () {
            cancelMarketHoverHide();
            this.hoverMode = false;
            this.container.style.display = "none";
            window.marketSelectedMarkerId = null;
        };
    }

    if (window.google && window.google.maps) {
        setupOverlayPrototype();
    } else {
        var checkGoogle = setInterval(function () {
            if (window.google && window.google.maps) {
                clearInterval(checkGoogle);
                setupOverlayPrototype();
                if (window.marketIsMapPage && !window.marketMap) {
                    window.marketCreateMap();
                }
            }
        }, 200);
    }

    window.marketCreateMap = function () {
        var parts = ensureMarketContainerAndCanvas();
        if (!(window.google && window.google.maps)) {
            return;
        }
        setupOverlayPrototype();

        if (window.marketMap) {
            google.maps.event.trigger(window.marketMap, "resize");
            return;
        }

        var savedMarketMapType = "roadmap";
        try {
            if (window.localStorage && window.localStorage.getItem("roomify_map_type") === "hybrid") {
                savedMarketMapType = "hybrid";
            }
        } catch (e) {}
        window.marketCurrentMapType = savedMarketMapType;

        /*
         * STEP 4: Exact MAP_STYLE_DETAILED from Rooms Map so third-party business names & POI icons are desaturated/faint
         */
        var defaultMarketStyles = [
            { "featureType": "all", "elementType": "labels.text.fill", "stylers": [{ "color": "#616161" }] },
            { "featureType": "poi", "elementType": "labels.icon", "stylers": [{ "saturation": -100 }, { "lightness": 10 }] },
            { "featureType": "poi", "elementType": "labels.text.fill", "stylers": [{ "color": "#616161" }] },
            { "featureType": "road", "elementType": "all", "stylers": [{ "saturation": -50 }] }
        ];

        var defaultPos = { lat: -6.7924, lng: 39.2083 }; // Dar es Salaam
        window.marketMap = new google.maps.Map(parts.canvas, {
            center: defaultPos,
            zoom: 12,
            mapTypeId: savedMarketMapType,
            disableDefaultUI: false,
            zoomControl: true,
            mapTypeControl: false,
            streetViewControl: false,
            fullscreenControl: false,
            styles: savedMarketMapType === "hybrid" ? null : defaultMarketStyles
        });

        window.marketToggleSatellite = function () {
            var next = window.marketCurrentMapType === "hybrid" ? "roadmap" : "hybrid";
            window.marketCurrentMapType = next;
            try {
                if (window.localStorage) window.localStorage.setItem("roomify_map_type", next);
            } catch (e) {}
            if (window.marketMap) {
                window.marketMap.setMapTypeId(next);
                window.marketMap.setOptions({
                    styles: next === "hybrid" ? null : defaultMarketStyles
                });
            }
            var btn = document.getElementById("market-layers-control");
            if (btn) renderMarketLayersBtn(btn);
        };

        function renderMarketLayersBtn(btn) {
            var isSat = window.marketCurrentMapType === "hybrid";
            var label = isSat ? mt("mapLabel") : mt("satelliteLabel");
            btn.title = label;
            btn.innerHTML =
                '<div style="height:38px;padding:0 14px;border-radius:999px;background:rgba(255,255,255,0.95);backdrop-filter:blur(8px);border:1px solid #D5E0F0;box-shadow:0 4px 14px rgba(15,23,42,0.14);display:flex;align-items:center;gap:6px;font-family:system-ui,-apple-system,sans-serif;font-size:12px;font-weight:800;color:#0F172A;cursor:pointer;">' +
                    '<span style="font-size:14px;">' + (isSat ? "🗺" : "🛰") + '</span><span>' + escapeHtml(label) + '</span>' +
                '</div>';
        }
        window.marketRenderLayersBtn = renderMarketLayersBtn;

        /*
         * STEP 3: Top-Right Controls Container containing Satellite & Fullscreen side-by-side
         */
        var topControls = document.getElementById("market-top-right-controls");
        if (!topControls) {
            topControls = document.createElement("div");
            topControls.id = "market-top-right-controls";
            topControls.style.cssText = "position:absolute;top:14px;right:14px;z-index:35;display:flex;align-items:center;gap:8px;pointer-events:auto;";
            parts.container.appendChild(topControls);
        }

        if (!document.getElementById("market-layers-control")) {
            var lBtn = document.createElement("button");
            lBtn.id = "market-layers-control";
            lBtn.type = "button";
            lBtn.style.cssText = "padding:0;border:none;background:transparent;cursor:pointer;outline:none;";
            lBtn.onclick = function (e) {
                if (e) e.stopPropagation();
                window.marketToggleSatellite();
            };
            renderMarketLayersBtn(lBtn);
            topControls.appendChild(lBtn);
        }

        if (!document.getElementById("market-fullscreen-control")) {
            var fsBtn = document.createElement("button");
            fsBtn.id = "market-fullscreen-control";
            fsBtn.type = "button";
            fsBtn.title = "Toggle Fullscreen";
            fsBtn.style.cssText = "height:38px;width:38px;border-radius:50%;background:rgba(255,255,255,0.95);backdrop-filter:blur(8px);border:1px solid #D5E0F0;box-shadow:0 4px 14px rgba(15,23,42,0.14);display:flex;align-items:center;justify-content:center;cursor:pointer;color:#0F172A;outline:none;";
            fsBtn.innerHTML = '<svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round"><path d="M8 3H5a2 2 0 0 0-2 2v3m18 0V5a2 2 0 0 0-2-2h-3m0 18h3a2 2 0 0 0 2-2v-3M3 16v3a2 2 0 0 0 2 2h3"></path></svg>';
            fsBtn.onclick = function(e) {
                if (e) e.stopPropagation();
                if (!document.fullscreenElement) {
                    parts.container.requestFullscreen().catch(function(){});
                } else {
                    document.exitFullscreen().catch(function(){});
                }
            };
            topControls.appendChild(fsBtn);
        }

        window.marketInfoOverlay = new MarketInfoOverlay();
        window.marketInfoOverlay.setMap(window.marketMap);

        google.maps.event.addListener(window.marketMap, "click", function () {
            if (window.marketInfoOverlay) {
                window.marketInfoOverlay.hide();
            }
        });

        console.log("[MARKET MAP] Dedicated Google Map initialized inside #market-map-canvas");
    };

    window.marketSetViewport = function (left, top, width, height, visible) {
        window.marketViewport = {
            left: Number(left) || 0,
            top: Number(top) || 0,
            width: Number(width) || 0,
            height: Number(height) || 0,
            visible: visible !== false,
            hasViewport: Number(width) > 0 && Number(height) > 0
        };
        if (window.marketIsMapPage) {
            applyContainerLayout();
        }
    };

    window.marketShowMap = function () {
        var roomsMap = document.getElementById("google-map-container");
        if (roomsMap) {
            roomsMap.style.zIndex = "-1";
            roomsMap.style.display = "none";
            roomsMap.style.visibility = "hidden";
            roomsMap.style.opacity = "0";
        }

        window.marketIsMapPage = true;
        applyContainerLayout();

        if (!window.marketMap && window.google && window.google.maps) {
            window.marketCreateMap();
        }

        setTimeout(function () {
            if (window.marketMap && window.google && window.google.maps) {
                google.maps.event.trigger(window.marketMap, "resize");
            }
        }, 80);
    };

    window.marketHideMap = function () {
        window.marketIsMapPage = false;
        applyContainerLayout();
        if (window.marketInfoOverlay) {
            window.marketInfoOverlay.hide();
        }
    };

    window.marketUpdateOverlayState = function (
        isLoading,
        isEmpty,
        isNearbyActive,
        radiusKm,
        count,
        emptyTitle,
        emptySubtitle,
        clearLabel,
        errorMessage
    ) {
        window.marketLastOverlayArgs = [isLoading, isEmpty, isNearbyActive, radiusKm, count, emptyTitle, emptySubtitle, clearLabel, errorMessage];
        var parts = ensureMarketContainerAndCanvas();
        var overlay = parts.overlay;
        if (!overlay) return;

        var html = "";

        if (isLoading) {
            html +=
                '<div style="position:absolute;top:0;left:0;right:0;height:3px;background:rgba(20,33,112,0.16);overflow:hidden;">' +
                '<div style="width:35%;height:100%;background:linear-gradient(90deg,#142170,#F59E0B);animation:marketLoadingSlide 1.2s infinite ease-in-out;"></div>' +
                "</div>";
        }

        if (isNearbyActive) {
            html +=
                '<div style="position:absolute;top:14px;left:14px;pointer-events:auto;">' +
                '<div style="display:flex;align-items:center;gap:8px;background:#142170;color:#FFFFFF;padding:8px 14px;border-radius:999px;box-shadow:0 6px 18px rgba(20,33,112,0.28);font-size:12.5px;font-weight:700;white-space:nowrap;">' +
                '<span style="color:#FBBF24;">◎</span>' +
                "<span>" + escapeHtml(mt("nearby")) + " • " + Math.round(Number(radiusKm) || 5) + " km • " + (Number(count) || 0) + " " + escapeHtml(mt("results")) + "</span>" +
                '<button id="market-clear-nearby-btn" style="background:rgba(255,255,255,0.15);border:none;color:#FFFFFF;width:20px;height:20px;border-radius:50%;cursor:pointer;font-size:11px;font-weight:800;display:flex;align-items:center;justify-content:center;">✕</button>' +
                "</div></div>";
        }

        // STEP 3: Shift Legend below the top-right controls (top: 60px) so it never overlaps
        if (!isEmpty && !isLoading) {
            html +=
                '<div style="position:absolute;top:60px;right:14px;pointer-events:none;">' +
                '<div style="display:inline-flex;align-items:center;gap:10px;background:rgba(255,255,255,0.95);backdrop-filter:blur(8px);border:1px solid #D5E0F0;border-radius:999px;padding:6px 12px;box-shadow:0 6px 18px rgba(15,23,42,0.12);font-size:11px;font-weight:700;color:#0F172A;">' +
                '<span style="display:inline-flex;align-items:center;gap:5px;"><span style="width:8px;height:8px;border-radius:50%;background:#F59E0B;display:inline-block;"></span>' + escapeHtml(mt("legendShopsItems")) + '</span>' +
                '<span style="display:inline-flex;align-items:center;gap:5px;"><span style="width:8px;height:8px;border-radius:50%;background:#D97706;display:inline-block;"></span>' + escapeHtml(mt("legendSponsored")) + '</span>' +
                '<span style="display:inline-flex;align-items:center;gap:5px;"><span style="width:8px;height:8px;border-radius:50%;background:#16A34A;display:inline-block;"></span>' + escapeHtml(mt("legendVerified")) + '</span>' +
                "</div></div>";
        }

        if (!isLoading && (isEmpty || (errorMessage && String(errorMessage).length > 0))) {
            var titleText = errorMessage && String(errorMessage).length > 0 ? mt("connectionIssue") : (emptyTitle || mt("noResults"));
            var subText = errorMessage && String(errorMessage).length > 0 ? errorMessage : (emptySubtitle || mt("tryFilters"));
            var btnText = clearLabel || mt("clearFilter");
            html +=
                '<div style="position:absolute;bottom:20px;left:50%;transform:translateX(-50%);width:min(380px, calc(100% - 32px));pointer-events:auto;">' +
                '<div style="background:rgba(255,255,255,0.96);backdrop-filter:blur(8px);border:1px solid #D5E0F0;border-radius:18px;padding:18px;box-shadow:0 14px 30px rgba(15,23,42,0.18);display:flex;flex-direction:column;align-items:center;text-align:center;gap:8px;">' +
                '<div style="font-size:15px;font-weight:800;color:#142170;">' + escapeHtml(titleText) + "</div>" +
                '<div style="font-size:12px;color:#64748B;line-height:1.4;">' + escapeHtml(subText) + "</div>" +
                '<button id="market-clear-filters-btn" style="margin-top:4px;width:100%;background:linear-gradient(135deg,#142170,#283593);color:#FFFFFF;border:none;border-radius:12px;padding:10px 14px;font-size:12.5px;font-weight:800;cursor:pointer;">' +
                escapeHtml(btnText) +
                "</button>" +
                "</div></div>";
        }

        overlay.innerHTML = html;

        var clearBtn = document.getElementById("market-clear-filters-btn");
        if (clearBtn) {
            clearBtn.onclick = function (e) {
                if (e) e.stopPropagation();
                document.dispatchEvent(new CustomEvent("marketClearFilters"));
            };
        }

        var clearNearbyBtn = document.getElementById("market-clear-nearby-btn");
        if (clearNearbyBtn) {
            clearNearbyBtn.onclick = function (e) {
                if (e) e.stopPropagation();
                document.dispatchEvent(new CustomEvent("marketClearNearby"));
            };
        }
    };

    window.marketClearMarkers = function () {
        if (window.marketInfoOverlay) {
            window.marketInfoOverlay.hide();
        }
        if (Array.isArray(window.marketMarkers)) {
            window.marketMarkers.forEach(function (m) {
                if (m && m.marker) m.marker.setMap(null);
            });
        }
        window.marketMarkers = [];
    };

    function createMarketPriceIcon(markerData, selected, hovered) {
        var isItem = markerData.type === "ITEM";
        var isFundi = markerData.type === "FUNDI";
        var primary = selected ? "#B45309" : (markerData.boosted ? "#D97706" : "#F59E0B");
        var secondary = selected ? "#D97706" : (markerData.boosted ? "#F59E0B" : "#FBBF24");

        var scale = selected ? 1.28 : (hovered ? 1.18 : 1.0);
        var width = Math.round(40 * scale);
        var height = Math.round(48 * scale);
        var uid = "mkt_" + String(markerData.type || "I") + "_" + (selected ? "1" : "0") + (hovered ? "1" : "0") + (markerData.boosted ? "1" : "0") + (markerData.verified ? "1" : "0");

        var iconSvg = isItem
            ? '<g transform="translate(16.5, 14.5)"><path d="M2 12V6a1 1 0 0 1 1-1h9a1 1 0 0 1 1 1v6H2zm2-4h7v1.5H4V8z" fill="#FFFFFF"/></g>'
            : isFundi
            ? '<g transform="translate(16, 14)"><path d="M12.7 11.3l-2.1-2.1 1.2-1.2 2.1 2.1c.4.4.4 1 0 1.4l-1.2 1.2c-.4.4-1 .4-1.4 0zM3.5 14.5l5.8-5.8 1.8 1.8-5.8 5.8c-.4.4-1 .4-1.4 0l-.4-.4c-.4-.4-.4-1 0-1.4z" fill="#FFFFFF"/></g>'
            : '<g transform="translate(16, 14)"><path d="M14.5 15H1.5V7l1.8-4h9.4l1.8 4v8zM3.2 7v6.2h9.6V7H3.2zm1.5-2.4L3.8 6.8h8.4l-.9-2.2H4.7z" fill="#FFFFFF"/></g>';

        var cornerDot = markerData.boosted
            ? '<circle cx="35" cy="9" r="5.8" fill="#F59E0B" stroke="#FFFFFF" stroke-width="1.6"/>'
            : (markerData.verified
                ? '<circle cx="35" cy="9" r="5.2" fill="#16A34A" stroke="#FFFFFF" stroke-width="1.6"/>'
                : '');

        var svg =
            '<svg xmlns="http://www.w3.org/2000/svg" width="' + width + '" height="' + height + '" viewBox="0 0 48 56">' +
            '<defs>' +
                '<linearGradient id="mg_' + uid + '" x1="0%" y1="0%" x2="100%" y2="100%">' +
                    '<stop offset="0%" stop-color="' + primary + '"/>' +
                    '<stop offset="100%" stop-color="' + secondary + '"/>' +
                '</linearGradient>' +
                '<clipPath id="mc_' + uid + '"><circle cx="24" cy="22" r="11.8"/></clipPath>' +
                '<filter id="msh_' + uid + '" x="-35%" y="-35%" width="170%" height="170%">' +
                    '<feDropShadow dx="0" dy="2" stdDeviation="2.2" flood-color="#0F172A" flood-opacity="0.3"/>' +
                '</filter>' +
            '</defs>' +
            '<circle cx="24" cy="22" r="14" fill="none" stroke="' + primary + '" stroke-width="2" opacity="0.55">' +
                '<animate attributeName="r" values="13;21;13" dur="' + (hovered || selected ? '1.35s' : '2.3s') + '" repeatCount="indefinite"/>' +
                '<animate attributeName="opacity" values="0.65;0;0.65" dur="' + (hovered || selected ? '1.35s' : '2.3s') + '" repeatCount="indefinite"/>' +
            '</circle>' +
            '<path d="M24 5C14.61 5 7 12.61 7 22c0 10.9 14.3 25.4 16.15 27.25a1.2 1.2 0 0 0 1.7 0C26.7 47.4 41 32.9 41 22 41 12.61 33.39 5 24 5z" fill="#FFFFFF" filter="url(#msh_' + uid + ')"/>' +
            '<circle cx="24" cy="22" r="12.2" fill="url(#mg_' + uid + ')"/>' +
            '<g clip-path="url(#mc_' + uid + ')">' +
                '<rect x="-14" y="8" width="9" height="30" fill="rgba(255,255,255,0.28)" transform="rotate(24 24 22)">' +
                    '<animateTransform attributeName="transform" type="translate" values="-10 0; 44 0; 44 0" keyTimes="0;0.45;1" dur="3.2s" repeatCount="indefinite"/>' +
                '</rect>' +
            '</g>' +
            iconSvg +
            cornerDot +
            "</svg>";

        return {
            url: "data:image/svg+xml;charset=UTF-8," + encodeURIComponent(svg),
            scaledSize: new google.maps.Size(width, height),
            anchor: new google.maps.Point(width / 2, height - 4)
        };
    }

    function buildMarketPopupContent(markerData) {
        var name = escapeHtml(markerData.name || mt("sellerDefault"));
        var category = escapeHtml(markerData.category || mt("generalCategory"));
        var area = escapeHtml(markerData.mtaa || markerData.area || "Dar es Salaam");
        var rawPrice = markerData.price > 0 ? formatFullPrice(markerData.price) : "";
        if (rawPrice && String(markerData.priceMode || "").toUpperCase() === "STARTING_FROM") {
            rawPrice = mt("fromPrefix") + rawPrice;
        }
        var priceStr = escapeHtml(rawPrice);

        /*
         * STEP 5: Thorough photo field extraction for product/shop popup cards
         */
        var photos = [];
        if (Array.isArray(markerData.fullImageUrls) && markerData.fullImageUrls.length > 0) {
            photos = markerData.fullImageUrls.filter(function(u) { return u && String(u).trim().length > 0; });
        } else if (Array.isArray(markerData.images) && markerData.images.length > 0) {
            photos = markerData.images.filter(function(u) { return u && String(u).trim().length > 0; });
        } else if (markerData.imageUrl && String(markerData.imageUrl).trim().length > 0) {
            photos = [markerData.imageUrl];
        } else if (markerData.coverImage && String(markerData.coverImage).trim().length > 0) {
            photos = [markerData.coverImage];
        } else if (markerData.image && String(markerData.image).trim().length > 0) {
            photos = [markerData.image];
        }
        var imgUrl = photos.length > 0 ? resolveMediaUrl(photos[0]) : "";

        var kindLabel = markerData.type === "ITEM" ? mt("kindItem") : (markerData.type === "FUNDI" ? mt("kindFundi") : mt("kindShop"));
        var kindGlyph = markerData.type === "ITEM" ? "🛋️" : (markerData.type === "FUNDI" ? "🛠️" : "🏪");

        var badges = '<span class="market-popup-badge is-kind">' + escapeHtml(kindLabel) + "</span>";
        if (markerData.supplyType) {
            var st = String(markerData.supplyType).toUpperCase();
            var stLabel = st === "CUSTOM_FUNDI" ? mt("customFundi") : (st === "USED_MOVING_OUT" ? mt("usedMovingOut") : mt("readyMade"));
            badges += '<span class="market-popup-badge is-kind">' + escapeHtml(stLabel) + "</span>";
        }
        if (markerData.verified) {
            var vLabel = markerData.physicalLocationVerified ? mt("physicalVerified") : mt("legendVerified");
            badges += '<span class="market-popup-badge is-verified">✔ ' + escapeHtml(vLabel) + "</span>";
        }
        if (markerData.boosted) {
            badges += '<span class="market-popup-badge is-boosted">★ ' + escapeHtml(mt("legendSponsored")) + "</span>";
        }

        var imageHtml = imgUrl
            ? '<div class="market-popup-image-box">' +
              '<img src="' + escapeHtml(imgUrl) + '" class="market-popup-image" style="width:100%;height:100%;object-fit:cover;" onerror="if(window.roomifyRetryImg){window.roomifyRetryImg(this, true);}else{this.parentElement.style.display=\'none\';}" />' +
              "</div>"
            : "";

        var priceHtml = priceStr
            ? '<div class="market-popup-price-row">' +
              '<div><div class="market-popup-price-label">' + escapeHtml(mt("priceLabel")) + '</div><div class="market-popup-price">' + priceStr + "</div></div>" +
              (String(markerData.priceMode || "").toUpperCase() === "NEGOTIABLE"
                  ? '<span class="market-popup-badge is-kind">' + escapeHtml(mt("negotiable")) + "</span>"
                  : '<span class="market-popup-badge is-kind">' + escapeHtml(category) + "</span>") +
              "</div>"
            : "";

        var rawWa = markerData.whatsappPhone || markerData.contactPhone || "";
        var cleanWa = String(rawWa).replace(/[^0-9]/g, "");
        if (cleanWa.indexOf("0") === 0 && cleanWa.length >= 10) cleanWa = "255" + cleanWa.slice(1);
        var contactHtml = "";
        if (cleanWa || markerData.contactPhone) {
            contactHtml = '<div style="display:flex;gap:6px;margin-top:6px;">';
            if (cleanWa) {
                contactHtml += '<a href="https://wa.me/' + escapeHtml(cleanWa) + '" target="_blank" rel="noopener noreferrer" style="flex:1;text-align:center;text-decoration:none;background:#25D366;color:#FFFFFF;border-radius:10px;padding:7px 8px;font-size:11.5px;font-weight:800;">' + escapeHtml(mt("whatsapp")) + '</a>';
            }
            if (markerData.contactPhone) {
                contactHtml += '<a href="tel:' + escapeHtml(markerData.contactPhone) + '" style="flex:1;text-align:center;text-decoration:none;border:1px solid #142170;color:#142170;border-radius:10px;padding:7px 8px;font-size:11.5px;font-weight:800;">' + escapeHtml(mt("callNow")) + '</a>';
            }
            contactHtml += '</div>';
        }

        /*
         * STEP 2: Navigate button opening external Google Maps
         */
        var lat = Number(markerData.latitude) || 0;
        var lng = Number(markerData.longitude) || 0;
        var navHtml = (lat !== 0 && lng !== 0)
            ? '<a href="https://www.google.com/maps/dir/?api=1&destination=' + lat + ',' + lng + '" target="_blank" rel="noopener noreferrer" style="display:flex;align-items:center;justify-content:center;gap:6px;width:100%;height:38px;padding:0 12px;margin-top:6px;border:1.5px solid #142170;border-radius:12px;background:#EEF2FF;color:#142170;font-family:inherit;font-size:12.5px;font-weight:800;text-decoration:none;box-sizing:border-box;">' +
              '<svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round"><polygon points="3 11 22 2 13 21 11 13 3 11"></polygon></svg>' +
              '<span>' + escapeHtml(mt("navigateLabel")) + '</span>' +
              '</a>'
            : '';

        return (
            '<div class="market-popup-wrapper" onclick="event.stopPropagation();">' +
            '<div class="market-popup">' +
            '<div class="market-popup-header">' +
            '<div class="market-popup-icon">' + kindGlyph + "</div>" +
            '<div style="flex:1;min-width:0;">' +
            '<div class="market-popup-type">' + category + "</div>" +
            '<div class="market-popup-title" title="' + name + '">' + name + "</div>" +
            "</div>" +
            /* STEP 1: Crisp SVG close icon */
            '<button class="market-popup-close" data-market-close-popup="true" title="Close"><svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round"><line x1="18" y1="6" x2="6" y2="18"></line><line x1="6" y1="6" x2="18" y2="18"></line></svg></button>' +
            "</div>" +
            imageHtml +
            '<div class="market-popup-location">📍 <span>' + area + "</span></div>" +
            '<div class="market-popup-badges">' + badges + "</div>" +
            priceHtml +
            contactHtml +
            navHtml +
            '<button class="market-popup-button" style="margin-top:8px;" onclick="window.marketOnMarkerClick(\'' +
            escapeHtml(markerData.id) +
            "', '" +
            escapeHtml(markerData.type) +
            "', '" +
            (markerData.shopId || "") +
            "', event);\">" +
            escapeHtml(mt("viewDetails")) +
            "</button>" +
            "</div>" +
            "</div>"
        );
    }

    window.marketOnMarkerClick = function (id, type, shopId, event) {
        if (event) {
            event.preventDefault();
            event.stopPropagation();
        }
        if (window.marketInfoOverlay) window.marketInfoOverlay.hide();
        var customEvent = new CustomEvent("marketMarkerClicked", {
            detail: JSON.stringify({ id: id, type: type, shopId: shopId })
        });
        document.dispatchEvent(customEvent);
    };

    window.marketUpdateMarkers = function (markersJson) {
        window.marketClearMarkers();

        if (!window.marketMap && window.google && window.google.maps) {
            window.marketCreateMap();
        }
        if (!window.marketMap) return;

        try {
            var items = typeof markersJson === "string" ? JSON.parse(markersJson) : markersJson;
            if (!Array.isArray(items)) return;

            var bounds = new google.maps.LatLngBounds();
            var validCount = 0;

            items.forEach(function (item) {
                if (!item || !isFinite(item.latitude) || !isFinite(item.longitude) || item.latitude === 0) return;

                var pos = { lat: Number(item.latitude), lng: Number(item.longitude) };
                bounds.extend(pos);
                validCount++;

                var marker = new google.maps.Marker({
                    position: pos,
                    map: window.marketMap,
                    title: item.name || "Market Location",
                    icon: createMarketPriceIcon(item, false, false),
                    optimized: false
                });

                marker.addListener("mouseover", function () {
                    cancelMarketHoverHide();
                    marker.setIcon(createMarketPriceIcon(item, window.marketSelectedMarkerId === item.id, true));
                    marker.setZIndex(850);
                    if (!window.marketSelectedMarkerId) {
                        if (!window.marketInfoOverlay && window.google && window.google.maps) {
                            window.marketInfoOverlay = new MarketInfoOverlay();
                            window.marketInfoOverlay.setMap(window.marketMap);
                        }
                        if (window.marketInfoOverlay) {
                            window.marketInfoOverlay.setContent(buildMarketPopupContent(item));
                            window.marketInfoOverlay.setPosition(marker.getPosition());
                            window.marketInfoOverlay.show(true);
                        }
                    }
                });

                marker.addListener("mouseout", function () {
                    marker.setIcon(createMarketPriceIcon(item, window.marketSelectedMarkerId === item.id, false));
                    marker.setZIndex(120);
                    if (!window.marketSelectedMarkerId) {
                        scheduleMarketHoverHide();
                    }
                });

                marker.addListener("click", function () {
                    cancelMarketHoverHide();
                    window.marketSelectedMarkerId = item.id;
                    marker.setIcon(createMarketPriceIcon(item, true, false));
                    marker.setZIndex(950);
                    if (!window.marketInfoOverlay && window.google && window.google.maps) {
                        window.marketInfoOverlay = new MarketInfoOverlay();
                        window.marketInfoOverlay.setMap(window.marketMap);
                    }
                    if (window.marketInfoOverlay) {
                        window.marketInfoOverlay.setContent(buildMarketPopupContent(item));
                        window.marketInfoOverlay.setPosition(marker.getPosition());
                        window.marketInfoOverlay.show(false);
                    }
                });

                window.marketMarkers.push({ marker: marker, data: item });
            });

            if (validCount > 0 && window.marketMap) {
                window.marketMap.fitBounds(bounds);
                if (validCount === 1) {
                    window.marketMap.setZoom(15);
                }
            } else if (window.marketMap && !window.marketUserLocationMarker) {
                window.marketMap.setCenter({ lat: -6.7924, lng: 39.2083 });
                window.marketMap.setZoom(12);
            }
        } catch (e) {
            console.warn("[MARKET MAP] Error parsing market markers:", e);
        }
    };

    window.marketSetUserLocation = function (lat, lng, radiusKm) {
        if (!window.marketMap || !isFinite(lat) || !isFinite(lng)) return;
        var pos = { lat: Number(lat), lng: Number(lng) };

        if (window.marketUserLocationMarker) {
            window.marketUserLocationMarker.setPosition(pos);
            window.marketUserLocationMarker.setMap(window.marketMap);
        } else {
            var svg =
                '<svg xmlns="http://www.w3.org/2000/svg" width="48" height="48" viewBox="0 0 48 48">' +
                '<circle cx="24" cy="24" r="18" fill="rgba(217, 119, 6, 0.2)"/>' +
                '<circle cx="24" cy="24" r="10" fill="#D97706" stroke="#FFFFFF" stroke-width="3"/>' +
                "</svg>";

            window.marketUserLocationMarker = new google.maps.Marker({
                position: pos,
                map: window.marketMap,
                title: "My Location",
                icon: {
                    url: "data:image/svg+xml;charset=UTF-8," + encodeURIComponent(svg),
                    scaledSize: new google.maps.Size(48, 48),
                    anchor: new google.maps.Point(24, 24)
                },
                zIndex: 9999
            });
        }

        var radiusMeters = (Number(radiusKm) || 5) * 1000;
        if (window.marketUserRadiusCircle) {
            window.marketUserRadiusCircle.setCenter(pos);
            window.marketUserRadiusCircle.setRadius(radiusMeters);
            window.marketUserRadiusCircle.setMap(window.marketMap);
        } else {
            window.marketUserRadiusCircle = new google.maps.Circle({
                map: window.marketMap,
                center: pos,
                radius: radiusMeters,
                fillColor: "#D97706",
                fillOpacity: 0.12,
                strokeColor: "#D97706",
                strokeOpacity: 0.7,
                strokeWeight: 2
            });
        }
    };

    window.marketClearUserLocation = function () {
        if (window.marketUserLocationMarker) {
            window.marketUserLocationMarker.setMap(null);
            window.marketUserLocationMarker = null;
        }
        if (window.marketUserRadiusCircle) {
            window.marketUserRadiusCircle.setMap(null);
            window.marketUserRadiusCircle = null;
        }
    };

    console.log("[MARKET MAP] market-map.js loaded - Independent Market Map Engine");
})();
