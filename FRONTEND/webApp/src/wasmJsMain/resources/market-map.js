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
    window.marketViewport = {
        left: 310,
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
        var clean = String(path).trim();
        if (clean.indexOf("http://") === 0 || clean.indexOf("https://") === 0 || clean.indexOf("data:") === 0) {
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
        var cleanPath = clean.indexOf("/") === 0 ? clean : "/" + clean;
        return base + cleanPath;
    }

    function formatCompactPrice(val) {
        var n = Number(val);
        if (!isFinite(n) || n <= 0) return "Free";
        if (n >= 1000000) {
            var m = n / 1000000;
            return (m % 1 === 0 ? m.toFixed(0) : m.toFixed(1)) + "M TZS";
        }
        if (n >= 1000) {
            var k = n / 1000;
            return Math.round(k) + "k TZS";
        }
        return n.toFixed(0) + " TZS";
    }

    function formatFullPrice(val) {
        var n = Number(val);
        if (!isFinite(n) || n <= 0) return "Free";
        return n.toLocaleString("en-US") + " TZS";
    }

    function ensureMarketStyles() {
        if (document.getElementById("roomify-market-map-styles")) return;
        var style = document.createElement("style");
        style.id = "roomify-market-map-styles";
        style.textContent =
            "@keyframes marketLoadingSlide { 0% { transform: translateX(-100%); } 100% { transform: translateX(350%); } }" +
            "#market-map-container { background: #e5e3df; overflow: hidden; }" +
            "#market-map-canvas { position: absolute; inset: 0; width: 100%; height: 100%; }" +
            "#market-map-overlay { position: absolute; inset: 0; z-index: 25; pointer-events: none; font-family: 'Inter', Arial, sans-serif; }";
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
            var leftFallback = isSmall ? 0 : 310;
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
        this.container.style.marginTop = "-15px";
        this.position = null;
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

        MarketInfoOverlay.prototype.show = function () {
            this.container.style.display = "block";
            this.draw();
        };

        MarketInfoOverlay.prototype.hide = function () {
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

        var defaultPos = { lat: -6.7924, lng: 39.2083 }; // Dar es Salaam
        window.marketMap = new google.maps.Map(parts.canvas, {
            center: defaultPos,
            zoom: 12,
            disableDefaultUI: false,
            zoomControl: true,
            mapTypeControl: false,
            streetViewControl: false,
            fullscreenControl: false,
            styles: [
                {
                    featureType: "poi",
                    elementType: "labels",
                    stylers: [{ visibility: "simplified" }]
                }
            ]
        });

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
        var parts = ensureMarketContainerAndCanvas();
        var overlay = parts.overlay;
        if (!overlay) return;

        var html = "";

        if (isLoading) {
            html +=
                '<div style="position:absolute;top:0;left:0;right:0;height:3px;background:rgba(217,119,6,0.18);overflow:hidden;">' +
                '<div style="width:35%;height:100%;background:#D97706;animation:marketLoadingSlide 1.2s infinite ease-in-out;"></div>' +
                "</div>";
        }

        if (isNearbyActive) {
            html +=
                '<div style="position:absolute;top:14px;left:50%;transform:translateX(-50%);pointer-events:auto;">' +
                '<div style="display:flex;align-items:center;gap:8px;background:#142170;color:#FFFFFF;padding:8px 14px;border-radius:999px;box-shadow:0 6px 18px rgba(20,33,112,0.28);font-size:12.5px;font-weight:700;white-space:nowrap;">' +
                '<span style="color:#F59E0B;">◎</span>' +
                "<span>Nearby • " + Math.round(Number(radiusKm) || 5) + " km • " + (Number(count) || 0) + " results</span>" +
                '<button id="market-clear-nearby-btn" style="background:rgba(255,255,255,0.15);border:none;color:#FFFFFF;width:20px;height:20px;border-radius:50%;cursor:pointer;font-size:11px;font-weight:800;display:flex;align-items:center;justify-content:center;">✕</button>' +
                "</div></div>";
        }

        if (!isLoading && (isEmpty || (errorMessage && String(errorMessage).length > 0))) {
            var titleText = errorMessage && String(errorMessage).length > 0 ? "Connection Issue" : (emptyTitle || "No Shops or Products Found");
            var subText = errorMessage && String(errorMessage).length > 0 ? errorMessage : (emptySubtitle || "Try changing your area, category, or budget filters.");
            var btnText = clearLabel || "Clear Filter";
            html +=
                '<div style="position:absolute;bottom:20px;left:50%;transform:translateX(-50%);width:min(380px, calc(100% - 32px));pointer-events:auto;">' +
                '<div style="background:rgba(255,255,255,0.96);backdrop-filter:blur(8px);border:1px solid #E2E8F0;border-radius:16px;padding:16px 18px;box-shadow:0 12px 28px rgba(15,23,42,0.16);display:flex;flex-direction:column;align-items:center;text-align:center;gap:8px;">' +
                '<div style="font-size:14.5px;font-weight:800;color:#142170;">' + escapeHtml(titleText) + "</div>" +
                '<div style="font-size:12px;color:#64748B;line-height:1.4;">' + escapeHtml(subText) + "</div>" +
                '<button id="market-clear-filters-btn" style="margin-top:4px;width:100%;background:#1E298B;color:#FFFFFF;border:none;border-radius:10px;padding:9px 14px;font-size:12.5px;font-weight:700;cursor:pointer;">' +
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
        var primary = selected ? "#B45309" : (hovered ? "#EA580C" : (markerData.boosted ? "#D97706" : "#F59E0B"));
        var secondary = selected ? "#D97706" : (markerData.boosted ? "#F59E0B" : "#FBBF24");
        var scale = selected ? 1.28 : (hovered ? 1.18 : 1.0);
        var width = Math.round(40 * scale);
        var height = Math.round(48 * scale);
        var uid = "mkt_" + String(markerData.type || "I") + "_" + (selected ? "1" : "0") + (hovered ? "1" : "0") + (markerData.boosted ? "1" : "0");

        var iconSvg =
            markerData.type === "ITEM"
                ? '<g transform="translate(16.5, 14.5)"><path d="M2 12V6a1 1 0 0 1 1-1h9a1 1 0 0 1 1 1v6H2zm2-4h7v1.5H4V8z" fill="#FFFFFF"/></g>'
                : markerData.type === "FUNDI"
                ? '<g transform="translate(16, 14)"><path d="M12.7 11.3l-2.1-2.1 1.2-1.2 2.1 2.1c.4.4.4 1 0 1.4l-1.2 1.2c-.4.4-1 .4-1.4 0zM3.5 14.5l5.8-5.8 1.8 1.8-5.8 5.8c-.4.4-1 .4-1.4 0l-.4-.4c-.4-.4-.4-1 0-1.4z" fill="#FFFFFF"/></g>'
                : '<g transform="translate(16, 14)"><path d="M14.5 15H1.5V7l1.8-4h9.4l1.8 4v8zM3.2 7v6.2h9.6V7H3.2zm1.5-2.4L3.8 6.8h8.4l-.9-2.2H4.7z" fill="#FFFFFF"/></g>';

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
            "</svg>";

        return {
            url: "data:image/svg+xml;charset=UTF-8," + encodeURIComponent(svg),
            scaledSize: new google.maps.Size(width, height),
            anchor: new google.maps.Point(width / 2, height - 4)
        };
    }

    function buildMarketPopupContent(markerData) {
        var name = escapeHtml(markerData.name || "Market Seller");
        var category = escapeHtml(markerData.category || "General");
        var area = escapeHtml(markerData.area || "Dar es Salaam");
        var priceStr = markerData.price > 0 ? escapeHtml(formatFullPrice(markerData.price)) : "";
        var imgUrl = markerData.imageUrl ? resolveMediaUrl(markerData.imageUrl) : "";

        var badges = "";
        if (markerData.verified) {
            badges +=
                '<span style="background:#DCFCE7;color:#15803D;padding:3px 8px;border-radius:6px;font-size:10px;font-weight:800;margin-right:4px;">✔ Verified</span>';
        }
        if (markerData.boosted) {
            badges +=
                '<span style="background:#FEF3C7;color:#D97706;padding:3px 8px;border-radius:6px;font-size:10px;font-weight:800;">⭐ Imedhaminiwa</span>';
        }

        var imageHtml = imgUrl
            ? '<div style="height:140px;border-radius:12px;overflow:hidden;margin:10px 0;background:#F1F5F9;">' +
              '<img src="' +
              escapeHtml(imgUrl) +
              '" style="width:100%;height:100%;object-fit:cover;" onerror="this.style.display=\'none\';" />' +
              "</div>"
            : "";

        var priceHtml = priceStr
            ? '<div style="margin-bottom:10px;"><div style="font-size:10px;color:#64748B;font-weight:700;">BEI / PRICE</div><div style="font-size:17px;font-weight:900;color:#D97706;">' +
              priceStr +
              "</div></div>"
            : "";

        return (
            '<div class="roomify-popup-container-wrapper" onclick="event.stopPropagation();">' +
            '<div class="roomify-popup" style="border-top:4px solid #D97706;background:#FFFFFF;border-radius:16px;padding:16px;box-shadow:0 12px 28px rgba(0,0,0,0.18);min-width:240px;max-width:300px;">' +
            '<div class="roomify-popup-header" style="display:flex;justify-content:space-between;align-items:flex-start;">' +
            '<div style="flex:1;min-width:0;">' +
            '<div style="font-size:10px;font-weight:800;color:#D97706;letter-spacing:0.5px;text-transform:uppercase;">' +
            category +
            "</div>" +
            '<div class="roomify-popup-title" style="font-size:15px;font-weight:800;color:#0F172A;margin-top:2px;">' +
            name +
            "</div>" +
            "</div>" +
            '<button class="roomify-popup-close" data-market-close-popup="true" style="background:none;border:none;font-size:16px;font-weight:bold;color:#94A3B8;cursor:pointer;">✕</button>' +
            "</div>" +
            imageHtml +
            '<div style="font-size:12px;color:#64748B;margin-top:8px;margin-bottom:6px;">📍 ' +
            area +
            "</div>" +
            '<div style="margin-bottom:8px;">' +
            badges +
            "</div>" +
            priceHtml +
            '<button class="roomify-popup-button" style="width:100%;background:#D97706;color:#FFFFFF;border:none;border-radius:10px;padding:10px;font-weight:800;font-size:13px;cursor:pointer;" onclick="window.marketOnMarkerClick(\'' +
            escapeHtml(markerData.id) +
            "', '" +
            escapeHtml(markerData.type) +
            "', '" +
            (markerData.shopId || "") +
            "', event);'>" +
            "Onyesha Maelezo / View Details" +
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
                    optimized: false,
                    animation: google.maps.Animation.DROP
                });

                marker.addListener("mouseover", function () {
                    marker.setIcon(createMarketPriceIcon(item, window.marketSelectedMarkerId === item.id, true));
                    marker.setZIndex(850);
                });

                marker.addListener("mouseout", function () {
                    marker.setIcon(createMarketPriceIcon(item, window.marketSelectedMarkerId === item.id, false));
                    marker.setZIndex(120);
                });

                marker.addListener("click", function () {
                    window.marketSelectedMarkerId = item.id;
                    if (!window.marketInfoOverlay && window.google && window.google.maps) {
                        window.marketInfoOverlay = new MarketInfoOverlay();
                        window.marketInfoOverlay.setMap(window.marketMap);
                    }
                    if (window.marketInfoOverlay) {
                        window.marketInfoOverlay.setContent(buildMarketPopupContent(item));
                        window.marketInfoOverlay.setPosition(marker.getPosition());
                        window.marketInfoOverlay.show();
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
