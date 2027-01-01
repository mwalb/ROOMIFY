(function () {

    "use strict";

    /*
     * ============================================================
     * ROOMIFY GOOGLE MAP STATE
     * ============================================================
     */

    window.roomifyMap = null;
    window.roomifyMarkers = [];
    window.roomifyInfoOverlay = null;
    window.roomifySelectedRoomId = null;
    window.roomifyPopupPinned = false;
    window.roomifyViewedRoomIds = new Set();
    window.roomifySavedRoomIds = new Set();
    window.roomifyMarkerClusterer = null;

    /*
     * Automatic image retry helper for map popups & thumbnails.
     * Self-heals transient net::ERR_NETWORK_CHANGED or cold-start glitches up to 3 times
     * with cache-busting query params, and retries automatically on browser 'online' events.
     */
    window.roomifyRetryImg = function (imgEl, hideParentOnFinalFail) {
        if (!imgEl) return;
        var baseUrl = imgEl.getAttribute("data-base-src") || imgEl.getAttribute("src") || "";
        if (!baseUrl) return;
        if (!imgEl.getAttribute("data-base-src")) {
            imgEl.setAttribute("data-base-src", baseUrl);
        }
        var attempt = parseInt(imgEl.getAttribute("data-retry-count") || "0", 10);
        if (attempt < 3) {
            attempt += 1;
            imgEl.setAttribute("data-retry-count", String(attempt));
            var delayMs = attempt === 1 ? 1200 : (attempt === 2 ? 2500 : 4500);
            setTimeout(function () {
                if (!imgEl.isConnected) return;
                var sep = baseUrl.indexOf("?") >= 0 ? "&" : "?";
                imgEl.src = baseUrl + sep + "_imgRetry=" + attempt + "_" + Date.now();
            }, delayMs);
        } else {
            imgEl.setAttribute("data-failed-final", "1");
            if (hideParentOnFinalFail && imgEl.parentElement) {
                imgEl.parentElement.style.display = "none";
            } else {
                imgEl.style.display = "none";
                if (imgEl.nextElementSibling) {
                    imgEl.nextElementSibling.style.display = "flex";
                }
            }
        }
    };

    window.addEventListener("online", function () {
        var failedImgs = document.querySelectorAll("img[data-failed-final='1']");
        failedImgs.forEach(function (imgEl) {
            var baseUrl = imgEl.getAttribute("data-base-src");
            if (!baseUrl) return;
            imgEl.removeAttribute("data-failed-final");
            imgEl.setAttribute("data-retry-count", "0");
            imgEl.style.display = "";
            if (imgEl.parentElement && imgEl.parentElement.style.display === "none") {
                imgEl.parentElement.style.display = "";
            }
            if (imgEl.nextElementSibling && imgEl.nextElementSibling.style.display === "flex") {
                imgEl.nextElementSibling.style.display = "none";
            }
            var sep = baseUrl.indexOf("?") >= 0 ? "&" : "?";
            imgEl.src = baseUrl + sep + "_imgRetry=online_" + Date.now();
        });
    });

    /*
     * Keep the complete room dataset.
     *
     * Search works against this list and then rebuilds the
     * displayed markers.
     */
    window.roomifyAllRooms = [];
    window.roomifyMasterRooms = [];
    window.roomifyAreaSuggestions = [];

    window.roomifySearchQuery = "";

    function getBackendBaseUrl() {
        if (window.roomifyApiBaseUrlOverride) {
            return window.roomifyApiBaseUrlOverride;
        }
        if (window.roomifyApiBaseUrl) {
            return window.roomifyApiBaseUrl;
        }
        if (window.location.hostname === 'localhost' || window.location.hostname === '127.0.0.1') {
            return 'http://' + window.location.hostname + ':8080';
        }
        return window.roomifyRemoteApiBaseUrl || 'https://roomify-api3.fly.dev';
    }

    function resolveMediaUrl(url) {
        if (!url) return '';
        var clean = String(url).trim()
            .replace(/^https?:\/\/(localhost|127\.0\.0\.1|\[::1\]|10\.\d+\.\d+\.\d+|172\.(1[6-9]|2\d|3[01])\.\d+\.\d+|192\.168\.\d+\.\d+)(:\d+)?/i, '')
            .replace(/^(localhost|127\.0\.0\.1|\[::1\]|10\.\d+\.\d+\.\d+|172\.(1[6-9]|2\d|3[01])\.\d+\.\d+|192\.168\.\d+\.\d+):\d+/i, '')
            .replace(/^https?:\/\/(roomify-api3|roomifytz-api3|roomifytz-api|roomify-api)\.fly\.dev(?=\/uploads\/)/i, '');
        if (clean.startsWith('http://') || clean.startsWith('https://') || clean.startsWith('data:') || clean.startsWith('blob:')) {
            return clean;
        }
        var mediaBase = String(getBackendBaseUrl() || '').replace(/\/+$/, '');
        if (!clean.startsWith('/')) {
            clean = '/' + clean;
        }
        return mediaBase + clean;
    }

    function deriveAreaSuggestionsFromRooms() {
        if (!window.roomifyAllRooms || window.roomifyAllRooms.length === 0) return;
        var areas = new Set();
        window.roomifyAllRooms.forEach(function(room) {
            if (!room) return;
            var addr = room.address || room.city || room.areaName || room.location || "";
            if (addr) {
                var clean = String(addr).replace(/^Coordinates:\s*[-\d.,\s]+/i, '').trim();
                var isRawCoords = /^-?\d+(\.\d+)?,[\s]*-?\d+(\.\d+)?$/.test(clean);
                if (!isRawCoords && clean) {
                    var parts = clean.split(",");
                    if (parts.length > 0 && parts[0].trim()) {
                        areas.add(parts[0].trim());
                    }
                }
            }
        });
        if (areas.size > 0) {
            window.roomifyAreaSuggestions = Array.from(areas);
            console.log("Roomify: Derived " + window.roomifyAreaSuggestions.length + " real area suggestions from loaded rooms");
        }
    }

    function fetchAreaSuggestions() {
        var url = getBackendBaseUrl() + '/api/rooms/areas';
        fetch(url)
            .then(function(response) {
                if (!response.ok) {
                    throw new Error("HTTP " + response.status);
                }
                var contentType = response.headers.get("content-type");
                if (!contentType || !contentType.includes("application/json")) {
                    throw new Error("Response is not JSON");
                }
                return response.json();
            })
            .then(function(data) {
                if (Array.isArray(data) && data.length > 0) {
                    window.roomifyAreaSuggestions = data;
                    console.log("Roomify: Fetched " + window.roomifyAreaSuggestions.length + " area suggestions");
                } else {
                    deriveAreaSuggestionsFromRooms();
                }
            })
            .catch(function(err) {
                console.warn("Roomify: Could not fetch area suggestions from backend, deriving from rooms:", err.message);
                deriveAreaSuggestionsFromRooms();
            });
    }

    /*
     * ============================================================
     * ROOMIFY COLORS
     * ============================================================
     */

    var ROOMIFY_BLUE_START = "#1A237E";
    var ROOMIFY_BLUE_END = "#3949AB";
    var ROOMIFY_BLUE = "#3949AB";
    var ROOMIFY_SELECTED_ORANGE = "#D97706";
    var ROOMIFY_WHITE = "#FFFFFF";
    var ROOMIFY_WHITE_90 = "rgba(255,255,255,0.90)";
    var ROOMIFY_WHITE_80 = "rgba(255,255,255,0.80)";
    var ROOMIFY_WHITE_70 = "rgba(255,255,255,0.70)";
    var ROOMIFY_WHITE_55 = "rgba(255,255,255,0.55)";
    var ROOMIFY_WHITE_25 = "rgba(255,255,255,0.25)";
    var ROOMIFY_GREEN = "#16A34A";
    var ROOMIFY_YELLOW = "#FACC15";
    var ROOMIFY_RED = "#DC2626";
    var ROOMIFY_ORANGE = "#D97706";
    var ROOMIFY_VIEWED_GRAY = "#16A34A";
    var ROOMIFY_SAVED_PINK = "#E91E63";


    /*
     * ============================================================
     * MAP STYLES
     * ============================================================
     */

    var MAP_STYLE_DETAILED = [
        { "featureType": "all", "elementType": "labels.text.fill", "stylers": [{ "color": "#616161" }] },
        { "featureType": "poi", "elementType": "labels.icon", "stylers": [{ "saturation": -100 }, { "lightness": 10 }] },
        { "featureType": "poi", "elementType": "labels.text.fill", "stylers": [{ "color": "#616161" }] },
        { "featureType": "road", "elementType": "all", "stylers": [{ "saturation": -50 }] }
    ];


    /*
     * ============================================================
     * SHOW MAP & SIDEBAR VISIBILITY
     * ============================================================
     */

    window.roomifyIsMapPage = false;

    function isMobileViewport() {
        return window.innerWidth < 840;
    }

    function ensureRoomifyOverlayContainers() {
        var container = document.getElementById("google-map-container");
        if (!container) return null;

        var mobileHeader = document.getElementById("roomify-mobile-header");
        var row1 = document.getElementById("roomify-mobile-header-row1");
        var row2 = document.getElementById("roomify-mobile-header-row2");
        if (!mobileHeader) {
            mobileHeader = document.createElement("div");
            mobileHeader.id = "roomify-mobile-header";
            mobileHeader.style.cssText =
                "position:fixed;top:0;left:0;right:0;z-index:10002;display:none;flex-direction:column;pointer-events:none;";

            row1 = document.createElement("div");
            row1.id = "roomify-mobile-header-row1";
            row1.style.cssText =
                "position:relative;z-index:2;display:flex;align-items:center;gap:8px;" +
                "padding:max(12px, env(safe-area-inset-top, 0px)) calc(12px + env(safe-area-inset-right, 0px)) 0 calc(12px + env(safe-area-inset-left, 0px));" +
                "width:100%;box-sizing:border-box;pointer-events:none;";

            row2 = document.createElement("div");
            row2.id = "roomify-mobile-header-row2";
            row2.style.cssText =
                "position:relative;z-index:1;margin-top:8px;" +
                "padding-right:calc(12px + env(safe-area-inset-right, 0px));" +
                "padding-left:calc(12px + env(safe-area-inset-left, 0px));" +
                "display:flex;justify-content:flex-end;width:100%;box-sizing:border-box;pointer-events:none;";

            mobileHeader.appendChild(row1);
            mobileHeader.appendChild(row2);
            container.appendChild(mobileHeader);
        } else {
            row1 = document.getElementById("roomify-mobile-header-row1");
            row2 = document.getElementById("roomify-mobile-header-row2");
        }

        var desktopSearchSlot = document.getElementById("roomify-desktop-search-slot");
        if (!desktopSearchSlot) {
            desktopSearchSlot = document.createElement("div");
            desktopSearchSlot.id = "roomify-desktop-search-slot";
            desktopSearchSlot.style.cssText =
                "position:absolute;top:14px;left:14px;right:196px;z-index:10001;" +
                "display:none;justify-content:center;pointer-events:none;";
            container.appendChild(desktopSearchSlot);
        }

        return {
            container: container,
            mobileHeader: mobileHeader,
            row1: row1,
            row2: row2,
            desktopSearchSlot: desktopSearchSlot
        };
    }

    function syncRoomifyResponsiveControls() {
        var isSmall = isMobileViewport();
        var onMap = !!window.roomifyIsMapPage;
        var slots = ensureRoomifyOverlayContainers();
        var menuControl = document.getElementById("roomify-menu-button");
        var searchControl = window.roomifySearchControlEl || document.getElementById("roomify-search-control");
        var searchCount = document.getElementById("roomify-search-count");
        var topRightControls = document.getElementById("roomify-top-right-controls");
        var layersBtn = document.getElementById("roomify-layers-control");
        var fsBtn = document.getElementById("roomify-fullscreen-control");
        var nearBtn = document.getElementById("roomify-mobile-near-me-btn");
        var hasRoutePanel = !!document.getElementById("roomify-native-route-card");

        if (window.roomifyMap && window.google && window.google.maps && window._roomifyLastIsSmall !== isSmall) {
            window._roomifyLastIsSmall = isSmall;
            window.roomifyMap.setOptions({
                zoomControl: !isSmall,
                fullscreenControl: !isSmall,
                streetViewControl: false,
                mapTypeControl: false,
                keyboardShortcuts: !isSmall
            });
        }

        if (!onMap) {
            if (slots) {
                slots.mobileHeader.style.display = "none";
                slots.desktopSearchSlot.style.display = "none";
            }
            if (menuControl) {
                menuControl.style.display = "none";
                menuControl.classList.remove("visible");
            }
            if (searchControl) searchControl.style.display = "none";
            if (searchCount) searchCount.style.display = "none";
            if (topRightControls) topRightControls.style.display = "none";
            if (nearBtn) nearBtn.style.display = "none";
            return;
        }

        if (isSmall) {
            if (slots && slots.row1) {
                if (menuControl && menuControl.parentNode !== slots.row1) {
                    slots.row1.insertBefore(menuControl, slots.row1.firstChild);
                }
                if (searchControl && searchControl.parentNode !== slots.row1) {
                    slots.row1.appendChild(searchControl);
                }
            }
            if (slots && slots.row2 && layersBtn && layersBtn.parentNode !== slots.row2) {
                slots.row2.appendChild(layersBtn);
            }
            if (slots) {
                slots.mobileHeader.style.display = "flex";
                slots.desktopSearchSlot.style.display = "none";
            }
            if (menuControl) {
                menuControl.style.display = "flex";
                menuControl.classList.add("visible");
            }
            if (searchControl) searchControl.style.display = "flex";
            if (searchCount) searchCount.style.display = "none";
            if (topRightControls) topRightControls.style.display = "none";
            if (fsBtn) fsBtn.style.display = "none";
            if (nearBtn) nearBtn.style.display = hasRoutePanel ? "none" : "flex";
        } else {
            if (slots && slots.desktopSearchSlot && searchControl && searchControl.parentNode !== slots.desktopSearchSlot) {
                slots.desktopSearchSlot.appendChild(searchControl);
            }
            if (topRightControls && layersBtn && layersBtn.parentNode !== topRightControls) {
                if (fsBtn && fsBtn.parentNode === topRightControls) {
                    topRightControls.insertBefore(layersBtn, fsBtn);
                } else {
                    topRightControls.appendChild(layersBtn);
                }
            }
            if (slots) {
                slots.mobileHeader.style.display = "none";
                slots.desktopSearchSlot.style.display = "flex";
            }
            if (menuControl) {
                menuControl.style.display = "none";
                menuControl.classList.remove("visible");
            }
            if (searchControl) searchControl.style.display = "flex";
            if (searchCount) searchCount.style.display = "block";
            if (topRightControls) topRightControls.style.display = "flex";
            if (fsBtn) fsBtn.style.display = "flex";
            if (nearBtn) nearBtn.style.display = "none";
        }
    }

    function updateSidebarVisibility() {
        var sidebar = document.getElementById("roomify-sidebar");
        var backdrop = document.getElementById("roomify-sidebar-backdrop");
        var isSmall = isMobileViewport();

        if (!window.roomifyIsMapPage) {
            if (sidebar) {
                sidebar.classList.remove("map-active");
                sidebar.classList.remove("open");
                sidebar.classList.add("user-closed");
                sidebar.style.display = "none";
                sidebar.style.visibility = "hidden";
                sidebar.style.pointerEvents = "none";
            }
            if (backdrop) {
                backdrop.classList.remove("open");
            }
            syncRoomifyResponsiveControls();
            return;
        }

        // On Map Page
        if (sidebar) {
            sidebar.classList.add("map-active");
            sidebar.style.display = "flex";
            if (isSmall) {
                if (sidebar.classList.contains("open")) {
                    sidebar.style.visibility = "visible";
                    sidebar.style.pointerEvents = "auto";
                    if (backdrop) backdrop.classList.add("open");
                } else {
                    sidebar.style.visibility = "hidden";
                    sidebar.style.pointerEvents = "none";
                    if (backdrop) backdrop.classList.remove("open");
                }
            } else {
                sidebar.style.visibility = "visible";
                sidebar.style.pointerEvents = "auto";
                sidebar.classList.remove("open");
                sidebar.classList.remove("user-closed");
                if (backdrop) {
                    backdrop.classList.remove("open");
                }
            }
        }

        syncRoomifyResponsiveControls();
    }

    function registerMapResizeListenerOnce() {
        if (window.roomifyMapResizeListenerBound) return;
        window.roomifyMapResizeListenerBound = true;
        window.addEventListener('resize', function() {
            var isSmall = isMobileViewport();
            var compose = document.getElementById("ComposeTarget");
            var map = document.getElementById("google-map-container");

            if (window.roomifyIsMapPage) {
                if (map && map.classList.contains("map-mode")) {
                    map.style.left = isSmall ? "0px" : "400px";
                    map.style.width = isSmall ? "100vw" : "calc(100vw - 400px)";
                    map.style.height = "100dvh";
                }
            } else {
                if (compose) {
                    compose.style.left = "0px";
                    compose.style.right = "0px";
                    compose.style.width = "100%";
                }
            }
            updateSidebarVisibility();
            window.roomifyResizeMap();
        });

        // Close mobile left drawer cleanly on Escape key
        document.addEventListener("keydown", function(e) {
            if (e && e.key === "Escape" && isMobileViewport()) {
                var sidebar = document.getElementById("roomify-sidebar");
                if (sidebar && sidebar.classList.contains("open")) {
                    closeSidebar();
                }
            }
        });

        // Collapse mobile sidebar if user switches tab or navigates away
        var collapseOnLeave = function() {
            var sidebar = document.getElementById("roomify-sidebar");
            var backdrop = document.getElementById("roomify-sidebar-backdrop");
            if (sidebar && isMobileViewport()) {
                sidebar.classList.remove("open");
                sidebar.classList.add("user-closed");
            }
            if (backdrop) {
                backdrop.classList.remove("open");
            }
        };
        window.addEventListener("pagehide", collapseOnLeave);
        document.addEventListener("visibilitychange", function() {
            if (document.hidden) collapseOnLeave();
        });
    }

    window.roomifyShowMap = function () {
        console.log("[ROOMIFY MAP] SHOW MAP START (Native JS Mode - Compose Overlay Disabled)");
        window.roomifyIsMapPage = true;
        registerMapResizeListenerOnce();

        var map = document.getElementById("google-map-container");
        var compose = document.getElementById("ComposeTarget");
        var isSmallScreen = isMobileViewport();

        // 1. Completely hide and disable ComposeTarget so WebGL never conflicts with Google Maps JS
        if (compose) {
            compose.classList.add("map-mode");
            compose.style.visibility = "hidden";
            compose.style.opacity = "0";
            compose.style.pointerEvents = "none";
            compose.style.zIndex = "-1";
        }

        // 2. Show Native Google Map container at full viewport height on mobile
        if (map) {
            map.classList.add("map-mode");
            map.style.display = "block";
            map.style.visibility = "visible";
            map.style.opacity = "1";
            map.style.pointerEvents = "auto";
            map.style.zIndex = "9999";
            map.style.left = isSmallScreen ? "0px" : "400px";
            map.style.width = isSmallScreen ? "100vw" : "calc(100vw - 400px)";
            map.style.height = "100dvh";
            setTimeout(function() {
                if (typeof showLocationConsentPrompt === "function") {
                    showLocationConsentPrompt();
                }
            }, 300);
        } else {
            console.error("[ROOMIFY MAP] map container NOT FOUND");
        }

        // Start closed on small screens so the map & markers are unobstructed until hamburger tap
        var existingSidebar = document.getElementById("roomify-sidebar");
        if (existingSidebar) {
            if (isSmallScreen) {
                existingSidebar.classList.remove("open");
                existingSidebar.classList.add("user-closed");
            } else {
                existingSidebar.classList.remove("user-closed");
            }
        }

        updateSidebarVisibility();

        // Ensure map instance exists if Google Maps SDK is already loaded
        if (!window.roomifyMap && window.google && window.google.maps && typeof window.roomifyCreateMap === "function") {
            window.roomifyCreateMap();
        }

        setTimeout(function () {
            if (window.roomifyMap && window.google && window.google.maps) {
                google.maps.event.trigger(window.roomifyMap, "resize");
            }
        }, 50);

        setTimeout(function () {
            if (window.roomifyMap && window.google && window.google.maps) {
                google.maps.event.trigger(window.roomifyMap, "resize");
            }
        }, 250);
    };

    window.roomifyResizeMap = function () {
        if (
            window.roomifyMap &&
            window.google &&
            window.google.maps
        ) {
            google.maps.event.trigger(window.roomifyMap, "resize");
        }
    };


    /*
     * ============================================================
     * MAP VISIBILITY CONTROL - EXPOSED FOR KOTLIN
     * ============================================================
     */

    window.roomifyHideMap = function() {
        console.log("[ROOMIFY MAP] HIDE MAP (Restoring Compose Canvas)");
        window.roomifyIsMapPage = false;

        var map = document.getElementById("google-map-container");
        var compose = document.getElementById("ComposeTarget");
        var sidebar = document.getElementById("roomify-sidebar");
        var backdrop = document.getElementById("roomify-sidebar-backdrop");

        if (window.roomifyInfoOverlay) {
            try { window.roomifyInfoOverlay.hide(); } catch (e) {}
        }
        window.roomifyPopupPinned = false;

        if (sidebar) {
            sidebar.classList.remove("open");
            sidebar.classList.remove("map-active");
            sidebar.classList.add("user-closed");
            sidebar.style.display = "none";
            sidebar.style.visibility = "hidden";
            sidebar.style.pointerEvents = "none";
        }
        if (backdrop) {
            backdrop.classList.remove("open");
        }

        if (map) {
            map.classList.remove("map-mode");
            map.style.display = "none";
            map.style.visibility = "hidden";
            map.style.opacity = "0";
            map.style.pointerEvents = "none";
            map.style.zIndex = "-1";
            console.log("[ROOMIFY MAP] map hidden");
        }

        if (compose) {
            compose.classList.remove("map-mode");
            compose.style.left = "0";
            compose.style.right = "0";
            compose.style.width = "100%";
            compose.style.visibility = "visible";
            compose.style.opacity = "1";
            compose.style.pointerEvents = "auto";
            compose.style.zIndex = "10";
            compose.style.background = "#E8EEF7";
            compose.style.backgroundColor = "#E8EEF7";
            console.log("[ROOMIFY MAP] ComposeTarget restored to full width");
        }

        updateSidebarVisibility();
    };

    window.roomifyShowMapDirect = function() {
        console.log("[ROOMIFY MAP] SHOW MAP DIRECT");
        window.roomifyShowMap();
    };


    /*
     * ============================================================
     * SEARCH / SIDEBAR STYLES
     * ============================================================
     */

    function injectRoomifyControlStyles() {

        if (
            document.getElementById(
                "roomify-map-control-styles"
            )
        ) {
            return;
        }

        var style =
            document.createElement("style");

        style.id =
            "roomify-map-control-styles";

        style.textContent = `

            .roomify-search-control {
                display: flex;
                align-items: center;
                width: 100%;
                max-width: 520px;
                height: 48px;
                margin-top: 0;
                background: rgba(255, 255, 255, 0.96);
                border-radius: 18px;
                box-shadow: 0 3px 12px rgba(0,0,0,0.15);
                border: 1px solid #BDBDBD;
                position: relative;
                pointer-events: auto;
            }

            .pac-container {
                z-index: 40000 !important;
                border-radius: 12px !important;
                box-shadow: 0 12px 28px rgba(20, 33, 112, 0.18) !important;
                border: 1px solid #D5E0F0 !important;
                font-family: 'Inter', Arial, sans-serif !important;
            }

            .roomify-autocomplete-dropdown {
                position: absolute;
                top: calc(100% + 4px);
                left: 0;
                right: 0;
                background: #FFFFFF;
                border-radius: 16px;
                box-shadow: 0 14px 36px rgba(20, 33, 112, 0.18), 0 2px 8px rgba(15, 23, 42, 0.08);
                border: 1px solid #D5E0F0;
                z-index: 10002;
                max-height: 390px;
                overflow-y: auto;
                display: none;
                padding: 6px 0;
                font-family: 'Inter', Arial, sans-serif;
            }

            .roomify-ac-section {
                padding: 8px 16px 4px 16px;
                font-size: 10px;
                font-weight: 800;
                text-transform: uppercase;
                letter-spacing: 0.7px;
                color: #64748B;
                background: #F8FAFC;
                border-top: 1px solid #EEF2F6;
                border-bottom: 1px solid #EEF2F6;
                display: flex;
                align-items: center;
                justify-content: space-between;
            }

            .roomify-ac-section:first-child {
                border-top: none;
                margin-top: -6px;
                padding-top: 10px;
            }

            .roomify-autocomplete-item {
                padding: 10px 14px;
                cursor: pointer;
                border-bottom: 1px solid #F1F5F9;
                color: #0F172A;
                font-weight: 500;
                display: flex;
                align-items: center;
                gap: 11px;
                transition: background-color 0.12s ease;
            }

            .roomify-autocomplete-item:hover,
            .roomify-autocomplete-item.ac-active {
                background: #EEF2FF;
            }

            .roomify-autocomplete-item:last-child {
                border-bottom: none;
            }

            .roomify-ac-icon {
                width: 32px;
                height: 32px;
                border-radius: 10px;
                display: flex;
                align-items: center;
                justify-content: center;
                font-size: 15px;
                flex-shrink: 0;
                background: #F1F5F9;
            }

            .roomify-ac-icon.is-area {
                background: #EEF2FF;
            }

            .roomify-ac-icon.is-related {
                background: #FEF3C7;
            }

            .roomify-ac-icon.is-property {
                background: #DCFCE7;
            }

            .roomify-ac-icon.is-google {
                background: #E0F2FE;
            }

            .roomify-ac-body {
                display: flex;
                flex-direction: column;
                min-width: 0;
                flex: 1;
            }

            .roomify-ac-title {
                font-size: 13.5px;
                font-weight: 700;
                color: #0F172A;
                white-space: nowrap;
                overflow: hidden;
                text-overflow: ellipsis;
                line-height: 1.3;
            }

            .roomify-ac-subtitle {
                font-size: 11.5px;
                color: #64748B;
                white-space: nowrap;
                overflow: hidden;
                text-overflow: ellipsis;
                line-height: 1.3;
                margin-top: 1px;
            }

            .roomify-ac-match {
                color: #142170;
                background: #E0E7FF;
                border-radius: 3px;
                padding: 0 2px;
                font-weight: 800;
            }

            .roomify-ac-badges {
                display: flex;
                align-items: center;
                gap: 6px;
                flex-shrink: 0;
            }

            .roomify-ac-badge {
                font-size: 10.5px;
                font-weight: 800;
                padding: 3px 8px;
                border-radius: 999px;
                background: #DCFCE7;
                color: #166534;
                white-space: nowrap;
            }

            .roomify-ac-badge.is-tag {
                background: #F1F5F9;
                color: #475569;
                font-weight: 700;
            }

            .roomify-ac-badge.is-related {
                background: #FEF3C7;
                color: #92400E;
            }

            .roomify-search-icon {
                width: 20px;
                height: 20px;
                margin-left: 15px;
                flex-shrink: 0;
                color: #1A237E;
                opacity: 0.78;
                cursor: pointer;
            }

            .roomify-search-input {
                flex: 1;
                min-width: 0;
                height: 100%;
                border: 0;
                outline: 0;
                padding: 0 12px;
                font-family: Arial, sans-serif;
                font-size: 16px;
                color: #1A237E;
                background: transparent;
                font-weight: 600;
                white-space: nowrap;
                overflow: hidden;
                text-overflow: ellipsis;
            }

            .roomify-search-input::placeholder {
                color: #1A237E;
                opacity: 0.52;
                font-weight: 400;
            }

            .roomify-search-clear {
                width: 38px;
                height: 38px;
                flex-shrink: 0;
                margin-right: 5px;
                padding: 0;
                border: 0;
                border-radius: 50%;
                background: transparent;
                color: #1A237E;
                opacity: 0.70;
                cursor: pointer;
                font-size: 18px;
                display: none;
                align-items: center;
                justify-content: center;
            }

            .roomify-search-clear:hover {
                background: rgba(26, 35, 126, 0.08);
            }

            .roomify-menu-button {
                position: fixed !important;
                top: calc(12px + env(safe-area-inset-top, 0px)) !important;
                left: calc(12px + env(safe-area-inset-left, 0px)) !important;
                width: 44px;
                height: 44px;
                flex-shrink: 0;
                border: 1px solid #E2E8F0;
                border-radius: 12px;
                background: #FFFFFF;
                color: #1A237E;
                box-shadow: 0 4px 14px rgba(15, 23, 42, 0.16);
                cursor: pointer;
                display: none;
                align-items: center;
                justify-content: center;
                z-index: 10002 !important;
                pointer-events: auto;
                transition: transform 0.15s ease, box-shadow 0.15s ease, background 0.15s ease;
            }

            #roomify-mobile-header-row1 .roomify-menu-button {
                position: static !important;
                top: auto !important;
                left: auto !important;
                flex-shrink: 0;
                width: 44px;
                height: 44px;
                pointer-events: auto;
            }

            .roomify-menu-button:hover {
                background: #F8FAFC;
                box-shadow: 0 6px 18px rgba(15, 23, 42, 0.22);
            }

            .roomify-menu-button:active {
                transform: scale(0.95);
            }

            .roomify-top-right-controls {
                margin-top: 14px;
                margin-right: 12px;
            }

            .roomify-status-control {
                background: rgba(255, 255, 255, 0.96);
                border-radius: 13px;
                box-shadow: 0 3px 12px rgba(0,0,0,0.15);
                border: 1px solid #BDBDBD;
                height: 46px;
                padding: 0 10px;
                display: flex;
                align-items: center;
                cursor: pointer;
                font-family: Arial, sans-serif;
                font-size: 14px;
                font-weight: bold;
                color: #1A237E;
                position: relative;
                min-width: 110px;
            }

            .roomify-status-dropdown {
                position: absolute;
                top: calc(100% + 8px);
                right: 0;
                background: white;
                border-radius: 13px;
                box-shadow: 0 4px 15px rgba(0,0,0,0.2);
                border: 1px solid #E0E0E0;
                display: none;
                flex-direction: column;
                overflow: hidden;
                z-index: 10001;
                min-width: 140px;
            }

            .roomify-status-dropdown.show {
                display: flex;
            }

            .roomify-status-option {
                padding: 12px 16px;
                cursor: pointer;
                transition: background 0.15s;
                border-bottom: 1px solid #F5F5F5;
                white-space: nowrap;
                color: #444;
            }

            .roomify-status-option:last-child {
                border-bottom: 0;
            }

            .roomify-status-option:hover {
                background: #F5F5F5;
                color: #1A237E;
            }

            .roomify-status-option.active {
                background: rgba(26, 35, 126, 0.08);
                color: #1A237E;
                font-weight: 800;
            }


            /*
             * ====================================================
             * SIDEBAR
             * ====================================================
             */

            /*
             * ====================================================
             * SIDEBAR
             * ====================================================
             */

            .roomify-sidebar {
                position: fixed !important;
                top: 0 !important;
                left: 0 !important;
                width: 400px !important;
                height: 100vh !important;
                background: linear-gradient(180deg, #F0F4FC 0%, #E8EEF7 100%) !important;
                border-right: 1px solid #D5E0F0 !important;
                border-radius: 0 28px 28px 0 !important;
                overflow: hidden !important;
                z-index: 10000 !important;
                box-shadow: 10px 0 30px rgba(20,33,112,0.08);
                display: none;
                flex-direction: column;
                font-family: 'Inter', Arial, sans-serif;
                color: #0F172A;
                transform: none !important;
                transition: none !important;
                pointer-events: none;
            }

            .roomify-sidebar.map-active {
                display: flex !important;
                pointer-events: auto !important;
            }

            #google-map-container.map-mode {
                position: fixed !important;
                top: 0 !important;
                left: 400px !important;
                width: calc(100vw - 400px) !important;
                height: 100vh !important;
                margin: 0 !important;
                display: block !important;
                visibility: visible !important;
                opacity: 1 !important;
                z-index: 9999 !important;
            }

            .roomify-sidebar-header {
                padding: 45px 30px;
                background: #3F4494;
                color: white;
                position: relative;
                border-radius: 0 0 45px 0;
            }

            .roomify-sidebar-brand {
                font-size: 32px;
                font-weight: 700;
                margin-bottom: 4px;
            }

            .roomify-sidebar-tagline {
                font-size: 15px;
                opacity: 0.95;
                font-weight: 400;
            }

            .roomify-lang-toggle-wrapper {
                margin-top: 12px;
                display: inline-flex;
                align-items: center;
                background: rgba(255, 255, 255, 0.2);
                border: 1px solid rgba(255, 255, 255, 0.35);
                border-radius: 20px;
                padding: 3px;
                gap: 4px;
                user-select: none;
            }

            .roomify-lang-btn {
                display: flex;
                align-items: center;
                gap: 5px;
                padding: 4px 12px;
                border-radius: 16px;
                cursor: pointer;
                transition: all 0.2s ease;
                font-size: 12px;
                color: #ffffff;
                font-weight: 500;
            }

            .roomify-lang-btn.active {
                background: #ffffff;
                color: #1A237E;
                font-weight: 700;
                box-shadow: 0 2px 6px rgba(0, 0, 0, 0.15);
            }

            .roomify-sidebar-close {
                position: absolute;
                top: 20px;
                right: 20px;
                width: 36px;
                height: 36px;
                border-radius: 50%;
                background: rgba(255, 255, 255, 0.2);
                color: white;
                display: none;
                align-items: center;
                justify-content: center;
                cursor: pointer;
                transition: background 0.2s ease;
            }
            .roomify-sidebar-close:hover {
                background: rgba(255, 255, 255, 0.35);
            }

            .roomify-sidebar-body {
                flex: 1 1 auto;
                min-height: 0;
                padding: 30px;
                overflow-y: auto;
                -webkit-overflow-scrolling: touch;
            }

            .roomify-sidebar-section {
                margin-bottom: 35px;
            }

            .roomify-sidebar-label {
                font-size: 11px;
                font-weight: 700;
                color: #374151;
                text-transform: uppercase;
                letter-spacing: 1.2px;
                margin-bottom: 15px;
            }

            .roomify-sidebar-heading {
                font-size: 22px;
                font-weight: 700;
                color: #000;
                margin-bottom: 20px;
                margin-top: 0;
            }

            .roomify-search-box {
                display: flex;
                align-items: center;
                background: white;
                border: 1px solid #E0E0E0;
                border-radius: 18px;
                padding: 0 18px;
                height: 60px;
                margin-bottom: 15px;
            }

            .roomify-search-box-icon {
                font-size: 20px;
                color: #3F4494;
                margin-right: 15px;
                display: flex;
                align-items: center;
            }

            .roomify-search-box input {
                border: 0;
                background: transparent;
                flex: 1;
                font-size: 16px;
                outline: none;
                color: #333;
                width: 100%;
            }

            .roomify-search-box input::placeholder {
                color: #BDBDBD;
            }

            .roomify-location-btn {
                display: flex;
                align-items: center;
                color: #3F4494;
                font-size: 15px;
                font-weight: 600;
                cursor: pointer;
                padding: 5px 0;
            }

            .roomify-location-icon {
                margin-right: 10px;
                font-size: 18px;
                display: flex;
                align-items: center;
            }

            .roomify-chip-group {
                display: flex;
                flex-wrap: wrap;
                gap: 10px;
            }

            .roomify-chip {
                padding: 8px 14px;
                border: 1.5px solid #CBD5E1;
                border-radius: 12px;
                font-size: 13.5px;
                font-weight: 600;
                cursor: pointer;
                transition: all 0.2s ease;
                background: #FFFFFF;
                display: flex;
                align-items: center;
                gap: 8px;
                color: #334155;
                user-select: none;
                box-shadow: 0 1px 3px rgba(15, 23, 42, 0.05);
            }

            .roomify-chip:hover {
                background: #F8FAFC;
                border-color: #94A3B8;
                transform: translateY(-1px);
            }

            /* Dedicated Checkbox Icon inside each chip */
            .roomify-chip-checkbox {
                width: 18px;
                height: 18px;
                border: 2px solid #94A3B8;
                border-radius: 5px;
                background: #FFFFFF;
                display: inline-flex;
                align-items: center;
                justify-content: center;
                flex-shrink: 0;
                transition: all 0.2s cubic-bezier(0.16, 1, 0.3, 1);
            }

            .roomify-chip-checkbox svg {
                display: none;
                width: 12px;
                height: 12px;
                stroke: #FFFFFF;
                stroke-width: 3.5;
                stroke-linecap: round;
                stroke-linejoin: round;
                fill: none;
            }

            /* Highly Prominent Active / Selected State */
            .roomify-chip.active {
                background: linear-gradient(135deg, #1A237E, #283593) !important;
                color: #FFFFFF !important;
                border-color: #1A237E !important;
                box-shadow: 0 4px 14px rgba(26, 35, 126, 0.35) !important;
                transform: translateY(-1px) scale(1.02);
                font-weight: 700 !important;
            }

            .roomify-chip.active .roomify-chip-checkbox {
                background: #10B981 !important;
                border-color: #10B981 !important;
                box-shadow: 0 2px 6px rgba(16, 185, 129, 0.4);
            }

            .roomify-chip.active .roomify-chip-checkbox svg {
                display: block !important;
            }

            .roomify-chip .dot {
                width: 9px;
                height: 9px;
                border-radius: 50%;
                margin-right: 10px;
            }

            .roomify-budget-box {
                display: flex;
                align-items: center;
                background: white;
                border: 1px solid #E0E0E0;
                border-radius: 18px;
                padding: 0 18px;
                height: 60px;
            }

            .roomify-budget-icon {
                font-size: 22px;
                color: #3F4494;
                margin-right: 15px;
                display: flex;
                align-items: center;
            }

            .roomify-budget-box input {
                border: 0;
                background: transparent;
                flex: 1;
                font-size: 16px;
                outline: none;
                color: #333;
                width: 100%;
            }

            .roomify-budget-box input::placeholder {
                color: #BDBDBD;
            }

            .roomify-advanced-filters-header {
                display: flex;
                align-items: center;
                padding: 18px 20px;
                background: #F8F9FA;
                border-radius: 18px;
                cursor: pointer;
                margin-bottom: 12px;
                border: 1px solid #F0F2F5;
            }

            .roomify-advanced-filters-icon {
                margin-right: 15px;
                color: #3F4494;
                display: flex;
                align-items: center;
            }

            .roomify-advanced-filters-label {
                flex: 1;
                font-size: 16px;
                font-weight: 700;
                color: #1A1A1A;
            }

            .roomify-advanced-filters-chevron {
                transition: transform 0.3s;
                color: #BDBDBD;
                display: flex;
                align-items: center;
            }

            .roomify-advanced-filters-content {
                display: none;
                padding: 20px;
                background: #F8F9FA;
                border-radius: 0 0 18px 18px;
                margin-top: -30px;
                margin-bottom: 25px;
                border: 1px solid #F0F2F5;
                border-top: 0;
            }

            .roomify-advanced-filters-content.open {
                display: block;
            }

            .roomify-chip .dot {
                width: 9px;
                height: 9px;
                border-radius: 50%;
                margin-right: 10px;
            }

            /* Professional Button Hover and Active/Click States */
            button,
            .roomify-sidebar-filter-btn,
            .roomify-location-btn,
            .roomify-footer-item,
            .roomify-popup-button,
            .roomify-menu-button,
            .roomify-status-control,
            .roomify-chip {
                transition: background-color 160ms ease, border-color 160ms ease, box-shadow 160ms ease, transform 160ms ease;
            }

            button:hover,
            .roomify-sidebar-filter-btn:hover,
            .roomify-location-btn:hover,
            .roomify-footer-item:hover,
            .roomify-popup-button:hover,
            .roomify-menu-button:hover,
            .roomify-status-control:hover,
            .roomify-chip:hover {
                transform: translateY(-1px);
                box-shadow: 0 3px 8px rgba(0,0,0,0.15);
            }

            button:active,
            .roomify-sidebar-filter-btn:active,
            .roomify-location-btn:active,
            .roomify-footer-item:active,
            .roomify-popup-button:active,
            .roomify-menu-button:active,
            .roomify-status-control:active,
            .roomify-chip:active {
                transform: translateY(0);
            }

            .roomify-sidebar-footer {
                flex-shrink: 0;
                padding: 20px 24px;
                border-top: 1px solid #F1F5F9;
                background: #ffffff;
            }

            .roomify-footer-item {
                display: flex;
                align-items: center;
                cursor: pointer;
                color: #3F4494;
                font-weight: 700;
                font-size: 18px;
            }

            .roomify-footer-icon {
                margin-right: 15px;
                color: #3F4494;
                display: flex;
                align-items: center;
            }


            /*
             * ====================================================
             * SIDEBAR BACKDROP
             * ====================================================
             */

            .roomify-sidebar-backdrop {
                position: fixed !important;
                top: 0 !important;
                left: 0 !important;
                width: 100vw !important;
                height: 100vh !important;
                height: 100dvh !important;
                background: rgba(15, 23, 42, 0.5) !important;
                backdrop-filter: blur(3px) !important;
                -webkit-backdrop-filter: blur(3px) !important;
                z-index: 99998 !important;
                opacity: 0 !important;
                visibility: hidden !important;
                transition: opacity 0.32s ease, visibility 0.32s !important;
                pointer-events: none !important;
            }

            .roomify-sidebar-backdrop.open {
                opacity: 1 !important;
                visibility: visible !important;
                pointer-events: auto !important;
            }

            .roomify-collapsed-bar {
                display: none !important;
            }

            @media (max-width: 839.98px) {
                .roomify-collapsed-bar {
                    display: none !important;
                }

                .roomify-menu-button.visible {
                    display: flex !important;
                }

                /* Left Slide-In Drawer on Mobile & Narrow Tablets (< 840px) */
                .roomify-sidebar {
                    position: fixed !important;
                    top: 0 !important;
                    bottom: 0 !important;
                    left: 0 !important;
                    right: auto !important;
                    width: min(84vw, 320px) !important;
                    max-width: 320px !important;
                    height: 100vh !important;
                    height: 100dvh !important;
                    max-height: 100dvh !important;
                    min-height: 0 !important;
                    border-radius: 0 28px 28px 0 !important;
                    box-shadow: 8px 0 32px rgba(15, 23, 42, 0.28) !important;
                    border-top: none !important;
                    border-right: 1px solid #D5E0F0 !important;
                    border-left: none !important;
                    border-bottom: none !important;
                    z-index: 99999 !important;
                    display: none !important;
                    flex-direction: column !important;
                    overflow: hidden !important;
                    transform: translateX(-100%) !important;
                    transition: transform 0.28s cubic-bezier(0.16, 1, 0.3, 1), visibility 0.28s !important;
                    visibility: hidden !important;
                    pointer-events: none !important;
                    background: linear-gradient(180deg, #F0F4FC 0%, #E8EEF7 100%) !important;
                }
                /* Closed off-canvas state when on map page */
                .roomify-sidebar.map-active {
                    display: flex !important;
                    visibility: hidden !important;
                    pointer-events: none !important;
                    transform: translateX(-100%) !important;
                }
                /* Open left drawer state */
                .roomify-sidebar.map-active.open {
                    display: flex !important;
                    transform: translateX(0) !important;
                    visibility: visible !important;
                    pointer-events: auto !important;
                }
                .roomify-sidebar-header {
                    padding: calc(20px + env(safe-area-inset-top, 0px)) 52px 18px 20px !important;
                    background: #3F4494 !important;
                    color: white !important;
                    position: relative !important;
                    border-radius: 0 0 28px 0 !important;
                    flex-shrink: 0 !important;
                    text-align: left !important;
                }
                .roomify-sidebar-brand {
                    font-size: 22px !important;
                    font-weight: 800 !important;
                    margin-bottom: 3px !important;
                }
                .roomify-sidebar-tagline {
                    font-size: 12.5px !important;
                    opacity: 0.92 !important;
                }
                .roomify-sidebar-close {
                    top: calc(16px + env(safe-area-inset-top, 0px)) !important;
                    right: 14px !important;
                    width: 36px !important;
                    height: 36px !important;
                    font-size: 16px !important;
                    display: flex !important;
                }
                .roomify-sidebar-body {
                    flex: 1 1 auto !important;
                    min-height: 0 !important;
                    padding: 14px 14px 18px 14px !important;
                    overflow-y: auto !important;
                    -webkit-overflow-scrolling: touch !important;
                }
                .roomify-sidebar-actions {
                    flex-shrink: 0 !important;
                    padding: 10px 14px !important;
                }
                .roomify-sidebar-footer {
                    flex-shrink: 0 !important;
                    padding: 10px 14px calc(12px + env(safe-area-inset-bottom, 0px)) 14px !important;
                    background: #ffffff !important;
                    border-top: 1px solid #E5E7EB !important;
                    box-shadow: 0 -2px 10px rgba(0,0,0,0.05) !important;
                }
                .roomify-footer-item {
                    font-size: 14.5px !important;
                }
                #google-map-container, #google-map-container.map-mode {
                    left: 0 !important;
                    width: 100vw !important;
                    margin-left: 0 !important;
                    height: 100vh !important;
                    height: 100dvh !important;
                }
                #ComposeTarget, #ComposeTarget.map-mode {
                    left: 0 !important;
                    right: 0 !important;
                    width: 100% !important;
                }
            }


            /*
             * ====================================================
             * SEARCH RESULT COUNT
             * ====================================================
             */

            .roomify-search-count {
                position: fixed;
                top: 73px;
                left: 50%;
                transform: translateX(-50%);
                background: rgba(255,255,255,0.96);
                border-radius: 20px;
                padding: 7px 13px;
                font-family: Arial,sans-serif;
                font-size: 11px;
                font-weight: 700;
                color: #555;
                box-shadow: 0 2px 8px rgba(0,0,0,0.16);
                display: none;
                z-index: 5000;
            }


            /*
             * ====================================================
             * POPUP - ANDROID STYLE
             * ====================================================
             */

            .roomify-popup-container-wrapper {
                cursor: default;
                pointer-events: auto;
                padding-bottom: 18px;
            }

            .roomify-popup-container-wrapper * {
                pointer-events: auto;
            }

            @keyframes roomifyPopupPopIn {
                0% { opacity: 0; transform: translateY(8px) scale(0.96); }
                100% { opacity: 1; transform: translateY(0) scale(1); }
            }

            .roomify-popup {
                font-family: system-ui, -apple-system, sans-serif;
                padding: 14px;
                width: min(392px, calc(100vw - 24px));
                max-width: 400px;
                max-height: min(78vh, 620px);
                display: flex;
                flex-direction: column;
                background: #FFFFFF;
                border-radius: 18px;
                box-shadow: 0 14px 34px rgba(15, 23, 42, 0.22);
                border: 1px solid #E2E8F0;
                color: #0F172A;
                animation: roomifyPopupPopIn 0.2s cubic-bezier(0.16, 1, 0.3, 1);
                box-sizing: border-box;
            }

            .roomify-popup-header {
                display: flex;
                align-items: center;
                margin-bottom: 8px;
            }

            .roomify-popup-icon {
                width: 36px;
                height: 36px;
                border-radius: 15px;
                background: #F1F5F9;
                border: 1px solid #E2E8F0;
                display: flex;
                align-items: center;
                justify-content: center;
                font-size: 18px;
                margin-right: 10px;
                flex-shrink: 0;
            }

            .roomify-popup-property-type {
                font-size: 11px;
                font-weight: 600;
                color: #142170;
                letter-spacing: 0.6px;
                text-transform: uppercase;
            }

            /* High-End Animated Building Complex Hero Badge */
            @keyframes roomifyBldGlowPulse {
                0%, 100% {
                    box-shadow: 0 0 0 0 rgba(56, 189, 248, 0.4), 0 4px 14px -2px rgba(30, 27, 75, 0.5);
                }
                50% {
                    box-shadow: 0 0 12px 2px rgba(56, 189, 248, 0.65), 0 6px 20px -2px rgba(30, 27, 75, 0.7);
                }
            }

            @keyframes roomifyBldShimmerMove {
                0% { background-position: -200% 0; }
                100% { background-position: 200% 0; }
            }

            @keyframes roomifyBldBeaconPulse {
                0% { transform: scale(0.9); opacity: 0.9; }
                50% { transform: scale(1.6); opacity: 0; }
                100% { transform: scale(0.9); opacity: 0; }
            }

            @keyframes roomifyBldDotBreathe {
                0%, 100% { opacity: 0.5; transform: scale(0.9); }
                50% { opacity: 1; transform: scale(1.2); }
            }

            .roomify-building-hero-badge {
                position: relative;
                display: flex;
                align-items: center;
                gap: 10px;
                padding: 8px 12px;
                margin-bottom: 8px;
                border-radius: 12px;
                background: linear-gradient(135deg, #0A0F1D 0%, #141C38 50%, #1E2958 100%);
                border: 1.5px solid #38BDF8;
                animation: roomifyBldGlowPulse 3s infinite ease-in-out;
                overflow: hidden;
            }

            .roomify-building-hero-badge::before {
                content: '';
                position: absolute;
                top: 0; left: 0; right: 0; bottom: 0;
                background: linear-gradient(90deg, transparent, rgba(255, 255, 255, 0.15), transparent);
                background-size: 200% 100%;
                animation: roomifyBldShimmerMove 3.5s infinite linear;
                pointer-events: none;
            }

            .roomify-bld-badge-icon {
                position: relative;
                width: 32px;
                height: 32px;
                border-radius: 9px;
                background: rgba(255, 255, 255, 0.12);
                border: 1px solid rgba(255, 255, 255, 0.25);
                display: flex;
                align-items: center;
                justify-content: center;
                font-size: 16px;
                flex-shrink: 0;
            }

            .roomify-bld-pulse-beacon {
                position: absolute;
                width: 100%;
                height: 100%;
                border-radius: 9px;
                border: 1.5px solid #38BDF8;
                animation: roomifyBldBeaconPulse 2s infinite ease-out;
                pointer-events: none;
            }

            .roomify-bld-badge-content {
                flex: 1;
                min-width: 0;
            }

            .roomify-bld-badge-label {
                font-size: 9.5px;
                font-weight: 900;
                letter-spacing: 0.8px;
                color: #38BDF8;
                text-transform: uppercase;
                line-height: 1.2;
            }

            .roomify-bld-badge-stats {
                margin-top: 3px;
                display: flex;
                align-items: center;
                gap: 6px;
            }

            .roomify-bld-avail-pill {
                display: inline-flex;
                align-items: center;
                gap: 5px;
                font-size: 10.5px;
                font-weight: 800;
                padding: 2px 7px;
                border-radius: 6px;
                color: #FFFFFF;
                line-height: 1.3;
            }

            .roomify-bld-avail-pill.is-available {
                background: #16A34A;
                border: 1px solid #4ADE80;
                color: #FFFFFF;
                box-shadow: 0 2px 8px rgba(22, 163, 74, 0.45);
            }

            .roomify-bld-avail-pill.is-pending {
                background: #FACC15;
                border: 1px solid #CA8A04;
                color: #422006;
                box-shadow: 0 2px 8px rgba(234, 179, 8, 0.45);
            }

            .roomify-bld-avail-pill.is-pending .roomify-bld-live-dot {
                background: #422006;
            }

            .roomify-bld-avail-pill.is-full {
                background: #DC2626;
                border: 1px solid #F87171;
                color: #FFFFFF;
                box-shadow: 0 2px 8px rgba(220, 38, 38, 0.45);
            }

            .roomify-bld-live-dot {
                width: 5px;
                height: 5px;
                border-radius: 50%;
                background: #FFFFFF;
                animation: roomifyBldDotBreathe 1.5s infinite ease-in-out;
            }

            .roomify-bld-accent-tag {
                font-size: 8.5px;
                font-weight: 900;
                letter-spacing: 0.6px;
                padding: 3px 6px;
                border-radius: 6px;
                background: linear-gradient(135deg, #F59E0B, #D97706);
                color: #FFFFFF;
                border: 0.5px solid #FDE68A;
                text-shadow: 0 1px 2px rgba(0, 0, 0, 0.3);
                flex-shrink: 0;
            }

            .roomify-popup-image-container {
                width: 100%;
                height: 150px;
                margin: 10px 0;
                border-radius: 12px;
                overflow: hidden;
                background: #F1F5F9;
                position: relative;
            }

            .roomify-popup-image {
                width: 100%;
                height: 150px;
                object-fit: cover;
                transition: transform 0.4s cubic-bezier(0.4, 0, 0.2, 1);
            }

            .roomify-popup:hover .roomify-popup-image {
                transform: scale(1.03);
            }

            .roomify-popup-title {
                font-size: 16px;
                font-weight: 700;
                color: #0F172A;
                white-space: nowrap;
                overflow: hidden;
                text-overflow: ellipsis;
            }

            .roomify-popup-close {
                width: 32px;
                height: 32px;
                border: 0;
                border-radius: 50%;
                background: #F1F5F9;
                cursor: pointer;
                color: #334155;
                font-size: 16px;
                display: flex;
                align-items: center;
                justify-content: center;
                margin-left: auto;
                flex-shrink: 0;
            }

            .roomify-popup-close:hover {
                background: #E2E8F0;
            }

            .roomify-popup-location {
                display: flex;
                align-items: center;
                padding: 4px 0;
                margin: 4px 0 8px 0;
            }

            .roomify-popup-location-icon {
                font-size: 14px;
                margin-right: 6px;
                color: #64748B;
            }

            .roomify-popup-location-text {
                font-size: 12px;
                font-weight: 500;
                color: #64748B;
                white-space: nowrap;
                overflow: hidden;
                text-overflow: ellipsis;
            }

            .roomify-popup-price-row {
                display: flex;
                align-items: center;
                justify-content: space-between;
                margin: 6px 0 10px 0;
            }

            .roomify-popup-price-label {
                font-size: 10px;
                font-weight: 600;
                color: #64748B;
                letter-spacing: 0.6px;
                text-transform: uppercase;
            }

            .roomify-popup-price {
                font-size: 18px;
                font-weight: 700;
                color: #0F172A;
            }

            .roomify-popup-status {
                display: inline-flex;
                align-items: center;
                padding: 4px 10px;
                border-radius: 50px;
                font-size: 11px;
                font-weight: 600;
            }

            .roomify-popup-status-dot {
                width: 7px;
                height: 7px;
                border-radius: 50%;
                margin-right: 6px;
                flex-shrink: 0;
            }

            .roomify-popup-features {
                display: flex;
                gap: 7px;
                margin: 6px 0 10px 0;
                flex-wrap: wrap;
            }

            .roomify-popup-feature {
                display: flex;
                align-items: center;
                padding: 5px 10px;
                border-radius: 8px;
                background: #F1F5F9;
                border: 1px solid #E2E8F0;
                font-size: 12px;
                font-weight: 500;
                color: #334155;
            }

            .roomify-popup-feature-icon {
                font-size: 13px;
                margin-right: 4px;
                color: #64748B;
            }

            .roomify-popup-button {
                display: block;
                width: 100%;
                height: 44px;
                padding: 0 12px;
                border: 0;
                border-radius: 12px;
                background: #142170;
                color: #FFFFFF;
                font-family: inherit;
                font-size: 13px;
                font-weight: 700;
                cursor: pointer;
                transition: background 0.2s ease;
                margin-top: 6px;
            }

            .roomify-popup-button:hover {
                background: #0d164a;
            }

            .roomify-units-chips {
                display: flex;
                gap: 6px;
                overflow-x: auto;
                padding: 4px 0 8px 0;
                margin: 4px 0 8px 0;
                max-width: 100%;
                scrollbar-width: thin;
            }

            .roomify-unit-chip {
                flex: 0 0 auto;
                padding: 5px 10px;
                border-radius: 9px;
                background: #EEF2FF;
                border: 1px solid #C7D2FE;
                color: #1E293B;
                font-family: Arial, sans-serif;
                font-size: 11px;
                font-weight: 700;
                cursor: pointer;
                transition: all 0.15s ease;
            }

            .roomify-unit-chip:hover {
                background: #DBEAFE;
                transform: translateY(-1px);
            }

            .roomify-unit-chip.occupied {
                background: #FEE2E2;
                border-color: #FCA5A5;
                color: #991B1B;
            }

            @keyframes roomifyRoomBadgeSlideIn {
                0% { opacity: 0; transform: translateY(6px); }
                100% { opacity: 1; transform: translateY(0); }
            }

            .roomify-bulk-rooms-header {
                display: flex;
                align-items: center;
                justify-content: space-between;
                margin-top: 8px;
                margin-bottom: 6px;
            }

            .roomify-bulk-scroll-hint {
                font-size: 10px;
                font-weight: 700;
                color: #2563EB;
                background: #EFF6FF;
                border: 1px solid #BFDBFE;
                padding: 2px 7px;
                border-radius: 999px;
            }

            .roomify-bulk-filter-row {
                display: flex;
                align-items: center;
                gap: 5px;
                margin-bottom: 7px;
                overflow-x: auto;
                padding-bottom: 2px;
                scrollbar-width: none;
            }

            .roomify-bulk-filter-chip {
                flex: 0 0 auto;
                padding: 4px 9px;
                border-radius: 999px;
                border: 1px solid #CBD5E1;
                background: #F8FAFC;
                color: #475569;
                font-size: 10.5px;
                font-weight: 700;
                cursor: pointer;
                transition: all 0.15s ease;
            }

            .roomify-bulk-filter-chip.is-active {
                background: #142170;
                border-color: #142170;
                color: #FFFFFF;
            }

            .roomify-bulk-rooms-scroll {
                display: flex;
                flex-direction: column;
                gap: 8px;
                max-height: 270px;
                flex: 1 1 auto;
                min-height: 110px;
                overflow-y: auto;
                overscroll-behavior: contain;
                padding: 2px 4px 4px 0;
                scrollbar-width: thin;
                scrollbar-color: #94A3B8 #F1F5F9;
            }

            .roomify-bulk-rooms-scroll::-webkit-scrollbar {
                width: 6px;
            }

            .roomify-bulk-rooms-scroll::-webkit-scrollbar-track {
                background: #F1F5F9;
                border-radius: 999px;
            }

            .roomify-bulk-rooms-scroll::-webkit-scrollbar-thumb {
                background: #94A3B8;
                border-radius: 999px;
            }

            .roomify-bulk-rooms-scroll::-webkit-scrollbar-thumb:hover {
                background: #64748B;
            }

            @keyframes roomifyRoomCardShimmer {
                0% { transform: translateX(-120%); }
                60%, 100% { transform: translateX(220%); }
            }

            @keyframes roomifyArrowNudge {
                0%, 100% { transform: translateX(0); opacity: 0.78; }
                50% { transform: translateX(3px); opacity: 1; }
            }

            @keyframes roomifyUnitPillGlow {
                0%, 100% { box-shadow: 0 0 0 0 rgba(37, 99, 235, 0.25); }
                50% { box-shadow: 0 0 0 4px rgba(37, 99, 235, 0.08); }
            }

            .roomify-bulk-room-badge {
                position: relative;
                overflow: hidden;
                display: flex;
                align-items: center;
                gap: 10px;
                width: 100%;
                padding: 9px 10px;
                border-radius: 13px;
                background: linear-gradient(135deg, #ECFDF5 0%, #DCFCE7 100%);
                border: 2px solid #22C55E;
                border-left: 6px solid #16A34A;
                text-align: left;
                cursor: pointer;
                box-shadow: 0 4px 12px rgba(22, 163, 74, 0.18);
                transition: transform 0.18s cubic-bezier(0.22, 1, 0.36, 1), box-shadow 0.18s ease, border-color 0.18s ease, background 0.18s ease;
                animation: roomifyRoomBadgeSlideIn 0.32s cubic-bezier(0.22, 1, 0.36, 1) backwards;
                box-sizing: border-box;
                flex-shrink: 0;
            }

            .roomify-bulk-room-badge::after {
                content: '';
                position: absolute;
                top: 0;
                left: 0;
                width: 45%;
                height: 100%;
                background: linear-gradient(90deg, transparent, rgba(255, 255, 255, 0.65), transparent);
                transform: translateX(-120%);
                animation: roomifyRoomCardShimmer 4.2s infinite ease-in-out;
                animation-delay: inherit;
                pointer-events: none;
            }

            .roomify-bulk-room-badge:hover {
                transform: translateY(-1px) translateX(2px);
                border-color: #15803D;
                border-left-color: #15803D;
                background: linear-gradient(135deg, #DCFCE7 0%, #BBF7D0 100%);
                box-shadow: 0 6px 18px rgba(22, 163, 74, 0.32);
            }

            .roomify-bulk-room-badge.is-occupied {
                background: linear-gradient(135deg, #FEF2F2 0%, #FEE2E2 100%);
                border: 2px solid #EF4444;
                border-left: 6px solid #DC2626;
                box-shadow: 0 4px 12px rgba(220, 38, 38, 0.18);
            }

            .roomify-bulk-room-badge.is-occupied:hover {
                border-color: #B91C1C;
                background: linear-gradient(135deg, #FEE2E2 0%, #FECACA 100%);
                box-shadow: 0 6px 18px rgba(220, 38, 38, 0.32);
            }

            .roomify-bulk-room-badge.is-pending {
                background: linear-gradient(135deg, #FEFCE8 0%, #FEF08A 100%);
                border: 2px solid #EAB308;
                border-left: 6px solid #CA8A04;
                box-shadow: 0 4px 12px rgba(234, 179, 8, 0.22);
            }

            .roomify-bulk-room-badge.is-pending:hover {
                border-color: #A16207;
                background: linear-gradient(135deg, #FEF9C3 0%, #FDE047 100%);
                box-shadow: 0 6px 18px rgba(234, 179, 8, 0.36);
            }

            .roomify-bulk-room-thumb {
                width: 46px;
                height: 46px;
                border-radius: 10px;
                object-fit: cover;
                flex-shrink: 0;
                background: #E2E8F0;
                border: 1.5px solid rgba(255, 255, 255, 0.9);
                box-shadow: 0 2px 6px rgba(15, 23, 42, 0.14);
            }

            .roomify-bulk-room-thumb-fallback {
                width: 46px;
                height: 46px;
                border-radius: 10px;
                flex-shrink: 0;
                background: linear-gradient(135deg, #1E3A8A, #2563EB);
                color: #FFFFFF;
                display: flex;
                align-items: center;
                justify-content: center;
                font-size: 18px;
                box-shadow: 0 2px 6px rgba(30, 58, 138, 0.25);
            }

            .roomify-bulk-room-info {
                flex: 1;
                min-width: 0;
                display: flex;
                flex-direction: column;
                gap: 5px;
            }

            .roomify-bulk-room-row {
                display: flex;
                align-items: center;
                justify-content: space-between;
                gap: 8px;
                min-width: 0;
            }

            .roomify-bulk-room-top {
                display: flex;
                align-items: center;
                gap: 6px;
                flex: 1;
                min-width: 0;
            }

            .roomify-bulk-unit-chip {
                display: inline-flex;
                align-items: center;
                padding: 2px 6px;
                border-radius: 6px;
                background: #1E3A8A;
                color: #FFFFFF;
                font-size: 9.5px;
                font-weight: 900;
                letter-spacing: 0.3px;
                flex-shrink: 0;
                animation: roomifyUnitPillGlow 2.4s infinite ease-in-out;
            }

            .roomify-bulk-room-title {
                font-size: 12.5px;
                font-weight: 800;
                color: #0F172A;
                white-space: nowrap;
                overflow: hidden;
                text-overflow: ellipsis;
            }

            .roomify-bulk-room-meta {
                font-size: 10.5px;
                font-weight: 600;
                color: #475569;
                flex: 1;
                min-width: 0;
                white-space: nowrap;
                overflow: hidden;
                text-overflow: ellipsis;
            }

            .roomify-bulk-room-price {
                font-size: 11.5px;
                font-weight: 900;
                color: #142170;
                flex-shrink: 0;
                white-space: nowrap;
            }

            .roomify-bulk-room-actions {
                display: flex;
                align-items: center;
                gap: 5px;
                flex-shrink: 0;
            }

            .roomify-bulk-room-open {
                font-size: 9.5px;
                font-weight: 900;
                color: #1D4ED8;
                background: #DBEAFE;
                padding: 2px 6px;
                border-radius: 999px;
                animation: roomifyArrowNudge 1.8s infinite ease-in-out;
            }

            .roomify-bulk-room-status {
                display: inline-flex;
                align-items: center;
                gap: 4px;
                padding: 3px 8px;
                border-radius: 999px;
                font-size: 9.5px;
                font-weight: 900;
                letter-spacing: 0.2px;
            }

            .roomify-bulk-room-status.is-avail {
                background: #16A34A;
                color: #FFFFFF;
                border: 1px solid #15803D;
                box-shadow: 0 2px 6px rgba(22, 163, 74, 0.35);
            }

            .roomify-bulk-room-status.is-pend {
                background: #FACC15;
                color: #422006;
                border: 1px solid #CA8A04;
                box-shadow: 0 2px 6px rgba(234, 179, 8, 0.4);
            }

            .roomify-bulk-room-status.is-rented {
                background: #DC2626;
                color: #FFFFFF;
                border: 1px solid #991B1B;
                box-shadow: 0 2px 6px rgba(220, 38, 38, 0.35);
            }

            .roomify-bulk-room-dot {
                width: 6px;
                height: 6px;
                border-radius: 50%;
                background: currentColor;
            }

            .roomify-bulk-room-status.is-avail .roomify-bulk-room-dot,
            .roomify-bulk-room-status.is-pend .roomify-bulk-room-dot {
                animation: roomifyBldDotBreathe 1.4s infinite ease-in-out;
            }


            /*
             * ====================================================
             * MOBILE
             * ====================================================
             */

            @media (max-width: 839.98px) {
                .roomify-search-control {
                    flex: 1 1 0%;
                    min-width: 0;
                    width: auto !important;
                    max-width: none !important;
                    height: 44px;
                    margin-top: 0 !important;
                    border-radius: 12px;
                    pointer-events: auto;
                }
                .roomify-status-control {
                    height: 44px;
                    font-size: 13px;
                }
            }

            @media (max-width: 600px) {
                .roomify-search-control {
                    flex: 1 1 0%;
                    min-width: 0;
                    width: auto !important;
                    max-width: none !important;
                    height: 44px;
                    margin-top: 0 !important;
                    border-radius: 12px;
                    pointer-events: auto;
                }
                .roomify-search-icon {
                    width: 17px;
                    height: 17px;
                    margin-left: 10px;
                }
                .roomify-search-input {
                    font-size: 13.5px;
                    padding: 0 8px;
                }
                .roomify-search-clear {
                    width: 30px;
                    height: 30px;
                    font-size: 14px;
                }
                .roomify-status-control {
                    height: 40px;
                    font-size: 11px;
                    min-width: 80px;
                    padding: 0 6px;
                    border-radius: 10px;
                }
                .roomify-popup {
                    min-width: 180px;
                    max-width: min(260px, calc(100vw - 32px));
                    max-height: calc(100dvh - 100px);
                    overflow-y: auto;
                    padding: 10px;
                    border-radius: 16px;
                }
                .roomify-popup-image-container {
                    height: 100px;
                    margin: 6px 0;
                    border-radius: 12px;
                }
                .roomify-popup-title {
                    font-size: 14px;
                }
                .roomify-popup-price {
                    font-size: 15px;
                }
                .roomify-popup-location-text {
                    font-size: 11px;
                }
                .roomify-popup-button {
                    padding: 7px 10px;
                    font-size: 11px;
                    border-radius: 10px;
                }
            }

        `;

        document.head.appendChild(style);
    }


    /*
     * ============================================================
     * SEARCH CONTROL
     * ============================================================
     */

    function createSearchControl() {

        if (
            document.getElementById(
                "roomify-search-control"
            )
        ) {
            return;
        }

        var wrapper =
            document.createElement("div");

        wrapper.id =
            "roomify-search-control";

        wrapper.className =
            "roomify-search-control";

        wrapper.innerHTML = `

            <svg
                class="roomify-search-icon"
                viewBox="0 0 24 24"
                fill="none"
                stroke="#1A237E"
                stroke-width="2"
                opacity="0.78"
            >
                <circle
                    cx="11"
                    cy="11"
                    r="7"
                ></circle>

                <line
                    x1="16.5"
                    y1="16.5"
                    x2="21"
                    y2="21"
                ></line>
            </svg>

            <input
                id="roomify-search-input"
                class="roomify-search-input"
                type="text"
                autocomplete="off"
                placeholder="Search by area, property name or location"
            />

            <button
                id="roomify-search-clear"
                class="roomify-search-clear"
                type="button"
                aria-label="Clear search"
            >
                ×
            </button>

            <div id="roomify-autocomplete-dropdown" class="roomify-autocomplete-dropdown"></div>
        `;

        var input =
            wrapper.querySelector(
                "#roomify-search-input"
            );

        var clear =
            wrapper.querySelector(
                "#roomify-search-clear"
            );

        var dropdown =
            wrapper.querySelector(
                "#roomify-autocomplete-dropdown"
            );

        fetchAreaSuggestions();

        var placesServiceInstance = null;
        var autocompleteServiceInstance = null;
        var geocoderInstance = null;
        var autocompleteDebounceTimer = null;
        var autocompleteRequestSeq = 0;
        var currentDropdownEntries = [];
        var activeDropdownIndex = -1;

        // 100% Live Google Places & OpenStreetMap location intelligence + real database listings
        window.ROOMIFY_PLACE_GRAPH = [];

        function ensureGoogleLocationServices() {
            if (!window.google || !window.google.maps) return false;
            if (!geocoderInstance && typeof google.maps.Geocoder === "function") {
                geocoderInstance = new google.maps.Geocoder();
            }
            if (google.maps.places) {
                if (!autocompleteServiceInstance && typeof google.maps.places.AutocompleteService === "function") {
                    autocompleteServiceInstance = new google.maps.places.AutocompleteService();
                }
                if (!placesServiceInstance && window.roomifyMap && typeof google.maps.places.PlacesService === "function") {
                    placesServiceInstance = new google.maps.places.PlacesService(window.roomifyMap);
                }
            }
            return true;
        }

        function levenshteinLimited(a, b, maxDist) {
            if (Math.abs(a.length - b.length) > maxDist) return maxDist + 1;
            var prev = [];
            var curr = [];
            for (var j = 0; j <= b.length; j++) prev[j] = j;
            for (var i = 1; i <= a.length; i++) {
                curr[0] = i;
                var rowMin = i;
                for (var k = 1; k <= b.length; k++) {
                    var cost = a.charCodeAt(i - 1) === b.charCodeAt(k - 1) ? 0 : 1;
                    curr[k] = Math.min(prev[k] + 1, curr[k - 1] + 1, prev[k - 1] + cost);
                    if (curr[k] < rowMin) rowMin = curr[k];
                }
                if (rowMin > maxDist) return maxDist + 1;
                var tmp = prev; prev = curr; curr = tmp;
            }
            return prev[b.length];
        }

        function isSubsequence(needle, haystack) {
            var ni = 0;
            for (var hi = 0; hi < haystack.length && ni < needle.length; hi++) {
                if (haystack.charCodeAt(hi) === needle.charCodeAt(ni)) ni++;
            }
            return ni === needle.length;
        }

        function highlightMatchedText(text, query) {
            var safeText = escapeHtml(text || "");
            var q = String(query || "").trim();
            if (!q) return safeText;
            var tokens = q.split(/\s+/).filter(function(t) { return t.length >= 1; });
            if (tokens.length === 0) return safeText;
            var escapedTokens = tokens.map(function(t) {
                return t.replace(/[.*+?^${}()|[\]\\]/g, "\\$&");
            });
            try {
                var re = new RegExp("(" + escapedTokens.join("|") + ")", "gi");
                return safeText.replace(re, '<span class="roomify-ac-match">$1</span>');
            } catch (e) {
                return safeText;
            }
        }

        function countRoomsForPlace(place) {
            var rooms = window.roomifyAllRooms || [];
            if (rooms.length === 0) return 0;
            var nameLower = String(place.name || "").split(",")[0].split("(")[0].trim().toLowerCase();
            var count = 0;
            for (var i = 0; i < rooms.length; i++) {
                var r = rooms[i];
                if (!r) continue;
                var rLat = Number(r.latitude !== undefined ? r.latitude : r.lat);
                var rLng = Number(r.longitude !== undefined ? r.longitude : r.lng);
                var nearByCoords = false;
                if (place.lat && place.lng && isFinite(rLat) && isFinite(rLng) && rLat !== 0 && rLng !== 0) {
                    var radiusKm = place.cat === "city" ? 18 : (place.cat === "district" ? 7 : 3.2);
                    nearByCoords = haversineKm(place.lat, place.lng, rLat, rLng) <= radiusKm;
                }
                if (nearByCoords) {
                    count++;
                    continue;
                }
                if (nameLower.length >= 3) {
                    var neigh = Array.isArray(r.neighbourhoodPlaces) ? r.neighbourhoodPlaces.join(" ") : "";
                    var searchable = [r.title, r.address, r.city, r.areaName, r.location, neigh].filter(Boolean).join(" ").toLowerCase();
                    if (searchable.indexOf(nameLower) !== -1) count++;
                }
            }
            return count;
        }

        function computeSmartPlaceMatches(rawQuery) {
            var q = String(rawQuery || "").trim().toLowerCase();
            var rooms = window.roomifyAllRooms || [];
            var dynamicAreas = window.roomifyAreaSuggestions || [];

            // Empty query -> Show active areas directly from real rooms in the database
            if (!q) {
                var areaCounts = {};
                rooms.forEach(function(r) {
                    if (!r) return;
                    var a = r.areaName || r.city || (r.address ? r.address.split(",")[0].trim() : "");
                    if (a && a.length > 2 && !a.startsWith("Coordinates:")) {
                        areaCounts[a] = (areaCounts[a] || 0) + 1;
                    }
                });
                dynamicAreas.forEach(function(da) {
                    if (da && !areaCounts[da]) areaCounts[da] = 0;
                });

                var activeList = Object.keys(areaCounts).map(function(name) {
                    return {
                        type: "area-text",
                        name: name,
                        subtitle: "Roomify Active Area",
                        lat: null,
                        lng: null,
                        cat: "area",
                        roomCount: areaCounts[name]
                    };
                }).sort(function(a, b) {
                    return b.roomCount - a.roomCount;
                }).slice(0, 6);

                return {
                    primary: activeList,
                    related: [],
                    properties: [],
                    isPopularMode: true
                };
            }

            var tokens = q.split(/[\s,]+/).filter(Boolean);
            var primaryMatches = [];
            var seenNames = {};

            // 1. Match against real active areas from database
            for (var ai = 0; ai < dynamicAreas.length; ai++) {
                var areaStr = String(dynamicAreas[ai] || "").trim();
                if (!areaStr) continue;
                var areaL = areaStr.toLowerCase();
                if (seenNames[areaL]) continue;

                var aScore = 0;
                if (areaL === q) aScore = 115;
                else if (areaL.indexOf(q) === 0) aScore = 90;
                else if (areaL.indexOf(q) !== -1) aScore = 72;
                else if (tokens.length > 1 && tokens.every(function(t) { return areaL.indexOf(t) !== -1; })) aScore = 66;

                if (aScore > 0) {
                    seenNames[areaL] = true;
                    var dynCount = countRoomsForPlace({ name: areaStr });
                    primaryMatches.push({
                        type: "area-text",
                        name: areaStr,
                        subtitle: "Roomify Active Area",
                        lat: null,
                        lng: null,
                        cat: "area",
                        roomCount: dynCount,
                        score: aScore + Math.min(14, dynCount * 3)
                    });
                }
            }

            // 2. Match against real Roomify properties in the database (instant 1st character match)
            var matchingProperties = [];
            if (q.length >= 1 && rooms.length > 0) {
                var propSeen = {};
                for (var ri = 0; ri < rooms.length; ri++) {
                    var rm = rooms[ri];
                    if (!rm || !rm.title) continue;
                    var titleL = String(rm.title).toLowerCase();
                    var addrL = String(rm.address || rm.areaName || "").toLowerCase();
                    if (titleL.indexOf(q) !== -1 || (tokens.length > 1 && tokens.every(function(t) { return (titleL + " " + addrL).indexOf(t) !== -1; }))) {
                        var key = titleL + "|" + (rm.latitude || rm.lat);
                        if (propSeen[key]) continue;
                        propSeen[key] = true;
                        var rLat = Number(rm.latitude !== undefined ? rm.latitude : rm.lat);
                        var rLng = Number(rm.longitude !== undefined ? rm.longitude : rm.lng);
                        matchingProperties.push({
                            type: "property",
                            name: rm.title,
                            subtitle: formatLocationDisplayJs(rm.address, rm),
                            priceLabel: rm.price ? (Number(rm.price).toLocaleString() + " TZS") : "",
                            lat: isFinite(rLat) ? rLat : null,
                            lng: isFinite(rLng) ? rLng : null,
                            room: rm
                        });
                        if (matchingProperties.length >= 3) break;
                    }
                }
            }

            return {
                primary: primaryMatches.sort(function(a, b) { return b.score - a.score; }).slice(0, 5),
                related: [],
                properties: matchingProperties,
                isPopularMode: false
            };
        }
        window.roomifyComputeSmartPlaces = computeSmartPlaceMatches;

        function panToGooglePrediction(prediction) {
            ensureGoogleLocationServices();
            if (prediction.place_id && placesServiceInstance) {
                placesServiceInstance.getDetails(
                    { placeId: prediction.place_id, fields: ["name", "geometry", "formatted_address"] },
                    function(place, status) {
                        if (status === google.maps.places.PlacesServiceStatus.OK && place && place.geometry && place.geometry.location) {
                            var loc = place.geometry.location;
                            filterRoomsByPlaceOrLocation(place.name || prediction.description, loc.lat(), loc.lng(), place.geometry.viewport);
                        } else {
                            geocodeAndMoveMapToLocation(prediction.description);
                        }
                    }
                );
            } else {
                geocodeAndMoveMapToLocation(prediction.description);
            }
        }

        function selectDropdownEntry(entry) {
            if (!entry) return;
            input.value = entry.name;
            window.roomifySearchQuery = entry.name;
            clear.style.display = entry.name.length > 0 ? "flex" : "none";
            dropdown.style.display = "none";
            activeDropdownIndex = -1;

            if (entry.type === "google") {
                panToGooglePrediction(entry.prediction);
            } else if (entry.type === "osm" || entry.type === "place") {
                if (entry.lat && entry.lng) {
                    filterRoomsByPlaceOrLocation(entry.name, entry.lat, entry.lng, null);
                } else {
                    filterRooms(entry.name);
                }
            } else if (entry.type === "property") {
                if (entry.lat && entry.lng) {
                    filterRoomsByPlaceOrLocation(entry.name, entry.lat, entry.lng, null);
                } else {
                    filterRooms(entry.name);
                }
            } else {
                filterRooms(entry.name);
            }
        }

        function updateActiveDropdownHighlight() {
            var nodes = dropdown.querySelectorAll(".roomify-autocomplete-item");
            for (var i = 0; i < nodes.length; i++) {
                if (i === activeDropdownIndex) {
                    nodes[i].classList.add("ac-active");
                    if (typeof nodes[i].scrollIntoView === "function") {
                        nodes[i].scrollIntoView({ block: "nearest" });
                    }
                } else {
                    nodes[i].classList.remove("ac-active");
                }
            }
        }

        function renderSmartAutocomplete(query, localResult, externalPlaces) {
            dropdown.innerHTML = "";
            currentDropdownEntries = [];
            activeDropdownIndex = -1;

            var renderedKeys = {};

            function appendSectionHeader(label, rightHint) {
                var header = document.createElement("div");
                header.className = "roomify-ac-section";
                header.innerHTML =
                    '<span>' + escapeHtml(label) + '</span>' +
                    (rightHint ? '<span style="font-weight:600;color:#94A3B8;text-transform:none;letter-spacing:0;">' + escapeHtml(rightHint) + '</span>' : '');
                dropdown.appendChild(header);
            }

            function appendItem(entry, iconChar, iconClass, badgeHtml) {
                var idx = currentDropdownEntries.length;
                currentDropdownEntries.push(entry);

                var item = document.createElement("div");
                item.className = "roomify-autocomplete-item";
                item.setAttribute("data-ac-index", String(idx));
                item.innerHTML =
                    '<div class="roomify-ac-icon ' + iconClass + '">' + iconChar + '</div>' +
                    '<div class="roomify-ac-body">' +
                        '<div class="roomify-ac-title">' + highlightMatchedText(entry.name, query) + '</div>' +
                        '<div class="roomify-ac-subtitle">' + highlightMatchedText(entry.subtitle || "", query) + '</div>' +
                    '</div>' +
                    (badgeHtml ? '<div class="roomify-ac-badges">' + badgeHtml + '</div>' : '');

                item.addEventListener("mousedown", function(e) {
                    // mousedown fires before blur so clicking always selects cleanly
                    e.preventDefault();
                    selectDropdownEntry(entry);
                });
                item.addEventListener("mouseenter", function() {
                    activeDropdownIndex = idx;
                    updateActiveDropdownHighlight();
                });

                dropdown.appendChild(item);
            }

            // 1. Live Google Places & OpenStreetMap Locations across Tanzania
            var dedupExternal = (externalPlaces || []).filter(function(ext) {
                var key = String(ext.name || "").toLowerCase().split(",")[0].trim();
                if (!key || renderedKeys[key]) return false;
                renderedKeys[key] = true;
                return true;
            });

            if (dedupExternal.length > 0) {
                appendSectionHeader("Places in Tanzania", "Live Map Search");
                dedupExternal.slice(0, 6).forEach(function(ext) {
                    appendItem(ext, "📍", "is-google", '<span class="roomify-ac-badge is-tag">Live Map</span>');
                });
            }

            // 2. Matching Real Roomify Properties in Database
            if (localResult.properties && localResult.properties.length > 0) {
                appendSectionHeader("Matching Properties", "Roomify");
                localResult.properties.forEach(function(prop) {
                    var badge = prop.priceLabel
                        ? '<span class="roomify-ac-badge">' + escapeHtml(prop.priceLabel) + '</span>'
                        : '<span class="roomify-ac-badge">Listing</span>';
                    appendItem(prop, "🏠", "is-property", badge);
                });
            }

            // 3. Real Active Database Areas
            if (localResult.primary && localResult.primary.length > 0) {
                appendSectionHeader(
                    localResult.isPopularMode ? "Active Roomify Areas" : "Matching Roomify Areas",
                    localResult.isPopularMode ? "Tap to explore" : ""
                );
                localResult.primary.forEach(function(p) {
                    var key = p.name.toLowerCase().split(",")[0].trim();
                    if (renderedKeys[key]) return;
                    renderedKeys[key] = true;
                    var badge = p.roomCount > 0
                        ? '<span class="roomify-ac-badge">' + p.roomCount + (p.roomCount === 1 ? " room" : " rooms") + '</span>'
                        : '';
                    appendItem(p, "🏘️", "is-area", badge);
                });
            }

            dropdown.style.display = currentDropdownEntries.length > 0 ? "block" : "none";
        }

        function fetchNominatimSuggestions(query, reqSeq, localResult) {
            if (query.length < 1) return;
            fetch("https://nominatim.openstreetmap.org/search?format=jsonv2&addressdetails=1&countrycodes=tz&limit=6&q=" + encodeURIComponent(query))
                .then(function(r) { return r.json(); })
                .then(function(list) {
                    if (reqSeq !== autocompleteRequestSeq) return;
                    if (!Array.isArray(list) || list.length === 0) return;
                    var osmEntries = list.map(function(item) {
                        var parts = String(item.display_name || query).split(",").map(function(s) { return s.trim(); }).filter(Boolean);
                        var main = item.name || parts[0] || query;
                        var sub = parts.slice(1, 3).join(", ") || "Tanzania";
                        return {
                            type: "osm",
                            name: main,
                            subtitle: sub,
                            lat: Number(item.lat),
                            lng: Number(item.lon)
                        };
                    });
                    renderSmartAutocomplete(query, localResult, osmEntries);
                })
                .catch(function() {});
        }

        function updateAutocompleteDropdown(query, showPopularIfEmpty) {
            var reqSeq = ++autocompleteRequestSeq;

            if (!query) {
                if (showPopularIfEmpty) {
                    var popRes = computeSmartPlaceMatches("");
                    renderSmartAutocomplete("", popRes, []);
                } else {
                    dropdown.style.display = "none";
                }
                return;
            }

            // Phase 1 (Instant): Real database areas & properties
            var localResult = computeSmartPlaceMatches(query);
            renderSmartAutocomplete(query, localResult, []);

            // Phase 2 (Live 100% Google Places & OpenStreetMap for Tanzania):
            if (autocompleteDebounceTimer) clearTimeout(autocompleteDebounceTimer);
            autocompleteDebounceTimer = setTimeout(function() {
                if (reqSeq !== autocompleteRequestSeq) return;
                ensureGoogleLocationServices();

                if (autocompleteServiceInstance) {
                    var reqOptions = {
                        input: query,
                        componentRestrictions: { country: "tz" }
                    };
                    try {
                        if (window.roomifyMap && typeof window.roomifyMap.getCenter === "function") {
                            reqOptions.location = window.roomifyMap.getCenter();
                            reqOptions.radius = 35000;
                        }
                    } catch (e) {}

                    autocompleteServiceInstance.getPlacePredictions(
                        reqOptions,
                        function(predictions, status) {
                            if (reqSeq !== autocompleteRequestSeq) return;
                            if (status === google.maps.places.PlacesServiceStatus.OK && Array.isArray(predictions) && predictions.length > 0) {
                                var googleEntries = predictions.slice(0, 6).map(function(pred) {
                                    var mainText = (pred.structured_formatting && pred.structured_formatting.main_text)
                                        ? pred.structured_formatting.main_text
                                        : pred.description;
                                    var secondaryText = (pred.structured_formatting && pred.structured_formatting.secondary_text)
                                        ? pred.structured_formatting.secondary_text
                                        : "Tanzania";
                                    return {
                                        type: "google",
                                        name: mainText,
                                        subtitle: secondaryText,
                                        prediction: pred
                                    };
                                });
                                renderSmartAutocomplete(query, localResult, googleEntries);
                            } else {
                                fetchNominatimSuggestions(query, reqSeq, localResult);
                            }
                        }
                    );
                } else {
                    fetchNominatimSuggestions(query, reqSeq, localResult);
                }
            }, 50);
        }

        input.addEventListener("input", function () {
            var query = input.value.trim();
            window.roomifySearchQuery = query;
            clear.style.display = query.length > 0 ? "flex" : "none";
            // Instant hot reload of matching database listings on first typed character
            filterRooms(query);
            updateAutocompleteDropdown(query, true);
        });

        input.addEventListener("focus", function () {
            updateAutocompleteDropdown(input.value.trim(), true);
        });

        var searchIconEl = wrapper.querySelector(".roomify-search-icon");
        if (searchIconEl) {
            searchIconEl.addEventListener("click", function() {
                var q = input.value.trim();
                dropdown.style.display = "none";
                if (q) {
                    filterRooms(q);
                } else {
                    input.focus();
                }
            });
        }

        // Close dropdown when clicking outside
        document.addEventListener("click", function(e) {
            if (!wrapper.contains(e.target)) {
                dropdown.style.display = "none";
                activeDropdownIndex = -1;
            }
        });

        clear.addEventListener(
            "click",
            function (event) {
                event.preventDefault();
                event.stopPropagation();

                input.value = "";
                window.roomifySearchQuery = "";
                clear.style.display = "none";
                dropdown.style.display = "none";
                activeDropdownIndex = -1;

                if (window.roomifySearchMarker) {
                    window.roomifySearchMarker.setMap(null);
                    window.roomifySearchMarker = null;
                }

                filterRooms("");
            }
        );

        /*
         * Keyboard navigation: ArrowDown / ArrowUp / Enter / Escape
         */
        input.addEventListener(
            "keydown",
            function (event) {
                var isOpen = dropdown.style.display === "block" && currentDropdownEntries.length > 0;

                if (event.key === "ArrowDown") {
                    if (isOpen) {
                        event.preventDefault();
                        activeDropdownIndex = (activeDropdownIndex + 1) % currentDropdownEntries.length;
                        updateActiveDropdownHighlight();
                    }
                    return;
                }

                if (event.key === "ArrowUp") {
                    if (isOpen) {
                        event.preventDefault();
                        activeDropdownIndex = activeDropdownIndex <= 0
                            ? currentDropdownEntries.length - 1
                            : activeDropdownIndex - 1;
                        updateActiveDropdownHighlight();
                    }
                    return;
                }

                if (event.key === "Escape") {
                    dropdown.style.display = "none";
                    activeDropdownIndex = -1;
                    return;
                }

                if (event.key === "Enter") {
                    event.preventDefault();
                    if (isOpen && activeDropdownIndex >= 0 && currentDropdownEntries[activeDropdownIndex]) {
                        selectDropdownEntry(currentDropdownEntries[activeDropdownIndex]);
                    } else {
                        var typed = input.value.trim();
                        dropdown.style.display = "none";
                        // If typed query matches a known curated place cleanly, zoom directly to it!
                        var topMatch = currentDropdownEntries[0];
                        if (topMatch && topMatch.type === "place" && topMatch.name.toLowerCase() === typed.toLowerCase() && topMatch.lat && topMatch.lng) {
                            selectDropdownEntry(topMatch);
                        } else {
                            filterRooms(typed);
                        }
                    }
                }
            }
        );


        return wrapper;
    }


    /*
     * ============================================================
     * MENU CONTROL
     * ============================================================
     */

    function createMenuControl() {
        var existing = document.getElementById("roomify-menu-button");
        if (existing) {
            return existing;
        }

        var btn = document.createElement("button");
        btn.type = "button";
        btn.id = "roomify-menu-button";
        btn.className = "roomify-menu-button";
        btn.setAttribute("aria-label", "Open menu and filters");
        btn.innerHTML = `<svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round"><line x1="3" y1="6" x2="21" y2="6"></line><line x1="3" y1="12" x2="21" y2="12"></line><line x1="3" y1="18" x2="21" y2="18"></line></svg>`;
        btn.style.display = (window.roomifyIsMapPage && isMobileViewport()) ? "flex" : "none";
        if (window.roomifyIsMapPage && isMobileViewport()) {
            btn.classList.add("visible");
        }
        btn.onclick = function(e) {
            if (e) e.stopPropagation();
            toggleSidebar();
        };

        document.body.appendChild(btn);
        return btn;
    }


    /*
     * ============================================================
     * STATUS CONTROL
     * ============================================================
     */

    window.roomifyCurrentStatusFilter = "ALL";

    /*
     * ============================================================
     * TOP RIGHT CONTROLS
     * ============================================================
     */

    function createTopRightControls() {
        // Map status dropdown control removed per requirements.
        return null;
    }

    function createStatusControl() {
        var wrapper = document.createElement("div");
        wrapper.id = "roomify-status-control";
        wrapper.className = "roomify-status-control";

        var label = document.createElement("span");
        label.id = "roomify-status-label";
        label.textContent = "ALL";
        label.style.flex = "1";
        wrapper.appendChild(label);

        var arrow = document.createElement("span");
        arrow.innerHTML = `<svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round" style="display: flex; align-items: center;"><polyline points="6 9 12 15 18 9"></polyline></svg>`;
        arrow.style.marginLeft = "8px";
        arrow.style.display = "flex";
        arrow.style.alignItems = "center";
        wrapper.appendChild(arrow);

        var dropdown = document.createElement("div");
        dropdown.className = "roomify-status-dropdown";

        var options = ["ALL", "AVAILABLE", "PENDING", "RENTED"];
        options.forEach(function(opt) {
            var option = document.createElement("div");
            option.className = "roomify-status-option";
            if (opt === "ALL") option.classList.add("active");
            option.textContent = opt;
            option.onclick = function(e) {
                e.stopPropagation();
                window.roomifyUpdateFilterStatus(opt);
                dropdown.classList.remove("show");
            };
            dropdown.appendChild(option);
        });

        wrapper.appendChild(dropdown);

        wrapper.onclick = function(e) {
            e.stopPropagation();
            dropdown.classList.toggle("show");
        };

        // Close dropdowns when clicking outside
        document.addEventListener("click", function() {
            var dropdowns = document.querySelectorAll(".roomify-status-dropdown");
            dropdowns.forEach(function(d) { d.classList.remove("show"); });
        });

        return wrapper;
    }

    window.roomifyUpdateFilterStatus = function(status) {
        window.roomifyCurrentStatusFilter = status;

        // Update Label
        var label = document.getElementById("roomify-status-label");
        if (label) label.textContent = status;

        // Update active class in dropdown
        var options = document.querySelectorAll(".roomify-status-option");
        options.forEach(function(opt) {
            if (opt.textContent === status) opt.classList.add("active");
            else opt.classList.remove("active");
        });

        applyMarkerVisibility();
        console.log("Roomify: status filter updated to " + status);
    };

    window.roomifyResetStatusFilter = function() {
        window.roomifyUpdateFilterStatus("ALL");
    };

    var ZOOM_THRESHOLD = 12;
    var INITIAL_MAP_ZOOM = 13;
    window.roomifyZoomListenerRegistered = false;
    window.roomifyLocationPromptShown = false;

    function normalizePropertyStatus(status) {
        var s = String(status ?? "").trim().toUpperCase();
        if (s === "PENDING" || s === "IN_PROCESS" || s === "IN PROCESS" || s === "PROCESSING" || s === "PROCESSED" || s === "RESERVED") {
            return "PENDING";
        }
        if (s === "RENTED" || s === "BOOKED" || s === "OCCUPIED") {
            return "RENTED";
        }
        return s;
    }

    function showLocationConsentPrompt() {
        if (window.roomifyLocationPromptShown) return;
        window.roomifyLocationPromptShown = true;

        var container = document.getElementById("google-map-container");
        if (!container) return;

        var overlay = document.createElement("div");
        overlay.id = "roomify-location-consent-overlay";
        overlay.style.cssText = `
            position: absolute;
            top: 0;
            left: 0;
            width: 100%;
            height: 100%;
            background: rgba(0, 0, 0, 0.4);
            display: flex;
            align-items: center;
            justify-content: center;
            z-index: 10005;
            font-family: Arial, sans-serif;
        `;

        var card = document.createElement("div");
        card.style.cssText = `
            background: #ffffff;
            border-radius: 20px;
            padding: 28px;
            max-width: 380px;
            width: 90%;
            box-shadow: 0 10px 30px rgba(0,0,0,0.25);
            text-align: left;
            border: 1px solid #E0E0E0;
        `;

        card.innerHTML = `
            <div style="font-size: 20px; font-weight: 800; color: #1A237E; margin-bottom: 10px;">Use Your Current Location?</div>
            <div style="font-size: 14px; color: #4B5563; line-height: 1.5; margin-bottom: 24px;">Allow ROOMIFY to use your current location to show nearby properties and improve your map experience.</div>
            <div style="display: flex; gap: 12px; justify-content: flex-end;">
                <button id="roomify-location-not-now" style="padding: 10px 18px; border: 1px solid #D1D5DB; background: #ffffff; color: #374151; border-radius: 12px; font-weight: 700; cursor: pointer; font-size: 14px; transition: all 160ms ease;">Not Now</button>
                <button id="roomify-location-use" style="padding: 10px 18px; border: 0; background: #1A237E; color: #ffffff; border-radius: 12px; font-weight: 700; cursor: pointer; font-size: 14px; transition: all 160ms ease;">Use My Location</button>
            </div>
            <div id="roomify-location-message" style="margin-top: 12px; font-size: 12px; color: #6B7280; display: none;"></div>
        `;

        overlay.appendChild(card);
        container.appendChild(overlay);

        var notNowBtn = card.querySelector("#roomify-location-not-now");
        var useBtn = card.querySelector("#roomify-location-use");
        var msgDiv = card.querySelector("#roomify-location-message");

        notNowBtn.onclick = function() {
            overlay.remove();
        };

        useBtn.onclick = function() {
            if (!navigator.geolocation) {
                msgDiv.textContent = "We couldn't determine your current location. Please try again or continue using the map.";
                msgDiv.style.display = "block";
                return;
            }

            msgDiv.textContent = "Locating...";
            msgDiv.style.display = "block";
            useBtn.disabled = true;

            navigator.geolocation.getCurrentPosition(
                function(position) {
                    overlay.remove();
                    var lat = position.coords.latitude;
                    var lng = position.coords.longitude;
                    if (window.roomifyMap) {
                        window.roomifyMap.setCenter({ lat: lat, lng: lng });
                        window.roomifyMap.setZoom(14);
                    }
                    if (typeof window.roomifyMoveToRoom === "function") {
                        window.roomifyMoveToRoom(lat, lng);
                    }
                },
                function(error) {
                    useBtn.disabled = false;
                    if (error.code === error.PERMISSION_DENIED) {
                        msgDiv.textContent = "Location access was not enabled. You can continue using the map without it.";
                    } else {
                        msgDiv.textContent = "We couldn't determine your current location. Please try again or continue using the map.";
                    }
                },
                { timeout: 10000, maximumAge: 60000 }
            );
        };
    }

    function isEntryVisibleByFilter(entry) {
        var filter = normalizePropertyStatus(window.roomifyCurrentStatusFilter || "ALL");
        if (entry.building) {
            if (filter === "ALL" || filter === "") return true;
            return entry.building.rooms.some(function(r) {
                return normalizePropertyStatus(r.status) === filter;
            });
        } else if (entry.room) {
            var status = normalizePropertyStatus(entry.room.status);
            if (filter === "ALL" || filter === "") return true;
            if (filter === "AVAILABLE") return status === "AVAILABLE";
            if (filter === "PENDING") return status === "PENDING";
            if (filter === "RENTED") return status === "RENTED";
            return status === filter;
        }
        return true;
    }

    function applyMarkerVisibility() {
        if (!Array.isArray(window.roomifyMarkers)) return;

        window.roomifyMarkers.forEach(function(entry) {
            if (!entry || !entry.marker) return;

            var visible = isEntryVisibleByFilter(entry);
            entry.marker.setVisible(visible);

            if (!visible && window.roomifySelectedRoomId && entry.room && String(entry.room.id) === String(window.roomifySelectedRoomId)) {
                window.roomifySelectedRoomId = null;
                if (window.roomifyInfoOverlay) {
                    window.roomifyInfoOverlay.hide();
                }
            }
        });
    }


    /*
     * ============================================================
     * LOCALIZATION
     * ============================================================
     */

    window.roomifyLocalization = {
        explore: "Explore",
        dashboard: "Dashboard",
        savedRooms: "Favourites",
        myBookings: "My Bookings",
        messages: "Messages",
        ownerDashboard: "Owner Dashboard",
        postARoom: "Post a Room",
        adminPanel: "Admin Panel",
        account: "ACCOUNT",
        search: "SEARCH",
        filters: "Filters",
        profile: "My Profile",
        logout: "Logout",
        loginRegister: "Login / Register",
        searchPlaceholder: "Search by area, property name or location",
        monthlyRent: "Monthly Rent",
        beds: "Beds",
        baths: "Baths",
        area: "Area",
        available: "Available",
        pending: "Pending",
        rented: "Rented",
        propertyDetails: "Property Details",
        contactOwner: "Contact Owner",
        language: "Language",
        languageCode: "en",
        nearbyMe: "Nearby me",
        preferences: "Preferences",
        location: "Location",
        whatAreYouLookingFor: "What are you looking for?",
        all: "All",
        rooms: "Rooms",
        maxBudget: "Max budget",
        status: "Status",
        applyFilter: "Apply Filter",
        clearFilter: "Clear",
        clearFilters: "Clear Filters",
        noPropertiesFound: "No properties found",
        tryChangingFilters: "Try changing your location, property type, or budget filters.",
        furnitureHub: "Furniture Hub",
        furnishYourSpace: "Furnish Your Space",
        myDashboard: "My Dashboard",
        overview: "Overview",
        management: "Management",
        dalaliTools: "Dalali Tools",
        administration: "Administration",
        accountSettings: "Account Settings",
        yourLivingSpacePartner: "Your living space partner"
    };

    window.handleLanguageChange = function(langCode) {
        var evt = new CustomEvent("roomifyLanguageChange", { detail: { language: langCode } });
        document.dispatchEvent(evt);
        if (typeof window.roomifySetLanguageUI === "function") {
            window.roomifySetLanguageUI(langCode);
        }
    };

    window.roomifySetLanguageUI = function(langCode) {
        var isSw = (langCode === "sw");
        var btnSw = document.getElementById("roomify-lang-btn-sw");
        var btnEn = document.getElementById("roomify-lang-btn-en");
        if (btnSw && btnEn) {
            if (isSw) {
                btnSw.classList.add("active");
                btnEn.classList.remove("active");
            } else {
                btnEn.classList.add("active");
                btnSw.classList.remove("active");
            }
        }
    };

    window.roomifyUpdateLocalization = function(newLocalizationJson) {
        try {
            var newLoc = JSON.parse(newLocalizationJson);
            window.roomifyLocalization = Object.assign({}, window.roomifyLocalization, newLoc);
            console.log("Roomify: Localization updated", window.roomifyLocalization.languageCode);

            var loc = window.roomifyLocalization;
            var isSw = (loc.languageCode === "sw");

            // Update language toggle buttons visual state
            window.roomifySetLanguageUI(loc.languageCode || (isSw ? "sw" : "en"));

            // Refresh sidebar if it's open
            var sidebar = document.getElementById("roomify-sidebar");
            if (sidebar) {
                var collapsedTitleText = sidebar.querySelector("#collapsed-bar-title-text");
                if (collapsedTitleText) collapsedTitleText.textContent = loc.preferences || (isSw ? "Vigezo na Mapendekezo" : "Preferences");

                var taglineEl = sidebar.querySelector("#sidebar-tagline");
                if (taglineEl) taglineEl.textContent = loc.yourLivingSpacePartner || (isSw ? "Mshirika wako wa makazi bora" : "Your living space partner");

                var nearMeEl = sidebar.querySelector("#use-my-location span");
                if (nearMeEl) nearMeEl.textContent = loc.nearbyMe || (isSw ? "Karibu nami" : "Nearby me");

                var prefHeaderEl = sidebar.querySelector("#sidebar-pref-heading");
                if (prefHeaderEl) prefHeaderEl.textContent = loc.preferences || (isSw ? "Vigezo na Mapendekezo" : "Preferences");

                var locInput = sidebar.querySelector("#sidebar-search-input");
                if (locInput) locInput.placeholder = (loc.location || (isSw ? "Eneo" : "Location")) + " (e.g. Mikocheni, Sinza, UDSM...)";

                var lookingForEl = sidebar.querySelector("#sidebar-looking-for-heading");
                if (lookingForEl) lookingForEl.textContent = loc.whatAreYouLookingFor || (isSw ? "Unatafuta nini?" : "What are you looking for?");

                var budgetInput = sidebar.querySelector("#sidebar-budget-input");
                if (budgetInput) budgetInput.placeholder = loc.maxBudget || (isSw ? "Kiwango cha juu cha bajeti" : "Max budget");

                var statusHeadingEl = sidebar.querySelector("#sidebar-status-heading");
                if (statusHeadingEl) statusHeadingEl.textContent = loc.status || (isSw ? "Hali" : "Status");

                var applyBtnText = sidebar.querySelector("#sidebar-filter-btn span");
                if (applyBtnText) applyBtnText.textContent = loc.applyFilter || (isSw ? "Tumia Vigezo" : "Apply Filter");

                var clearBtnText = sidebar.querySelector("#sidebar-clear-btn span");
                if (clearBtnText) clearBtnText.textContent = loc.clearFilter || (isSw ? "Futa" : "Clear");

                var noFoundHeading = sidebar.querySelector("#sidebar-no-results-title");
                if (noFoundHeading) noFoundHeading.textContent = loc.noPropertiesFound || (isSw ? "Hakuna vyumba vilivyopatikana" : "No properties found");

                var noFoundSub = sidebar.querySelector("#sidebar-no-results-desc");
                if (noFoundSub) noFoundSub.textContent = loc.tryChangingFilters || (isSw ? "Jaribu kubadilisha eneo, aina ya chumba au bajeti." : "Try changing your location, property type, or budget filters.");

                var noFoundBtn = sidebar.querySelector("#sidebar-clear-filters-btn");
                if (noFoundBtn) noFoundBtn.textContent = loc.clearFilters || (isSw ? "Futa Vichujio" : "Clear Filters");

                var furnLabel = sidebar.querySelector("#sidebar-furniture-label");
                if (furnLabel) furnLabel.textContent = (loc.furnitureHub || (isSw ? "DUKA LA SAMANI" : "EXPLORE FURNITURE")).toUpperCase();

                var furnTitle = sidebar.querySelector("#sidebar-furniture-title");
                if (furnTitle) furnTitle.textContent = loc.furnitureHub || (isSw ? "Duka la Samani" : "Furniture Hub");

                var furnSubtitle = sidebar.querySelector("#sidebar-furniture-subtitle");
                if (furnSubtitle) furnSubtitle.textContent = loc.furnishYourSpace || (isSw ? "Pendezesha chumba chako" : "Furnish Your Space");

                // Update chip labels
                var allTypeChip = sidebar.querySelector('#type-chips .roomify-chip[data-type="ALL"] span:last-child');
                if (allTypeChip) allTypeChip.textContent = loc.all || (isSw ? "Zote" : "All");

                var singleRoomTypeChip = sidebar.querySelector('#type-chips .roomify-chip[data-type="Single Room"] span:last-child');
                if (singleRoomTypeChip) singleRoomTypeChip.textContent = loc.singleRoom || (isSw ? "Chumba Kimoja" : "Single Room");

                var selfContainedTypeChip = sidebar.querySelector('#type-chips .roomify-chip[data-type="Self-Contained"] span:last-child');
                if (selfContainedTypeChip) selfContainedTypeChip.textContent = loc.selfContained || "Self-Contained";

                var aptTypeChip = sidebar.querySelector('#type-chips .roomify-chip[data-type="Apartment"] span:last-child');
                if (aptTypeChip) aptTypeChip.textContent = loc.apartment || (isSw ? "Ghorofa" : "Apartment");

                var houseTypeChip = sidebar.querySelector('#type-chips .roomify-chip[data-type="House"] span:last-child');
                if (houseTypeChip) houseTypeChip.textContent = loc.house || (isSw ? "Nyumba" : "House");

                var officeTypeChip = sidebar.querySelector('#type-chips .roomify-chip[data-type="Office / Frame"] span:last-child');
                if (officeTypeChip) officeTypeChip.textContent = loc.officeFrame || (isSw ? "Ofisi / Fremu" : "Office / Frame");

                var allStatusChip = sidebar.querySelector('#status-chips .roomify-chip[data-status="ALL"] span:last-child');
                if (allStatusChip) allStatusChip.textContent = loc.all || (isSw ? "Zote" : "All");

                var availStatusChip = sidebar.querySelector('#status-chips .roomify-chip[data-status="AVAILABLE"] span:last-child');
                if (availStatusChip) availStatusChip.textContent = loc.available || (isSw ? "Inapatikana" : "Available");

                var pendingStatusChip = sidebar.querySelector('#status-chips .roomify-chip[data-status="PENDING"] span:last-child');
                if (pendingStatusChip) pendingStatusChip.textContent = loc.pending || (isSw ? "Inasubiri" : "Pending");

                var rentedStatusChip = sidebar.querySelector('#status-chips .roomify-chip[data-status="RENTED"] span:last-child');
                if (rentedStatusChip) rentedStatusChip.textContent = loc.rented || (isSw ? "Imepangishwa" : "Rented");

                if (window.roomifyCurrentUser) {
                    window.roomifyUpdateUser(
                        window.roomifyCurrentUser.role,
                        window.roomifyCurrentUser.name,
                        window.roomifyCurrentUser.email,
                        window.roomifyCurrentUser.initials,
                        window.roomifyCurrentUser.profileImage
                    );
                }
            }

            // Refresh search placeholder
            var searchInput = document.querySelector(".roomify-search-input");
            if (searchInput) {
                searchInput.placeholder = window.roomifyLocalization.searchPlaceholder;
            }
            var layersBtn = document.getElementById("roomify-layers-control");
            if (layersBtn && typeof renderLayersControlButton === "function") {
                renderLayersControlButton(layersBtn);
            }
            var nearMeBtn = document.getElementById("roomify-mobile-near-me-btn");
            if (nearMeBtn) {
                var nearLabel = loc.nearbyMe || (isSw ? "Karibu nami" : "Near me");
                nearMeBtn.title = nearLabel;
                nearMeBtn.setAttribute("aria-label", nearLabel);
            }
        } catch (e) {
            console.error("Roomify: Failed to update localization", e);
        }
    };


    /*
     * ============================================================
     * SIDEBAR
     * ============================================================
     */

    function createSidebar() {

        if (document.getElementById("roomify-sidebar")) {
            return;
        }

        var sidebar = document.createElement("aside");
        sidebar.id = "roomify-sidebar";
        sidebar.className = "roomify-sidebar";

        var loc = window.roomifyLocalization || {};
        var isSw = (loc.languageCode === "sw");

        sidebar.innerHTML = `
            <div class="roomify-sidebar-header">
                <div class="roomify-sidebar-brand" style="display:flex;align-items:center;gap:10px;">
                    <span style="width:40px;height:40px;border-radius:12px;background:#FFF8EC;border:1px solid rgba(255,179,0,0.35);display:inline-flex;align-items:center;justify-content:center;padding:4px;flex-shrink:0;box-shadow:0 2px 6px rgba(0,0,0,0.18);">
                        <img src="roomify-logo.svg" alt="Roomify" style="width:100%;height:100%;object-fit:contain;display:block;" />
                    </span>
                    <span>Roomify</span>
                </div>
                <div class="roomify-sidebar-tagline" id="sidebar-tagline">${loc.yourLivingSpacePartner || (isSw ? "Mshirika wako wa makazi bora" : "Your living space partner")}</div>

                <!-- Language Selector Toggle in Map Sidebar Header -->
                <div class="roomify-lang-toggle-wrapper">
                    <div id="roomify-lang-btn-sw" class="roomify-lang-btn ${isSw ? 'active' : ''}" onclick="window.handleLanguageChange('sw')">
                        <span>🇹🇿</span>
                        <span>Kiswahili</span>
                    </div>
                    <div id="roomify-lang-btn-en" class="roomify-lang-btn ${!isSw ? 'active' : ''}" onclick="window.handleLanguageChange('en')">
                        <span>🇬🇧</span>
                        <span>English</span>
                    </div>
                </div>

                <div class="roomify-sidebar-close" onclick="window.roomifyCloseSidebar()">✕</div>
            </div>

            <div class="roomify-sidebar-body" style="padding: 20px;">
                <!-- 1. Nearby Me Button at the Top with Visible Border -->
                <div class="roomify-sidebar-section" style="margin-bottom: 20px;">
                    <div class="roomify-location-btn" id="use-my-location" style="border: 1.5px solid #1A237E; border-radius: 12px; background: #ffffff; padding: 12px; display: flex; align-items: center; justify-content: center; gap: 8px; cursor: pointer; color: #1A237E; font-weight: 700;">
                        <span>${loc.nearbyMe || (isSw ? "Karibu nami" : "Nearby me")}</span>
                    </div>
                </div>

                <!-- 2. Preferences Card with Visible Outer Border -->
                <div class="roomify-sidebar-section" style="margin-bottom: 20px;">
                    <div style="border: 1px solid #CBD5E1; border-radius: 20px; padding: 20px; background: #ffffff;">
                        <div id="sidebar-pref-heading-row" style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 16px;">
                            <div id="sidebar-pref-heading" style="font-size: 16px; font-weight: bold; color: #111827;">${loc.preferences || (isSw ? "Vigezo na Mapendekezo" : "Preferences")}</div>
                            <div id="sidebar-currency-toggle" style="border-radius: 999px; border: 1px solid #E2E8F0; background: #F8FAFC; padding: 2px; display: inline-flex; align-items: center; gap: 2px;">
                                <button type="button" id="sidebar-curr-tzs" class="roomify-curr-btn ${((window.roomifyActiveCurrency || 'TZS') === 'TZS' ? 'active' : '')}" onclick="window.setRoomifyCurrency('TZS')" style="border: none; border-radius: 999px; padding: 4px 10px; font-size: 12px; font-weight: bold; cursor: pointer; background: ${((window.roomifyActiveCurrency || 'TZS') === 'TZS' ? '#1E296B' : 'transparent')}; color: ${((window.roomifyActiveCurrency || 'TZS') === 'TZS' ? '#ffffff' : '#64748B')}; transition: all 0.2s;">TZS</button>
                                <button type="button" id="sidebar-curr-usd" class="roomify-curr-btn ${((window.roomifyActiveCurrency || 'TZS') === 'USD' ? 'active' : '')}" onclick="window.setRoomifyCurrency('USD')" style="border: none; border-radius: 999px; padding: 4px 10px; font-size: 12px; font-weight: bold; cursor: pointer; background: ${((window.roomifyActiveCurrency || 'TZS') === 'USD' ? '#1E296B' : 'transparent')}; color: ${((window.roomifyActiveCurrency || 'TZS') === 'USD' ? '#ffffff' : '#64748B')}; transition: all 0.2s;">USD</button>
                            </div>
                        </div>

                        <!-- Location Field (Placeholder "Location", no separate heading above) -->
                        <div id="sidebar-search-wrapper" style="margin-bottom: 16px; position: relative;">
                            <input type="text" id="sidebar-search-input" autocomplete="off" placeholder="${(loc.location || (isSw ? 'Eneo' : 'Location'))} (e.g. Mikocheni, Sinza, UDSM...)" style="width: 100%; height: 48px; border: 1px solid #CBD5E1; border-radius: 14px; padding: 0 14px; outline: none; font-size: 14px; background: #ffffff;">
                            <div id="sidebar-autocomplete-dropdown" class="roomify-autocomplete-dropdown" style="max-height: 300px;"></div>
                        </div>

                        <!-- What are you looking for? -->
                        <div id="sidebar-looking-for-heading" style="font-size: 13px; font-weight: 700; color: #1E293B; margin-bottom: 8px;">${loc.whatAreYouLookingFor || (isSw ? "Unatafuta nini?" : "What are you looking for?")}</div>
                        <div class="roomify-chip-group" id="type-chips" style="display: flex; gap: 8px; overflow-x: auto; margin-bottom: 16px; padding-bottom: 4px;">
                            <div class="roomify-chip active" data-type="ALL"><span class="roomify-chip-checkbox"><svg viewBox="0 0 24 24"><polyline points="20 6 9 17 4 12"></polyline></svg></span><span>${loc.all || (isSw ? "Zote" : "All")}</span></div>
                            <div class="roomify-chip" data-type="Single Room"><span class="roomify-chip-checkbox"><svg viewBox="0 0 24 24"><polyline points="20 6 9 17 4 12"></polyline></svg></span><span>${loc.singleRoom || (isSw ? "Chumba Kimoja" : "Single Room")}</span></div>
                            <div class="roomify-chip" data-type="Self-Contained"><span class="roomify-chip-checkbox"><svg viewBox="0 0 24 24"><polyline points="20 6 9 17 4 12"></polyline></svg></span><span>${loc.selfContained || "Self-Contained"}</span></div>
                            <div class="roomify-chip" data-type="Apartment"><span class="roomify-chip-checkbox"><svg viewBox="0 0 24 24"><polyline points="20 6 9 17 4 12"></polyline></svg></span><span>${loc.apartment || (isSw ? "Ghorofa" : "Apartment")}</span></div>
                            <div class="roomify-chip" data-type="House"><span class="roomify-chip-checkbox"><svg viewBox="0 0 24 24"><polyline points="20 6 9 17 4 12"></polyline></svg></span><span>${loc.house || (isSw ? "Nyumba" : "House")}</span></div>
                            <div class="roomify-chip" data-type="Office / Frame"><span class="roomify-chip-checkbox"><svg viewBox="0 0 24 24"><polyline points="20 6 9 17 4 12"></polyline></svg></span><span>${loc.officeFrame || (isSw ? "Ofisi / Fremu" : "Office / Frame")}</span></div>
                        </div>

                        <!-- Max Budget Field (Section Label + Styled box with dynamic leading prefix span) -->
                        <div style="margin-bottom: 16px;">
                            <div id="sidebar-budget-label" style="font-size: 13px; font-weight: 700; color: #1E293B; margin-bottom: 8px;">${loc.maxBudget || (isSw ? 'Bajeti ya juu' : 'Max budget')}</div>
                            <div style="display: flex; align-items: center; border: 1.5px solid #CBD5E1; border-radius: 14px; background: #ffffff; padding: 0 14px; height: 48px;">
                                <span id="sidebar-budget-prefix" style="font-size: 13px; font-weight: 700; color: #64748B; margin-right: 8px; user-select: none;">${window.roomifyActiveCurrency || 'TZS'}</span>
                                <input type="text" inputmode="numeric" id="sidebar-budget-input" placeholder="${(isSw ? ('Hadi ' + (window.roomifyActiveCurrency || 'TZS')) : ('Max ' + (window.roomifyActiveCurrency || 'TZS')))}" style="width: 100%; border: none; outline: none; font-size: 14px; background: transparent; color: #0F172A; font-weight: 600;">
                            </div>
                        </div>

                        <!-- Status Section inside Preferences card -->
                        <div id="sidebar-status-heading" style="font-size: 13px; font-weight: 700; color: #1E293B; margin-bottom: 8px;">${loc.status || (isSw ? "Hali" : "Status")}</div>
                        <div class="roomify-chip-group" id="status-chips" style="display: flex; gap: 8px; flex-wrap: wrap; margin-bottom: 20px;">
                            <div class="roomify-chip" data-status="ALL"><span class="roomify-chip-checkbox"><svg viewBox="0 0 24 24"><polyline points="20 6 9 17 4 12"></polyline></svg></span><span>${loc.all || (isSw ? "Zote" : "All")}</span></div>
                            <div class="roomify-chip active" data-status="AVAILABLE"><span class="roomify-chip-checkbox"><svg viewBox="0 0 24 24"><polyline points="20 6 9 17 4 12"></polyline></svg></span><span>${loc.available || (isSw ? "Inapatikana" : "Available")}</span></div>
                            <div class="roomify-chip" data-status="PENDING"><span class="roomify-chip-checkbox"><svg viewBox="0 0 24 24"><polyline points="20 6 9 17 4 12"></polyline></svg></span><span>${loc.pending || (isSw ? "Inasubiri" : "Pending")}</span></div>
                            <div class="roomify-chip" data-status="RENTED"><span class="roomify-chip-checkbox"><svg viewBox="0 0 24 24"><polyline points="20 6 9 17 4 12"></polyline></svg></span><span>${loc.rented || (isSw ? "Imepangishwa" : "Rented")}</span></div>
                        </div>

                        <!-- NO RESULTS CONTAINER -->
                        <div id="sidebar-no-results" style="display: none; padding: 16px; background: #FEF2F2; border: 1px solid #FCA5A5; border-radius: 14px; text-align: center; margin-top: 12px;">
                            <div id="sidebar-no-results-title" style="font-size: 14px; font-weight: 700; color: #991B1B; margin-bottom: 4px;">${loc.noPropertiesFound || (isSw ? "Hakuna vyumba vilivyopatikana" : "No properties found")}</div>
                            <div id="sidebar-no-results-desc" style="font-size: 12px; color: #7F1D1D; margin-bottom: 12px; line-height: 1.4;">${loc.tryChangingFilters || (isSw ? "Jaribu kubadilisha eneo, aina ya chumba au bajeti." : "Try changing your location, property type, or budget filters.")}</div>
                            <div id="sidebar-clear-filters-btn" onclick="window.roomifyClearSidebarFilters()" style="display: inline-block; padding: 8px 16px; background: #DC2626; color: white; border-radius: 10px; font-size: 12px; font-weight: 700; cursor: pointer;">${loc.clearFilters || (isSw ? "Futa Vichujio" : "Clear Filters")}</div>
                        </div>
                    </div>
                </div>

                <!-- 3. Explore Furniture -->
                <div class="roomify-sidebar-section" style="margin-bottom: 20px;">
                    <div id="sidebar-furniture-label" class="roomify-sidebar-label" style="font-size: 11px; font-weight: bold; color: #374151; letter-spacing: 1px; margin-bottom: 8px;">${(loc.furnitureHub || (isSw ? "DUKA LA SAMANI" : "EXPLORE FURNITURE")).toUpperCase()}</div>
                    <div class="roomify-furniture-card" data-roomify-menu="furniture_choice" style="display: flex; align-items: center; gap: 14px; padding: 14px 18px; background: #E8EAF6; border-radius: 16px; border: 1px solid #C7D2FE; cursor: pointer;">
                        <span style="display: flex; align-items: center; justify-content: center; width: 44px; height: 44px; border-radius: 12px; background: #1A237E; color: white;">
                            <svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M19 9V6a2 2 0 0 0-2-2H7a2 2 0 0 0-2 2v3"/><path d="M3 16a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2v-5a2 2 0 0 0-2-2H5a2 2 0 0 0-2 2v5z"/><line x1="6" y1="18" x2="6" y2="21"/><line x1="18" y1="18" x2="18" y2="21"/></svg>
                        </span>
                        <div>
                            <div id="sidebar-furniture-title" style="font-weight: 700; color: #1A237E; font-size: 15px;">${loc.furnitureHub || (isSw ? "Duka la Samani" : "Furniture Hub")}</div>
                            <div id="sidebar-furniture-subtitle" style="font-size: 12px; color: #283593; font-weight: 600;">${loc.furnishYourSpace || (isSw ? "Pendezesha chumba chako" : "Furnish Your Space")}</div>
                        </div>
                    </div>
                </div>

                <div id="dynamic-menu-items"></div>
            </div>

            <!-- Static Apply Filter & Clear Filter bar (always visible without scrolling) -->
            <div class="roomify-sidebar-actions" style="flex-shrink: 0; padding: 12px 20px; background: #ffffff; border-top: 1px solid #E2E8F0; box-shadow: 0 -2px 10px rgba(0,0,0,0.04); z-index: 10;">
                <div style="display: flex; gap: 10px; flex-wrap: wrap;">
                    <div id="sidebar-filter-btn" style="flex: 1; min-width: 120px; display: flex; align-items: center; justify-content: center; gap: 8px; background: linear-gradient(135deg, #1A237E, #283593); color: white; border-radius: 14px; height: 48px; font-weight: 700; cursor: pointer; font-size: 13.5px; letter-spacing: 0.5px; box-shadow: 0 4px 14px rgba(26, 35, 126, 0.35); transition: all 0.2s ease;">
                        <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round"><polygon points="22 3 2 3 10 12.46 10 19 14 21 14 12.46 22 3"></polygon></svg>
                        <span>${loc.applyFilter || (isSw ? "Tumia Vigezo" : "Apply Filter")}</span>
                    </div>
                    <div id="sidebar-clear-btn" onclick="window.roomifyClearSidebarFilters()" style="flex: 1; min-width: 110px; display: flex; align-items: center; justify-content: center; gap: 6px; background: #ffffff; color: #475569; border: 1.5px solid #CBD5E1; border-radius: 14px; height: 48px; font-weight: 700; cursor: pointer; font-size: 13.5px; letter-spacing: 0.5px; transition: all 0.2s ease;">
                        <span>${loc.clearFilter || (isSw ? "Futa" : "Clear Filter")}</span>
                    </div>
                </div>
            </div>

            <div class="roomify-sidebar-footer" id="sidebar-footer-content">
                <!-- Login / Register -->
            </div>
        `;

        document.body.appendChild(sidebar);

        // Ensure localization is immediately applied to all elements upon creation
        try {
            if (typeof window.roomifyUpdateLocalization === "function") {
                window.roomifyUpdateLocalization(JSON.stringify(window.roomifyLocalization || {}));
            }
        } catch (e) {}

        // Left drawer closes via X button, scrim tap, Escape, nav click, or Apply Filter.

        // Wire Smart Related-Area + Google Places + Nominatim autocomplete on sidebar location input
        const quickSearchInput = document.getElementById("sidebar-search-input");
        const sidebarDropdown = document.getElementById("sidebar-autocomplete-dropdown");
        const sidebarSearchWrapper = document.getElementById("sidebar-search-wrapper");
        if (quickSearchInput && sidebarDropdown) {
            var sbAcSeq = 0;
            var sbAcTimer = null;
            var sbEntries = [];
            var sbActiveIdx = -1;
            var sbAutocompleteSvc = null;
            var sbPlacesSvc = null;

            function selectSidebarEntry(entry) {
                if (!entry) return;
                quickSearchInput.value = entry.name;
                sidebarDropdown.style.display = "none";
                sbActiveIdx = -1;
                if (entry.type === "google" && entry.prediction && entry.prediction.place_id) {
                    if (!sbPlacesSvc && window.google && window.google.maps && window.google.maps.places && window.roomifyMap) {
                        sbPlacesSvc = new google.maps.places.PlacesService(window.roomifyMap);
                    }
                    if (sbPlacesSvc) {
                        sbPlacesSvc.getDetails(
                            { placeId: entry.prediction.place_id, fields: ["name", "geometry", "formatted_address"] },
                            function(place, status) {
                                if (status === google.maps.places.PlacesServiceStatus.OK && place && place.geometry && place.geometry.location) {
                                    filterRoomsByPlaceOrLocation(place.name || entry.name, place.geometry.location.lat(), place.geometry.location.lng(), place.geometry.viewport);
                                } else {
                                    geocodeAndMoveMapToLocation(entry.name);
                                }
                            }
                        );
                    } else {
                        geocodeAndMoveMapToLocation(entry.name);
                    }
                } else if (entry.lat && entry.lng) {
                    filterRoomsByPlaceOrLocation(entry.name, entry.lat, entry.lng, null);
                } else {
                    applySidebarFilters();
                }
                if (isMobileViewport()) closeSidebar();
            }

            function renderSidebarDropdown(query, localRes, extList) {
                sidebarDropdown.innerHTML = "";
                sbEntries = [];
                sbActiveIdx = -1;
                var seen = {};

                function addHeader(title) {
                    var h = document.createElement("div");
                    h.className = "roomify-ac-section";
                    h.innerHTML = "<span>" + escapeHtml(title) + "</span>";
                    sidebarDropdown.appendChild(h);
                }

                function addRow(entry, icon, cls, badgeText, badgeCls) {
                    var idx = sbEntries.length;
                    sbEntries.push(entry);
                    var row = document.createElement("div");
                    row.className = "roomify-autocomplete-item";
                    row.innerHTML =
                        '<div class="roomify-ac-icon ' + cls + '">' + icon + '</div>' +
                        '<div class="roomify-ac-body">' +
                            '<div class="roomify-ac-title">' + escapeHtml(entry.name) + '</div>' +
                            '<div class="roomify-ac-subtitle">' + escapeHtml(entry.subtitle || "") + '</div>' +
                        '</div>' +
                        (badgeText ? '<div class="roomify-ac-badges"><span class="roomify-ac-badge ' + (badgeCls || "") + '">' + escapeHtml(badgeText) + '</span></div>' : '');
                    row.addEventListener("mousedown", function(e) {
                        e.preventDefault();
                        selectSidebarEntry(entry);
                    });
                    sidebarDropdown.appendChild(row);
                }

                if (localRes && localRes.primary && localRes.primary.length > 0) {
                    addHeader(localRes.isPopularMode ? "Popular Areas" : "Matching Areas");
                    localRes.primary.slice(0, 5).forEach(function(p) {
                        seen[p.name.toLowerCase().split(",")[0].trim()] = true;
                        var b = p.roomCount > 0 ? (p.roomCount + (p.roomCount === 1 ? " room" : " rooms")) : "";
                        addRow(p, p.cat === "university" ? "🎓" : "📍", "is-area", b, "");
                    });
                }

                var extFiltered = (extList || []).filter(function(ext) {
                    var k = String(ext.name || "").toLowerCase().split(",")[0].trim();
                    if (!k || seen[k]) return false;
                    seen[k] = true;
                    return true;
                });
                if (extFiltered.length > 0) {
                    addHeader("Places in Tanzania");
                    extFiltered.slice(0, 5).forEach(function(ext) {
                        addRow(ext, "📍", "is-google", "Live Map", "is-tag");
                    });
                }

                if (localRes && localRes.properties && localRes.properties.length > 0) {
                    addHeader("Matching Properties");
                    localRes.properties.slice(0, 3).forEach(function(prop) {
                        addRow(prop, "🏠", "is-property", prop.priceLabel || "Listing", "");
                    });
                }

                if (localRes && localRes.primary && localRes.primary.length > 0) {
                    addHeader(localRes.isPopularMode ? "Active Roomify Areas" : "Matching Areas");
                    localRes.primary.slice(0, 5).forEach(function(p) {
                        seen[p.name.toLowerCase().split(",")[0].trim()] = true;
                        var b = p.roomCount > 0 ? (p.roomCount + (p.roomCount === 1 ? " room" : " rooms")) : "";
                        addRow(p, "🏘️", "is-area", b, "");
                    });
                }

                sidebarDropdown.style.display = sbEntries.length > 0 ? "block" : "none";
            }

            function refreshSidebarAutocomplete(q) {
                var seq = ++sbAcSeq;
                var localRes = (typeof window.roomifyComputeSmartPlaces === "function")
                    ? window.roomifyComputeSmartPlaces(q)
                    : { primary: [], related: [], properties: [], isPopularMode: false };
                renderSidebarDropdown(q, localRes, []);

                if (!q) return;
                if (sbAcTimer) clearTimeout(sbAcTimer);
                sbAcTimer = setTimeout(function() {
                    if (seq !== sbAcSeq) return;
                    if (!sbAutocompleteSvc && window.google && window.google.maps && window.google.maps.places && typeof google.maps.places.AutocompleteService === "function") {
                        sbAutocompleteSvc = new google.maps.places.AutocompleteService();
                    }
                    if (sbAutocompleteSvc) {
                        sbAutocompleteSvc.getPlacePredictions(
                            { input: q, componentRestrictions: { country: "tz" } },
                            function(preds, status) {
                                if (seq !== sbAcSeq) return;
                                if (status === google.maps.places.PlacesServiceStatus.OK && Array.isArray(preds) && preds.length > 0) {
                                    var gList = preds.slice(0, 5).map(function(pr) {
                                        return {
                                            type: "google",
                                            name: (pr.structured_formatting && pr.structured_formatting.main_text) || pr.description,
                                            subtitle: (pr.structured_formatting && pr.structured_formatting.secondary_text) || "Tanzania",
                                            prediction: pr
                                        };
                                    });
                                    renderSidebarDropdown(q, localRes, gList);
                                } else if (q.length >= 1) {
                                    fetch("https://nominatim.openstreetmap.org/search?format=jsonv2&addressdetails=1&countrycodes=tz&limit=5&q=" + encodeURIComponent(q))
                                        .then(function(r) { return r.json(); })
                                        .then(function(list) {
                                            if (seq !== sbAcSeq || !Array.isArray(list) || list.length === 0) return;
                                            var osmList = list.map(function(item) {
                                                var parts = String(item.display_name || q).split(",").map(function(s) { return s.trim(); }).filter(Boolean);
                                                return {
                                                    type: "osm",
                                                    name: item.name || parts[0] || q,
                                                    subtitle: parts.slice(1, 3).join(", ") || "Tanzania",
                                                    lat: Number(item.lat),
                                                    lng: Number(item.lon)
                                                };
                                            });
                                            renderSidebarDropdown(q, localRes, osmList);
                                        })
                                        .catch(function() {});
                                }
                            }
                        );
                    } else if (q.length >= 1) {
                        fetch("https://nominatim.openstreetmap.org/search?format=jsonv2&addressdetails=1&countrycodes=tz&limit=5&q=" + encodeURIComponent(q))
                            .then(function(r) { return r.json(); })
                            .then(function(list) {
                                if (seq !== sbAcSeq || !Array.isArray(list) || list.length === 0) return;
                                var osmList = list.map(function(item) {
                                    var parts = String(item.display_name || q).split(",").map(function(s) { return s.trim(); }).filter(Boolean);
                                    return {
                                        type: "osm",
                                        name: item.name || parts[0] || q,
                                        subtitle: parts.slice(1, 3).join(", ") || "Tanzania",
                                        lat: Number(item.lat),
                                        lng: Number(item.lon)
                                    };
                                });
                                renderSidebarDropdown(q, localRes, osmList);
                            })
                            .catch(function() {});
                    }
                }, 100);
            }

            quickSearchInput.addEventListener("input", function() {
                var q = quickSearchInput.value.trim();
                applySidebarFilters();
                refreshSidebarAutocomplete(q);
            });
            quickSearchInput.addEventListener("focus", function() {
                refreshSidebarAutocomplete(quickSearchInput.value.trim());
            });
            document.addEventListener("click", function(e) {
                if (sidebarSearchWrapper && !sidebarSearchWrapper.contains(e.target)) {
                    sidebarDropdown.style.display = "none";
                    sbActiveIdx = -1;
                }
            });
            quickSearchInput.addEventListener("keydown", function(e) {
                var open = sidebarDropdown.style.display === "block" && sbEntries.length > 0;
                if (e.key === "ArrowDown" && open) {
                    e.preventDefault();
                    sbActiveIdx = (sbActiveIdx + 1) % sbEntries.length;
                    var rows = sidebarDropdown.querySelectorAll(".roomify-autocomplete-item");
                    rows.forEach(function(r, idx) { r.classList.toggle("ac-active", idx === sbActiveIdx); });
                    return;
                }
                if (e.key === "ArrowUp" && open) {
                    e.preventDefault();
                    sbActiveIdx = sbActiveIdx <= 0 ? sbEntries.length - 1 : sbActiveIdx - 1;
                    var rows = sidebarDropdown.querySelectorAll(".roomify-autocomplete-item");
                    rows.forEach(function(r, idx) { r.classList.toggle("ac-active", idx === sbActiveIdx); });
                    return;
                }
                if (e.key === "Escape") {
                    sidebarDropdown.style.display = "none";
                    return;
                }
                if (e.key === "Enter") {
                    e.preventDefault();
                    if (open && sbActiveIdx >= 0 && sbEntries[sbActiveIdx]) {
                        selectSidebarEntry(sbEntries[sbActiveIdx]);
                    } else {
                        sidebarDropdown.style.display = "none";
                        applySidebarFilters();
                        if (isMobileViewport()) closeSidebar();
                    }
                }
            });
        }

        const sidebarFilterBtn = document.getElementById("sidebar-filter-btn");
        if (sidebarFilterBtn) {
            sidebarFilterBtn.onclick = function() {
                applySidebarFilters();
                if (isMobileViewport()) {
                    closeSidebar();
                } else {
                    var sidebarEl = document.getElementById("roomify-sidebar");
                    if (sidebarEl) {
                        sidebarEl.style.display = "flex";
                        sidebarEl.style.pointerEvents = "auto";
                    }
                }
            };
        }

        // Chip selection logic
        const setupChips = (containerId, dataAttr, callback) => {
            const container = document.getElementById(containerId);
            if (!container) return;
            container.onclick = (e) => {
                const chip = e.target.closest(".roomify-chip");
                if (!chip) return;
                container.querySelectorAll(".roomify-chip").forEach(c => c.classList.remove("active"));
                chip.classList.add("active");
                if (callback) callback(chip.getAttribute(dataAttr));
            };
        };

        setupChips("type-chips", "data-type", (type) => {});
        setupChips("status-chips", "data-status", (status) => {});

        // Max Budget Comma Formatting while preserving cursor position
        const budgetInput = document.getElementById("sidebar-budget-input");
        if (budgetInput) {
            budgetInput.addEventListener("input", function(e) {
                let input = e.target;
                let oldVal = input.value;
                let cursor = input.selectionStart;
                let raw = oldVal.replace(/\D/g, "");
                if (!raw) {
                    input.value = "";
                    return;
                }
                let formatted = Number(raw).toLocaleString("en-US");
                input.value = formatted;
                let diff = formatted.length - oldVal.length;
                let newCursor = cursor + diff;
                if (newCursor >= 0 && newCursor <= formatted.length) {
                    input.setSelectionRange(newCursor, newCursor);
                }
            });
        }

        window.roomifyClearSidebarFilters = function() {
            var locEl = document.getElementById("sidebar-search-input");
            if (locEl) locEl.value = "";

            var budgetEl = document.getElementById("sidebar-budget-input");
            if (budgetEl) budgetEl.value = "";

            var typeChips = document.querySelectorAll("#type-chips .roomify-chip");
            typeChips.forEach(function(c) {
                if (c.getAttribute("data-type") === "ALL") c.classList.add("active");
                else c.classList.remove("active");
            });

            var statusChips = document.querySelectorAll("#status-chips .roomify-chip");
            statusChips.forEach(function(c) {
                if (c.getAttribute("data-status") === "ALL") c.classList.add("active");
                else c.classList.remove("active");
            });

            var noResultsEl = document.getElementById("sidebar-no-results");
            if (noResultsEl) noResultsEl.style.display = "none";

            applySidebarFilters();

            if (window.roomifyMasterRooms && window.roomifyMasterRooms.length > 0) {
                window.roomifyFitMapToRooms(JSON.stringify(window.roomifyMasterRooms));
            }
        };

        window.roomifySyncSidebarState = function(area, maxPrice, status, propertyType) {
            var locEl = document.getElementById("sidebar-search-input");
            if (locEl && area !== undefined) locEl.value = area || "";

            var budgetEl = document.getElementById("sidebar-budget-input");
            if (budgetEl && maxPrice !== undefined) {
                budgetEl.value = (maxPrice && !isNaN(maxPrice)) ? Math.round(maxPrice).toLocaleString() : "";
            }

            if (propertyType !== undefined) {
                var typeChips = document.querySelectorAll("#type-chips .roomify-chip");
                var targetType = (propertyType || "ALL").toUpperCase();
                typeChips.forEach(function(c) {
                    var chipType = (c.getAttribute("data-type") || "ALL").toUpperCase();
                    if (chipType === targetType) c.classList.add("active");
                    else c.classList.remove("active");
                });
            }

            if (status !== undefined) {
                var statusChips = document.querySelectorAll("#status-chips .roomify-chip");
                var targetStatus = (status || "ALL").toUpperCase();
                statusChips.forEach(function(c) {
                    var chipStatus = (c.getAttribute("data-status") || "ALL").toUpperCase();
                    if (chipStatus === targetStatus) c.classList.add("active");
                    else c.classList.remove("active");
                });
            }
        };

        function applySidebarFilters() {
            const locEl = document.getElementById("sidebar-search-input");
            const locVal = locEl ? locEl.value.trim() : "";

            const maxBudgetEl = document.getElementById("sidebar-budget-input");
            const rawBudget = maxBudgetEl ? maxBudgetEl.value.trim() : "";
            var clean = rawBudget.toLowerCase().replace(/,/g, "").replace("tzs", "").replace("usd", "").replace("$", "").trim();
            var parsedBudget = parseFloat(clean);
            if (isNaN(parsedBudget) || parsedBudget <= 0) parsedBudget = null;

            // If USD is active, convert maxBudgetUsd * tzsPerUsd into TZS before filtering rooms
            var activeCurr = window.roomifyActiveCurrency || "TZS";
            var tzsPerUsd = 2650.0;
            var parsedBudgetTzs = (parsedBudget !== null && activeCurr === "USD") ? (parsedBudget * tzsPerUsd) : parsedBudget;

            const statusChipsEl = document.getElementById("status-chips");
            const statusActiveEl = statusChipsEl ? statusChipsEl.querySelector(".active") : null;
            const status = statusActiveEl ? statusActiveEl.getAttribute("data-status") : "ALL";
            window.roomifyCurrentStatusFilter = status;

            const typeChipsEl = document.getElementById("type-chips");
            const typeActiveEl = typeChipsEl ? typeChipsEl.querySelector(".active") : null;
            const type = typeActiveEl ? typeActiveEl.getAttribute("data-type") : "ALL";

            var sourceRooms = (window.roomifyMasterRooms && window.roomifyMasterRooms.length > 0)
                ? window.roomifyMasterRooms
                : window.roomifyAllRooms;

            var matches = [];
            if (sourceRooms && sourceRooms.length > 0) {
                matches = sourceRooms.filter(function(room) {
                    if (!room) return false;
                    if (parsedBudgetTzs !== null && room.price > parsedBudgetTzs) return false;
                    if (type && type !== "ALL") {
                        var pType = String(room.propertyType || "").toLowerCase();
                        var target = type.toLowerCase();
                        var matched = false;
                        if (target.includes("single")) {
                            matched = pType.includes("single") || pType === "room" || pType.includes("single room");
                        } else if (target.includes("self-contained") || target.includes("self contained")) {
                            matched = pType.includes("self-contained") || pType.includes("self contained") || pType.includes("studio") || pType.includes("bedsitter");
                        } else if (target.includes("office") || target.includes("frame")) {
                            matched = pType.includes("office") || pType.includes("frame") || pType.includes("commercial") || pType.includes("fremu");
                        } else {
                            matched = pType.includes(target);
                        }
                        if (!matched) return false;
                    }
                    var rStatus = normalizePropertyStatus(room.status);
                    var cStatus = normalizePropertyStatus(status);
                    if (cStatus !== "ALL" && cStatus !== "" && rStatus !== cStatus) return false;
                    if (locVal) {
                        var neighStr = Array.isArray(room.neighbourhoodPlaces) ? room.neighbourhoodPlaces.join(" ") : "";
                        var searchable = [room.title, room.address, room.city, room.areaName, room.location, neighStr].filter(Boolean).join(" ").toLowerCase();
                        if (!searchable.includes(locVal.toLowerCase())) return false;
                    }
                    return true;
                });
            }

            if (matches.length === 0 && locVal) {
                geocodeAndMoveMapToLocation(locVal);
            }

            updateVisibleMarkers(matches);
            applyMarkerVisibility();

            var noResultsEl = document.getElementById("sidebar-no-results");
            if (matches.length === 0) {
                if (noResultsEl) noResultsEl.style.display = "block";
            } else {
                if (noResultsEl) noResultsEl.style.display = "none";

                if (locVal || parsedBudget || (type && type !== "ALL") || (status && status !== "ALL")) {
                    if (window.roomifyMap) {
                        var validRooms = matches.filter(function(r) {
                            var lat = Number(r.latitude !== undefined ? r.latitude : r.lat);
                            var lng = Number(r.longitude !== undefined ? r.longitude : r.lng);
                            return isFinite(lat) && isFinite(lng) && lat !== 0 && lng !== 0;
                        });

                        if (validRooms.length === 1) {
                            var lat = Number(validRooms[0].latitude !== undefined ? validRooms[0].latitude : validRooms[0].lat);
                            var lng = Number(validRooms[0].longitude !== undefined ? validRooms[0].longitude : validRooms[0].lng);
                            window.roomifyMap.setCenter(new google.maps.LatLng(lat, lng));
                            window.roomifyMap.setZoom(16);
                        } else if (validRooms.length > 1) {
                            var bounds = new google.maps.LatLngBounds();
                            validRooms.forEach(function(r) {
                                var lat = Number(r.latitude !== undefined ? r.latitude : r.lat);
                                var lng = Number(r.longitude !== undefined ? r.longitude : r.lng);
                                bounds.extend(new google.maps.LatLng(lat, lng));
                            });
                            if (!bounds.isEmpty()) {
                                window.roomifyMap.fitBounds(bounds);
                            }
                        }
                    }
                }
            }

            var event = new CustomEvent("roomifySidebarFilter", {
                detail: JSON.stringify({
                    area: locVal || null,
                    maxPrice: parsedBudget,
                    status: (status && status !== "ALL") ? status : null,
                    propertyType: (type && type !== "ALL") ? type : null
                })
            });
            document.dispatchEvent(event);

            return matches.length;
        }

        // Location button listener
        const locationBtn = document.getElementById("use-my-location");
        if (locationBtn) {
            locationBtn.onclick = function(e) {
                if (e) e.preventDefault();
                if (isMobileViewport()) closeSidebar();
                if (typeof window.roomifyHandleNearMeClick === "function") {
                    window.roomifyHandleNearMeClick();
                }
            };
        }

        // Initial setup of sidebar content
        window.roomifyUpdateUser(null, null, null, null);
        updateSidebarVisibility();
    }

    /*
     * ============================================================
     * UPDATE SIDEBAR USER STATE
     * ============================================================
     */

    window.roomifyUpdateUser = function(role, name, email, initials, profileImage) {
        console.log("Roomify: Updating sidebar user state", role, name);

        window.roomifyCurrentUser = {
            role: role,
            name: name,
            email: email,
            initials: initials,
            profileImage: profileImage
        };

        var sidebar = document.getElementById("roomify-sidebar");
        if (!sidebar) return;

        var dynamicBody = sidebar.querySelector("#dynamic-menu-items");
        var footerContent = sidebar.querySelector("#sidebar-footer-content");

        if (!dynamicBody || !footerContent) return;

        var loc = window.roomifyLocalization || {};
        var isSw = (loc.languageCode === "sw");
        var dashboardTitle = loc.dashboard || (isSw ? "Dashboard" : "Dashboard");
        var dashboardRoute = "tenant";
        if (role === "OWNER") {
            dashboardTitle = loc.ownerDashboard || (isSw ? "Dashboard ya Mmiliki" : "Owner Dashboard");
            dashboardRoute = "ownerdashboard";
        } else if (role === "DALALI") {
            dashboardTitle = loc.dalaliDashboard || (isSw ? "Dashboard ya Dalali" : "Dalali Dashboard");
            dashboardRoute = "dalalidashboard";
        } else if (role === "ADMIN" || role === "SUPER_ADMIN") {
            dashboardTitle = loc.adminDashboard || (isSw ? "Dashboard ya Admin" : "Admin Dashboard");
            dashboardRoute = "admindashboard";
        }

        var bodyHtml = "";
        if (role) {
            bodyHtml = `
                <div class="roomify-sidebar-section" style="margin-bottom: 20px;">
                    <div class="roomify-sidebar-label" style="font-size: 11px; font-weight: bold; color: #374151; letter-spacing: 1px; margin-bottom: 8px;">
                        ${(isSw ? "AKUANTI YAKO" : "YOUR ACCOUNT").toUpperCase()}
                    </div>
                    <div class="roomify-dashboard-card" data-roomify-menu="${dashboardRoute}" style="display: flex; align-items: center; gap: 14px; padding: 14px 18px; background: linear-gradient(135deg, #1A237E, #283593); color: white; border-radius: 16px; cursor: pointer; box-shadow: 0 4px 14px rgba(26, 35, 126, 0.25);">
                        <span style="display: flex; align-items: center; justify-content: center; width: 44px; height: 44px; border-radius: 12px; background: rgba(255,255,255,0.2); color: white;">
                            <svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><rect x="3" y="3" width="7" height="9"></rect><rect x="14" y="3" width="7" height="5"></rect><rect x="14" y="12" width="7" height="9"></rect><rect x="3" y="16" width="7" height="5"></rect></svg>
                        </span>
                        <div style="flex:1;">
                            <div style="font-weight: 800; color: #ffffff; font-size: 15px;">${dashboardTitle}</div>
                            <div style="font-size: 12px; color: rgba(255,255,255,0.8); font-weight: 600;">${isSw ? "Bofya kufungua akaunti" : "Click to view overview"}</div>
                        </div>
                        <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><polyline points="9 18 15 12 9 6"></polyline></svg>
                    </div>
                </div>
            `;
        }

        dynamicBody.innerHTML = bodyHtml;

        // Footer Content
        if (!role) {
            footerContent.innerHTML = `
                <div class="roomify-footer-item" data-roomify-menu="login">
                    <span class="roomify-footer-icon">
                        <svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round"><path d="M15 3h4a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2h-4"></path><polyline points="10 17 15 12 10 7"></polyline><line x1="15" y1="12" x2="3" y2="12"></line></svg>
                    </span>
                    <span>${loc.loginRegister || (isSw ? "Ingia / Jisajili" : "Login / Register")}</span>
                </div>
            `;
        } else {
            var avatarImg = "";
            if (profileImage && profileImage.indexOf("profile/image") === -1) {
                avatarImg = `<img src="${profileImage}" style="width:32px; height:32px; border-radius:8px; object-fit:cover; margin-right:12px;" />`;
            } else {
                avatarImg = `<div style="width:32px; height:32px; border-radius:8px; background:#E8EAF6; color:#1A237E; display:flex; align-items:center; justify-content:center; font-weight:800; margin-right:12px;">${initials || 'U'}</div>`;
            }

            footerContent.innerHTML = `
                <div class="roomify-footer-item" data-roomify-menu="profile">
                    ${avatarImg}
                    <div style="flex:1; min-width:0;">
                        <div style="font-size:14px; color:#1A1A1A; white-space:nowrap; overflow:hidden; text-overflow:ellipsis;">${name}</div>
                        <div style="font-size:11px; color:#666;">${loc.accountSettings || (isSw ? "Mipangilio ya Akaunti" : "Account Settings")}</div>
                    </div>
                </div>
                <div class="roomify-footer-item" data-roomify-menu="logout" style="margin-top:12px; color:#D32F2F;">
                    <span class="roomify-footer-icon">
                        <svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round"><path d="M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4"></path><polyline points="16 17 21 12 16 7"></polyline><line x1="21" y1="12" x2="9" y2="12"></line></svg>
                    </span>
                    <span>${loc.logout || (isSw ? "Ondoka" : "Logout")}</span>
                </div>
            `;
        }

        // Collapsed Bar Actions Content
        var collapsedActions = sidebar.querySelector("#collapsed-bar-actions");
        if (collapsedActions) {
            if (!role) {
                collapsedActions.innerHTML = `
                    <button type="button" class="roomify-collapsed-btn roomify-btn-login" data-roomify-menu="login">${loc.login || (isSw ? "Ingia" : "Login")}</button>
                    <button type="button" class="roomify-collapsed-btn roomify-btn-register" data-roomify-menu="register">${loc.register || (isSw ? "Jisajili" : "Register")}</button>
                `;
            } else {
                collapsedActions.innerHTML = `
                    <button type="button" class="roomify-collapsed-btn roomify-btn-dashboard" data-roomify-menu="${dashboardRoute}" style="background:#1A237E; color:#ffffff; font-weight:bold; border-radius:10px; padding:6px 14px; border:none; display:flex; align-items:center; gap:6px;">
                        <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round"><rect x="3" y="3" width="7" height="9"></rect><rect x="14" y="3" width="7" height="5"></rect><rect x="14" y="12" width="7" height="9"></rect><rect x="3" y="16" width="7" height="5"></rect></svg>
                        <span>${loc.dashboard || (isSw ? "Dashboard" : "Dashboard")}</span>
                    </button>
                    <button type="button" class="roomify-collapsed-btn roomify-btn-profile" data-roomify-menu="profile">${name || "Account"}</button>
                `;
            }
        }

        // Re-attach listeners for ALL data-roomify-menu items (new and old)
        var allMenuItems = sidebar.querySelectorAll("[data-roomify-menu]");
        allMenuItems.forEach(function (item) {
            if (item && item.parentNode) {
                // Remove old listener if any
                var newItem = item.cloneNode(true);
                item.parentNode.replaceChild(newItem, item);

                newItem.addEventListener("click", function (e) {
                    if (e) e.stopPropagation();
                    var destination = newItem.getAttribute("data-roomify-menu");
                    handleSidebarNavigation(destination);
                });
            }
        });
    };


    function openSidebar() {
        var sidebar = document.getElementById("roomify-sidebar");
        var backdrop = document.getElementById("roomify-sidebar-backdrop") || createBackdrop();

        if (!sidebar) return;

        sidebar.classList.remove("user-closed");
        sidebar.classList.add("map-active");
        sidebar.style.display = "flex";
        sidebar.style.pointerEvents = "auto";
        void sidebar.offsetHeight; // trigger reflow for smooth slide-up animation
        sidebar.classList.add("open");

        if (backdrop) {
            backdrop.classList.add("open");
        }
        updateSidebarVisibility();
        window.roomifyResizeMap();
    }

    window.roomifyOpenSidebar = openSidebar;

    function toggleSidebar() {
        if (!window.roomifyIsMapPage) return;

        var sidebar = document.getElementById("roomify-sidebar");

        if (!sidebar) {
            return;
        }

        if (sidebar.classList.contains("open")) {
            closeSidebar();
        } else {
            openSidebar();
        }
    }


    function closeSidebar() {
        var sidebar = document.getElementById("roomify-sidebar");
        var backdrop = document.getElementById("roomify-sidebar-backdrop");

        if (sidebar) {
            sidebar.classList.add("user-closed");
            sidebar.classList.remove("open");
            if (!window.roomifyIsMapPage) {
                sidebar.classList.remove("map-active");
                sidebar.style.display = "none";
                sidebar.style.visibility = "hidden";
                sidebar.style.pointerEvents = "none";
            }
        }

        if (backdrop) {
            backdrop.classList.remove("open");
        }

        updateSidebarVisibility();
        window.roomifyResizeMap();
    }

    window.roomifyCloseSidebar = closeSidebar;

    function createBackdrop() {
        var existing = document.getElementById("roomify-sidebar-backdrop");
        if (existing) return existing;
        var backdrop = document.createElement("div");
        backdrop.id = "roomify-sidebar-backdrop";
        backdrop.className = "roomify-sidebar-backdrop";
        backdrop.onclick = function() {
            closeSidebar();
        };
        document.body.appendChild(backdrop);
        return backdrop;
    }


    /*
     * ============================================================
     * SIDEBAR -> KOTLIN NAVIGATION
     * ============================================================
     */

    function handleSidebarNavigation(
        destination
    ) {

        console.log(
            "Roomify: sidebar navigation clicked:",
            destination
        );

        var sidebar = document.getElementById("roomify-sidebar");
        if (sidebar) {
            sidebar.classList.remove("open");
        }
        var backdrop = document.getElementById("roomify-sidebar-backdrop");
        if (backdrop) {
            backdrop.classList.remove("open");
        }

        if (destination !== "map" && destination !== "explore") {
            window.roomifyHideMap();
        }

        // Dispatch event for Kotlin to handle
        var event =
            new CustomEvent(
                "roomifySidebarNavigation",
                {
                    detail:
                        String(destination)
                }
            );

        document.dispatchEvent(
            event
        );
    }


    /*
     * ============================================================
     * LANGUAGE CHANGE
     * ============================================================
     */

    window.handleLanguageChange = function(langCode) {
        console.log("Roomify: language change requested:", langCode);

        var event = new CustomEvent("roomifyLanguageChange", {
            detail: String(langCode)
        });

        document.dispatchEvent(event);
    };


    /*
     * ============================================================
     * INSTALL MAP CONTROLS
     * ============================================================
     */

    function installMapControls() {

        if (
            !window.roomifyMap ||
            !window.google ||
            !window.google.maps
        ) {
            return;
        }

        injectRoomifyControlStyles();

        createSidebar();

        var searchControl =
            createSearchControl();

        var menuControl =
            createMenuControl();

        var topRightControls =
            createTopRightControls();


        /*
         * TWO-ROW MOBILE HEADER (< 840px) & DESKTOP OVERLAY (>= 840px)
         */
        if (searchControl) {
            window.roomifySearchControlEl = searchControl;
            window.roomifySearchControlInstalled = true;
        }

        if (menuControl && !window.roomifyMenuControlInstalled) {
            window.roomifyMenuControlInstalled = true;
        }

        /*
         * TOP RIGHT
         *
         * Dropdowns are owned by Google Maps.
         */
        if (
            topRightControls &&
            !window.roomifyStatusControlInstalled
        ) {

            window.roomifyMap.controls[
                google.maps.ControlPosition.TOP_RIGHT
                ].push(
                topRightControls
            );

            window.roomifyStatusControlInstalled =
                true;
        }

        if (typeof window.roomifyInstallLayersControl === "function") {
            window.roomifyInstallLayersControl();
        }
        syncRoomifyResponsiveControls();
    }


    /*
     * ============================================================
     * FILTER ROOMS
     * ============================================================
     */

    window.roomifySearchMarker = null;

    function zoomToSearchedLocation(lat, lng, placeLabel, targetZoom) {
        if (!window.roomifyMap || !window.google || !window.google.maps) return;
        var numLat = Number(lat);
        var numLng = Number(lng);
        if (!isFinite(numLat) || !isFinite(numLng) || numLat === 0 || numLng === 0) return;

        var target = new google.maps.LatLng(numLat, numLng);

        if (window.roomifySearchMarker) {
            window.roomifySearchMarker.setMap(null);
            window.roomifySearchMarker = null;
        }

        var pinSvg =
            '<svg xmlns="http://www.w3.org/2000/svg" width="38" height="46" viewBox="0 0 38 46">' +
            '<path d="M19 2C10.16 2 3 9.16 3 18c0 11.2 16 26 16 26s16-14.8 16-26C35 9.16 27.84 2 19 2z" fill="#142170" stroke="#FFFFFF" stroke-width="2.5"/>' +
            '<circle cx="19" cy="18" r="6.5" fill="#F59E0B"/>' +
            '</svg>';

        window.roomifySearchMarker = new google.maps.Marker({
            position: target,
            map: window.roomifyMap,
            title: placeLabel || "Searched Location",
            animation: google.maps.Animation.DROP,
            icon: {
                url: "data:image/svg+xml;charset=UTF-8," + encodeURIComponent(pinSvg),
                scaledSize: new google.maps.Size(34, 42),
                anchor: new google.maps.Point(17, 42)
            },
            zIndex: 99998
        });

        window.roomifyMap.setCenter(target);
        var zoomLevel = targetZoom || 16;
        window.roomifyMap.setZoom(zoomLevel);
        setTimeout(function() {
            if (window.roomifyMap) {
                window.roomifyMap.panTo(target);
                if (window.roomifyMap.getZoom() < zoomLevel) {
                    window.roomifyMap.setZoom(zoomLevel);
                }
            }
        }, 150);
    }

    function filterRoomsByPlaceOrLocation(placeLabel, lat, lng, viewport) {
        if (!window.roomifyMap || !window.google || !window.google.maps) return;

        var currentStatus = normalizePropertyStatus(window.roomifyCurrentStatusFilter || "ALL");
        var labelLower = String(placeLabel || "").split(",")[0].trim().toLowerCase();

        var nearby = (window.roomifyAllRooms || []).filter(function(room) {
            if (!room) return false;
            var roomStatus = normalizePropertyStatus(room.status);
            if (currentStatus !== "ALL" && currentStatus !== "" && roomStatus !== currentStatus) {
                return false;
            }
            var rLat = Number(room.latitude !== undefined ? room.latitude : room.lat);
            var rLng = Number(room.longitude !== undefined ? room.longitude : room.lng);
            if (!isFinite(rLat) || !isFinite(rLng) || rLat === 0 || rLng === 0) return false;

            var distKm = haversineKm(Number(lat), Number(lng), rLat, rLng);
            var neighStr = Array.isArray(room.neighbourhoodPlaces) ? room.neighbourhoodPlaces.join(" ") : "";
            var searchable = [room.title, room.address, room.city, room.areaName, room.location, neighStr].filter(Boolean).join(" ").toLowerCase();
            var textMatch = labelLower.length >= 2 && searchable.includes(labelLower);

            return distKm <= 3.5 || textMatch;
        });

        if (nearby.length > 0) {
            updateVisibleMarkers(nearby);
            showSearchCount(nearby.length, window.roomifyAllRooms.length);
            zoomToSearchedLocation(lat, lng, placeLabel, nearby.length === 1 ? 16 : 15);
        } else {
            // Keep all markers visible on the map so the user can explore the area around the searched place
            updateVisibleMarkers(window.roomifyAllRooms);
            showSearchCount(0, window.roomifyAllRooms.length);
            zoomToSearchedLocation(lat, lng, placeLabel, 16);
            if (typeof window.roomifyShowToast === "function") {
                window.roomifyShowToast("Zoomed to " + (placeLabel || "location") + " (no exact property listings within 3.5 km yet)");
            }
        }
    }

    function geocodeAndMoveMapToLocation(queryText) {
        if (!window.roomifyMap || !window.google || !window.google.maps || !queryText) return;

        var searchWithNominatim = function() {
            fetch("https://nominatim.openstreetmap.org/search?format=jsonv2&limit=1&q=" + encodeURIComponent(queryText + ", Tanzania"))
                .then(function(r) { return r.json(); })
                .then(function(list) {
                    if (Array.isArray(list) && list.length > 0) {
                        var item = list[0];
                        var label = (item.display_name || queryText).split(",").slice(0, 2).join(",").trim();
                        filterRoomsByPlaceOrLocation(label, Number(item.lat), Number(item.lon), null);
                    } else if (typeof window.roomifyShowToast === "function") {
                        window.roomifyShowToast("Location '" + queryText + "' not found. Try adding area or city name.");
                    }
                })
                .catch(function() {});
        };

        var searchWithPlaces = function() {
            if (google.maps.places && typeof google.maps.places.PlacesService === "function") {
                var ps = new google.maps.places.PlacesService(window.roomifyMap);
                ps.findPlaceFromQuery(
                    {
                        query: queryText + ", Tanzania",
                        fields: ["name", "geometry", "formatted_address"]
                    },
                    function(pResults, pStatus) {
                        if (pStatus === google.maps.places.PlacesServiceStatus.OK && pResults && pResults[0] && pResults[0].geometry && pResults[0].geometry.location) {
                            var loc = pResults[0].geometry.location;
                            filterRoomsByPlaceOrLocation(pResults[0].name || queryText, loc.lat(), loc.lng(), pResults[0].geometry.viewport);
                        } else {
                            searchWithNominatim();
                        }
                    }
                );
            } else {
                searchWithNominatim();
            }
        };

        if (typeof google.maps.Geocoder === "function") {
            var geocoder = new google.maps.Geocoder();
            geocoder.geocode(
                { address: queryText, componentRestrictions: { country: "TZ" } },
                function(results, status) {
                    if (status === "OK" && results && results[0] && results[0].geometry && results[0].geometry.location) {
                        var loc = results[0].geometry.location;
                        filterRoomsByPlaceOrLocation(results[0].formatted_address || queryText, loc.lat(), loc.lng(), results[0].geometry.viewport);
                    } else {
                        searchWithPlaces();
                    }
                }
            );
        } else {
            searchWithPlaces();
        }
    }

    function filterRooms(query) {
        var normalized = String(query || "").trim().toLowerCase();

        if (!normalized) {
            if (window.roomifySearchMarker) {
                window.roomifySearchMarker.setMap(null);
                window.roomifySearchMarker = null;
            }
            updateVisibleMarkers(window.roomifyAllRooms);
            hideSearchCount();
            return;
        }

        var validTypes = ["single room", "self-contained", "apartment", "house", "office / frame", "office", "frame", "studio", "room"];
        var targetType = null;
        var maxBudget = null;
        var locationTerms = [];

        var parts = normalized.includes(",") ? normalized.split(",") : normalized.split(/\s+/);

        parts.forEach(function(part) {
            var trimmed = part.trim();
            if (!trimmed) return;

            if (validTypes.includes(trimmed) && !targetType) {
                targetType = trimmed;
                return;
            }

            var clean = trimmed.replace("tzs", "").replace(/,/g, "").trim();
            var priceNum = null;
            if (clean.endsWith("k")) {
                priceNum = parseFloat(clean.slice(0, -1)) * 1000;
            } else if (clean.endsWith("m")) {
                priceNum = parseFloat(clean.slice(0, -1)) * 1000000;
            } else {
                priceNum = parseFloat(clean);
            }

            if (!isNaN(priceNum) && priceNum > 0 && maxBudget === null) {
                maxBudget = priceNum;
                return;
            }

            locationTerms.push(trimmed);
        });

        var currentStatus = normalizePropertyStatus(window.roomifyCurrentStatusFilter || "ALL");

        var filtered = window.roomifyAllRooms.filter(function(room) {
            if (maxBudget !== null && room.price > maxBudget) {
                return false;
            }

            if (targetType) {
                var pType = String(room.propertyType || "").toLowerCase();
                var target = targetType.toLowerCase();
                var matched = false;
                if (target.includes("single")) {
                    matched = pType.includes("single") || pType === "room" || pType.includes("single room");
                } else if (target.includes("self-contained") || target.includes("self contained")) {
                    matched = pType.includes("self-contained") || pType.includes("self contained") || pType.includes("studio") || pType.includes("bedsitter");
                } else if (target.includes("office") || target.includes("frame")) {
                    matched = pType.includes("office") || pType.includes("frame") || pType.includes("commercial") || pType.includes("fremu");
                } else {
                    matched = pType.includes(target);
                }
                if (!matched) return false;
            }

            var roomStatus = normalizePropertyStatus(room.status);
            if (currentStatus !== "ALL" && currentStatus !== "") {
                if (roomStatus !== currentStatus) {
                    return false;
                }
            }

            if (locationTerms.length > 0) {
                var neighStr = Array.isArray(room.neighbourhoodPlaces) ? room.neighbourhoodPlaces.join(" ") : "";
                var searchable = [
                    room.title, room.address, room.city, room.areaName, room.location, neighStr
                ].filter(Boolean).join(" ").toLowerCase();

                return locationTerms.every(function(term) {
                    return searchable.includes(term);
                });
            }

            return true;
        });

        if (filtered.length === 0 && locationTerms.length > 0) {
            geocodeAndMoveMapToLocation(locationTerms.join(" "));
            return;
        }

        updateVisibleMarkers(filtered);
        showSearchCount(filtered.length, window.roomifyAllRooms.length);

        if (window.roomifyMap) {
            var validRooms = filtered.filter(function(r) {
                var lat = Number(r.latitude !== undefined ? r.latitude : r.lat);
                var lng = Number(r.longitude !== undefined ? r.longitude : r.lng);
                return isFinite(lat) && isFinite(lng) && lat !== 0 && lng !== 0;
            });

            if (validRooms.length === 1) {
                var lat = Number(validRooms[0].latitude !== undefined ? validRooms[0].latitude : validRooms[0].lat);
                var lng = Number(validRooms[0].longitude !== undefined ? validRooms[0].longitude : validRooms[0].lng);
                window.roomifyMap.panTo(new google.maps.LatLng(lat, lng));
                window.roomifyMap.setZoom(16);
            } else if (validRooms.length > 1) {
                var bounds = new google.maps.LatLngBounds();
                validRooms.forEach(function(r) {
                    var lat = Number(r.latitude !== undefined ? r.latitude : r.lat);
                    var lng = Number(r.longitude !== undefined ? r.longitude : r.lng);
                    bounds.extend(new google.maps.LatLng(lat, lng));
                });
                if (!bounds.isEmpty()) {
                    window.roomifyMap.fitBounds(bounds, { top: 90, right: 60, bottom: 80, left: 60 });
                    google.maps.event.addListenerOnce(window.roomifyMap, "idle", function() {
                        var z = window.roomifyMap.getZoom();
                        if (z < 14) window.roomifyMap.setZoom(14);
                        else if (z > 16) window.roomifyMap.setZoom(16);
                    });
                }
            } else if (locationTerms.length > 0) {
                geocodeAndMoveMapToLocation(locationTerms.join(" "));
            }
        }
    }


    /*
     * ============================================================
     * GROUP ROOMS FOR MAP
     * ============================================================
     */

    function groupRoomsForMap(rooms) {
        if (!Array.isArray(rooms) || !rooms.length) return [];

        var buildingMap = new Map();

        rooms.forEach(function(room) {
            if (!room) return;

            var lat = Number(room.latitude !== undefined ? room.latitude : room.lat);
            var lng = Number(room.longitude !== undefined ? room.longitude : room.lng);
            if (!isFinite(lat) || !isFinite(lng) || lat === 0 || lng === 0) return;

            var roundedLat = Math.round(lat * 10000) / 10000;
            var roundedLng = Math.round(lng * 10000) / 10000;

            var buildingKey;
            if (room.propertyId !== undefined && room.propertyId !== null && room.propertyId !== "") {
                buildingKey = "prop_" + room.propertyId;
            } else {
                buildingKey = "coord_" + roundedLat + "_" + roundedLng;
            }

            if (!buildingMap.has(buildingKey)) {
                buildingMap.set(buildingKey, []);
            }
            buildingMap.get(buildingKey).push(room);
        });

        var items = [];
        buildingMap.forEach(function(groupRooms, key) {
            if (groupRooms.length > 1 || (groupRooms[0] && (groupRooms[0].propertyType === 'BUILDING' || groupRooms[0].propertyId))) {
                var first = groupRooms[0];
                var minPrice = Infinity;
                var maxPrice = 0;
                var availableCount = 0;
                var inProcessCount = 0;
                var rentedCount = 0;

                groupRooms.forEach(function(r) {
                    var p = Number(r.price || 0);
                    if (p > 0) {
                        if (p < minPrice) minPrice = p;
                        if (p > maxPrice) maxPrice = p;
                    }
                    var status = normalizePropertyStatus(r.status || "AVAILABLE") || "AVAILABLE";
                    if (status === "AVAILABLE") {
                        availableCount++;
                    } else if (status === "PENDING") {
                        inProcessCount++;
                    } else if (status === "RENTED") {
                        rentedCount++;
                    }
                });

                if (minPrice === Infinity) minPrice = 0;

                items.push({
                    isBuilding: true,
                    buildingKey: key,
                    title: first.title || first.address || "Multi-Unit Building",
                    address: first.address || "Location specified",
                    latitude: Number(first.latitude !== undefined ? first.latitude : first.lat),
                    longitude: Number(first.longitude !== undefined ? first.longitude : first.lng),
                    totalRooms: groupRooms.length,
                    availableRooms: availableCount,
                    inProcessRooms: inProcessCount,
                    rentedRooms: rentedCount,
                    minPrice: minPrice,
                    maxPrice: maxPrice,
                    rooms: groupRooms
                });
            } else {
                items.push({
                    isBuilding: false,
                    room: groupRooms[0]
                });
            }
        });

        return items;
    }

    /*
     * ============================================================
     * UPDATE VISIBLE MARKERS
     * ============================================================
     */

    function updateVisibleMarkers(rooms) {
        if (!window.roomifyMap) return;

        if (Array.isArray(window.roomifyMarkers)) {
            window.roomifyMarkers.forEach(function (entry) {
                if (entry && entry.marker) {
                    entry.marker.setMap(null);
                }
            });
        }
        window.roomifyMarkers = [];

        var items = groupRoomsForMap(rooms);

        items.forEach(function(item) {
            if (item.isBuilding) {
                createBuildingMarker(item);
            } else {
                createRoomMarker(item.room);
            }
        });

        applyMarkerVisibility();
        refreshMarkerIcons();
    }

    function createBuildingMarker(building) {
        var latitude = Number(building.latitude);
        var longitude = Number(building.longitude);

        if (!isFinite(latitude) || !isFinite(longitude) || latitude === 0 || longitude === 0) {
            return;
        }

        var position = { lat: latitude, lng: longitude };

        var selected = building.rooms.some(function(r) {
            return String(r.id) === String(window.roomifySelectedRoomId);
        });

        var marker = new google.maps.Marker({
            position: position,
            map: window.roomifyMap,
            title: building.title,
            icon: createBuildingPriceIcon(
                building.minPrice,
                building.totalRooms,
                building.availableRooms,
                building.inProcessRooms || 0,
                selected,
                false,
                building.rooms.some(r => window.roomifyViewedRoomIds.has(Number(r.id))),
                building.rooms.some(r => window.roomifySavedRoomIds.has(Number(r.id)))
            ),
            optimized: false,
            zIndex: selected ? 999 : 250
        });

        marker.addListener("mouseover", function () {
            cancelHoverPopupHide();
            var entry = window.roomifyMarkers.find(m => m.marker === marker);
            if (entry) entry.hovered = true;
            refreshMarkerIcons();

            showBuildingInfo(marker, building);
        });

        marker.addListener("mouseout", function () {
            var entry = window.roomifyMarkers.find(m => m.marker === marker);
            if (entry) entry.hovered = false;
            refreshMarkerIcons();
            scheduleHoverPopupHide();
        });

        marker.addListener("click", function () {
            cancelHoverPopupHide();
            var primaryRoom = building.rooms.find(r => String(r.status || "").toUpperCase() === "AVAILABLE") || building.rooms[0];
            if (primaryRoom) {
                window.roomifySelectedRoomId = String(primaryRoom.id);
                window.roomifyViewedRoomIds.add(Number(primaryRoom.id));
            }
            window.roomifyPopupPinned = true;
            refreshMarkerIcons();
            showBuildingInfo(marker, building);

            if (primaryRoom) {
                document.dispatchEvent(new CustomEvent("roomMarkerClicked", { detail: String(primaryRoom.id) }));
            }
        });

        window.roomifyMarkers.push({
            marker: marker,
            building: building,
            room: building.rooms[0]
        });
    }

    window.roomifyBuildingPopupRegistry = window.roomifyBuildingPopupRegistry || {};

    function getBuildingPopupKey(building) {
        if (!building) return "bld";
        if (building.buildingKey) return String(building.buildingKey);
        var first = Array.isArray(building.rooms) && building.rooms[0] ? building.rooms[0] : null;
        if (first && first.propertyId) return "prop_" + String(first.propertyId);
        return "bld_" + String(first ? first.id : "0");
    }

    function showBuildingInfo(marker, building) {
        cancelHoverPopupHide();
        if (!window.roomifyInfoOverlay) {
            createRoomInfoOverlay();
        }
        if (!window.roomifyInfoOverlay) return;

        var bKey = getBuildingPopupKey(building);
        building.buildingKey = bKey;
        window.roomifyBuildingPopupRegistry[bKey] = {
            marker: marker,
            building: building
        };

        var content = buildBuildingPopupContent(building);
        window.roomifyInfoOverlay.setContent(content, String(building.rooms[0]?.id || "bld"));

        var position = marker.getPosition();
        if (!position) return;

        window.roomifyInfoOverlay.setPosition(position);
        window.roomifyInfoOverlay.show();
    }

    window.roomifySelectBuildingUnit = function(buildingKey, roomId, event) {
        if (event) {
            event.preventDefault();
            event.stopPropagation();
            if (typeof event.cancelBubble !== "undefined") event.cancelBubble = true;
        }
        cancelHoverPopupHide();
        var reg = window.roomifyBuildingPopupRegistry ? window.roomifyBuildingPopupRegistry[String(buildingKey)] : null;
        var building = reg ? reg.building : null;
        var marker = reg ? reg.marker : null;
        var unit = null;
        if (building && Array.isArray(building.rooms)) {
            unit = building.rooms.find(function(r) { return String(r.id) === String(roomId); });
        }
        if (!unit && Array.isArray(window.roomifyAllRooms)) {
            unit = window.roomifyAllRooms.find(function(r) { return String(r.id) === String(roomId); });
        }
        if (!unit) {
            window.roomifyOnViewDetailsClick(roomId, event);
            return;
        }

        window.roomifySelectedRoomId = String(unit.id);
        window.roomifyViewedRoomIds.add(Number(unit.id));
        window.roomifyPopupPinned = true;
        refreshMarkerIcons();

        if (!window.roomifyInfoOverlay) {
            createRoomInfoOverlay();
        }
        if (window.roomifyInfoOverlay) {
            window.roomifyInfoOverlay.setContent(buildPopupContent(unit, building), String(unit.id));
            if (marker && marker.getPosition()) {
                window.roomifyInfoOverlay.setPosition(marker.getPosition());
            }
            window.roomifyInfoOverlay.show();
        }

        document.dispatchEvent(new CustomEvent("roomMarkerClicked", { detail: String(unit.id) }));
    };

    window.roomifyReturnToBuildingPopup = function(buildingKey, event) {
        if (event) {
            event.preventDefault();
            event.stopPropagation();
            if (typeof event.cancelBubble !== "undefined") event.cancelBubble = true;
        }
        cancelHoverPopupHide();
        var reg = window.roomifyBuildingPopupRegistry ? window.roomifyBuildingPopupRegistry[String(buildingKey)] : null;
        if (reg && reg.marker && reg.building) {
            window.roomifyPopupPinned = true;
            showBuildingInfo(reg.marker, reg.building);
        }
    };

    function extractNumericUnitJs(unit) {
        var candidate = (unit && unit.unitNumber && String(unit.unitNumber).trim().length > 0)
            ? String(unit.unitNumber).trim()
            : (unit && unit.title ? String(unit.title).split(" - ").pop().trim() : "");
        var match = candidate.match(/\d+/);
        return match ? parseInt(match[0], 10) : 999999;
    }

    window.roomifyFilterBuildingPopupUnits = function(statusKey, btnEl) {
        if (!btnEl) return;
        var popup = btnEl.closest(".roomify-popup");
        if (!popup) return;
        var chips = popup.querySelectorAll(".roomify-bulk-filter-chip");
        chips.forEach(function(c) { c.classList.remove("is-active"); });
        btnEl.classList.add("is-active");
        var rows = popup.querySelectorAll(".roomify-bulk-room-badge");
        var visibleCount = 0;
        rows.forEach(function(row) {
            var st = row.getAttribute("data-unit-status") || "AVAILABLE";
            var match = statusKey === "ALL" || st === statusKey;
            row.style.display = match ? "flex" : "none";
            if (match) visibleCount++;
        });
        var emptyEl = popup.querySelector(".roomify-bulk-empty-filter");
        if (emptyEl) {
            emptyEl.style.display = visibleCount === 0 ? "block" : "none";
        }
    };

    function buildBuildingPopupContent(building) {
        var title = escapeHtml(building.title || "Multi-Unit Building");
        var address = escapeHtml(formatLocationDisplayJs(building.address, building.rooms ? building.rooms[0] : null));
        var roomsList = Array.isArray(building.rooms) ? building.rooms.slice() : [];
        roomsList.sort(function(a, b) {
            var rank = function(r) {
                var st = normalizePropertyStatus(r.status || "AVAILABLE") || "AVAILABLE";
                if (st === "AVAILABLE") return 0;
                if (st === "PENDING") return 1;
                return 2;
            };
            var ra = rank(a);
            var rb = rank(b);
            if (ra !== rb) return ra - rb;
            var aFloor = (a.floorNumber !== undefined && a.floorNumber !== null) ? Number(a.floorNumber) : 999999;
            var bFloor = (b.floorNumber !== undefined && b.floorNumber !== null) ? Number(b.floorNumber) : 999999;
            if (aFloor !== bFloor) return aFloor - bFloor;
            var na = extractNumericUnitJs(a);
            var nb = extractNumericUnitJs(b);
            if (na !== nb) return na - nb;
            var sa = String(a.unitNumber || a.title || a.id || "");
            var sb = String(b.unitNumber || b.title || b.id || "");
            return sa.localeCompare(sb);
        });

        var total = building.totalRooms || roomsList.length;
        var available = roomsList.filter(function(r) { return (normalizePropertyStatus(r.status || "AVAILABLE") || "AVAILABLE") === "AVAILABLE"; }).length;
        var inProcess = roomsList.filter(function(r) { return normalizePropertyStatus(r.status || "AVAILABLE") === "PENDING"; }).length;
        var rented = Math.max(0, total - available - inProcess);

        var priceRangeText = "";
        if (building.minPrice > 0) {
            if (building.minPrice === building.maxPrice || building.maxPrice <= 0) {
                priceRangeText = formatFullPrice(building.minPrice);
            } else {
                priceRangeText = formatCompactPrice(building.minPrice) + " – " + formatFullPrice(building.maxPrice);
            }
        } else {
            priceRangeText = "Price on request";
        }

        var filterRowHtml = roomsList.length > 2
            ? '<div class="roomify-bulk-filter-row" onclick="event.stopPropagation();">' +
                '<button type="button" class="roomify-bulk-filter-chip is-active" onclick="window.roomifyFilterBuildingPopupUnits(\'ALL\', this)">All (' + total + ')</button>' +
                '<button type="button" class="roomify-bulk-filter-chip" onclick="window.roomifyFilterBuildingPopupUnits(\'AVAILABLE\', this)">Available (' + available + ')</button>' +
                (inProcess > 0 ? '<button type="button" class="roomify-bulk-filter-chip" onclick="window.roomifyFilterBuildingPopupUnits(\'PENDING\', this)">In Process (' + inProcess + ')</button>' : '') +
                (rented > 0 ? '<button type="button" class="roomify-bulk-filter-chip" onclick="window.roomifyFilterBuildingPopupUnits(\'RENTED\', this)">Rented (' + rented + ')</button>' : '') +
              '</div>'
            : '';

        var roomsBadgeHtml = '<div class="roomify-bulk-rooms-scroll">';
        roomsList.forEach(function(unit, idx) {
            var unitNumStr = unit.unitNumber && String(unit.unitNumber).trim().length > 0 ? String(unit.unitNumber).trim() : "";
            var rawUnitTitle = unit.title && String(unit.title).trim().length > 0 ? String(unit.title).trim() : "";
            var suffixTitle = rawUnitTitle.indexOf(" - ") >= 0 ? rawUnitTitle.split(" - ").pop().trim() : rawUnitTitle;
            var unitLabel = unitNumStr
                ? (suffixTitle && suffixTitle.toLowerCase() !== ("unit " + unitNumStr.toLowerCase()) && suffixTitle.toLowerCase() !== unitNumStr.toLowerCase()
                    ? ("Unit " + unitNumStr + " • " + suffixTitle)
                    : ("Unit " + unitNumStr))
                : (suffixTitle || ("Room #" + (unit.id || (idx + 1))));

            var statusUpper = normalizePropertyStatus(unit.status || "AVAILABLE") || "AVAILABLE";
            var isAvail = statusUpper === "AVAILABLE";
            var isPending = statusUpper === "PENDING";
            var badgeModifier = isAvail ? "" : (isPending ? " is-pending" : " is-occupied");
            var statusClass = isAvail ? "is-avail" : (isPending ? "is-pend" : "is-rented");
            var statusLabel = isAvail ? "Available" : (isPending ? "In Process" : "Rented");

            var metaParts = [];
            if (unit.floorNumber !== undefined && unit.floorNumber !== null && Number(unit.floorNumber) > 0) {
                metaParts.push("Floor " + unit.floorNumber);
            } else if (unit.floorNumber === 0) {
                metaParts.push("Ground Flr");
            }
            if (Number(unit.roomsCount) > 0) {
                metaParts.push(Number(unit.roomsCount) + (Number(unit.roomsCount) === 1 ? " Bed" : " Beds"));
            }
            if (Number(unit.bathroomsCount) > 0) {
                metaParts.push(Number(unit.bathroomsCount) + " Bath");
            }
            if (metaParts.length === 0) {
                metaParts.push(unit.category || unit.propertyType ? String(unit.category || unit.propertyType) : "Single Unit");
            }

            var thumbUrl = "";
            if (Array.isArray(unit.fullImageUrls) && unit.fullImageUrls.length > 0 && unit.fullImageUrls[0]) {
                thumbUrl = resolveMediaUrl(unit.fullImageUrls[0]);
            } else if (Array.isArray(unit.images) && unit.images.length > 0 && unit.images[0]) {
                thumbUrl = resolveMediaUrl(unit.images[0]);
            } else if (unit.firstImageUrl && String(unit.firstImageUrl).trim().length > 0) {
                thumbUrl = resolveMediaUrl(unit.firstImageUrl);
            } else if (unit.imageUrl && String(unit.imageUrl).trim().length > 0) {
                thumbUrl = resolveMediaUrl(unit.imageUrl);
            } else if (unit.coverImage && String(unit.coverImage).trim().length > 0) {
                thumbUrl = resolveMediaUrl(unit.coverImage);
            } else if (unit.image && String(unit.image).trim().length > 0) {
                thumbUrl = resolveMediaUrl(unit.image);
            }

            var thumbHtml = thumbUrl
                ? '<img src="' + escapeHtml(thumbUrl) + '" class="roomify-bulk-room-thumb" onerror="window.roomifyRetryImg(this, false);" />' +
                  '<div class="roomify-bulk-room-thumb-fallback" style="display:none; cursor:pointer;" title="Reload photo" onclick="event.stopPropagation(); var im=this.previousElementSibling; if(im){im.removeAttribute(\'data-failed-final\'); im.setAttribute(\'data-retry-count\',\'0\'); im.style.display=\'\'; this.style.display=\'none\'; var b=im.getAttribute(\'data-base-src\')||im.src; im.src=b+(b.indexOf(\'?\')>=0?\'&\':\'?\')+\'_imgRetry=click_\'+Date.now();}">↻</div>'
                : '<div class="roomify-bulk-room-thumb-fallback">🏠</div>';

            var unitPrice = Number(unit.price) > 0 ? (formatCompactPrice(unit.price) + "/mo") : "On request";
            var animDelay = Math.min(idx * 45, 360);
            var bKeySafe = escapeHtml(getBuildingPopupKey(building));
            var shortChip = unitNumStr ? ("U-" + unitNumStr) : ("#" + (idx + 1));

            roomsBadgeHtml +=
                '<button type="button" data-unit-status="' + escapeHtml(statusUpper) + '" class="roomify-bulk-room-badge' + badgeModifier + '" style="animation-delay:' + animDelay + 'ms;" onclick="event.stopPropagation(); window.roomifySelectBuildingUnit(\'' + bKeySafe + '\', \'' + escapeHtml(unit.id) + '\', event);">' +
                    thumbHtml +
                    '<div class="roomify-bulk-room-info">' +
                        '<div class="roomify-bulk-room-row">' +
                            '<div class="roomify-bulk-room-top">' +
                                '<span class="roomify-bulk-unit-chip">' + escapeHtml(shortChip) + '</span>' +
                                '<div class="roomify-bulk-room-title" title="' + escapeHtml(unitLabel) + '">' + escapeHtml(unitLabel) + '</div>' +
                            '</div>' +
                            '<div class="roomify-bulk-room-price">' + escapeHtml(unitPrice) + '</div>' +
                        '</div>' +
                        '<div class="roomify-bulk-room-row">' +
                            '<div class="roomify-bulk-room-meta" title="' + escapeHtml(metaParts.join(" • ")) + '">' + escapeHtml(metaParts.join(" • ")) + '</div>' +
                            '<div class="roomify-bulk-room-actions">' +
                                '<span class="roomify-bulk-room-status ' + statusClass + '">' +
                                    '<span class="roomify-bulk-room-dot"></span>' +
                                    escapeHtml(statusLabel) +
                                '</span>' +
                                '<span class="roomify-bulk-room-open">→</span>' +
                            '</div>' +
                        '</div>' +
                    '</div>' +
                '</button>';
        });
        roomsBadgeHtml += '<div class="roomify-bulk-empty-filter" style="display:none;padding:14px;text-align:center;font-size:11.5px;font-weight:700;color:#64748B;">No rooms match this status filter.</div>';
        roomsBadgeHtml += '</div>';

        var primaryRoom = roomsList.find(function(r) { return (normalizePropertyStatus(r.status || "AVAILABLE") || "AVAILABLE") === "AVAILABLE"; }) || roomsList[0];
        var primaryRoomId = escapeHtml(primaryRoom ? primaryRoom.id : "");

        var bldPillClass = available > 0 ? 'is-available' : (inProcess > 0 ? 'is-pending' : 'is-full');
        var bldPillText = available > 0
            ? (available + ' / ' + total + ' Rooms Available')
            : (inProcess > 0 ? (inProcess + ' / ' + total + ' In Process') : ('0 / ' + total + ' Rented'));
        var bldStatusBg = available > 0 ? '#16A34A' : (inProcess > 0 ? '#FACC15' : '#DC2626');
        var bldStatusFg = available > 0 ? '#FFFFFF' : (inProcess > 0 ? '#422006' : '#FFFFFF');
        var bldStatusDot = available > 0 ? '#FFFFFF' : (inProcess > 0 ? '#422006' : '#FFFFFF');
        var bldStatusLabel = available > 0
            ? (available + ' / ' + total + ' Available')
            : (inProcess > 0 ? (inProcess + ' / ' + total + ' In Process') : 'All Rented');

        return (
            '<div class="roomify-popup-container-wrapper" onclick="event.stopPropagation();" onmousedown="event.stopPropagation();" onmouseup="event.stopPropagation();">' +
            '<div class="roomify-popup">' +
            '<div class="roomify-popup-header">' +
            '<div style="flex:1;min-width:0;">' +
            '<div class="roomify-building-hero-badge">' +
                '<div class="roomify-bld-badge-icon">' +
                    '<span class="roomify-bld-pulse-beacon"></span>' +
                    '🏢' +
                '</div>' +
                '<div class="roomify-bld-badge-content">' +
                    '<div class="roomify-bld-badge-label">BULK HOUSE • MULTI-UNIT</div>' +
                    '<div class="roomify-bld-badge-stats">' +
                        '<span class="roomify-bld-avail-pill ' + bldPillClass + '">' +
                            '<span class="roomify-bld-live-dot"></span>' +
                            bldPillText +
                        '</span>' +
                    '</div>' +
                '</div>' +
                '<div class="roomify-bld-accent-tag">★ ' + total + '</div>' +
            '</div>' +
            '<div class="roomify-popup-title" title="' + title + '">' + title + '</div>' +
            '</div>' +
            '<button class="roomify-popup-close" data-roomify-close-popup="true">✕</button>' +
            '</div>' +

            '<div class="roomify-popup-location">' +
            '<span class="roomify-popup-location-text" title="' + address + '">' + address + '</span>' +
            '</div>' +

            '<div class="roomify-popup-price-row">' +
            '<div>' +
            '<div class="roomify-popup-price-label">RENT RANGE</div>' +
            '<div class="roomify-popup-price">' + priceRangeText + '</div>' +
            '</div>' +
            '<div class="roomify-popup-status" style="background:' + bldStatusBg + ';color:' + bldStatusFg + ';font-weight:900;">' +
            '<span class="roomify-popup-status-dot" style="background:' + bldStatusDot + ';"></span>' +
            bldStatusLabel +
            '</div>' +
            '</div>' +

            '<div class="roomify-bulk-rooms-header">' +
            '<div class="roomify-popup-price-label" style="margin:0;">ALL ROOMS (' + total + ')</div>' +
            (total > 3 ? '<span class="roomify-bulk-scroll-hint">Scroll ↕</span>' : '') +
            '</div>' +
            filterRowHtml +
            roomsBadgeHtml +

            '<div style="display:flex;gap:8px;margin-top:10px;">' +
            '<button class="roomify-popup-button" style="flex:1;cursor:pointer;margin-top:0;" onclick="window.roomifyOnViewDetailsClick(\'' + primaryRoomId + '\', event);">' +
            'View Building & All Units' +
            '</button>' +
            '<button type="button" style="flex:0 0 auto;height:44px;padding:0 12px;border-radius:12px;border:1.5px solid #1A73E8;background:#EFF6FF;color:#1A73E8;font-family:inherit;font-size:12.5px;font-weight:800;cursor:pointer;display:inline-flex;align-items:center;gap:5px;" onclick="event.stopPropagation(); window.open(\'https://www.google.com/maps/dir/?api=1&destination=\' + (primaryRoom.latitude || primaryRoom.lat || 0) + \',\' + (primaryRoom.longitude || primaryRoom.lng || 0), \'_blank\', \'noopener,noreferrer\');" title="Navigate with Google Maps">' +
            '<svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round"><polygon points="3 11 22 2 13 21 11 13 3 11"></polygon></svg>' +
            '<span>Navigate</span>' +
            '</button>' +
            '</div>' +

            '</div>' +
            '</div>'
        );
    }


    /*
     * ============================================================
     * SEARCH COUNT
     * ============================================================
     */

    function showSearchCount(
        count,
        total
    ) {

        var element =
            document.getElementById(
                "roomify-search-count"
            );

        if (!element) {

            element =
                document.createElement(
                    "div"
                );

            element.id =
                "roomify-search-count";

            element.className =
                "roomify-search-count";

            document.body.appendChild(
                element
            );
        }

        element.textContent =
            count +
            " of " +
            total +
            " properties";

        element.style.display =
            "block";
    }


    function hideSearchCount() {

        var element =
            document.getElementById(
                "roomify-search-count"
            );

        if (element) {

            element.style.display =
                "none";
        }
    }


    /*
     * ============================================================
     * CREATE MAP
     * ============================================================
     */

    window.roomifyCreateMap =
        function () {

            console.log(
                "Roomify: createMap() called"
            );

            try {
                var container =
                    document.getElementById(
                        "google-map-container"
                    );

                if (!container) {

                    console.error(
                        "Roomify: map container not found"
                    );

                    return;
                }

                if (
                    !window.google ||
                    !window.google.maps
                ) {

                    console.error(
                        "Roomify: Google Maps API not loaded"
                    );

                    return;
                }

                if (
                    window.roomifyMap
                ) {

                    console.log(
                        "Roomify: map already exists"
                    );

                    installMapControls();

                    return;
                }


                container.style.display =
                    "block";

                container.style.visibility =
                    "visible";

                container.style.opacity =
                    "1";

                container.style.zIndex =
                    "9999";


                var savedMapType = "roadmap";
                try {
                    if (window.localStorage && window.localStorage.getItem("roomify_map_type") === "hybrid") {
                        savedMapType = "hybrid";
                    }
                } catch (e) {}
                window.roomifyCurrentMapType = savedMapType;

                window.roomifyMap =
                    new google.maps.Map(
                        container,
                        {

                            center: {
                                lat: -6.7924,
                                lng: 39.2083
                            },

                            zoom: 11,

                            mapTypeId:
                                savedMapType,

                            draggable:
                                true,

                            gestureHandling:
                                "greedy",

                            scrollwheel:
                                true,

                            disableDoubleClickZoom:
                                false,

                            zoomControl:
                                !isMobileViewport(),

                            fullscreenControl:
                                !isMobileViewport(),

                            streetViewControl:
                                false,

                            mapTypeControl:
                                false,

                            rotateControl:
                                false,

                            keyboardShortcuts:
                                !isMobileViewport(),

                            clickableIcons:
                                false,

                            tilt:
                                0,

                            styles:
                                savedMapType === "hybrid" ? null : MAP_STYLE_DETAILED
                        }
                    );
                window._roomifyLastIsSmall = isMobileViewport();

                if (!window.roomifyZoomListenerRegistered && window.roomifyMap) {
                    window.roomifyMap.addListener("zoom_changed", function() {
                        console.log("Roomify: zoom changed to " + window.roomifyMap.getZoom());
                        refreshMarkerIcons();
                    });
                    window.roomifyZoomListenerRegistered = true;
                }
                refreshMarkerIcons();

                /*
                 * Click on map background:
                 *
                 * 1. Unpin the popup
                 * 2. Hide the info window
                 * 3. Clear selected room
                 */
                window.roomifyMap.addListener(
                    "click",
                    function () {

                        console.log(
                            "Roomify: map clicked, closing popup"
                        );

                        window.roomifyPopupPinned = false;

                        if (
                            window.roomifyInfoOverlay
                        ) {

                            window.roomifyInfoOverlay.hide();
                        }

                        window.roomifySelectedRoomId = null;

                        refreshMarkerIcons();
                    }
                );

                createRoomInfoOverlay();

                /*
                 * IMPORTANT:
                 *
                 * Install Search + Menu as Google Maps controls.
                 */
                installMapControls();

                /*
                 * Install camera idle listener for debounced viewport fetching
                 */
                window.roomifyMap.addListener("idle", function() {
                    if (typeof fetchViewportMarkers === "function") {
                        fetchViewportMarkers();
                    }
                });


                console.log(
                    "Roomify: Google Map created successfully"
                );
            } catch (err) {
                console.error("Roomify: Error creating Google Map:", err);
            }
        };


    window.roomifyFitMapToRooms = function(roomsJson) {
        if (!window.roomifyMap || !window.google || !window.google.maps) return;

        var rooms = [];
        try {
            rooms = JSON.parse(roomsJson);
        } catch (e) {
            console.error("Roomify: Failed to parse rooms for fitBounds", e);
            return;
        }

        if (rooms.length === 0) return;

        var validRooms = [];
        rooms.forEach(function(room) {
            var lat = Number(room.latitude !== undefined ? room.latitude : room.lat);
            var lng = Number(room.longitude !== undefined ? room.longitude : room.lng);

            if (isFinite(lat) && isFinite(lng) && lat !== 0 && lng !== 0) {
                validRooms.push({ lat: lat, lng: lng });
            }
        });

        if (validRooms.length === 0) {
            console.warn("Roomify: No valid coordinates for fitBounds");
            return;
        }

        if (validRooms.length === 1) {
            var pos = validRooms[0];
            console.log("Roomify: Centering map to single property at " + pos.lat + ", " + pos.lng);
            window.roomifyMap.setCenter(new google.maps.LatLng(pos.lat, pos.lng));
            window.roomifyMap.setZoom(16);
            return;
        }

        var bounds = new google.maps.LatLngBounds();
        validRooms.forEach(function(pos) {
            bounds.extend(new google.maps.LatLng(pos.lat, pos.lng));
        });

        console.log("Roomify: Fitting map to " + validRooms.length + " markers");
        window.roomifyMap.fitBounds(bounds);

        var listener = google.maps.event.addListener(window.roomifyMap, "idle", function() {
            if (window.roomifyMap.getZoom() > 16) window.roomifyMap.setZoom(16);
            google.maps.event.removeListener(listener);
        });
    };


    /*
     * ============================================================
     * FULL PRICE
     * ============================================================
     */

    function formatFullPrice(price) {
        var value = Number(price);
        if (!isFinite(value) || value <= 0) {
            return "Price on request";
        }
        var curr = window.roomifyActiveCurrency || "TZS";
        if (curr === "USD") {
            var usdVal = Math.round(value / 2650.0);
            return "$" + usdVal.toLocaleString("en-US");
        }
        return "TZS " + Math.round(value).toLocaleString("en-US");
    }

    window.roomifyActiveCurrency = (function() {
        try {
            return localStorage.getItem("roomify_currency") === "USD" ? "USD" : "TZS";
        } catch(e) {
            return "TZS";
        }
    })();

    window.setRoomifyCurrency = function (curr) {
        if (!curr) return;
        var newCurr = String(curr).toUpperCase() === "USD" ? "USD" : "TZS";
        window.roomifyActiveCurrency = newCurr;

        try {
            localStorage.setItem("roomify_currency", newCurr);
        } catch(e) {}

        // 1. Update HTML Filter Drawer UI pill buttons
        var tzsBtn = document.getElementById("sidebar-curr-tzs");
        var usdBtn = document.getElementById("sidebar-curr-usd");
        if (tzsBtn && usdBtn) {
            if (newCurr === "TZS") {
                tzsBtn.style.background = "#1E296B";
                tzsBtn.style.color = "#ffffff";
                tzsBtn.classList.add("active");
                usdBtn.style.background = "transparent";
                usdBtn.style.color = "#64748B";
                usdBtn.classList.remove("active");
            } else {
                usdBtn.style.background = "#1E296B";
                usdBtn.style.color = "#ffffff";
                usdBtn.classList.add("active");
                tzsBtn.style.background = "transparent";
                tzsBtn.style.color = "#64748B";
                tzsBtn.classList.remove("active");
            }
        }

        // 2. Update Max budget prefix and placeholder
        var prefixEl = document.getElementById("sidebar-budget-prefix");
        if (prefixEl) {
            prefixEl.textContent = newCurr;
        }

        var budgetInput = document.getElementById("sidebar-budget-input");
        if (budgetInput) {
            var isSw = (window.roomifyLocalization && window.roomifyLocalization.languageCode === "sw");
            budgetInput.placeholder = isSw ? ("Hadi " + newCurr) : ("Max " + newCurr);
        }

        // 3. Refresh map price markers & popup info window
        if (typeof refreshMarkerIcons === "function") {
            refreshMarkerIcons();
        }
        if (window.roomifyInfoOverlay && window.roomifyCurrentOverlayData) {
            var data = window.roomifyCurrentOverlayData;
            window.roomifyInfoOverlay.setContent(buildPopupContent(data.room, data.building));
        }

        // 4. Dispatch custom events for Kotlin & Market sync
        document.dispatchEvent(new CustomEvent("roomify-currency-change", { detail: newCurr }));
        document.dispatchEvent(new CustomEvent("roomifyCurrencyChange", { detail: newCurr }));
        window.dispatchEvent(new CustomEvent("roomify-currency-change", { detail: newCurr }));
    };

    window.roomifySetCurrency = window.setRoomifyCurrency;

    /*
     * ============================================================
     * COMPACT PRICE
     * ============================================================
     */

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

    function formatCompactPrice(price) {
        var value = Number(price);
        if (!isFinite(value) || value <= 0) {
            return "0";
        }
        var curr = window.roomifyActiveCurrency || "TZS";
        if (curr === "USD") {
            var usdVal = value / 2650.0;
            return "$" + formatCompactNumberJs(usdVal);
        }
        return formatCompactNumberJs(value);
    }

    function formatCompactRange(minPrice, maxPrice) {
        var minStr = formatCompactPrice(minPrice);
        var maxStr = formatCompactPrice(maxPrice);
        if (minPrice === maxPrice || minStr === maxStr) return minStr;
        return minStr + "–" + maxStr;
    }

    /*
     * ============================================================
     * STATUS
     * ============================================================
     */

    function statusText(status) {
        var normalized = normalizePropertyStatus(status || "AVAILABLE") || "AVAILABLE";
        switch (normalized) {
            case "AVAILABLE": return "Available";
            case "PENDING": return "In Process";
            case "RENTED": return "Rented";
            default: return normalized.charAt(0) + normalized.slice(1).toLowerCase();
        }
    }

    function statusColor(status) {
        var normalized = normalizePropertyStatus(status || "AVAILABLE") || "AVAILABLE";
        switch (normalized) {
            case "AVAILABLE": return "#16A34A";
            case "PENDING": return "#EAB308";
            case "RENTED": return "#DC2626";
            default: return "#16A34A";
        }
    }

    function statusAlpha(status) {
        return 1.0;
    }

    /*
     * ============================================================
     * ESCAPE HTML
     * ============================================================
     */

    function escapeHtml(value) {
        return String(value || "")
            .replace(/&/g, "&amp;")
            .replace(/</g, "&lt;")
            .replace(/>/g, "&gt;")
            .replace(/"/g, "&quot;")
            .replace(/'/g, "&#039;");
    }

    /*
     * ============================================================
     * PRICE ICON & PILLS
     * ============================================================
     */

    function getStatusPinPalette(normalizedStatus) {
        var norm = normalizePropertyStatus(normalizedStatus || "AVAILABLE") || "AVAILABLE";
        if (norm === "PENDING") {
            return {
                primary: "#FACC15",
                secondary: "#CA8A04",
                innerBg: "#EAB308",
                pulse: "#FACC15",
                glyph: "#422006"
            };
        }
        if (norm === "RENTED") {
            return {
                primary: "#EF4444",
                secondary: "#B91C1C",
                innerBg: "#DC2626",
                pulse: "#EF4444",
                glyph: "#FFFFFF"
            };
        }
        return {
            primary: "#22C55E",
            secondary: "#15803D",
            innerBg: "#16A34A",
            pulse: "#22C55E",
            glyph: "#FFFFFF"
        };
    }

    function buildVerticalPricePinSvg(opts) {
        var text = opts.text || "";
        var status = opts.status || "AVAILABLE";
        var selected = !!opts.selected;
        var hovered = !!opts.hovered;
        var isBuilding = !!opts.isBuilding;
        var countBadge = opts.countBadge || "";

        var bg = "#16A34A";
        var textCol = "#FFFFFF";
        var iconCol = "#FFFFFF";
        var alpha = 1.0;

        var normStatus = normalizePropertyStatus(status || "AVAILABLE") || "AVAILABLE";
        if (normStatus === "PENDING") {
            bg = "#FACC15";
            textCol = "#0F172A";
            iconCol = "#0F172A";
            alpha = 1.0;
        } else if (normStatus === "RENTED") {
            bg = "#DC2626";
            textCol = "#FFFFFF";
            iconCol = "#FFFFFF";
            alpha = 0.85;
        }

        var scale = selected ? 1.1 : (hovered ? 1.05 : 1.0);
        var charWidth = 6.8;
        var rawTextW = text.length * charWidth;
        var padX = 10;
        var cardW = Math.max(isBuilding ? 48 : 42, Math.round(rawTextW + padX * 2));
        var cardH = 36;
        var tipH = 7;
        var rx = 8;

        var strokeW = selected ? 3.0 : 1.8;
        var strokeCol = "#FFFFFF";

        var margin = Math.ceil(strokeW + 4);
        var totalW = cardW + margin * 2;
        var totalH = cardH + tipH + margin * 2;

        var x = margin;
        var y = margin;
        var centerX = x + cardW / 2;
        var cardBottom = y + cardH;
        var tipBottom = cardBottom + tipH;

        var uid = "vpin_" + (isBuilding ? "b" : "s") + "_" + normStatus + (selected ? "_sel" : "") + (countBadge ? "_c" : "");

        var pathD =
            "M " + (x + rx) + " " + y + " " +
            "H " + (x + cardW - rx) + " " +
            "A " + rx + " " + rx + " 0 0 1 " + (x + cardW) + " " + (y + rx) + " " +
            "V " + (cardBottom - rx) + " " +
            "A " + rx + " " + rx + " 0 0 1 " + (x + cardW - rx) + " " + cardBottom + " " +
            "H " + (centerX + 5) + " " +
            "L " + centerX + " " + tipBottom + " " +
            "L " + (centerX - 5) + " " + cardBottom + " " +
            "H " + (x + rx) + " " +
            "A " + rx + " " + rx + " 0 0 1 " + x + " " + (cardBottom - rx) + " " +
            "V " + (y + rx) + " " +
            "A " + rx + " " + rx + " 0 0 1 " + (x + rx) + " " + y + " " +
            "Z";

        var houseIconSvg =
            '<path d="M7 1L1 6v6.5A1.5 1.5 0 0 0 2.5 14h3V10h3v4h3a1.5 1.5 0 0 0 1.5-1.5V6L7 1z" fill="' + iconCol + '"/>';

        var buildingIconSvg =
            '<path d="M2 13.5V2a1 1 0 0 1 1-1h8a1 1 0 0 1 1 1v11.5h1.5v1H1.5v-1H2zm2.5-9.5v2h2v-2h-2zm4 0v2h2v-2h-2zm-4 3.5v2h2v-2h-2zm4 0v2h2v-2h-2zm-4 3.5v3.5h2v-3.5h-2zm4 0v3.5h2v-3.5h-2z" fill="' + iconCol + '"/>';

        var iconSvg = isBuilding ? buildingIconSvg : houseIconSvg;

        var badgeSvg = countBadge ? (
            '<g transform="translate(' + (x + cardW - 2) + ', ' + (y + 2) + ')">' +
              '<circle cx="0" cy="0" r="9" fill="#FFFFFF"/>' +
              '<circle cx="0" cy="0" r="7.5" fill="#0F172A"/>' +
              '<text x="0" y="3.2" text-anchor="middle" font-family="system-ui, -apple-system, sans-serif" font-size="8.5" font-weight="900" fill="#FFFFFF">' + escapeHtml(countBadge) + '</text>' +
            '</g>'
        ) : '';

        var shadowFilter = selected
            ? '<filter id="sh_' + uid + '" x="-20%" y="-20%" width="140%" height="140%"><feDropShadow dx="0" dy="3" stdDeviation="3" flood-color="#0F172A" flood-opacity="0.45"/></filter>'
            : '<filter id="sh_' + uid + '" x="-20%" y="-20%" width="140%" height="140%"><feDropShadow dx="0" dy="2" stdDeviation="2" flood-color="#0F172A" flood-opacity="0.28"/></filter>';

        var finalW = Math.round(totalW * scale);
        var finalH = Math.round(totalH * scale);

        var svg =
            '<svg xmlns="http://www.w3.org/2000/svg" width="' + finalW + '" height="' + finalH + '" viewBox="0 0 ' + totalW + ' ' + totalH + '">' +
            '<defs>' + shadowFilter + '</defs>' +
            '<g opacity="' + alpha + '">' +
              '<path d="' + pathD + '" fill="' + bg + '" stroke="' + strokeCol + '" stroke-width="' + strokeW + '" filter="url(#sh_' + uid + ')"/>' +
              '<text x="' + centerX + '" y="' + (y + 15) + '" text-anchor="middle" font-family="system-ui, -apple-system, Arial, sans-serif" font-size="11.5" font-weight="900" fill="' + textCol + '" style="white-space:nowrap;">' + escapeHtml(text) + '</text>' +
              '<g transform="translate(' + (centerX - 7) + ', ' + (y + 19) + ')">' +
                iconSvg +
              '</g>' +
              badgeSvg +
            '</g>' +
            '</svg>';

        return {
            url: "data:image/svg+xml;charset=UTF-8," + encodeURIComponent(svg),
            scaledSize: new google.maps.Size(finalW, finalH),
            anchor: new google.maps.Point(Math.round(finalW / 2), finalH)
        };
    }

    function createPriceIcon(
        price,
        status,
        selected,
        isComplex,
        isViewed,
        isSaved,
        hovered
    ) {
        var normStatus = normalizePropertyStatus(status || "AVAILABLE") || "AVAILABLE";
        var priceText = formatCompactPrice(price);
        return buildVerticalPricePinSvg({
            text: priceText,
            status: normStatus,
            selected: selected,
            hovered: hovered,
            isBuilding: false,
            countBadge: ""
        });
    }

    function createBuildingPriceIcon(
        minPrice,
        totalRooms,
        availableRooms,
        inProcessRooms,
        selected,
        hovered,
        isViewed,
        isSaved,
        maxPriceVal
    ) {
        var bStatus = availableRooms > 0 ? "AVAILABLE" : ((inProcessRooms || 0) > 0 ? "PENDING" : "RENTED");
        var countBadge = String(totalRooms > 99 ? "99+" : totalRooms);
        var minP = Number(minPrice) || 0;
        var maxP = Number(maxPriceVal) || minP;
        var rangeText = formatCompactRange(minP, maxP);

        return buildVerticalPricePinSvg({
            text: rangeText,
            status: bStatus,
            selected: selected,
            hovered: hovered,
            isBuilding: true,
            countBadge: countBadge
        });
    }


    /*
     * ============================================================
     * BUILD POPUP CONTENT - ANDROID STYLE (WITH FIX)
     * ============================================================
     */

    function formatLocationDisplayJs(str, room) {
        if (room) {
            if (room.areaName && String(room.areaName).trim().length > 0 && !String(room.areaName).startsWith("Coordinates:")) {
                var area = String(room.areaName).trim();
                var city = (room.city && !String(room.city).startsWith("Coordinates:")) ? String(room.city).trim() : "Dar es Salaam";
                return area.toLowerCase().includes(city.toLowerCase()) ? area : (area + ", " + city);
            }
            if (Array.isArray(room.neighbourhoodPlaces) && room.neighbourhoodPlaces.length > 0) {
                return room.neighbourhoodPlaces[0];
            }
            if (room.location && !String(room.location).startsWith("Coordinates:") && String(room.location).trim().length > 0) {
                return String(room.location).trim();
            }
            if (room.city && !String(room.city).startsWith("Coordinates:") && String(room.city).trim().length > 0) {
                return String(room.city).trim() + ", Tanzania";
            }
        }
        if (str) {
            var clean = String(str).replace(/^Coordinates:\s*[-\d.,\s]+/i, '').trim();
            var isCoords = /^-?\d+(\.\d+)?,[\s]*-?\d+(\.\d+)?$/.test(clean);
            if (!isCoords && clean.length > 0) {
                return clean;
            }
        }
        return "Dar es Salaam, Tanzania";
    }

    function buildPopupContent(room, parentBuilding) {

        var unitTag = (room.unitNumber && String(room.unitNumber).trim().length > 0)
            ? ("Unit " + String(room.unitNumber).trim())
            : "";
        var floorTag = (room.floorNumber !== undefined && room.floorNumber !== null && Number(room.floorNumber) > 0)
            ? ("Floor " + room.floorNumber)
            : "";

        var title =
            escapeHtml(
                room.title || unitTag || "Modern apartment"
            );

        var price =
            escapeHtml(
                formatFullPrice(
                    room.price
                )
            );

        var vStatus =
            String(
                room.verificationStatus || ""
            ).toUpperCase();

        var status = normalizePropertyStatus(room.status || "AVAILABLE") || "AVAILABLE";

        var statusLabel = escapeHtml(statusText(status));
        var statusContainerBg = "#16A34A";
        var statusDotBg = "#FFFFFF";
        var statusTextColor = "#FFFFFF";

        if (status === "PENDING") {
            statusLabel = "In Process";
            statusContainerBg = "#FACC15";
            statusDotBg = "#422006";
            statusTextColor = "#422006";
        } else if (status === "RENTED") {
            statusLabel = "Rented";
            statusContainerBg = "#DC2626";
            statusDotBg = "#FFFFFF";
            statusTextColor = "#FFFFFF";
        } else if (vStatus === "PENDING") {
            statusLabel = "Pending Verification";
            statusContainerBg = "#FACC15";
            statusDotBg = "#422006";
            statusTextColor = "#422006";
        } else if (vStatus === "REJECTED") {
            statusLabel = "Rejected";
            statusContainerBg = "#DC2626";
            statusDotBg = "#FFFFFF";
            statusTextColor = "#FFFFFF";
        }

        var address =
            escapeHtml(
                room.address || ""
            );

        var propertyType =
            escapeHtml(
                (room.category || room.propertyType || "APARTMENT").toUpperCase()
            );

        var locationDisplay = escapeHtml(formatLocationDisplayJs(address, room));

        var photos = [];
        if (Array.isArray(room.fullImageUrls) && room.fullImageUrls.length > 0) {
            photos = room.fullImageUrls.filter(function(u) { return u && String(u).trim().length > 0; });
        } else if (Array.isArray(room.images) && room.images.length > 0) {
            photos = room.images.filter(function(u) { return u && String(u).trim().length > 0; });
        } else if (room.firstImageUrl && String(room.firstImageUrl).trim().length > 0) {
            photos = [room.firstImageUrl];
        } else if (room.imageUrl && String(room.imageUrl).trim().length > 0) {
            photos = [room.imageUrl];
        } else if (room.coverImage && String(room.coverImage).trim().length > 0) {
            photos = [room.coverImage];
        } else if (room.image && String(room.image).trim().length > 0) {
            photos = [room.image];
        }

        var imageHtml = "";
        if (photos.length > 0) {
            var resolvedImg = resolveMediaUrl(photos[0]);
            var photoBadge = photos.length > 1 ? '<div style="position:absolute; bottom:8px; right:8px; background:rgba(15,23,42,0.8); color:#FFFFFF; padding:3px 8px; border-radius:12px; font-size:10px; font-weight:bold; z-index:2;">1 / ' + photos.length + '</div>' : '';
            imageHtml =
                '<div class="roomify-popup-image-container" style="position:relative; height:150px; border-radius:12px; overflow:hidden; margin:10px 0; background:#F1F5F9;">' +
                photoBadge +
                '<img src="' + escapeHtml(resolvedImg) + '" class="roomify-popup-image" style="width:100%; height:150px; object-fit:cover; border-radius:12px;" onerror="window.roomifyRetryImg(this, false);" />' +
                '<div style="display:none; flex-direction:column; gap:6px; align-items:center; justify-content:center; width:100%; height:100%; color:#1A237E; font-size:12px; font-weight:700; cursor:pointer;" onclick="event.stopPropagation(); var im=this.previousElementSibling; if(im){im.removeAttribute(\'data-failed-final\'); im.setAttribute(\'data-retry-count\',\'0\'); im.style.display=\'\'; this.style.display=\'none\'; var b=im.getAttribute(\'data-base-src\')||im.src; im.src=b+(b.indexOf(\'?\')>=0?\'&\':\'?\')+\'_imgRetry=click_\'+Date.now();}">↻ Tap to reload photo</div>' +
                '</div>';
        } else {
            imageHtml =
                '<div class="roomify-popup-image-container" style="position:relative; height:150px; border-radius:12px; overflow:hidden; margin:10px 0; background:#F1F5F9; display:flex; align-items:center; justify-content:center;">' +
                '<div style="display:flex; align-items:center; justify-content:center; width:100%; height:100%; color:#94A3B8; font-size:32px;">📷</div>' +
                '</div>';
        }

        var featuresHtml = "";
        var features = [];

        if (Number(room.roomsCount) > 0) {
            features.push(Number(room.roomsCount) + (Number(room.roomsCount) === 1 ? " Bed" : " Beds"));
        }
        if (Number(room.bathroomsCount) > 0) {
            features.push(Number(room.bathroomsCount) + (Number(room.bathroomsCount) === 1 ? " Bath" : " Baths"));
        }
        if (Number(room.area) > 0) {
            features.push(Math.round(Number(room.area)) + " m²");
        }
        if (Array.isArray(room.amenities)) {
            room.amenities.slice(0, 2).forEach(function(am) {
                if (am && String(am).trim().length > 0) {
                    features.push(escapeHtml(String(am).trim()));
                }
            });
        }

        if (features.length > 0) {
            featuresHtml = '<div class="roomify-popup-features">';
            features.forEach(function (feature) {
                featuresHtml +=
                    '<span class="roomify-popup-feature">' +
                    feature +
                    '</span>';
            });
            featuresHtml += '</div>';
        }

        var backToBulkHtml = "";
        if (parentBuilding && Array.isArray(parentBuilding.rooms) && parentBuilding.rooms.length > 1) {
            var bKey = escapeHtml(getBuildingPopupKey(parentBuilding));
            var totalUnits = parentBuilding.totalRooms || parentBuilding.rooms.length;
            backToBulkHtml =
                '<div style="margin-bottom:8px;display:flex;align-items:center;justify-content:space-between;gap:8px;">' +
                    '<button type="button" onclick="event.stopPropagation(); window.roomifyReturnToBuildingPopup(\'' + bKey + '\', event);" ' +
                    'style="display:inline-flex;align-items:center;gap:5px;padding:4px 10px;border-radius:999px;border:1px solid #BFDBFE;background:#EFF6FF;color:#1D4ED8;font-size:11px;font-weight:800;cursor:pointer;">' +
                        '← All Rooms (' + totalUnits + ')' +
                    '</button>' +
                    (unitTag ? '<span style="font-size:10.5px;font-weight:800;color:#142170;background:#EEF2FF;border:1px solid #C7D2FE;padding:3px 8px;border-radius:999px;">' + escapeHtml(unitTag + (floorTag ? " • " + floorTag : "")) + '</span>' : '') +
                '</div>';
        } else if (unitTag || floorTag) {
            backToBulkHtml =
                '<div style="margin-bottom:6px;display:flex;align-items:center;gap:6px;">' +
                    '<span style="font-size:10.5px;font-weight:800;color:#142170;background:#EEF2FF;border:1px solid #C7D2FE;padding:2px 8px;border-radius:999px;">' +
                        escapeHtml([unitTag, floorTag].filter(Boolean).join(" • ")) +
                    '</span>' +
                '</div>';
        }

        var advMonths = Number(room.rentAdvanceMonths || 0);
        var upfrontHtml = (Number(room.price) > 0 && advMonths > 0)
            ? '<div style="font-size:10.5px;font-weight:700;color:#0284C7;margin-top:2px;">Upfront: ' + advMonths + ' mo (' + escapeHtml(formatCompactPrice(Number(room.price) * advMonths)) + ')</div>'
            : '';

        var ownerNameStr = room.ownerName && String(room.ownerName).trim().length > 0 ? String(room.ownerName).trim() : "";
        var ownerBadgeHtml = ownerNameStr
            ? '<div style="display:flex;align-items:center;justify-content:space-between;gap:8px;padding:7px 10px;border-radius:10px;background:#F8FAFC;border:1px solid #E2E8F0;margin-bottom:10px;font-size:11px;">' +
                '<span style="font-weight:700;color:#0F172A;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;">👤 ' + escapeHtml(ownerNameStr) + '</span>' +
                '<span style="font-weight:800;color:' + (room.isDirectByOwner === false ? '#1D4ED8' : '#047857') + ';flex-shrink:0;">' +
                    (room.isDirectByOwner === false ? 'Verified Agent' : 'Direct Owner') +
                '</span>' +
              '</div>'
            : '';

        var descText = room.description && String(room.description).trim().length >= 8
            ? String(room.description).trim()
            : "";
        var descHtml = descText
            ? '<div style="font-size:11.5px;color:#475569;line-height:1.4;margin-bottom:8px;display:-webkit-box;-webkit-line-clamp:2;-webkit-box-orient:vertical;overflow:hidden;">' + escapeHtml(descText) + '</div>'
            : '';

        var buttonText = "View Property Details";
        var buttonStyle = 'style="cursor:pointer;"';
        var safeRoomId = escapeHtml(room.id);

        return (
            '<div class="roomify-popup-container-wrapper" ' +
            'onclick="event.stopPropagation();" ' +
            'onmousedown="event.stopPropagation();" ' +
            'onmouseup="event.stopPropagation();">' +

            '<div class="roomify-popup">' +

            backToBulkHtml +

            '<div class="roomify-popup-header">' +

            '<div style="flex:1;min-width:0;">' +
            '<div class="roomify-popup-property-type">' +
            propertyType +
            '</div>' +
            '<div class="roomify-popup-title" title="' + title + '">' +
            title +
            '</div>' +
            '</div>' +

            '<button class="roomify-popup-close" data-roomify-close-popup="true">' +
            '✕' +
            '</button>' +

            '</div>' +

            imageHtml +

            '<div class="roomify-popup-location">' +
            '<span class="roomify-popup-location-text" title="' + locationDisplay + '">' +
            locationDisplay +
            '</span>' +
            '</div>' +

            '<div class="roomify-popup-price-row">' +
            '<div>' +
            '<div class="roomify-popup-price-label">MONTHLY RENT</div>' +
            '<div class="roomify-popup-price">' + price + '</div>' +
            upfrontHtml +
            '</div>' +
            '<div class="roomify-popup-status" style="background:' + statusContainerBg + '; color:' + statusTextColor + ';">' +
            '<span class="roomify-popup-status-dot" style="background:' + statusDotBg + ';"></span>' +
            statusLabel +
            '</div>' +
            '</div>' +

            descHtml +
            featuresHtml +
            ownerBadgeHtml +

            '<div style="display:flex;gap:8px;margin-top:6px;">' +
            '<button class="roomify-popup-button" ' + buttonStyle +
            ' style="flex:1;margin-top:0;cursor:pointer;"' +
            ' onclick="window.roomifyOnViewDetailsClick(\'' + safeRoomId + '\', event);"' +
            ' data-roomify-view-details="' + safeRoomId + '">' +
            buttonText +
            '</button>' +
            '<button type="button" ' +
            ' style="flex:0 0 auto;height:44px;padding:0 12px;border-radius:12px;border:1.5px solid #1A73E8;background:#EFF6FF;color:#1A73E8;font-family:inherit;font-size:12.5px;font-weight:800;cursor:pointer;display:inline-flex;align-items:center;gap:5px;white-space:nowrap;"' +
            ' onclick="event.stopPropagation(); window.open(\'https://www.google.com/maps/dir/?api=1&destination=\' + (room.latitude || room.lat || 0) + \',\' + (room.longitude || room.lng || 0), \'_blank\', \'noopener,noreferrer\');"' +
            ' title="Navigate with Google Maps">' +
            '<svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round"><polygon points="3 11 22 2 13 21 11 13 3 11"></polygon></svg>' +
            '<span>Navigate</span>' +
            '</button>' +
            '</div>' +

            '</div>' +

            '</div>'
        );
    }

    window.roomifyOnViewDetailsClick = function(roomId, event) {
        if (event) {
            event.preventDefault();
            event.stopPropagation();
            if (typeof event.cancelBubble !== "undefined") event.cancelBubble = true;
        }

        if (!roomId) {
            console.warn("Roomify: View Details clicked without roomId");
            return;
        }

        console.log("Roomify: View Details clicked for room ID:", roomId);

        if (window.roomifyInfoOverlay) {
            window.roomifyInfoOverlay.hide();
        }
        window.roomifyPopupPinned = false;

        // Collapse and hide map + sidebar immediately when navigating to property details
        window.roomifyHideMap();

        var customEvent = new CustomEvent("roomViewDetails", {
            detail: String(roomId)
        });
        document.dispatchEvent(customEvent);
    };


    /*
     * ============================================================
     * CUSTOM OVERLAY
     * ============================================================
     */

    window.roomifyHoverHideTimer = null;
    window.roomifyIsPointerOverPopup = false;

    function cancelHoverPopupHide() {
        if (window.roomifyHoverHideTimer) {
            clearTimeout(window.roomifyHoverHideTimer);
            window.roomifyHoverHideTimer = null;
        }
    }

    function scheduleHoverPopupHide() {
        cancelHoverPopupHide();
        window.roomifyHoverHideTimer = setTimeout(function() {
            if (!window.roomifyPopupPinned && !window.roomifyIsPointerOverPopup) {
                if (window.roomifyInfoOverlay) {
                    window.roomifyInfoOverlay.hide();
                }
            }
        }, 260);
    }

    function createRoomInfoOverlay() {

        if (
            window.roomifyInfoOverlay
        ) {
            return;
        }


        class RoomInfoOverlay
            extends google.maps.OverlayView {

            constructor() {

                super();

                this.position = null;
                this.content = "";
                this.div = null;
                this.roomId = null;
            }


            onAdd() {

                this.div =
                    document.createElement(
                        "div"
                    );

                this.div.style.position =
                    "absolute";

                this.div.style.zIndex =
                    "1000";

                this.div.style.pointerEvents =
                    "auto";

                this.div.style.display =
                    "none";

                this.div.className =
                    "roomify-popup-container";

                this.div.innerHTML =
                    this.content;

                this.getPanes()
                    .floatPane
                    .appendChild(
                        this.div
                    );

                this.attachListeners();
            }


            draw() {

                if (
                    !this.div ||
                    !this.position
                ) {
                    return;
                }

                var projection =
                    this.getProjection();

                if (!projection) {
                    return;
                }

                var point =
                    projection.fromLatLngToDivPixel(
                        this.position
                    );

                if (!point) {
                    return;
                }

                this.div.style.left =
                    point.x + "px";

                this.div.style.top =
                    (point.y - 34) + "px";

                this.div.style.transform =
                    "translate(-50%, -100%)";

                this.div.style.display =
                    "block";

                // Add arrow pointer
                this.div.style.setProperty(
                    "--popup-arrow",
                    "block"
                );
            }


            onRemove() {

                if (
                    this.div
                ) {

                    this.div.remove();

                    this.div = null;
                }
            }


            setPosition(position) {

                if (!position) {
                    return;
                }

                if (
                    typeof position.lat ===
                    "function" &&
                    typeof position.lng ===
                    "function"
                ) {

                    this.position =
                        position;

                } else {

                    this.position =
                        new google.maps.LatLng(
                            Number(
                                position.lat
                            ),
                            Number(
                                position.lng
                            )
                        );
                }

                if (
                    this.div
                ) {

                    this.draw();
                }
            }


            setContent(content, roomId) {

                this.content =
                    content;

                this.roomId =
                    roomId;

                if (
                    this.div
                ) {

                    this.div.innerHTML =
                        content;

                    this.attachListeners();
                }
            }


            show() {

                if (
                    this.div
                ) {

                    this.div.style.display =
                        "block";

                    this.draw();

                    this.attachListeners();
                }
            }


            hide() {

                window.roomifyIsPointerOverPopup = false;

                if (
                    this.div
                ) {

                    this.div.style.display =
                        "none";
                }
            }


            attachListeners() {

                if (
                    !this.div
                ) {
                    return;
                }

                this.div.onmouseenter = function() {
                    window.roomifyIsPointerOverPopup = true;
                    cancelHoverPopupHide();
                };

                this.div.onmouseleave = function() {
                    window.roomifyIsPointerOverPopup = false;
                    scheduleHoverPopupHide();
                };

                if (!this.div.dataset.roomifyBound) {
                    this.div.dataset.roomifyBound = "true";

                    this.div.addEventListener('click', function(event) {
                        event.stopPropagation();
                        event.cancelBubble = true;
                    });

                    this.div.addEventListener('mousedown', function(event) {
                        event.stopPropagation();
                        event.cancelBubble = true;
                    });

                    this.div.addEventListener('mouseup', function(event) {
                        event.stopPropagation();
                        event.cancelBubble = true;
                    });

                    // Allow smooth wheel/touch scrolling inside bulk room lists without zooming or dragging the map
                    this.div.addEventListener('wheel', function(event) {
                        event.stopPropagation();
                    }, { passive: true });

                    this.div.addEventListener('touchstart', function(event) {
                        event.stopPropagation();
                    }, { passive: true });

                    this.div.addEventListener('touchmove', function(event) {
                        event.stopPropagation();
                    }, { passive: true });
                }

                // Close button listener
                var closeBtn =
                    this.div.querySelector(
                        "[data-roomify-close-popup]"
                    );

                if (closeBtn) {

                    closeBtn.onclick =
                        function (event) {

                            event.preventDefault();
                            event.stopPropagation();
                            event.cancelBubble = true;

                            console.log(
                                "Roomify: closing popup"
                            );

                            window.roomifyPopupPinned =
                                false;
                            window.roomifyIsPointerOverPopup = false;

                            if (
                                window.roomifyInfoOverlay
                            ) {

                                window.roomifyInfoOverlay.hide();
                            }

                            window.roomifySelectedRoomId =
                                null;

                            refreshMarkerIcons();
                        };
                }

                // View Details button listener
                var viewBtn =
                    this.div.querySelector(
                        "[data-roomify-view-details]"
                    );

                if (viewBtn) {
                    viewBtn.onclick =
                        function (event) {
                            var roomId =
                                viewBtn.getAttribute(
                                    "data-roomify-view-details"
                                );
                            window.roomifyOnViewDetailsClick(roomId, event);
                        };
                }
            }
        }


        window.roomifyInfoOverlay =
            new RoomInfoOverlay();

        window.roomifyInfoOverlay.setMap(
            window.roomifyMap
        );
    }


    function closeInfoWindow() {

        cancelHoverPopupHide();
        window.roomifyPopupPinned = false;

        if (
            window.roomifyInfoOverlay
        ) {

            window.roomifyInfoOverlay.hide();
        }
    }


    function showRoomInfo(
        marker,
        room
    ) {
        cancelHoverPopupHide();

        if (
            !window.roomifyInfoOverlay
        ) {

            createRoomInfoOverlay();
        }

        if (
            !window.roomifyInfoOverlay
        ) {
            return;
        }

        var content =
            buildPopupContent(
                room
            );

        window.roomifyInfoOverlay.setContent(
            content,
            String(room.id)
        );


        var position =
            marker.getPosition();

        if (
            !position
        ) {
            return;
        }


        window.roomifyInfoOverlay.setPosition(
            position
        );

        window.roomifyInfoOverlay.show();
    }


    /*
     * ============================================================
     * REFRESH MARKER ICONS
     * ============================================================
     */

    function refreshMarkerIcons() {
        if (!Array.isArray(window.roomifyMarkers) || !window.roomifyMap) return;

        // Keep markers static and always visible across all zoom levels (no zoom-hiding or cluster-collapsing)
        if (window.roomifyMarkerClusterer) {
            window.roomifyMarkerClusterer.clearMarkers();
            window.roomifyMarkerClusterer = null;
            window.roomifyMarkers.forEach(function(m) {
                if (m && m.marker) m.marker.setMap(window.roomifyMap);
            });
        }

        window.roomifyMarkers.forEach(function (entry, index) {
            if (!entry || !entry.marker) return;

            var isBuilding = !!entry.building;
            var filterVisible = typeof isEntryVisibleByFilter === "function" ? isEntryVisibleByFilter(entry) : true;
            entry.marker.setVisible(filterVisible);

            // Spiderfy / coordinate offset handling for exact duplicate coordinates across all zoom levels
            if (!isBuilding && index > 0 && !entry._offsetApplied) {
                var basePos = entry.room ? {
                    lat: Number(entry.room.latitude !== undefined ? entry.room.latitude : entry.room.lat || 0),
                    lng: Number(entry.room.longitude !== undefined ? entry.room.longitude : entry.room.lng || 0)
                } : null;

                if (basePos) {
                    var duplicateCount = 0;
                    for (var i = 0; i < index; i++) {
                        var prev = window.roomifyMarkers[i];
                        if (prev && !prev.building && prev.room) {
                            var pLat = Number(prev.room.latitude !== undefined ? prev.room.latitude : prev.room.lat || 0);
                            var pLng = Number(prev.room.longitude !== undefined ? prev.room.longitude : prev.room.lng || 0);
                            if (Math.abs(pLat - basePos.lat) < 0.00001 && Math.abs(pLng - basePos.lng) < 0.00001) {
                                duplicateCount++;
                            }
                        }
                    }

                    if (duplicateCount > 0) {
                        var angle = (duplicateCount * 2 * Math.PI) / 6;
                        var radius = 0.00008 * duplicateCount;
                        var offsetLat = basePos.lat + (radius * Math.cos(angle));
                        var offsetLng = basePos.lng + (radius * Math.sin(angle));
                        entry.marker.setPosition(new google.maps.LatLng(offsetLat, offsetLng));
                    }
                }
                entry._offsetApplied = true;
            }

            var selected = isBuilding
                ? (entry.building.rooms.some(r => String(r.id) === String(window.roomifySelectedRoomId)))
                : (String(entry.room.id) === String(window.roomifySelectedRoomId));
            var hovered = entry.hovered || false;
            var isViewed = isBuilding
                ? (entry.building.rooms.some(r => window.roomifyViewedRoomIds.has(Number(r.id))))
                : window.roomifyViewedRoomIds.has(Number(entry.room.id));
            var isSaved = isBuilding
                ? (entry.building.rooms.some(r => window.roomifySavedRoomIds.has(Number(r.id))))
                : window.roomifySavedRoomIds.has(Number(entry.room.id));

            var iconKey = isBuilding
                ? ("B|" + entry.building.availableRooms + "|" + (entry.building.inProcessRooms || 0) + "|" + entry.building.totalRooms + "|" + selected + "|" + hovered + "|" + isSaved)
                : ("S|" + String(entry.room.status || "AVAILABLE") + "|" + (!!entry.room.propertyId) + "|" + selected + "|" + hovered + "|" + isSaved);

            if (entry._lastIconKey !== iconKey) {
                var icon;
                if (isBuilding) {
                    icon = createBuildingPriceIcon(
                        entry.building.minPrice,
                        entry.building.totalRooms,
                        entry.building.availableRooms,
                        entry.building.inProcessRooms || 0,
                        selected,
                        hovered,
                        isViewed,
                        isSaved
                    );
                } else {
                    icon = createPriceIcon(
                        entry.room.price,
                        entry.room.status,
                        selected,
                        !!entry.room.propertyId,
                        isViewed,
                        isSaved,
                        hovered
                    );
                }
                entry.marker.setIcon(icon);
                entry._lastIconKey = iconKey;
            }

            entry.marker.setZIndex(selected ? 999 : (hovered ? 850 : (isBuilding ? 250 : 120)));
        });
    }

    function initMarkerClusterer() {
        if (!window.roomifyMap || !window.roomifyMarkers || !window.roomifyMarkers.length) return;

        var clustererLib = window.markerClusterer || window.MarkerClusterer;
        if (!clustererLib) return;

        var markers = window.roomifyMarkers.map(function(m) { return m.marker; });

        var ClustererClass = clustererLib.MarkerClusterer || clustererLib;
        window.roomifyMarkerClusterer = new ClustererClass({
            map: window.roomifyMap,
            markers: markers,
            renderer: {
                render: function(cluster, stats) {
                    var count = cluster.count;
                    var color = ROOMIFY_BLUE;
                    var size = 44;

                    var svg =
                        '<svg xmlns="http://www.w3.org/2000/svg" width="' + size + '" height="' + size + '">' +
                        '<circle cx="' + size/2 + '" cy="' + size/2 + '" r="' + (size/2 - 2) + '" fill="' + color + '" stroke="#FFFFFF" stroke-width="2.5"/>' +
                        '<text x="50%" y="50%" text-anchor="middle" dy=".32em" font-family="Arial,sans-serif" font-size="14" font-weight="900" fill="#FFFFFF">' + count + '</text>' +
                        '</svg>';

                    return new google.maps.Marker({
                        position: cluster.position,
                        icon: {
                            url: "data:image/svg+xml;charset=UTF-8," + encodeURIComponent(svg),
                            scaledSize: new google.maps.Size(size, size),
                            anchor: new google.maps.Point(size/2, size/2)
                        },
                        label: "",
                        zIndex: Number(google.maps.Marker.MAX_ZINDEX) + count
                    });
                }
            }
        });
    }


    window.roomifySelectRoom =
        function (roomId) {
            window.roomifySelectedRoomId = String(roomId);
            window.roomifyViewedRoomIds.add(Number(roomId));
            refreshMarkerIcons();
        };

    window.roomifyUpdateViewedRooms = function(idsJson) {
        try {
            var ids = JSON.parse(idsJson);
            window.roomifyViewedRoomIds = new Set(ids.map(Number));
            refreshMarkerIcons();
        } catch(e) {}
    };

    window.roomifyUpdateSavedRooms = function(idsJson) {
        try {
            var ids = JSON.parse(idsJson);
            window.roomifySavedRoomIds = new Set(ids.map(Number));
            refreshMarkerIcons();
        } catch(e) {}
    };


    /*
     * ============================================================
     * CREATE SINGLE ROOM MARKER
     * ============================================================
     */

    function createRoomMarker(room) {

        var latitude =
            room.latitude !== undefined
                ? Number(
                    room.latitude
                )
                : Number(
                    room.lat
                );


        var longitude =
            room.longitude !== undefined
                ? Number(
                    room.longitude
                )
                : Number(
                    room.lng
                );


        if (
            !isFinite(latitude) ||
            !isFinite(longitude) ||
            latitude === 0 ||
            longitude === 0
        ) {

            console.warn(
                "Roomify: invalid coordinates for room",
                room.id
            );

            return;
        }


        var position = {
            lat:
            latitude,

            lng:
            longitude
        };


        var selected =
            String(room.id) ===
            String(
                window.roomifySelectedRoomId
            );


        var marker =
            new google.maps.Marker(
                {
                    position:
                    position,

                    map:
                    window.roomifyMap,

                    title:
                        room.title ||
                        "Room",

                    icon:
                        createPriceIcon(
                            room.price,
                            room.status,
                            selected,
                            !!room.propertyId,
                            window.roomifyViewedRoomIds.has(Number(room.id)),
                            window.roomifySavedRoomIds.has(Number(room.id)),
                            false
                        ),

                    optimized:
                        false,

                    zIndex: selected ? 999 : 120
                }
            );


        /*
         * Desktop hover.
         */

        marker.addListener(
            "mouseover",
            function () {
                cancelHoverPopupHide();
                var entry = window.roomifyMarkers.find(m => m.marker === marker);
                if (entry) entry.hovered = true;
                refreshMarkerIcons();

                showRoomInfo(
                    marker,
                    room
                );
            }
        );

        marker.addListener(
            "mouseout",
            function () {
                var entry = window.roomifyMarkers.find(m => m.marker === marker);
                if (entry) entry.hovered = false;
                refreshMarkerIcons();
                scheduleHoverPopupHide();
            }
        );


        /*
         * Touch / click.
         */

        marker.addListener(
            "click",
            function () {
                cancelHoverPopupHide();

                console.log(
                    "Roomify: marker clicked:",
                    room.id
                );


                window.roomifySelectedRoomId =
                    String(room.id);

                window.roomifyViewedRoomIds.add(Number(room.id));

                /*
                 * Pin the popup when clicked.
                 *
                 * This prevents it from hiding on mouse leave.
                 */
                window.roomifyPopupPinned = true;


                refreshMarkerIcons();


                showRoomInfo(
                    marker,
                    room
                );


                document.dispatchEvent(
                    new CustomEvent(
                        "roomMarkerClicked",
                        {
                            detail:
                                String(
                                    room.id
                                )
                        }
                    )
                );
            }
        );


        window.roomifyMarkers.push(
            {
                marker:
                marker,

                room:
                room
            }
        );
    }


    /*
     * ============================================================
     * CLEAR MARKERS
     * ============================================================
     */

    window.roomifyClearMarkers =
        function () {

            closeInfoWindow();

            window.roomifySelectedRoomId =
                null;


            if (
                Array.isArray(
                    window.roomifyMarkers
                )
            ) {

                window.roomifyMarkers.forEach(
                    function (entry) {

                        if (
                            entry &&
                            entry.marker
                        ) {

                            entry.marker.setMap(
                                null
                            );
                        }
                    }
                );
            }


            window.roomifyMarkers = [];
        };


    /*
     * ============================================================
     * UPDATE MARKERS
     * ============================================================
     */

    window.roomifyUpdateMarkers =
        function (roomsJson) {

            console.log(
                "Roomify: updateMarkers() called"
            );

            try {
                if (
                    !window.roomifyMap
                ) {

                    console.warn(
                        "Roomify: map is not ready"
                    );

                    return;
                }


                var rooms;


                try {

                    rooms =
                        JSON.parse(
                            roomsJson
                        );

                } catch (error) {

                    console.error(
                        "Roomify: invalid rooms JSON",
                        error
                    );

                    return;
                }


                if (
                    !Array.isArray(
                        rooms
                    )
                ) {

                    console.error(
                        "Roomify: rooms data is not an array"
                    );

                    return;
                }


                /*
                 * IMPORTANT:
                 *
                 * Store the complete room list.
                 *
                 * Search operates on this list.
                 */

                if (!window.roomifyMasterRooms || window.roomifyMasterRooms.length === 0 || rooms.length >= window.roomifyMasterRooms.length) {
                    window.roomifyMasterRooms = rooms;
                }

                window.roomifyAllRooms = rooms;


                /*
                 * If a search is active,
                 * immediately apply it.
                 */

                if (
                    window.roomifySearchQuery
                ) {

                    filterRooms(
                        window.roomifySearchQuery
                    );

                    return;
                }


                updateVisibleMarkers(
                    rooms
                );

                // Re-apply status filter visibility
                applyMarkerVisibility();


                console.log(
                    "Roomify: created " +
                    (window.roomifyMarkers ? window.roomifyMarkers.length : 0) +
                    " markers"
                );
            } catch (err) {
                console.error("Roomify: Error in updateMarkers:", err);
            }
        };


    /*
     * ============================================================
     * MOVE TO ROOM
     * ============================================================
     */

    window.roomifyMoveToRoom =
        function (
            latitude,
            longitude
        ) {

            if (
                !window.roomifyMap
            ) {
                return;
            }


            var lat =
                Number(latitude);

            var lng =
                Number(longitude);


            if (
                !isFinite(lat) ||
                !isFinite(lng)
            ) {
                return;
            }


            window.roomifyMap.panTo(
                {
                    lat:
                    lat,

                    lng:
                    lng
                }
            );


            window.roomifyMap.setZoom(
                15
            );
        };


    /*
     * ============================================================
     * DESTROY MAP
     * ============================================================
     */

    window.roomifyDestroyMap =
        function () {

            console.log(
                "Roomify: destroying map"
            );

            window.clearRoute();

            var map =
                document.getElementById(
                    "google-map-container"
                );
            var isSmallScreen = window.innerWidth < 768;


            var menuControl = document.getElementById("roomify-menu-button");
        if (menuControl) {
            menuControl.style.display = "none";
        }

        if (map) {

                map.style.display =
                    "none";

                map.style.visibility =
                    "hidden";

                map.style.opacity =
                    "0";

                map.style.zIndex =
                    "-1";
            }


            window.roomifyClearMarkers();


            if (
                window.roomifyInfoOverlay
            ) {

                window.roomifyInfoOverlay.setMap(
                    null
                );

                window.roomifyInfoOverlay =
                    null;
            }


            window.roomifyMasterRooms = [];
            window.roomifyAllRooms = [];

            window.roomifySearchQuery =
                "";

            window.roomifyMap =
                null;


            console.log(
                "Roomify: map destroyed"
            );
        };


    /*
     * ============================================================
     * SATELLITE / LAYERS TOGGLE & GOOGLE MAPS-STYLE IN-APP DIRECTIONS
     * ============================================================
     */

    window.roomifyDirectionsRenderer = null;
    window.roomifyRoutePolylines = [];
    window.roomifyRoutePolyline = null;
    window.roomifyRouteOutlinePolyline = null;
    window.roomifyOriginMarker = null;
    window.roomifyDestMarker = null;
    window.roomifyRouteEtaOverlay = null;
    window.roomifyActiveRouteState = null;
    window.roomifyCurrentMapType = window.roomifyCurrentMapType || "roadmap";

    function updateLayersControlLayout() {
        syncRoomifyResponsiveControls();
    }

    function renderLayersControlButton(btn) {
        var isSat = window.roomifyCurrentMapType === "hybrid";
        var isSw = !!(window.roomifyLocalization && window.roomifyLocalization.languageCode === "sw");
        var label = isSat ? (isSw ? "Ramani" : "Map View") : (isSw ? "Setilaiti" : "Satellite");
        var bg = isSat ? "#0F172A" : "#142170";
        var border = isSat ? "1.5px solid #38BDF8" : "none";
        var iconColor = isSat ? "#38BDF8" : "#FFFFFF";
        btn.title = isSat
            ? (isSw ? "Badili kwenda Ramani ya Kawaida" : "Switch to Default Map View")
            : (isSw ? "Badili kwenda Setilaiti" : "Switch to Satellite View");
        btn.setAttribute("aria-pressed", isSat ? "true" : "false");
        btn.style.cssText =
            "height:38px;padding:0 14px;border-radius:12px;background:" + bg + ";border:" + border + ";" +
            "box-shadow:0 3px 8px rgba(15,23,42,0.22),0 1px 3px rgba(15,23,42,0.14);" +
            "display:inline-flex;align-items:center;justify-content:center;gap:6px;pointer-events:auto;" +
            "font-family:system-ui,-apple-system,Roboto,sans-serif;font-size:13px;font-weight:700;" +
            "letter-spacing:0.01em;color:#FFFFFF;cursor:pointer;outline:none;white-space:nowrap;" +
            "transition:background-color 150ms ease,box-shadow 150ms ease,transform 100ms ease;";
        btn.innerHTML =
            '<svg width="17" height="17" viewBox="0 0 24 24" fill="' + iconColor + '" aria-hidden="true">' +
                '<path d="M11.99 18.54l-7.37-5.73L3 14.07l9 7 9-7-1.63-1.27-7.38 5.74zM12 16l7.36-5.73L21 9l-9-7-9 7 1.63 1.27L12 16z"/>' +
            '</svg>' +
            '<span>' + label + '</span>';
    }

    window.roomifyToggleSatellite = function(forceMode) {
        var next = forceMode ? String(forceMode) : (window.roomifyCurrentMapType === "hybrid" ? "roadmap" : "hybrid");
        window.roomifyCurrentMapType = next;
        try {
            if (window.localStorage) {
                window.localStorage.setItem("roomify_map_type", next);
            }
        } catch (e) {}

        if (window.roomifyMap && window.google && window.google.maps) {
            window.roomifyMap.setMapTypeId(next);
            window.roomifyMap.setOptions({
                styles: next === "hybrid" ? null : MAP_STYLE_DETAILED
            });
        }
        var btn = document.getElementById("roomify-layers-control");
        if (btn) renderLayersControlButton(btn);
    };

    window.roomifyInstallLayersControl = function() {
        var container = document.getElementById("google-map-container");
        if (!container) return;

        var topControls = document.getElementById("roomify-top-right-controls");
        if (!topControls) {
            topControls = document.createElement("div");
            topControls.id = "roomify-top-right-controls";
            topControls.style.cssText = "position:absolute;top:14px;right:14px;z-index:10001;display:flex;align-items:center;gap:8px;pointer-events:auto;";
            container.appendChild(topControls);
        }

        var btn = document.getElementById("roomify-layers-control");
        if (!btn) {
            btn = document.createElement("button");
            btn.id = "roomify-layers-control";
            btn.type = "button";
            btn.onclick = function(e) {
                if (e) e.stopPropagation();
                window.roomifyToggleSatellite();
            };
            topControls.appendChild(btn);
        }
        renderLayersControlButton(btn);

        if (!document.getElementById("roomify-fullscreen-control")) {
            var fsBtn = document.createElement("button");
            fsBtn.id = "roomify-fullscreen-control";
            fsBtn.type = "button";
            fsBtn.title = "Toggle Fullscreen";
            fsBtn.style.cssText = "height:38px;width:38px;border-radius:50%;background:rgba(255,255,255,0.95);backdrop-filter:blur(8px);border:1px solid #D5E0F0;box-shadow:0 4px 14px rgba(15,23,42,0.14);display:flex;align-items:center;justify-content:center;cursor:pointer;color:#0F172A;outline:none;";
            fsBtn.innerHTML = '<svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round"><path d="M8 3H5a2 2 0 0 0-2 2v3m18 0V5a2 2 0 0 0-2-2h-3m0 18h3a2 2 0 0 0 2-2v-3M3 16v3a2 2 0 0 0 2 2h3"></path></svg>';
            fsBtn.onclick = function(e) {
                if (e) e.stopPropagation();
                if (!document.fullscreenElement && container) {
                    container.requestFullscreen().catch(function(){});
                } else {
                    document.exitFullscreen().catch(function(){});
                }
            };
            topControls.appendChild(fsBtn);
        }

        if (!document.getElementById("roomify-mobile-near-me-btn")) {
            var isSw = !!(window.roomifyLocalization && window.roomifyLocalization.languageCode === "sw");
            var nearLabel = (window.roomifyLocalization && window.roomifyLocalization.nearbyMe) || (isSw ? "Karibu nami" : "Near me");
            var nearBtn = document.createElement("button");
            nearBtn.id = "roomify-mobile-near-me-btn";
            nearBtn.type = "button";
            nearBtn.setAttribute("aria-label", nearLabel);
            nearBtn.title = nearLabel;
            nearBtn.style.cssText =
                "position:fixed;right:calc(12px + env(safe-area-inset-right, 0px));bottom:calc(24px + env(safe-area-inset-bottom, 0px));z-index:10001;" +
                "width:44px;height:44px;border-radius:50%;background:#FFFFFF;border:1px solid #D5E0F0;" +
                "box-shadow:0 4px 14px rgba(15,23,42,0.18);display:none;align-items:center;justify-content:center;" +
                "cursor:pointer;color:#1E296B;padding:0;outline:none;pointer-events:auto;";
            nearBtn.innerHTML =
                '<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">' +
                    '<circle cx="12" cy="12" r="4"></circle>' +
                    '<line x1="12" y1="2" x2="12" y2="5"></line>' +
                    '<line x1="12" y1="19" x2="12" y2="22"></line>' +
                    '<line x1="2" y1="12" x2="5" y2="12"></line>' +
                    '<line x1="19" y1="12" x2="22" y2="12"></line>' +
                    '<circle cx="12" cy="12" r="8" stroke-opacity="0.5"></circle>' +
                '</svg>';
            nearBtn.onclick = function(e) {
                if (e) e.stopPropagation();
                if (typeof window.roomifyHandleNearMeClick === "function") {
                    window.roomifyHandleNearMeClick();
                }
            };
            container.appendChild(nearBtn);
        }

        syncRoomifyResponsiveControls();
    };

    function haversineKm(lat1, lng1, lat2, lng2) {
        var R = 6371.0;
        var dLat = (lat2 - lat1) * Math.PI / 180;
        var dLng = (lng2 - lng1) * Math.PI / 180;
        var a = Math.sin(dLat / 2) * Math.sin(dLat / 2) +
                Math.cos(lat1 * Math.PI / 180) * Math.cos(lat2 * Math.PI / 180) *
                Math.sin(dLng / 2) * Math.sin(dLng / 2);
        var c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return R * c;
    }

    function formatDurationMinutes(mins) {
        var m = Math.max(1, Math.round(mins));
        if (m < 60) return m + " min";
        var h = Math.floor(m / 60);
        var rem = m % 60;
        return rem > 0 ? (h + " hr " + rem + " min") : (h + " hr");
    }

    function formatCompactEtaTab(mins) {
        var m = Math.max(1, Math.round(mins));
        if (m < 60) return m + " min";
        var h = Math.floor(m / 60);
        var rem = m % 60;
        return rem >= 15 ? (h + " hr " + rem + "m") : (h + " hr");
    }

    window.roomifyOpenGoogleMapsRoute = function(originLat, originLng, destLat, destLng, travelMode) {
        var upper = String(travelMode || "DRIVING").toUpperCase();
        var mode = upper === "WALKING" ? "walking" : (upper === "TRANSIT" ? "transit" : "driving");
        var url = "https://www.google.com/maps/dir/?api=1";
        if (isFinite(Number(originLat)) && isFinite(Number(originLng)) && Number(originLat) !== 0 && Number(originLng) !== 0) {
            url += "&origin=" + encodeURIComponent(Number(originLat) + "," + Number(originLng));
        }
        url += "&destination=" + encodeURIComponent(Number(destLat) + "," + Number(destLng));
        url += "&travelmode=" + mode;
        window.open(url, "_blank", "noopener,noreferrer");
    };

    window.roomifyStartRouteForRoomId = function(roomId, modeChoice) {
        var targetRoom = null;
        if (Array.isArray(window.roomifyAllRooms)) {
            targetRoom = window.roomifyAllRooms.find(function(r) { return String(r.id) === String(roomId); });
        }
        if (!targetRoom && Array.isArray(window.roomifyMarkers)) {
            var entry = window.roomifyMarkers.find(function(m) { return m && m.room && String(m.room.id) === String(roomId); });
            if (entry) targetRoom = entry.room;
        }
        if (!targetRoom) return;

        var destLat = targetRoom.latitude !== undefined ? Number(targetRoom.latitude) : Number(targetRoom.lat);
        var destLng = targetRoom.longitude !== undefined ? Number(targetRoom.longitude) : Number(targetRoom.lng);
        if (!isFinite(destLat) || !isFinite(destLng) || destLat === 0 || destLng === 0) return;

        if (window.roomifyInfoOverlay) {
            window.roomifyInfoOverlay.hide();
        }
        window.roomifyPopupPinned = false;

        var resolveAndRun = function(oLat, oLng) {
            if (modeChoice === "google") {
                window.roomifyOpenGoogleMapsRoute(oLat, oLng, destLat, destLng, "DRIVING");
            } else {
                var cleanAddr = formatLocationDisplayJs(targetRoom.address, targetRoom);
                window.showRoute(oLat, oLng, destLat, destLng, targetRoom.title || "Selected Property", cleanAddr, "BEST");
            }
        };

        if (navigator.geolocation) {
            navigator.geolocation.getCurrentPosition(
                function(pos) { resolveAndRun(pos.coords.latitude, pos.coords.longitude); },
                function() { resolveAndRun(-6.7924, 39.2083); },
                { enableHighAccuracy: true, timeout: 6000 }
            );
        } else {
            resolveAndRun(-6.7924, 39.2083);
        }
    };

    function createRouteEtaOverlayClass() {
        if (window.RoomifyRouteEtaOverlay) return window.RoomifyRouteEtaOverlay;
        class RouteEtaOverlay extends google.maps.OverlayView {
            constructor(position, html) {
                super();
                this.position = position;
                this.html = html;
                this.div = null;
            }
            onAdd() {
                this.div = document.createElement("div");
                this.div.style.cssText = "position:absolute;z-index:10010;pointer-events:auto;transform:translate(-50%,-115%);";
                this.div.innerHTML = this.html;
                var panes = this.getPanes();
                if (panes && panes.floatPane) {
                    panes.floatPane.appendChild(this.div);
                }
            }
            draw() {
                if (!this.div || !this.position) return;
                var proj = this.getProjection();
                if (!proj) return;
                var pt = proj.fromLatLngToDivPixel(this.position);
                if (pt) {
                    this.div.style.left = pt.x + "px";
                    this.div.style.top = pt.y + "px";
                }
            }
            onRemove() {
                if (this.div && this.div.parentNode) {
                    this.div.parentNode.removeChild(this.div);
                }
                this.div = null;
            }
        }
        window.RoomifyRouteEtaOverlay = RouteEtaOverlay;
        return RouteEtaOverlay;
    }

    function clearRouteMapGraphics() {
        if (window.roomifyDirectionsRenderer) {
            window.roomifyDirectionsRenderer.setMap(null);
            window.roomifyDirectionsRenderer = null;
        }
        if (Array.isArray(window.roomifyRoutePolylines)) {
            window.roomifyRoutePolylines.forEach(function(p) {
                if (p) p.setMap(null);
            });
        }
        window.roomifyRoutePolylines = [];
        if (window.roomifyRoutePolyline) {
            window.roomifyRoutePolyline.setMap(null);
            window.roomifyRoutePolyline = null;
        }
        if (window.roomifyRouteOutlinePolyline) {
            window.roomifyRouteOutlinePolyline.setMap(null);
            window.roomifyRouteOutlinePolyline = null;
        }
        if (window.roomifyOriginMarker) {
            window.roomifyOriginMarker.setMap(null);
            window.roomifyOriginMarker = null;
        }
        if (window.roomifyDestMarker) {
            window.roomifyDestMarker.setMap(null);
            window.roomifyDestMarker = null;
        }
        if (window.roomifyRouteEtaOverlay) {
            window.roomifyRouteEtaOverlay.setMap(null);
            window.roomifyRouteEtaOverlay = null;
        }
    }

    function fitMapToRouteRoutes(routesList, origin, dest) {
        if (!window.roomifyMap || !window.google || !window.google.maps) return;
        var bounds = new google.maps.LatLngBounds();
        bounds.extend(origin);
        bounds.extend(dest);
        (routesList || []).forEach(function(r) {
            if (Array.isArray(r.path)) {
                r.path.forEach(function(pt) { bounds.extend(pt); });
            }
        });
        var isSmall = window.innerWidth < 768;
        var padding = isSmall
            ? { top: 75, right: 32, bottom: 320, left: 32 }
            : { top: 70, right: 60, bottom: 60, left: 420 };
        window.roomifyMap.fitBounds(bounds, padding);
    }

    function renderActiveRouteGraphics(state) {
        if (!window.roomifyMap || !window.google || !window.google.maps || !state) return;
        clearRouteMapGraphics();

        var origin = new google.maps.LatLng(Number(state.originLat), Number(state.originLng));
        var dest = new google.maps.LatLng(Number(state.destLat), Number(state.destLng));
        var activeMode = state.travelMode || "BEST";
        var isWalking = activeMode === "WALKING";
        var isTransit = activeMode === "TRANSIT";
        var activeColor = isWalking ? "#059669" : (isTransit ? "#0D9488" : "#1A73E8");

        var originSvg =
            '<svg xmlns="http://www.w3.org/2000/svg" width="28" height="28" viewBox="0 0 28 28">' +
            '<circle cx="14" cy="14" r="12" fill="rgba(26,115,232,0.22)"/>' +
            '<circle cx="14" cy="14" r="7.5" fill="#FFFFFF" stroke="#1E293B" stroke-width="2"/>' +
            '<circle cx="14" cy="14" r="4.5" fill="#1A73E8"/>' +
            '</svg>';
        window.roomifyOriginMarker = new google.maps.Marker({
            position: origin,
            map: window.roomifyMap,
            title: state.originLabel || "Your location",
            icon: {
                url: "data:image/svg+xml;charset=UTF-8," + encodeURIComponent(originSvg),
                scaledSize: new google.maps.Size(26, 26),
                anchor: new google.maps.Point(13, 13)
            },
            zIndex: 99998
        });

        var destSvg =
            '<svg xmlns="http://www.w3.org/2000/svg" width="34" height="44" viewBox="0 0 34 44">' +
            '<path d="M17 2C8.7 2 2 8.7 2 17c0 10.7 15 25 15 25s15-14.3 15-25C32 8.7 25.3 2 17 2z" fill="#EA4335" stroke="#FFFFFF" stroke-width="2.5"/>' +
            '<circle cx="17" cy="17" r="5.5" fill="#FFFFFF"/>' +
            '</svg>';
        window.roomifyDestMarker = new google.maps.Marker({
            position: dest,
            map: window.roomifyMap,
            title: state.destTitle || "Destination",
            icon: {
                url: "data:image/svg+xml;charset=UTF-8," + encodeURIComponent(destSvg),
                scaledSize: new google.maps.Size(32, 42),
                anchor: new google.maps.Point(16, 42)
            },
            zIndex: 99999
        });

        var routes = Array.isArray(state.routes) ? state.routes : [];
        var selectedIdx = Math.max(0, Math.min(state.selectedRouteIndex || 0, Math.max(0, routes.length - 1)));

        // Draw inactive alternative routes first
        routes.forEach(function(route, idx) {
            if (idx === selectedIdx || !Array.isArray(route.path) || route.path.length < 2) return;
            var altOutline = new google.maps.Polyline({
                path: route.path,
                geodesic: true,
                strokeColor: "#CBD5E1",
                strokeOpacity: 0.9,
                strokeWeight: 8,
                zIndex: 9984,
                clickable: true,
                map: window.roomifyMap
            });
            var altLine = new google.maps.Polyline({
                path: route.path,
                geodesic: true,
                strokeColor: "#94A3B8",
                strokeOpacity: 0.85,
                strokeWeight: 5,
                zIndex: 9985,
                clickable: true,
                map: window.roomifyMap
            });
            var selectAlt = function() {
                if (!window.roomifyActiveRouteState) return;
                window.roomifyActiveRouteState.selectedRouteIndex = idx;
                renderActiveRouteGraphics(window.roomifyActiveRouteState);
                renderNativeRouteBanner(window.roomifyActiveRouteState);
            };
            altOutline.addListener("click", selectAlt);
            altLine.addListener("click", selectAlt);
            window.roomifyRoutePolylines.push(altOutline, altLine);
        });

        // Draw active route on top
        var activeRoute = routes[selectedIdx];
        if (activeRoute && Array.isArray(activeRoute.path) && activeRoute.path.length >= 2) {
            window.roomifyRouteOutlinePolyline = new google.maps.Polyline({
                path: activeRoute.path,
                geodesic: true,
                strokeColor: "#FFFFFF",
                strokeOpacity: 0.96,
                strokeWeight: 10,
                zIndex: 9994,
                map: window.roomifyMap
            });
            window.roomifyRoutePolyline = new google.maps.Polyline({
                path: activeRoute.path,
                geodesic: true,
                strokeColor: activeColor,
                strokeOpacity: 0.98,
                strokeWeight: 6,
                zIndex: 9995,
                map: window.roomifyMap
            });
            window.roomifyRoutePolylines.push(window.roomifyRouteOutlinePolyline, window.roomifyRoutePolyline);

            // Floating on-map ETA pill at midpoint of active route
            var midIdx = Math.floor(activeRoute.path.length * 0.5);
            var midPos = activeRoute.path[midIdx] || origin;
            var modeGlyph = isWalking ? "🚶" : (isTransit ? "🚌" : "🚗");
            var EtaCls = createRouteEtaOverlayClass();
            var pillHtml =
                '<div style="background:' + activeColor + ';color:#FFFFFF;padding:5px 10px;border-radius:10px;box-shadow:0 4px 14px rgba(15,23,42,0.34);border:1.5px solid #FFFFFF;font-family:Inter,Arial,sans-serif;white-space:nowrap;cursor:pointer;">' +
                    '<div style="display:flex;align-items:center;gap:5px;font-size:12.5px;font-weight:900;line-height:1.2;">' +
                        '<span>' + modeGlyph + '</span>' +
                        '<span>' + escapeHtml(activeRoute.durationText) + '</span>' +
                    '</div>' +
                    '<div style="font-size:10.5px;font-weight:700;opacity:0.92;margin-top:1px;">' + escapeHtml(activeRoute.distanceText) + '</div>' +
                '</div>';
            window.roomifyRouteEtaOverlay = new EtaCls(midPos, pillHtml);
            window.roomifyRouteEtaOverlay.setMap(window.roomifyMap);
        }
    }

    function renderNativeRouteBanner(state) {
        var existing = document.getElementById("roomify-native-route-card");
        if (existing) existing.remove();

        var mapContainer = document.getElementById("google-map-container") || document.body;
        var originLat = Number(state.originLat);
        var originLng = Number(state.originLng);
        var destLat = Number(state.destLat);
        var destLng = Number(state.destLng);
        var activeMode = state.travelMode || "BEST";
        var routes = Array.isArray(state.routes) ? state.routes : [];
        var selectedIdx = Math.max(0, Math.min(state.selectedRouteIndex || 0, Math.max(0, routes.length - 1)));
        var isSmall = window.innerWidth < 768;

        var cleanSubtitle = state.destAddress || "";
        if (!cleanSubtitle || /^Coordinates:/i.test(cleanSubtitle.trim()) || /^-?\d+(\.\d+)?,[\s]*-?\d+(\.\d+)?$/.test(cleanSubtitle.trim())) {
            cleanSubtitle = "Dar es Salaam, Tanzania";
        }

        var card = document.createElement("div");
        card.id = "roomify-native-route-card";
        card.style.cssText = isSmall
            ? "position:absolute;bottom:10px;left:10px;right:10px;max-height:58%;background:#FFFFFF;border-radius:20px;box-shadow:0 14px 36px rgba(15,23,42,0.28);border:1px solid #CBD5E1;z-index:10020;font-family:'Inter',system-ui,Arial,sans-serif;display:flex;flex-direction:column;overflow:hidden;"
            : "position:absolute;top:14px;left:14px;width:374px;max-height:calc(100% - 28px);background:#FFFFFF;border-radius:20px;box-shadow:0 16px 40px rgba(15,23,42,0.26);border:1px solid #CBD5E1;z-index:10020;font-family:'Inter',system-ui,Arial,sans-serif;display:flex;flex-direction:column;overflow:hidden;";

        // Prevent map clicks/scrolls passing through card
        ["click", "mousedown", "mouseup", "dblclick", "wheel", "touchstart"].forEach(function(evtName) {
            card.addEventListener(evtName, function(e) { e.stopPropagation(); });
        });

        // 1. TOP TRAVEL MODE BAR (Best | Drive | Transit | Walk | Close)
        var modeBar = document.createElement("div");
        modeBar.style.cssText = "display:flex;align-items:center;justify-content:space-between;gap:4px;padding:10px 12px 8px 12px;border-bottom:1px solid #E2E8F0;background:#FFFFFF;flex-shrink:0;";

        var modeDefs = [
            { id: "BEST", icon: "↱", label: "Best", eta: "" },
            { id: "DRIVING", icon: "🚗", label: "Drive", eta: state.driveEtaLabel || "" },
            { id: "TRANSIT", icon: "🚌", label: "Transit", eta: state.transitEtaLabel || "—" },
            { id: "WALKING", icon: "🚶", label: "Walk", eta: state.walkEtaLabel || "" }
        ];

        var tabsWrap = document.createElement("div");
        tabsWrap.style.cssText = "display:flex;align-items:center;gap:6px;flex:1;min-width:0;";

        modeDefs.forEach(function(m) {
            var isAct = activeMode === m.id;
            var btn = document.createElement("button");
            btn.type = "button";
            btn.style.cssText = "flex:1;min-width:0;display:flex;flex-direction:column;align-items:center;justify-content:center;gap:2px;padding:5px 4px;border:none;background:transparent;cursor:pointer;";
            var pillBg = isAct ? "#D2E3FC" : "transparent";
            var iconColor = isAct ? "#1A73E8" : "#475569";
            var textColor = isAct ? "#1A73E8" : "#64748B";
            btn.innerHTML =
                '<div style="width:38px;height:30px;border-radius:999px;background:' + pillBg + ';color:' + iconColor + ';display:flex;align-items:center;justify-content:center;font-size:15px;font-weight:800;">' + m.icon + '</div>' +
                '<div style="font-size:10.5px;font-weight:' + (isAct ? "800" : "600") + ';color:' + textColor + ';white-space:nowrap;overflow:hidden;text-overflow:ellipsis;max-width:100%;">' +
                    escapeHtml(m.eta ? m.eta : m.label) +
                '</div>';
            btn.onclick = function() {
                if (state.travelMode !== m.id) {
                    window.showRoute(originLat, originLng, destLat, destLng, state.destTitle, state.destAddress, m.id, state.originLabel);
                }
            };
            tabsWrap.appendChild(btn);
        });

        var closeBtn = document.createElement("button");
        closeBtn.type = "button";
        closeBtn.innerHTML = "✕";
        closeBtn.title = "Close directions";
        closeBtn.style.cssText = "width:32px;height:32px;border-radius:50%;border:none;background:#F1F5F9;color:#334155;font-size:15px;font-weight:800;cursor:pointer;flex-shrink:0;display:flex;align-items:center;justify-content:center;";
        closeBtn.onclick = function() {
            window.clearRoute();
            document.dispatchEvent(new CustomEvent("roomifyRouteCleared"));
        };

        modeBar.appendChild(tabsWrap);
        modeBar.appendChild(closeBtn);
        card.appendChild(modeBar);

        // 2. ORIGIN & DESTINATION INPUTS + SWAP
        var inputsWrap = document.createElement("div");
        inputsWrap.style.cssText = "padding:10px 14px 10px 14px;border-bottom:1px solid #E2E8F0;background:#FFFFFF;flex-shrink:0;";
        inputsWrap.innerHTML =
            '<div style="display:flex;align-items:center;gap:8px;">' +
                '<div style="display:flex;flex-direction:column;align-items:center;gap:3px;width:16px;flex-shrink:0;">' +
                    '<span style="width:10px;height:10px;border-radius:50%;border:2px solid #475569;display:block;"></span>' +
                    '<span style="width:2px;height:12px;border-left:2px dotted #94A3B8;display:block;"></span>' +
                    '<span style="font-size:14px;line-height:1;color:#EA4335;">📍</span>' +
                '</div>' +
                '<div style="flex:1;min-width:0;display:flex;flex-direction:column;gap:6px;">' +
                    '<div style="display:flex;align-items:center;gap:4px;border:1px solid #CBD5E1;border-radius:8px;padding:0 8px;height:36px;background:#F8FAFC;">' +
                        '<input id="roomify-route-origin-input" type="text" value="' + escapeHtml(state.originLabel || "Your location") + '" placeholder="Choose starting point..." style="flex:1;min-width:0;border:none;background:transparent;outline:none;font-size:12.5px;font-weight:600;color:#0F172A;" />' +
                        '<button id="roomify-route-gps-btn" type="button" title="Use current GPS location" style="border:none;background:transparent;color:#1A73E8;cursor:pointer;font-size:13px;padding:2px 4px;font-weight:800;">◎</button>' +
                    '</div>' +
                    '<div style="display:flex;align-items:center;gap:6px;border:1px solid #CBD5E1;border-radius:8px;padding:0 10px;height:36px;background:#FFFFFF;">' +
                        '<span style="flex:1;min-width:0;font-size:12.5px;font-weight:700;color:#0F172A;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;" title="' + escapeHtml((state.destTitle || "Property") + " • " + cleanSubtitle) + '">' +
                            escapeHtml((state.destTitle || "Selected Property") + (cleanSubtitle ? (", " + cleanSubtitle) : "")) +
                        '</span>' +
                    '</div>' +
                '</div>' +
                '<button id="roomify-route-swap-btn" type="button" title="Swap origin and destination" style="width:32px;height:32px;border-radius:50%;border:1px solid #E2E8F0;background:#F8FAFC;color:#334155;font-size:14px;font-weight:800;cursor:pointer;flex-shrink:0;display:flex;align-items:center;justify-content:center;">⇅</button>' +
            '</div>';
        card.appendChild(inputsWrap);

        // 3. SCROLLABLE ROUTES LIST + EXPANDABLE STEPS
        var scrollArea = document.createElement("div");
        scrollArea.style.cssText = "flex:1 1 auto;overflow-y:auto;padding:8px 0;background:#FFFFFF;";

        if (state.isLoading) {
            var loadingRow = document.createElement("div");
            loadingRow.style.cssText = "padding:18px 16px;text-align:center;color:#475569;font-size:12.5px;font-weight:700;";
            loadingRow.textContent = "Finding best road routes...";
            scrollArea.appendChild(loadingRow);
        } else if (routes.length === 0) {
            var emptyRow = document.createElement("div");
            emptyRow.style.cssText = "padding:16px;text-align:center;color:#64748B;font-size:12px;font-weight:600;";
            emptyRow.textContent = activeMode === "TRANSIT"
                ? "Public transit timetable unavailable here. Try Drive or Walk above, or open Google Maps."
                : "No route geometry returned. Showing direct line.";
            scrollArea.appendChild(emptyRow);
        } else {
            routes.forEach(function(route, idx) {
                var isSelected = idx === selectedIdx;
                var row = document.createElement("div");
                row.style.cssText = "border-left:4px solid " + (isSelected ? "#1A73E8" : "transparent") +
                    ";background:" + (isSelected ? "#F8FAFF" : "#FFFFFF") +
                    ";padding:11px 14px;border-bottom:1px solid #F1F5F9;cursor:pointer;transition:background 0.15s ease;";
                row.onclick = function() {
                    if (!window.roomifyActiveRouteState) return;
                    window.roomifyActiveRouteState.selectedRouteIndex = idx;
                    renderActiveRouteGraphics(window.roomifyActiveRouteState);
                    renderNativeRouteBanner(window.roomifyActiveRouteState);
                };

                var modeEmoji = activeMode === "WALKING" ? "🚶" : (activeMode === "TRANSIT" ? "🚌" : "🚗");
                var durColor = activeMode === "WALKING" ? "#047857" : "#B45309";
                var subtitleText = route.isFastest
                    ? "Fastest route, usual traffic"
                    : (route.subtitle || "Alternative route");

                var topHtml =
                    '<div style="display:flex;align-items:flex-start;justify-content:space-between;gap:10px;">' +
                        '<div style="display:flex;align-items:flex-start;gap:9px;flex:1;min-width:0;">' +
                            '<span style="font-size:16px;line-height:1.2;flex-shrink:0;">' + modeEmoji + '</span>' +
                            '<div style="flex:1;min-width:0;">' +
                                '<div style="font-size:13.5px;font-weight:800;color:#0F172A;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;">' + escapeHtml(route.summary || ("Route " + (idx + 1))) + '</div>' +
                                '<div style="font-size:11.5px;font-weight:600;color:#64748B;margin-top:2px;">' + escapeHtml(subtitleText) + '</div>' +
                            '</div>' +
                        '</div>' +
                        '<div style="text-align:right;flex-shrink:0;">' +
                            '<div style="font-size:13.5px;font-weight:900;color:' + durColor + ';">' + escapeHtml(route.durationText) + '</div>' +
                            '<div style="font-size:11.5px;font-weight:700;color:#64748B;">' + escapeHtml(route.distanceText) + '</div>' +
                        '</div>' +
                    '</div>';

                row.innerHTML = topHtml;

                // Details + Preview buttons on selected route
                var btnRow = document.createElement("div");
                btnRow.style.cssText = "display:flex;align-items:center;gap:14px;margin-top:8px;padding-left:25px;";

                var detailsBtn = document.createElement("button");
                detailsBtn.type = "button";
                var isExpanded = !!(state.expandedRouteDetails && state.expandedRouteDetails[idx]);
                detailsBtn.textContent = isExpanded ? "Hide Details" : "Details";
                detailsBtn.style.cssText = "border:none;background:transparent;padding:0;font-size:12px;font-weight:800;color:#0F766E;cursor:pointer;";
                detailsBtn.onclick = function(e) {
                    e.stopPropagation();
                    if (!window.roomifyActiveRouteState) return;
                    window.roomifyActiveRouteState.selectedRouteIndex = idx;
                    window.roomifyActiveRouteState.expandedRouteDetails = window.roomifyActiveRouteState.expandedRouteDetails || {};
                    window.roomifyActiveRouteState.expandedRouteDetails[idx] = !isExpanded;
                    renderActiveRouteGraphics(window.roomifyActiveRouteState);
                    renderNativeRouteBanner(window.roomifyActiveRouteState);
                };

                var previewBtn = document.createElement("button");
                previewBtn.type = "button";
                previewBtn.textContent = "Preview";
                previewBtn.style.cssText = "border:none;background:transparent;padding:0;font-size:12px;font-weight:800;color:#1A73E8;cursor:pointer;";
                previewBtn.onclick = function(e) {
                    e.stopPropagation();
                    if (window.roomifyActiveRouteState) {
                        window.roomifyActiveRouteState.selectedRouteIndex = idx;
                        renderActiveRouteGraphics(window.roomifyActiveRouteState);
                        fitMapToRouteRoutes([route], new google.maps.LatLng(originLat, originLng), new google.maps.LatLng(destLat, destLng));
                        renderNativeRouteBanner(window.roomifyActiveRouteState);
                    }
                };

                btnRow.appendChild(detailsBtn);
                btnRow.appendChild(previewBtn);
                row.appendChild(btnRow);

                if (isExpanded && Array.isArray(route.steps) && route.steps.length > 0) {
                    var stepsList = document.createElement("div");
                    stepsList.style.cssText = "margin-top:8px;margin-left:25px;background:#F8FAFC;border:1px solid #E2E8F0;border-radius:10px;padding:6px 10px;max-height:165px;overflow-y:auto;";
                    route.steps.forEach(function(st, sIdx) {
                        var sRow = document.createElement("div");
                        sRow.style.cssText = "display:flex;justify-content:space-between;gap:8px;padding:4px 0;font-size:11px;color:#334155;" + (sIdx > 0 ? "border-top:1px dashed #E2E8F0;" : "");
                        sRow.innerHTML =
                            '<span style="font-weight:600;line-height:1.35;">' + (sIdx + 1) + '. ' + escapeHtml(st.instruction) + '</span>' +
                            '<span style="color:#64748B;font-weight:700;flex-shrink:0;">' + escapeHtml(st.distance || "") + '</span>';
                        stepsList.appendChild(sRow);
                    });
                    row.appendChild(stepsList);
                }

                scrollArea.appendChild(row);
            });
        }
        card.appendChild(scrollArea);

        // 4. BOTTOM ACTION BAR
        var footer = document.createElement("div");
        footer.style.cssText = "display:flex;align-items:center;gap:8px;padding:10px 14px;border-top:1px solid #E2E8F0;background:#F8FAFC;flex-shrink:0;";

        var recenterBtn = document.createElement("button");
        recenterBtn.type = "button";
        recenterBtn.textContent = "Recenter";
        recenterBtn.style.cssText = "flex:1;height:36px;border-radius:10px;border:1px solid #CBD5E1;background:#FFFFFF;color:#142170;font-size:12px;font-weight:800;cursor:pointer;";
        recenterBtn.onclick = function() {
            fitMapToRouteRoutes(routes, new google.maps.LatLng(originLat, originLng), new google.maps.LatLng(destLat, destLng));
        };

        var gmapsBtn = document.createElement("button");
        gmapsBtn.type = "button";
        gmapsBtn.textContent = "↗ Google Maps";
        gmapsBtn.style.cssText = "flex:1.2;height:36px;border-radius:10px;border:none;background:#142170;color:#FFFFFF;font-size:12px;font-weight:800;cursor:pointer;";
        gmapsBtn.onclick = function() {
            window.roomifyOpenGoogleMapsRoute(originLat, originLng, destLat, destLng, activeMode);
        };

        footer.appendChild(recenterBtn);
        footer.appendChild(gmapsBtn);
        card.appendChild(footer);

        mapContainer.appendChild(card);
        updateLayersControlLayout();

        // Bind origin input, GPS refresh, and swap button
        var originInput = document.getElementById("roomify-route-origin-input");
        if (originInput) {
            originInput.onkeydown = function(ev) {
                if (ev.key === "Enter") {
                    ev.preventDefault();
                    var q = String(originInput.value || "").trim();
                    if (!q) return;
                    if (q.toLowerCase() === "your location") {
                        if (navigator.geolocation) {
                            navigator.geolocation.getCurrentPosition(
                                function(pos) { window.showRoute(pos.coords.latitude, pos.coords.longitude, destLat, destLng, state.destTitle, state.destAddress, activeMode, "Your location"); },
                                function() { window.roomifyShowToast("Could not get GPS location."); }
                            );
                        }
                        return;
                    }
                    fetch("https://nominatim.openstreetmap.org/search?format=jsonv2&limit=1&q=" + encodeURIComponent(q + ", Tanzania"))
                        .then(function(r) { return r.json(); })
                        .then(function(list) {
                            if (Array.isArray(list) && list.length > 0) {
                                var pLat = Number(list[0].lat);
                                var pLng = Number(list[0].lon);
                                if (isFinite(pLat) && isFinite(pLng)) {
                                    window.showRoute(pLat, pLng, destLat, destLng, state.destTitle, state.destAddress, activeMode, q);
                                    return;
                                }
                            }
                            window.roomifyShowToast("Place not found: " + q);
                        })
                        .catch(function() { window.roomifyShowToast("Could not resolve location."); });
                }
            };
        }

        var gpsBtn = document.getElementById("roomify-route-gps-btn");
        if (gpsBtn) {
            gpsBtn.onclick = function() {
                if (navigator.geolocation) {
                    navigator.geolocation.getCurrentPosition(
                        function(pos) { window.showRoute(pos.coords.latitude, pos.coords.longitude, destLat, destLng, state.destTitle, state.destAddress, activeMode, "Your location"); },
                        function() { window.roomifyShowToast("GPS unavailable; keeping current origin."); }
                    );
                }
            };
        }

        var swapBtn = document.getElementById("roomify-route-swap-btn");
        if (swapBtn) {
            swapBtn.onclick = function() {
                window.showRoute(
                    destLat,
                    destLng,
                    originLat,
                    originLng,
                    state.originLabel || "Starting Point",
                    "",
                    activeMode,
                    state.destTitle || "Selected Property"
                );
            };
        }
    }

    function parseOsrmRoutes(data) {
        if (!data || data.code !== "Ok" || !Array.isArray(data.routes) || data.routes.length === 0) {
            return [];
        }
        return data.routes.map(function(route, idx) {
            var coords = (route.geometry && Array.isArray(route.geometry.coordinates)) ? route.geometry.coordinates : [];
            var path = coords.map(function(c) {
                return new google.maps.LatLng(Number(c[1]), Number(c[0]));
            });
            var distKm = (Number(route.distance) || 0) / 1000.0;
            var durMins = Math.max(1, Math.round((Number(route.duration) || 0) / 60.0));
            var steps = [];
            var roadNames = [];
            if (Array.isArray(route.legs) && route.legs[0] && Array.isArray(route.legs[0].steps)) {
                route.legs[0].steps.forEach(function(s) {
                    var name = s.name ? String(s.name).trim() : "";
                    if (name && roadNames.indexOf(name) === -1 && name.toLowerCase() !== "unnamed road") {
                        roadNames.push(name);
                    }
                    var type = (s.maneuver && s.maneuver.type) ? s.maneuver.type : "Continue";
                    var mod = (s.maneuver && s.maneuver.modifier) ? (" " + s.maneuver.modifier) : "";
                    var stepDist = s.distance ? (s.distance < 1000 ? Math.round(s.distance) + " m" : (s.distance / 1000).toFixed(1) + " km") : "";
                    if (type !== "arrive") {
                        steps.push({
                            instruction: (type.charAt(0).toUpperCase() + type.slice(1) + mod + (name ? " onto " + name : "")),
                            distance: stepDist
                        });
                    }
                });
            }
            var summaryName = roadNames.length > 0 ? ("via " + roadNames[0]) : ("Route " + (idx + 1));
            return {
                summary: summaryName,
                subtitle: idx === 0 ? "Fastest route, usual traffic" : "Alternative route",
                isFastest: idx === 0,
                distanceKm: distKm,
                distanceText: distKm < 1 ? (Math.round(distKm * 1000) + " m") : (distKm.toFixed(1) + " km"),
                durationMins: durMins,
                durationText: formatDurationMinutes(durMins),
                path: path,
                steps: steps
            };
        }).filter(function(r) { return r.path.length >= 2; });
    }

    function fetchOsrmRoadRoutes(originLat, originLng, destLat, destLng, travelMode, onSuccess, onFailure) {
        var profile = (travelMode === "WALKING") ? "foot" : "driving";
        var url = "https://router.project-osrm.org/route/v1/" + profile + "/" +
            Number(originLng) + "," + Number(originLat) + ";" +
            Number(destLng) + "," + Number(destLat) +
            "?alternatives=true&overview=full&geometries=geojson&steps=true";

        fetch(url)
            .then(function(res) { return res.json(); })
            .then(function(data) {
                var parsed = parseOsrmRoutes(data);
                if (parsed.length > 0) {
                    onSuccess(parsed);
                } else {
                    onFailure();
                }
            })
            .catch(function() {
                onFailure();
            });
    }

    function prefetchSecondaryModeEta(routeState, modeToFetch, labelField) {
        fetchOsrmRoadRoutes(
            routeState.originLat,
            routeState.originLng,
            routeState.destLat,
            routeState.destLng,
            modeToFetch,
            function(routes) {
                if (!window.roomifyActiveRouteState || window.roomifyActiveRouteState !== routeState) return;
                if (routes && routes[0]) {
                    routeState[labelField] = formatCompactEtaTab(routes[0].durationMins);
                    renderNativeRouteBanner(routeState);
                }
            },
            function() {}
        );
    }

    window.showRoute = function(originLat, originLng, destLat, destLng, destTitle, destAddress, requestedMode, customOriginLabel) {
        if (!window.roomifyMap || !window.google || !window.google.maps) return;

        var modeUpper = String(requestedMode || "BEST").toUpperCase();
        var travelMode = (modeUpper === "WALKING" || modeUpper === "TRANSIT" || modeUpper === "DRIVING") ? modeUpper : "BEST";
        var engineMode = travelMode === "BEST" ? "DRIVING" : travelMode;

        clearRouteMapGraphics();

        var origin = new google.maps.LatLng(Number(originLat), Number(originLng));
        var dest = new google.maps.LatLng(Number(destLat), Number(destLng));
        var straightKm = haversineKm(Number(originLat), Number(originLng), Number(destLat), Number(destLng));
        var approxRoadKm = straightKm * 1.28;

        var routeState = {
            originLat: Number(originLat),
            originLng: Number(originLng),
            originLabel: customOriginLabel || "Your location",
            destLat: Number(destLat),
            destLng: Number(destLng),
            destTitle: destTitle || "Selected Property",
            destAddress: destAddress || "",
            travelMode: travelMode,
            isLoading: true,
            selectedRouteIndex: 0,
            expandedRouteDetails: {},
            driveEtaLabel: (window.roomifyActiveRouteState && window.roomifyActiveRouteState.driveEtaLabel) || formatCompactEtaTab((approxRoadKm / 28.0) * 60),
            walkEtaLabel: (window.roomifyActiveRouteState && window.roomifyActiveRouteState.walkEtaLabel) || formatCompactEtaTab((approxRoadKm / 4.8) * 60),
            transitEtaLabel: (window.roomifyActiveRouteState && window.roomifyActiveRouteState.transitEtaLabel) || "—",
            routes: []
        };
        window.roomifyActiveRouteState = routeState;
        renderNativeRouteBanner(routeState);

        var applyParsedRoutes = function(parsedRoutes, isFallbackStraight) {
            if (window.roomifyActiveRouteState !== routeState) return;
            routeState.isLoading = false;
            routeState.routes = parsedRoutes;
            routeState.selectedRouteIndex = 0;

            if (parsedRoutes.length > 0 && !isFallbackStraight) {
                var fastest = parsedRoutes[0];
                if (engineMode === "DRIVING") {
                    routeState.driveEtaLabel = formatCompactEtaTab(fastest.durationMins);
                } else if (engineMode === "WALKING") {
                    routeState.walkEtaLabel = formatCompactEtaTab(fastest.durationMins);
                } else if (engineMode === "TRANSIT") {
                    routeState.transitEtaLabel = formatCompactEtaTab(fastest.durationMins);
                }
            }
            renderActiveRouteGraphics(routeState);
            fitMapToRouteRoutes(parsedRoutes, origin, dest);
            renderNativeRouteBanner(routeState);
        };

        var useOsrmOrFallback = function() {
            if (travelMode === "TRANSIT") {
                applyParsedRoutes([], true);
                return;
            }
            fetchOsrmRoadRoutes(
                originLat,
                originLng,
                destLat,
                destLng,
                engineMode,
                function(parsed) {
                    applyParsedRoutes(parsed, false);
                },
                function() {
                    var estMins = Math.max(1, Math.round((approxRoadKm / (engineMode === "WALKING" ? 4.8 : 28.0)) * 60));
                    applyParsedRoutes([{
                        summary: "Direct route",
                        subtitle: "Estimated route",
                        isFastest: true,
                        distanceKm: approxRoadKm,
                        distanceText: approxRoadKm < 1 ? (Math.round(approxRoadKm * 1000) + " m") : (approxRoadKm.toFixed(1) + " km"),
                        durationMins: estMins,
                        durationText: formatDurationMinutes(estMins),
                        path: [origin, dest],
                        steps: []
                    }], true);
                }
            );
        };

        // Prefetch opposite mode ETA for top mode tab labels
        if (engineMode === "DRIVING") {
            prefetchSecondaryModeEta(routeState, "WALKING", "walkEtaLabel");
        } else {
            prefetchSecondaryModeEta(routeState, "DRIVING", "driveEtaLabel");
        }

        if (typeof google.maps.DirectionsService === "function") {
            var directionsService = new google.maps.DirectionsService();
            var gMode = engineMode === "WALKING"
                ? google.maps.TravelMode.WALKING
                : (engineMode === "TRANSIT" ? google.maps.TravelMode.TRANSIT : google.maps.TravelMode.DRIVING);

            directionsService.route({
                origin: origin,
                destination: dest,
                travelMode: gMode,
                provideRouteAlternatives: true
            }, function(response, status) {
                if (status === "OK" && response && Array.isArray(response.routes) && response.routes.length > 0) {
                    var parsedGoogle = response.routes.map(function(gRoute, idx) {
                        var leg = (gRoute.legs && gRoute.legs[0]) ? gRoute.legs[0] : {};
                        var path = Array.isArray(gRoute.overview_path) && gRoute.overview_path.length >= 2
                            ? gRoute.overview_path
                            : [origin, dest];
                        var distKm = leg.distance && leg.distance.value ? (Number(leg.distance.value) / 1000.0) : approxRoadKm;
                        var durMins = leg.duration && leg.duration.value ? Math.max(1, Math.round(Number(leg.duration.value) / 60.0)) : 5;
                        var steps = Array.isArray(leg.steps) ? leg.steps.map(function(s) {
                            return {
                                instruction: String(s.instructions || "").replace(/<[^>]*>/g, " ").replace(/\s+/g, " ").trim(),
                                distance: (s.distance && s.distance.text) ? s.distance.text : ""
                            };
                        }).filter(function(s) { return s.instruction.length > 0; }) : [];
                        var summaryName = gRoute.summary ? ("via " + gRoute.summary) : ("Route " + (idx + 1));
                        return {
                            summary: summaryName,
                            subtitle: idx === 0 ? "Fastest route, usual traffic" : "Alternative route",
                            isFastest: idx === 0,
                            distanceKm: distKm,
                            distanceText: (leg.distance && leg.distance.text) ? leg.distance.text : (distKm.toFixed(1) + " km"),
                            durationMins: durMins,
                            durationText: (leg.duration && leg.duration.text) ? leg.duration.text : formatDurationMinutes(durMins),
                            path: path,
                            steps: steps
                        };
                    });
                    applyParsedRoutes(parsedGoogle, false);
                } else {
                    useOsrmOrFallback();
                }
            });
        } else {
            useOsrmOrFallback();
        }
    };

    window.clearRoute = function() {
        var existingCard = document.getElementById("roomify-native-route-card");
        if (existingCard) existingCard.remove();
        clearRouteMapGraphics();
        window.roomifyActiveRouteState = null;
        updateLayersControlLayout();
    };

    window.roomifyShowToast = function(message) {
        var existing = document.getElementById("roomify-native-toast");
        if (existing) existing.remove();
        if (!message) return;

        var toast = document.createElement("div");
        toast.id = "roomify-native-toast";
        toast.style.cssText = "position:fixed;top:84px;left:50%;transform:translateX(-50%);background:#1A237E;color:#FFFFFF;padding:10px 18px;border-radius:12px;font-family:'Inter',Arial,sans-serif;font-size:13px;font-weight:700;z-index:10005;box-shadow:0 8px 24px rgba(20,33,112,0.28);display:flex;align-items:center;gap:12px;";
        toast.innerHTML = '<span>' + message + '</span><span style="cursor:pointer;font-size:16px;line-height:1;">&times;</span>';
        toast.onclick = function() { toast.remove(); };
        document.body.appendChild(toast);
        setTimeout(function() {
            if (toast.parentNode) toast.remove();
        }, 4000);
    };


    /*
     * ============================================================
     * VIEWPORT DISCOVERY & MARKER REGISTRY
     * ============================================================
     */

    window.roomifyViewportTimer = null;
    window.roomifyViewportAbortController = null;
    window.roomifyViewportSeq = 0;
    window.roomifyLastViewportKey = "";
    window.roomifyMarkerRegistry = new Map();
    window.roomifyActiveFilters = {
        category: "ALL",
        maxBudget: null,
        status: "AVAILABLE"
    };

    function fetchViewportMarkers() {
        if (!window.roomifyMap || !window.google || !window.google.maps) return;

        // When Roomify client markers are loaded, keep them static and avoid redundant clustered DTO markers
        if (Array.isArray(window.roomifyAllRooms) && window.roomifyAllRooms.length > 0) {
            if (window.roomifyMarkerRegistry && window.roomifyMarkerRegistry.size > 0) {
                window.roomifyMarkerRegistry.forEach(function(entry) {
                    if (entry && entry.marker) entry.marker.setMap(null);
                });
                window.roomifyMarkerRegistry.clear();
            }
            return;
        }

        var bounds = window.roomifyMap.getBounds();
        if (!bounds) return;

        var ne = bounds.getNorthEast();
        var sw = bounds.getSouthWest();
        var minLat = sw.lat();
        var maxLat = ne.lat();
        var minLng = sw.lng();
        var maxLng = ne.lng();
        var zoom = Math.max(Number(window.roomifyMap.getZoom() || 15), 15);

        var rMinLat = (Math.round(minLat * 10000) / 10000).toFixed(4);
        var rMaxLat = (Math.round(maxLat * 10000) / 10000).toFixed(4);
        var rMinLng = (Math.round(minLng * 10000) / 10000).toFixed(4);
        var rMaxLng = (Math.round(maxLng * 10000) / 10000).toFixed(4);

        var filterKey = [
            rMinLat, rMaxLat, rMinLng, rMaxLng, zoom,
            window.roomifyActiveFilters.category || "ALL",
            window.roomifyActiveFilters.maxBudget || "0",
            window.roomifyActiveFilters.status || "AVAILABLE"
        ].join("|");

        if (filterKey === window.roomifyLastViewportKey) {
            return;
        }

        if (window.roomifyViewportTimer) {
            clearTimeout(window.roomifyViewportTimer);
        }

        window.roomifyViewportTimer = setTimeout(function() {
            window.roomifyLastViewportKey = filterKey;

            if (window.roomifyViewportAbortController) {
                try { window.roomifyViewportAbortController.abort(); } catch(e) {}
            }

            window.roomifyViewportAbortController = typeof AbortController !== "undefined" ? new AbortController() : null;
            var currentSeq = ++window.roomifyViewportSeq;

            var queryParts = [
                "minLat=" + rMinLat,
                "maxLat=" + rMaxLat,
                "minLng=" + rMinLng,
                "maxLng=" + rMaxLng,
                "zoom=" + zoom
            ];

            if (window.roomifyActiveFilters.category && window.roomifyActiveFilters.category !== "ALL") {
                queryParts.push("category=" + encodeURIComponent(window.roomifyActiveFilters.category));
            }
            if (window.roomifyActiveFilters.maxBudget && Number(window.roomifyActiveFilters.maxBudget) > 0) {
                queryParts.push("maxBudget=" + Number(window.roomifyActiveFilters.maxBudget));
            }
            if (window.roomifyActiveFilters.status && window.roomifyActiveFilters.status !== "ALL") {
                queryParts.push("status=" + encodeURIComponent(window.roomifyActiveFilters.status));
            }

            var url = getBackendBaseUrl() + "/api/rooms/map?" + queryParts.join("&");
            var fetchOptions = {};
            if (window.roomifyViewportAbortController) {
                fetchOptions.signal = window.roomifyViewportAbortController.signal;
            }

            fetch(url, fetchOptions)
                .then(function(res) {
                    if (!res.ok) throw new Error("HTTP " + res.status);
                    return res.json();
                })
                .then(function(markerDtos) {
                    if (currentSeq !== window.roomifyViewportSeq) {
                        return; // Stale response ignored
                    }
                    if (Array.isArray(markerDtos)) {
                        updateMapMarkerRegistry(markerDtos);
                    }
                })
                .catch(function(err) {
                    if (err.name === 'AbortError') return;
                    console.warn("[ROOMIFY MAP] Viewport fetch error:", err.message);
                });
        }, 300);
    }

    function updateMapMarkerRegistry(markerDtos) {
        var incomingIds = new Set();

        markerDtos.forEach(function(dto) {
            if (!dto || !dto.id) return;
            incomingIds.add(dto.id);

            if (window.roomifyMarkerRegistry.has(dto.id)) {
                var entry = window.roomifyMarkerRegistry.get(dto.id);
                entry.dto = dto;
                var pos = new google.maps.LatLng(Number(dto.latitude), Number(dto.longitude));
                entry.marker.setPosition(pos);
                entry.marker.setIcon(createMarkerIconFromDto(dto));
            } else {
                var marker = createMarkerFromDto(dto);
                if (marker) {
                    window.roomifyMarkerRegistry.set(dto.id, {
                        marker: marker,
                        dto: dto
                    });
                }
            }
        });

        window.roomifyMarkerRegistry.forEach(function(entry, id) {
            if (!incomingIds.has(id)) {
                if (entry && entry.marker) {
                    entry.marker.setMap(null);
                }
                window.roomifyMarkerRegistry.delete(id);
            }
        });
    }

    window.roomifyInspectCache = window.roomifyInspectCache || new Map();

    function createMarkerFromDto(dto) {
        var lat = Number(dto.latitude);
        var lng = Number(dto.longitude);
        if (!isFinite(lat) || !isFinite(lng) || lat === 0 || lng === 0) return null;

        var pos = new google.maps.LatLng(lat, lng);
        var icon = createMarkerIconFromDto(dto, false);

        var marker = new google.maps.Marker({
            position: pos,
            map: window.roomifyMap,
            title: dto.title || "Roomify Property",
            icon: icon,
            optimized: false
        });

        marker.addListener("mouseover", function() {
            cancelHoverPopupHide();
            marker.setIcon(createMarkerIconFromDto(dto, true));
            marker.setZIndex(850);
            if (dto.markerType === "BUILDING" || (dto.markerType === "CLUSTER" && window.roomifyMap.getZoom() >= 15)) {
                inspectClusterOrBuilding(dto, marker, false);
            }
        });

        marker.addListener("mouseout", function() {
            marker.setIcon(createMarkerIconFromDto(dto, false));
            marker.setZIndex(dto.markerType === "BUILDING" ? 250 : 120);
            scheduleHoverPopupHide();
        });

        marker.addListener("click", function() {
            cancelHoverPopupHide();
            if (dto.markerType === "CLUSTER") {
                var z = window.roomifyMap.getZoom();
                if (z < 15) {
                    window.roomifyMap.setCenter(pos);
                    window.roomifyMap.setZoom(z + 2);
                } else {
                    window.roomifyPopupPinned = true;
                    inspectClusterOrBuilding(dto, marker, true);
                }
            } else if (dto.markerType === "BUILDING") {
                window.roomifyPopupPinned = true;
                inspectClusterOrBuilding(dto, marker, true);
            } else {
                if (dto.roomId) {
                    window.roomifySelectedRoomId = String(dto.roomId);
                    window.roomifyViewedRoomIds.add(Number(dto.roomId));
                    refreshMarkerIcons();
                    document.dispatchEvent(new CustomEvent("roomMarkerClicked", { detail: String(dto.roomId) }));
                }
            }
        });

        return marker;
    }

    function createMarkerIconFromDto(dto, hovered) {
        if (dto.markerType === "CLUSTER") {
            var count = dto.availableUnitCount || 1;
            var size = hovered ? 48 : 42;
            var svg = '<svg xmlns="http://www.w3.org/2000/svg" width="' + size + '" height="' + size + '" viewBox="0 0 46 46">' +
                '<circle cx="23" cy="23" r="16" fill="none" stroke="#38BDF8" stroke-width="2" opacity="0.5">' +
                    '<animate attributeName="r" values="15;21;15" dur="2.2s" repeatCount="indefinite"/>' +
                    '<animate attributeName="opacity" values="0.6;0;0.6" dur="2.2s" repeatCount="indefinite"/>' +
                '</circle>' +
                '<circle cx="23" cy="23" r="16" fill="#1A237E" stroke="#FFFFFF" stroke-width="2.5"/>' +
                '<text x="23" y="24" fill="#FFFFFF" font-family="Arial,sans-serif" font-size="13" font-weight="900" text-anchor="middle" dominant-baseline="middle">' + escapeXml(String(count)) + '</text>' +
                '</svg>';

            return {
                url: 'data:image/svg+xml;charset=UTF-8,' + encodeURIComponent(svg),
                scaledSize: new google.maps.Size(size, size),
                anchor: new google.maps.Point(size / 2, size / 2)
            };
        } else if (dto.markerType === "BUILDING") {
            var total = dto.totalUnitCount || ((dto.availableUnitCount || 0) + (dto.inProcessUnitCount || 0) + (dto.rentedUnitCount || 0)) || 1;
            var dtoStatus = normalizePropertyStatus(dto.status || "");
            var bStatus = (dto.availableUnitCount || 0) > 0
                ? "AVAILABLE"
                : (((dto.inProcessUnitCount || 0) > 0 || dtoStatus === "PENDING") ? "PENDING" : "RENTED");
            var minP = Number(dto.minPrice || dto.price || 0);
            var maxP = Number(dto.maxPrice || dto.price || minP);
            return buildVerticalPricePinSvg({
                text: formatCompactRange(minP, maxP),
                status: bStatus,
                selected: false,
                hovered: !!hovered,
                isBuilding: true,
                countBadge: String(total > 99 ? "99+" : total)
            });
        } else {
            var dtoRoomStatus = normalizePropertyStatus(dto.status || "");
            if (!dtoRoomStatus) {
                dtoRoomStatus = (dto.availableUnitCount !== undefined && dto.availableUnitCount <= 0) ? "RENTED" : "AVAILABLE";
            }
            var price = Number(dto.price || dto.minPrice || 0);
            return buildVerticalPricePinSvg({
                text: formatCompactPrice(price),
                status: dtoRoomStatus,
                selected: false,
                hovered: !!hovered,
                isBuilding: false,
                countBadge: ""
            });
        }
    }

    function escapeXml(str) {
        if (!str) return "";
        return String(str).replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;').replace(/"/g, '&quot;');
    }

    function inspectClusterOrBuilding(dto, marker, isClick) {
        var cacheKey = dto.buildingId ? ("bld_" + dto.buildingId) : String(dto.id || "");
        var renderRoomsFromInspection = function(roomsArr) {
            if (!Array.isArray(roomsArr) || roomsArr.length === 0) return;
            if (roomsArr.length > 1 || dto.markerType === "BUILDING") {
                var minP = Infinity;
                var maxP = 0;
                var availCnt = 0;
                var inProcCnt = 0;
                var rentedCnt = 0;
                roomsArr.forEach(function(r) {
                    var p = Number(r.price || 0);
                    if (p > 0) {
                        if (p < minP) minP = p;
                        if (p > maxP) maxP = p;
                    }
                    var st = normalizePropertyStatus(r.status || "AVAILABLE") || "AVAILABLE";
                    if (st === "AVAILABLE") availCnt++;
                    else if (st === "PENDING") inProcCnt++;
                    else if (st === "RENTED") rentedCnt++;
                });
                if (minP === Infinity) minP = 0;
                var first = roomsArr[0];
                var bld = {
                    isBuilding: true,
                    buildingKey: cacheKey,
                    title: dto.title || first.title || "Multi-Unit Building",
                    address: first.address || "Location specified",
                    latitude: Number(first.latitude || dto.latitude || 0),
                    longitude: Number(first.longitude || dto.longitude || 0),
                    totalRooms: roomsArr.length,
                    availableRooms: availCnt,
                    inProcessRooms: inProcCnt,
                    rentedRooms: rentedCnt,
                    minPrice: minP,
                    maxPrice: maxP,
                    rooms: roomsArr
                };
                showBuildingInfo(marker, bld);
            } else {
                showRoomInfo(marker, roomsArr[0]);
            }
            if (isClick && roomsArr[0] && roomsArr[0].id) {
                window.roomifySelectedRoomId = String(roomsArr[0].id);
                window.roomifyViewedRoomIds.add(Number(roomsArr[0].id));
                refreshMarkerIcons();
                document.dispatchEvent(new CustomEvent("roomMarkerClicked", { detail: String(roomsArr[0].id) }));
            }
        };

        if (cacheKey && window.roomifyInspectCache.has(cacheKey)) {
            renderRoomsFromInspection(window.roomifyInspectCache.get(cacheKey));
            return;
        }

        var inspectUrl = getBackendBaseUrl() + "/api/rooms/map/inspect?";
        if (dto.buildingId) {
            inspectUrl += "buildingId=" + dto.buildingId;
        } else if (dto.id && dto.id.startsWith("room_")) {
            inspectUrl += "roomId=" + dto.roomId;
        } else {
            var pos = marker.getPosition();
            var delta = 0.02;
            inspectUrl += "minLat=" + (pos.lat() - delta) + "&maxLat=" + (pos.lat() + delta) +
                         "&minLng=" + (pos.lng() - delta) + "&maxLng=" + (pos.lng() + delta);
        }

        fetch(inspectUrl)
            .then(function(r) { return r.json(); })
            .then(function(res) {
                if (res && res.success && Array.isArray(res.data) && res.data.length > 0) {
                    if (cacheKey) window.roomifyInspectCache.set(cacheKey, res.data);
                    renderRoomsFromInspection(res.data);
                }
            })
            .catch(function(e) {
                console.warn("[ROOMIFY MAP] Inspection error:", e.message);
            });
    }

    /*
     * ============================================================
     * ROOMIFY MAP - USER CURRENT LOCATION MARKER & CAMERA
     * ============================================================
     */
    window.roomifyUserLocationMarker = null;

    function buildPulsingBlueDotIcon() {
        var svg =
            '<svg xmlns="http://www.w3.org/2000/svg" width="48" height="48" viewBox="0 0 48 48">' +
            '<defs>' +
              '<filter id="rmfBlueDotShadow" x="-30%" y="-30%" width="160%" height="160%">' +
                '<feDropShadow dx="0" dy="1.5" stdDeviation="2" flood-color="#0F172A" flood-opacity="0.32"/>' +
              '</filter>' +
            '</defs>' +
            '<!-- Outer pulsing ring (pointer-events: none) -->' +
            '<g pointer-events="none" style="pointer-events:none;">' +
              '<circle cx="24" cy="24" r="7" fill="rgba(37, 99, 235, 0.35)" pointer-events="none">' +
                '<animate attributeName="r" values="7;18.2;7" dur="1.8s" repeatCount="indefinite" keyTimes="0;0.7;1" keySplines="0.25 0.1 0.25 1; 0.25 0.1 0.25 1" calcMode="spline"/>' +
                '<animate attributeName="opacity" values="0.55;0;0.55" dur="1.8s" repeatCount="indefinite" keyTimes="0;0.7;1" keySplines="0.25 0.1 0.25 1; 0.25 0.1 0.25 1" calcMode="spline"/>' +
              '</circle>' +
            '</g>' +
            '<!-- Inner solid dot: 14px circle, #2563EB, 2.5px solid #FFFFFF border -->' +
            '<circle cx="24" cy="24" r="7" fill="#2563EB" stroke="#FFFFFF" stroke-width="2.5" filter="url(#rmfBlueDotShadow)"/>' +
            '</svg>';

        return {
            url: "data:image/svg+xml;charset=UTF-8," + encodeURIComponent(svg),
            scaledSize: new google.maps.Size(48, 48),
            anchor: new google.maps.Point(24, 24)
        };
    }

    window.roomifySetUserLocation = function(lat, lng) {
        if (!window.roomifyMap || !isFinite(lat) || !isFinite(lng)) return;

        var pos = { lat: Number(lat), lng: Number(lng) };

        if (window.roomifyUserLocationMarker) {
            window.roomifyUserLocationMarker.setPosition(pos);
            window.roomifyUserLocationMarker.setMap(window.roomifyMap);
        } else {
            window.roomifyUserLocationMarker = new google.maps.Marker({
                position: pos,
                map: window.roomifyMap,
                title: "My Current Location",
                icon: buildPulsingBlueDotIcon(),
                clickable: false,
                zIndex: 9999
            });
        }
    };

    window.roomifyHandleNearMeClick = function() {
        if (!navigator.geolocation) {
            if (typeof window.roomifyShowToast === "function") {
                window.roomifyShowToast("Geolocation is not supported by your browser.");
            }
            return;
        }

        if (typeof window.roomifyShowToast === "function") {
            window.roomifyShowToast("Locating your position...");
        }

        navigator.geolocation.getCurrentPosition(
            function(position) {
                var lat = position.coords.latitude;
                var lng = position.coords.longitude;

                if (window.roomifyMap) {
                    window.roomifyMap.panTo({ lat: lat, lng: lng });
                    window.roomifyMap.setZoom(15);
                }

                window.roomifySetUserLocation(lat, lng);

                if (typeof window.roomifyShowToast === "function") {
                    window.roomifyShowToast("Centered on your location");
                }
            },
            function(error) {
                console.warn("Roomify: Geolocation error", error);
                var msg = "Could not access your location.";
                if (error.code === error.PERMISSION_DENIED) {
                    msg = "Location permission was denied.";
                }
                if (typeof window.roomifyShowToast === "function") {
                    window.roomifyShowToast(msg);
                }
            },
            { enableHighAccuracy: true, timeout: 10000, maximumAge: 30000 }
        );
    };

    document.addEventListener("click", function(e) {
        var btn = e.target ? e.target.closest("#use-my-location") : null;
        if (btn) {
            e.preventDefault();
            e.stopPropagation();
            window.roomifyHandleNearMeClick();
        }
    });

    window.roomifyClearUserLocation = function() {
        if (window.roomifyUserLocationMarker) {
            window.roomifyUserLocationMarker.setMap(null);
            window.roomifyUserLocationMarker = null;
        }
    };

    window.roomifyApplyAdaptiveZoom = function(userLat, userLng, resultCount, radiusKm) {
        if (!window.roomifyMap || !isFinite(userLat) || !isFinite(userLng)) return;

        var userPos = new google.maps.LatLng(Number(userLat), Number(userLng));
        window.roomifyMap.setCenter(userPos);

        var currentRadius = radiusKm || 5.0;

        if (resultCount >= 15) {
            window.roomifyMap.setZoom(14);
            removeZeroMatchBanner();
        } else if (resultCount >= 1 && resultCount < 15) {
            window.roomifyMap.setZoom(15);
            removeZeroMatchBanner();
        } else {
            window.roomifyMap.setZoom(16);
            showZeroMatchBanner(currentRadius);
        }
    };

    function showZeroMatchBanner(radius) {
        removeZeroMatchBanner();
        var banner = document.createElement("div");
        banner.id = "roomify-zero-match-banner";
        banner.style.cssText = "position:absolute; bottom:80px; left:50%; transform:translateX(-50%); background:#1E293B; color:#FFFFFF; padding:12px 18px; border-radius:12px; font-family:sans-serif; font-size:13px; z-index:99999; box-shadow:0 10px 25px rgba(0,0,0,0.3); display:flex; align-items:center; gap:10px; max-width:92%; text-align:center;";

        var textSpan = document.createElement("span");
        textSpan.innerHTML = "No properties found within " + radius + " km radius. Expand radius or clear filters:";
        banner.appendChild(textSpan);

        var btn10 = document.createElement("button");
        btn10.textContent = "10 km";
        btn10.style.cssText = "background:#2563EB; color:#fff; border:none; padding:6px 10px; border-radius:6px; cursor:pointer; font-weight:bold;";
        btn10.onclick = function() {
            document.dispatchEvent(new CustomEvent("roomifyExpandRadius", { detail: 10.0 }));
            removeZeroMatchBanner();
        };
        banner.appendChild(btn10);

        var btn20 = document.createElement("button");
        btn20.textContent = "20 km";
        btn20.style.cssText = "background:#2563EB; color:#fff; border:none; padding:6px 10px; border-radius:6px; cursor:pointer; font-weight:bold;";
        btn20.onclick = function() {
            document.dispatchEvent(new CustomEvent("roomifyExpandRadius", { detail: 20.0 }));
            removeZeroMatchBanner();
        };
        banner.appendChild(btn20);

        var btnClear = document.createElement("button");
        btnClear.textContent = "Clear";
        btnClear.style.cssText = "background:#DC2626; color:#fff; border:none; padding:6px 10px; border-radius:6px; cursor:pointer; font-weight:bold;";
        btnClear.onclick = function() {
            document.dispatchEvent(new CustomEvent("roomifyClearFilters"));
            removeZeroMatchBanner();
        };
        banner.appendChild(btnClear);

        var mapDiv = document.getElementById("roomify-map-container") || document.body;
        mapDiv.appendChild(banner);
    }

    function removeZeroMatchBanner() {
        var existing = document.getElementById("roomify-zero-match-banner");
        if (existing) existing.remove();
    }

    console.log(
        "[ROOMIFY MAP] roomify-map.js loaded - Pure Rental Property Map Engine"
    );

})();

