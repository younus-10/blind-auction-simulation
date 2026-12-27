/* =====================================================================
   BLIND AUCTION SIMULATION — Client-Side UI Enhancements
   Note: Never performs sensitive privacy filtering in JS; all privacy
   and validation guarantees are enforced strictly server-side.
   ===================================================================== */

document.addEventListener('DOMContentLoaded', () => {
    // 0. Dark / Light Theme Toggle (persisted in localStorage)
    const themeToggleBtns = document.querySelectorAll('[data-theme-toggle]');
    const updateThemeToggleTitles = () => {
        const isDark = document.documentElement.getAttribute('data-theme') === 'dark';
        themeToggleBtns.forEach(btn => {
            btn.setAttribute('aria-pressed', String(isDark));
            btn.setAttribute('title', isDark ? 'Switch to Light Mode' : 'Switch to Dark Mode');
        });
    };
    themeToggleBtns.forEach(btn => {
        btn.addEventListener('click', () => {
            const isDark = document.documentElement.getAttribute('data-theme') === 'dark';
            if (isDark) {
                document.documentElement.removeAttribute('data-theme');
                try { localStorage.setItem('bas-theme', 'light'); } catch (e) {}
            } else {
                document.documentElement.setAttribute('data-theme', 'dark');
                try { localStorage.setItem('bas-theme', 'dark'); } catch (e) {}
            }
            updateThemeToggleTitles();
        });
    });
    updateThemeToggleTitles();

    // 1. Render Lucide icons cleanly
    if (window.lucide && typeof window.lucide.createIcons === 'function') {
        window.lucide.createIcons();
    }

    // 2. Live Countdown Timers for Active & Upcoming Auctions
    const countdownNodes = document.querySelectorAll('[data-countdown-target]');
    if (countdownNodes.length > 0) {
        const updateCountdowns = () => {
            const now = Date.now();
            countdownNodes.forEach(node => {
                const targetIso = node.getAttribute('data-countdown-target');
                const labelPrefix = node.getAttribute('data-countdown-prefix') || '';
                const doneText = node.getAttribute('data-countdown-done') || 'Closing soon...';
                if (!targetIso) return;
                const targetTime = new Date(targetIso).getTime();
                const diff = targetTime - now;
                if (isNaN(targetTime)) return;

                if (diff <= 0) {
                    node.textContent = doneText;
                    return;
                }

                const days = Math.floor(diff / (1000 * 60 * 60 * 24));
                const hours = Math.floor((diff / (1000 * 60 * 60)) % 24);
                const mins = Math.floor((diff / (1000 * 60)) % 60);
                const secs = Math.floor((diff / 1000) % 60);

                const parts = [];
                if (days > 0) parts.push(`${days}d`);
                parts.push(`${String(hours).padStart(2, '0')}h`);
                parts.push(`${String(mins).padStart(2, '0')}m`);
                parts.push(`${String(secs).padStart(2, '0')}s`);
                node.textContent = `${labelPrefix}${parts.join(' ')}`;
            });
        };
        updateCountdowns();
        setInterval(updateCountdowns, 1000);
    }

    // 3. Mobile Dashboard Sidebar Drawer
    const menuBtn = document.getElementById('sidebarToggleBtn');
    const sidebar = document.getElementById('portalSidebar');
    const backdrop = document.getElementById('sidebarBackdrop');

    if (menuBtn && sidebar && backdrop) {
        const toggle = () => {
            sidebar.classList.toggle('open');
            backdrop.classList.toggle('open');
        };
        menuBtn.addEventListener('click', toggle);
        backdrop.addEventListener('click', toggle);
    }

    // 4. Confirmation Prompt for Destructive/State-Changing Actions
    document.querySelectorAll('[data-confirm]').forEach(el => {
        el.addEventListener('click', (event) => {
            const msg = el.getAttribute('data-confirm');
            if (msg && !window.confirm(msg)) {
                event.preventDefault();
            }
        });
    });

    // 5. Image Upload Live Preview on Admin Auction Form
    const fileInput = document.getElementById('imageFileInput');
    const previewImg = document.getElementById('imagePreview');
    if (fileInput && previewImg) {
        fileInput.addEventListener('change', (e) => {
            const file = e.target.files && e.target.files[0];
            if (file && file.type.startsWith('image/')) {
                const reader = new FileReader();
                reader.onload = ev => {
                    previewImg.src = ev.target.result;
                    previewImg.style.display = 'block';
                };
                reader.readAsDataURL(file);
            }
        });
    }
});
