(function () {
    if (window.__callBackgroundInjected) return;
    window.__callBackgroundInjected = true;

    // ছবির মতো স্টাইল ইনজেক্ট করা
    const styleId = "custom-group-call-style";
    if (!document.getElementById(styleId)) {
        const style = document.createElement("style");
        style.id = styleId;
        style.textContent = `
            /* কল স্ক্রিন মূল কন্টেইনার */
            .cg-call-active,
            [data-pagelet*="Call"],
            [role="main"][aria-label*="call" i],
            [aria-label*="Group call" i] {
                background-color: #000000 !important;
            }

            /* ২ কলামের কল গ্রিড (৬ জনের ক্ষেত্রে ২x৩) */
            .cg-grid-container {
                display: grid !important;
                grid-template-columns: repeat(2, 1fr) !important;
                gap: 8px !important;
                padding: 8px !important;
                background: #000000 !important;
                width: 100% !important;
                box-sizing: border-box !important;
            }

            /* প্রতিটি পার্টিসিপেন্ট কার্ড */
            .cg-participant-tile {
                position: relative !important;
                border-radius: 18px !important;
                overflow: hidden !important;
                background-color: #18191a !important;
                background-size: cover !important;
                background-position: center !important;
                min-height: 210px !important;
                display: flex !important;
                align-items: center !important;
                justify-content: center !important;
            }

            /* ব্যাকগ্রাউন্ডের ওপর হালকা ডার্ক শেড */
            .cg-participant-tile::before {
                content: "" !important;
                position: absolute !important;
                inset: 0 !important;
                background: rgba(0, 0, 0, 0.28) !important;
                z-index: 1 !important;
                pointer-events: none !important;
            }

            /* মাঝখানের সবুজ বর্ডারসহ প্রোফাইল ছবি */
            .cg-center-avatar {
                position: relative !important;
                z-index: 2 !important;
                width: 58px !important;
                height: 58px !important;
                border-radius: 50% !important;
                border: 3px solid #16c784 !important;
                object-fit: cover !important;
                box-shadow: 0 2px 12px rgba(0, 0, 0, 0.65) !important;
            }

            /* কার্ডের নিচে ডানপাশের থ্রি-ডট (...) বাটন */
            .cg-tile-dots {
                position: absolute !important;
                bottom: 10px !important;
                right: 10px !important;
                z-index: 3 !important;
                width: 28px !important;
                height: 28px !important;
                border-radius: 50% !important;
                background: rgba(0, 0, 0, 0.35) !important;
                color: #ffffff !important;
                display: flex !important;
                align-items: center !important;
                justify-content: center !important;
                font-size: 16px !important;
                font-weight: bold !important;
                letter-spacing: 1px !important;
                pointer-events: none !important;
            }

            /* উপরের হেডার ("6 participants · Group call") */
            .cg-call-header {
                position: fixed !important;
                top: 10px !important;
                left: 14px !important;
                right: 14px !important;
                z-index: 9998 !important;
                display: flex !important;
                justify-content: space-between !important;
                align-items: flex-start !important;
                pointer-events: none !important;
                color: #ffffff !important;
                font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif !important;
                text-shadow: 0 1px 4px rgba(0,0,0,0.85) !important;
            }

            .cg-header-title {
                font-size: 17px !important;
                font-weight: 700 !important;
                line-height: 1.25 !important;
            }

            .cg-header-sub {
                font-size: 13px !important;
                color: rgba(255, 255, 255, 0.85) !important;
                margin-top: 2px !important;
            }

            .cg-header-menu {
                position: relative !important;
                width: 42px !important;
                height: 42px !important;
                border-radius: 50% !important;
                background: rgba(255, 255, 255, 0.22) !important;
                display: flex !important;
                align-items: center !important;
                justify-content: center !important;
                color: #ffffff !important;
                font-size: 20px !important;
            }

            .cg-header-menu-dot {
                position: absolute !important;
                top: 2px !important;
                right: 2px !important;
                width: 10px !important;
                height: 10px !important;
                border-radius: 50% !important;
                background: #22c55e !important;
            }

            /* নিচের কল কন্ট্রোল বাটনগুলো */
            .cg-controls-wrap {
                background: transparent !important;
            }
        `;
        document.head.appendChild(style);
    }

    // কল পেজ ও পার্টিসিপেন্ট টাইলগুলো খুঁজে বের করে ব্যাকগ্রাউন্ড বসানো
    function applyCallBackgrounds() {
        const isCallPage =
            window.location.href.includes("call") ||
            window.location.href.includes("groupcall") ||
            document.querySelector('video, [aria-label*="Leave call" i], [aria-label*="End call" i], [aria-label*="Mute" i]');

        if (!isCallPage) return;

        // পার্টিসিপেন্টদের কন্টেইনার খুঁজে বের করা
        const possibleTiles = document.querySelectorAll(
            '[data-testid*="participant"], [role="gridcell"], [class*="participant"]'
        );

        if (possibleTiles.length > 0) {
            const parent = possibleTiles[0].parentElement;
            if (parent && !parent.classList.contains("cg-grid-container")) {
                parent.classList.add("cg-grid-container");
            }

            possibleTiles.forEach((tile) => {
                tile.classList.add("cg-participant-tile");

                // কার্ডের ভেতরের প্রোফাইল ছবি খুঁজে বের করা
                const img = tile.querySelector("img");
                if (img && img.src) {
                    tile.style.backgroundImage = `url("${img.src}")`;
                    img.classList.add("cg-center-avatar");
                }

                // কার্ডের নিচে ডানপাশে ... ডট যোগ করা (যদি না থাকে)
                if (!tile.querySelector(".cg-tile-dots")) {
                    const dots = document.createElement("div");
                    dots.className = "cg-tile-dots";
                    dots.textContent = "•••";
                    tile.appendChild(dots);
                }
            });

            updateHeader(possibleTiles.length);
        }
    }

    // ওপরে "X participants · Group call" হেডার আপডেট করা
    function updateHeader(count) {
        let header = document.getElementById("cg-custom-header");
        if (!header) {
            header = document.createElement("div");
            header.id = "cg-custom-header";
            header.className = "cg-call-header";
            header.innerHTML = `
                <div>
                    <div class="cg-header-title"><span id="cg-p-count">${count}</span> participants · Group call</div>
                    <div class="cg-header-sub"><span id="cg-p-sub">${count}</span> people</div>
                </div>
                <div class="cg-header-menu">
                    •••
                    <span class="cg-header-menu-dot"></span>
                </div>
            `;
            document.body.appendChild(header);
        } else {
            const c1 = document.getElementById("cg-p-count");
            const c2 = document.getElementById("cg-p-sub");
            if (c1) c1.textContent = count;
            if (c2) c2.textContent = count;
        }
    }

    // পেজের DOM পরিবর্তন মনিটর করা (Facebook/Messenger SPA হওয়ায় এটি জরুরি)
    const observer = new MutationObserver(() => {
        applyCallBackgrounds();
    });

    observer.observe(document.documentElement, {
        childList: true,
        subtree: true
    });

    // প্রাথমিক রান
    setTimeout(applyCallBackgrounds, 1000);
})();
